package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingUnitContext

import scala.collection.mutable.Buffer

/** A script's top level. Written in Onion (`OnionTopLevel.on`, through [[TopLevelTyping]]). */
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
    TopLevelParts.topLevelInOnion.prepareUnit(host, unit)
  }

  def processToplevels(toplevels: Seq[AST.Toplevel], prepared: PreparedUnit): Unit = {
    TopLevelParts.topLevelInOnion.processToplevels(host, toplevels.toArray, prepared)
  }

  def finishUnit(prepared: PreparedUnit): Unit = {
    TopLevelParts.topLevelInOnion.finishUnit(host, prepared)
  }

}
