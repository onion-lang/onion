package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingUnitContext

import scala.collection.mutable.Buffer

/** A script's top level. Written in Onion (`OnionTopLevel.on`, through [[TopLevelTyping]]); these Scala bodies are its stand-in and must be changed with it. */
private[compiler] final class TopLevelTypingSupport(
  typing: Typing,
  unitContext: TypingUnitContext,
  entryPointSupport: EntryPointSupport,
  translate: (AST.BlockElement, LocalContext) => ActionStatement,
  processClassDeclaration: (AST.ClassDeclaration, LocalContext) => Unit,
  processInterfaceDeclaration: (AST.InterfaceDeclaration, LocalContext) => Unit,
  processRecordDeclaration: (AST.RecordDeclaration, LocalContext) => Unit,
  processEnumDeclaration: (AST.EnumDeclaration, LocalContext) => Unit,
  processExtensionDeclaration: AST.ExtensionDeclaration => Unit,
  processFunctionDeclaration: (AST.FunctionDeclaration, LocalContext) => Unit,
  processGlobalVariableDeclaration: (AST.GlobalVariableDeclaration, LocalContext) => Option[ActionStatement],
  processTopLevelVarDeclaration: (AST.LocalVariableDeclaration, ClassDefinition, LocalContext) => Option[ActionStatement]
) {
  type PreparedUnit = PreparedTopLevel

  private def host = new TopLevelHost(typing, unitContext, entryPointSupport, translate, processClassDeclaration,
    processInterfaceDeclaration, processRecordDeclaration, processEnumDeclaration, processExtensionDeclaration,
    processFunctionDeclaration, processGlobalVariableDeclaration, processTopLevelVarDeclaration)

  def prepareUnit(unit: AST.CompilationUnit): PreparedUnit = {
    val inOnion = TopLevelParts.topLevelInOnion
    if (inOnion != null) inOnion.prepareUnit(host, unit) else standInPrepareUnit(unit)
  }

  def processToplevels(toplevels: Seq[AST.Toplevel], prepared: PreparedUnit): Unit = {
    val inOnion = TopLevelParts.topLevelInOnion
    if (inOnion != null) inOnion.processToplevels(host, toplevels.toArray, prepared) else standInProcessToplevels(toplevels, prepared)
  }

  def finishUnit(prepared: PreparedUnit): Unit = {
    val inOnion = TopLevelParts.topLevelInOnion
    if (inOnion != null) inOnion.finishUnit(host, prepared) else standInFinishUnit(prepared)
  }

  private def standInPrepareUnit(unit: AST.CompilationUnit): PreparedUnit = {
    val context = new LocalContext
    // Top-level `val`/`var` declarations are lowered to static fields, which get
    // a default/constructor init, so an uninitialized top-level `val` is allowed
    // here (issue #280 targets uninitialized *local* vals only).
    context.allowUninitializedLocal = true
    val statements = new java.util.ArrayList[ActionStatement]()
    val fieldInitStatements = new java.util.ArrayList[ActionStatement]()
    typing.findTopClassMapper.foreach(unitContext.currentMapper = _)
    val klass = typing.loadTopClass.collect { case cd: ClassDefinition => cd }.orNull
    val argsType = entryPointSupport.stringArgsType
    val startMethod = entryPointSupport.createStartMethod(unit, klass, argsType)
    // A closure that captures a top-level `var`/`val` must share the same cell
    // as the enclosing scope (like inside a function), otherwise it captures a
    // disconnected copy and outer mutations are lost. Mark such variables as
    // boxed before their bindings are added, mirroring markCapturedVariables in
    // MethodBodySupport. `args` is a real parameter slot, so it is excluded.
    val blockElements = unit.toplevels.collect { case be: AST.BlockElement => be }
    // A user-declared top-level `val`/`var args` shadows/wins over the implicit
    // CLI-args binding instead of colliding with it (issue #2039): without this,
    // `val args = ...` misreported E0007 ("duplicated local variable") against a
    // binding with no source location to point at, and `var args = ...` silently
    // compiled but every read of `args` kept resolving to the invisible CLI-args
    // binding instead of the user's own field. The implicit binding still has to
    // occupy frame index 0 under SOME name -- `startMethod` is always declared
    // with one `argsType` parameter, and codegen reserves that physical JVM slot
    // with `argsType`'s JVM type regardless of which binding typing attaches to
    // it (`LocalVarContext.withParameters`, driven by the method's declared
    // argument types, not by binding names) -- so simply not calling `add` at
    // all would let the user's binding claim slot 0 under its own (possibly
    // unrelated) type and desync from the slot's real JVM type. Registering it
    // under a name no Onion source can ever spell (`#` cannot appear in an
    // identifier, same trick `SymbolGenerator` uses) keeps the slot/type intact
    // while making it permanently unreachable by ordinary lookup.
    val argsBindingName = if (blockElements.exists {
      case decl: AST.LocalVariableDeclaration => decl.name == "args"
      case _ => false
    }) "args#cli" else "args"
    // A closure that captures a top-level `var`/`val` must share the same cell
    // as the enclosing scope (like inside a function), otherwise it captures a
    // disconnected copy and outer mutations are lost. Mark such variables as
    // boxed before their bindings are added, mirroring markCapturedVariables in
    // MethodBodySupport. `args` is a real parameter slot, so it is excluded.
    context.markAsBoxed(CapturedVariableScanner.scanElements(blockElements, Set(argsBindingName)))
    // A top-level `var` never reassigned across the script body is effectively
    // final and can be smart-cast like a `val` (issue #273).
    context.setReassignedNames(
      if (unit.topLevelAssignedNames != null) unit.topLevelAssignedNames // recorded by the parser
      else blockElements.flatMap(AssignedVariableScanner.scan).toSet)
    context.addClosureAssignedNames(blockElements.iterator.flatMap(e =>
      CapturedVariableScanner.assignedInClosures(e, n => AssignedVariableScanner.scan(n))).toSet)
    context.add(argsBindingName, argsType)
    new PreparedTopLevel(context, statements, fieldInitStatements, klass, argsType, startMethod)
  }

  private def standInProcessToplevels(toplevels: Seq[AST.Toplevel], prepared: PreparedUnit): Unit = {
    for (element <- toplevels) {
      if (!element.isInstanceOf[AST.TypeDeclaration]) {
        unitContext.currentDefinition = prepared.klass
        // Not the resolver of the type declared just before: that one sees its nested types too.
        typing.findTopClassMapper.foreach(unitContext.currentMapper = _)
      }
      element match {
        case node: AST.LocalVariableDeclaration if prepared.klass != null =>
          prepared.context.setMethod(prepared.startMethod)
          processTopLevelVarDeclaration(node, prepared.klass, prepared.context) match {
            case Some(stmt) =>
              // A top-level `val`/`var` field initializer. It goes into `start`
              // (as before) but is also recorded so it can be run before the
              // user's `def main` when one exists (otherwise `start` is never
              // called and the field keeps its default — see #270).
              prepared.statements.add(stmt)
              prepared.fieldInitStatements.add(stmt)
            case None => prepared.statements.add(translate(node, prepared.context))
          }
        case node: AST.BlockElement =>
          prepared.context.setMethod(prepared.startMethod)
          prepared.statements.add(translate(node, prepared.context))
        case node: AST.ClassDeclaration =>
          processClassDeclaration(node, prepared.context)
        case node: AST.InterfaceDeclaration =>
          processInterfaceDeclaration(node, prepared.context)
        case node: AST.RecordDeclaration =>
          processRecordDeclaration(node, prepared.context)
        case node: AST.EnumDeclaration =>
          processEnumDeclaration(node, prepared.context)
        case node: AST.ExtensionDeclaration =>
          processExtensionDeclaration(node)
        case node: AST.FunctionDeclaration =>
          processFunctionDeclaration(node, prepared.context)
        case node: AST.GlobalVariableDeclaration if prepared.klass != null =>
          prepared.context.setMethod(prepared.startMethod)
          processGlobalVariableDeclaration(node, prepared.context) match {
            case Some(stmt) =>
              prepared.statements.add(stmt)
              prepared.fieldInitStatements.add(stmt)
            case None =>
          }
        case _ =>
      }
    }
  }

  private def standInFinishUnit(prepared: PreparedUnit): Unit = {
    if (prepared.klass != null) {
      entryPointSupport.attachStartAndMain(
        prepared.klass,
        prepared.startMethod,
        prepared.statements,
        prepared.fieldInitStatements,
        prepared.context,
        prepared.argsType
      )
    }
  }
}
