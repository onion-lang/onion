/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler


import _root_.onion.compiler.SemanticError._
import _root_.onion.compiler.exceptions.CompilationException
import _root_.onion.compiler.toolbox.{Message}
import onion.compiler.AST.{ClassDeclaration, InterfaceDeclaration, RecordDeclaration}
import onion.compiler.rewrite.AdtEnumLowering

import scala.collection.mutable.Buffer

/**
 * AST Rewriting Phase - Syntax Sugar Desugaring
 *
 * This compiler phase transforms the parsed AST by desugaring syntactic constructs
 * into more fundamental forms before type checking. This simplifies the type checker
 * by reducing the variety of constructs it needs to handle.
 *
 * == Main Transformations ==
 *
 * '''Do Notation Desugaring''': The primary transformation in this phase.
 * Do notation provides Haskell-like monadic syntax sugar:
 *
 * {{{
 * // Original do notation
 * do[Future] {
 *   x <- readFile("a.txt")
 *   y <- readFile("b.txt")
 *   yield x + y
 * }
 *
 * // Desugared form
 * readFile("a.txt").bind((x) -> {
 *   readFile("b.txt").bind((y) -> {
 *     Future::successful(x + y)
 *   })
 * })
 * }}}
 *
 * == Desugaring Rules ==
 *
 *   - `do[M] { x <- e1; rest }` → `e1.bind((x) -> { do[M] { rest } })`
 *   - `do[M] { yield e }` → `M::successful(e)`
 *   - `do[M] { e }` (final) → `M::successful(e)`
 *
 * == Phase Position in Pipeline ==
 *
 * {{{
 * Parsing → '''Rewriting''' → Typing → Code Generation
 * }}}
 *
 * This phase runs after parsing and before type checking. It transforms
 * `Seq[AST.CompilationUnit]` to `Seq[AST.CompilationUnit]` with desugared constructs.
 *
 * == Implementation Notes ==
 *
 * The rewriting is implemented as a recursive traversal of the AST. Most AST nodes
 * are passed through unchanged (but with their children recursively rewritten).
 * The primary transformation is `desugarDoExpression`, which handles do notation.
 *
 * @param config Compiler configuration options
 *
 * @see [[onion.compiler.Processor]] for the processor trait interface
 * @see [[onion.compiler.AST.DoExpression]] for the do notation AST node
 * @see [[onion.compiler.Typing]] for the next phase in the pipeline
 *
 * @author Kota Mizushima
 */
class Rewriting(config: CompilerConfig) extends AnyRef with Processor[Seq[AST.CompilationUnit], Seq[AST.CompilationUnit]] {

  /** Environment type for this phase (currently unused but required by Processor trait) */
  class TypingEnvironment

  type Environment = TypingEnvironment

  /** Creates a new environment for processing */
  def newEnvironment(source: Seq[AST.CompilationUnit]) = new TypingEnvironment

  /**
   * Main processing method that rewrites all compilation units.
   *
   * @param source The compilation units from the parsing phase
   * @param environment The typing environment (unused in this phase)
   * @return Rewritten compilation units with desugared constructs
   */
  def processBody(source: Seq[AST.CompilationUnit], environment: TypingEnvironment): Seq[AST.CompilationUnit] = {
    val rewritten = Buffer.empty[AST.CompilationUnit]
    // Type aliases are module-scoped (TypingHeaderPass registers `module.Name`), so a
    // unit's CLI checks see every non-generic alias its module declares, in any file.
    def moduleOf(u: AST.CompilationUnit): String = if (u.module == null) "" else u.module.name
    val aliasesByModule: scala.collection.immutable.Map[String, scala.collection.immutable.Map[String, AST.TypeDescriptor]] =
      source.groupBy(moduleOf).view.mapValues { units =>
        units.flatMap(_.toplevels).collect {
          case a: AST.TypeAliasDeclaration if a.typeParameters.isEmpty && a.targetType != null =>
            a.name -> a.targetType.desc
        }.toMap
      }.toMap
    val typeNamesByModule: scala.collection.immutable.Map[String, Set[String]] =
      source.groupBy(moduleOf).view.mapValues { units =>
        units.flatMap(_.toplevels).flatMap {
          case e: AST.EnumDeclaration => e.name :: e.constants.collect { case c if c.caseFields.isDefined => AdtEnumLowering.caseName(e, c.name) }
          case d: AST.TypeDeclaration => List(d.name)
          case a: AST.TypeAliasDeclaration => List(a.name)
          case _ => Nil
        }.toSet
      }.toMap
    for (unit <- source) {
      try {
        currentModuleName = moduleOf(unit)
        currentModuleTypeNames = typeNamesByModule.getOrElse(currentModuleName, Set.empty)
        currentImports = if (unit.imports == null) Nil else unit.imports.mapping
        cliAliases = aliasesByModule.getOrElse(moduleOf(unit), scala.collection.immutable.Map.empty)
        recordAliases = recordAliasesOf(unit, cliAliases)
        cliEnums = unit.toplevels.collect {
          case e: AST.EnumDeclaration if e.typeParameters.isEmpty && e.constants.nonEmpty && e.constants.forall(_.caseFields.isEmpty) =>
            e.name -> e.constants.map(_.name)
        }.toMap
        rewritten += rewrite(unit)
      } catch {
        // Rewriting-phase errors (desugar guards, do-notation, coherence, auto-CLI) are built with
        // an empty sourceFile, so they render without the file:line:col + caret every other error
        // shows. Fill in the unit's source file here (a single point covering all of them) so the
        // location prints. The AST locations are already present on each CompileError.
        case e: CompilationException if unit.sourceFile != null =>
          throw new CompilationException(e.problems.map { p =>
            if (p.sourceFile == null || p.sourceFile.isEmpty) p.copy(sourceFile = unit.sourceFile) else p
          })
      }
    }
    rewritten.toSeq
  }

  // Type-class dictionary passing. While rewriting a constrained generic body,
  // `dictScope` maps (traitName, typeParamName) -> the synthetic dictionary
  // parameter name added to the enclosing method. An abstract `Trait[T]::m(...)`
  // (T is a type parameter here) is rewritten to a call on that dictionary
  // parameter; a ground `Trait[Int]::m(...)` still resolves to the instance
  // class. `typeParamsInScope` distinguishes the two.
  private var typeParamsInScope: Set[String] = Set.empty
  // The unit being rewritten: its module, the type names its module declares in any source
  // file, and its written imports (simple name -> qualified name). `namesOnionResult` reads them.
  private var currentModuleName: String = ""
  private var currentModuleTypeNames: Set[String] = Set.empty
  private var currentImports: List[(String, String)] = Nil
  private var dictScope: scala.collection.immutable.Map[(String, String), String] = scala.collection.immutable.Map.empty

  /** The dictionary parameters a constrained generic declaration needs: one per
    * (type parameter, trait constraint), a nullable parameter of the trait type
    * applied to the parameter, defaulted to null (so a call omitting it type-checks;
    * the typer fills the real instance). Returns the params and the scope map. */
  private def dictionaryParametersFor(loc: Location, typeParams: List[AST.TypeParameter])
      : (List[AST.Argument], scala.collection.immutable.Map[(String, String), String]) = {
    val entries = for {
      tp <- typeParams
      constraint <- tp.constraints
    } yield {
      val traitName = constraint.desc.toString
      val paramName = "dict$" + traitName.replace(".", "$") + "$" + tp.name
      // Nullable so the `= null` default type-checks; the typer always fills the
      // real instance at call sites, and the body uses `!!` before calling.
      val dictType = AST.TypeNode(loc, AST.NullableType(AST.ParameterizedType(constraint.desc, List(AST.ReferenceType(tp.name, false)))), false)
      val arg = AST.Argument(loc, paramName, dictType, AST.NullLiteral(loc), false)
      (arg, (traitName, tp.name) -> paramName)
    }
    (entries.map(_._1), entries.map(_._2).toMap)
  }

  private def withDictScope[A](names: Iterable[String], dicts: scala.collection.immutable.Map[(String, String), String])(body: => A): A = {
    val savedTp = typeParamsInScope
    val savedDict = dictScope
    typeParamsInScope = savedTp ++ names
    dictScope = savedDict ++ dicts
    try body finally { typeParamsInScope = savedTp; dictScope = savedDict }
  }
  private def withTypeParams[A](names: Iterable[String])(body: => A): A = withDictScope(names, scala.collection.immutable.Map.empty)(body)

  private def descReferencesTypeParam(desc: AST.TypeDescriptor): Boolean = desc match {
    case AST.ReferenceType(name, _) => typeParamsInScope.contains(name)
    case AST.ParameterizedType(c, ps) => descReferencesTypeParam(c) || ps.exists(descReferencesTypeParam)
    case AST.ArrayType(c) => descReferencesTypeParam(c)
    case AST.NullableType(i) => descReferencesTypeParam(i)
    case _ => false
  }


  // The non-generic `type` aliases visible to the unit being rewritten, name -> target.
  // The command-line checks run before typing resolves aliases, so they follow these
  // themselves: `tool greet(name: S)` with `type S = String` is a String parameter
  // (issue #2503).
  private var cliAliases: scala.collection.immutable.Map[String, AST.TypeDescriptor] = scala.collection.immutable.Map.empty
  /** The plain enums this file declares, with their constant names: an auto-CLI `main` may take one (#2576). */
  private var cliEnums: scala.collection.immutable.Map[String, List[String]] = scala.collection.immutable.Map.empty
  private var cliEnumsAllowed = false

  /** `typeRef` with an alias chain at its top resolved (a cycle stops where it repeats). */
  private def dealiasForCli(typeRef: AST.TypeNode): AST.TypeNode = {
    if (typeRef == null) return null
    var desc = typeRef.desc
    var seen = Set.empty[String]
    var done = false
    while (!done) desc match {
      case AST.ReferenceType(name, false)
          if !seen.contains(name) && !typeParamsInScope.contains(name) && cliAliases.contains(name) =>
        seen += name
        desc = cliAliases(name)
      case _ => done = true
    }
    if (desc eq typeRef.desc) typeRef else typeRef.copy(desc = desc)
  }

  /**
   * `typeRef` with every alias inside it resolved: at the top, under `?`, and in type
   * arguments and array components. A record's `from re`/`derive!`/`shape` synthesis
   * picks each component's conversion from its written type, so `port: Port` with
   * `type Port = Int` must read as `port: Int` there (issue #2507).
   */
  private def dealiasDeep(typeRef: AST.TypeNode): AST.TypeNode = {
    if (typeRef == null) return null
    def go(desc: AST.TypeDescriptor, seen: Set[String]): AST.TypeDescriptor = desc match {
      case AST.ReferenceType(name, false)
          if !seen.contains(name) && !typeParamsInScope.contains(name) && recordAliases.contains(name) =>
        go(recordAliases(name), seen + name)
      case AST.NullableType(inner) => go(inner, seen) match {
        case n: AST.NullableType => n // `Port?` with `type Port = Int?` is just `Int?`
        case d                   => if (d eq inner) desc else AST.NullableType(d)
      }
      case AST.ParameterizedType(base, args) =>
        val mapped = args.map(go(_, seen))
        if (mapped.lazyZip(args).forall(_ eq _)) desc else AST.ParameterizedType(base, mapped)
      case AST.ArrayType(component) =>
        val c = go(component, seen)
        if (c eq component) desc else AST.ArrayType(c)
      case d => d
    }
    val desc = go(typeRef.desc, Set.empty)
    if (desc eq typeRef.desc) typeRef else typeRef.copy(desc = desc)
  }

  /**
   * The aliases `dealiasDeep` may expand inside `unit`. An alias target was written under
   * the imports of the file that declares it, and the expanded text is resolved under the
   * record's file (the synthesized `parse`/`fromMap` bodies mention it). So only aliases
   * whose target means the same in both are taken: those declared in `unit` itself, and
   * those from another file of the module whose target names only primitives,
   * fully-qualified types and `String`. `import { java.sql.Date }` + `type D = Date` in
   * another file would otherwise read as `java.util.Date` here (#2509). `String` is safe
   * because synthesis reads it as java.lang.String wherever it is written
   * (`ScalarConversions.ofAst`), and typing rejects the component (E0061) if the alias's
   * own file means another class by it (#2517).
   */
  private var recordAliases: scala.collection.immutable.Map[String, AST.TypeDescriptor] = scala.collection.immutable.Map.empty

  private def recordAliasesOf(
    unit: AST.CompilationUnit,
    moduleAliases: scala.collection.immutable.Map[String, AST.TypeDescriptor]
  ): scala.collection.immutable.Map[String, AST.TypeDescriptor] = {
    val own: scala.collection.immutable.Map[String, AST.TypeDescriptor] = unit.toplevels.collect {
      case a: AST.TypeAliasDeclaration if a.typeParameters.isEmpty && a.targetType != null =>
        a.name -> a.targetType.desc
    }.toMap
    def unambiguous(desc: AST.TypeDescriptor): Boolean = desc match {
      case _: AST.PrimitiveType                 => true
      case AST.ReferenceType("String", _)       => true
      case AST.ReferenceType(_, qualified)      => qualified
      case AST.NullableType(inner)              => unambiguous(inner)
      case AST.ArrayType(component)             => unambiguous(component)
      case AST.ParameterizedType(base, args)    => unambiguous(base) && args.forall(unambiguous)
      case _                                    => false
    }
    // `import { java.lang.String as JS }` in this very file: `JS` is java.lang.String here, so a
    // component written `JS` is a scalar, not a nested record (#2959). Typing still checks the
    // resolved type against this reading. A type the module declares under the same name
    // (`record JS(..)` in any of its files) is what typing resolves `JS` to, so such an alias is
    // skipped, as `own` is.
    val importedStrings: scala.collection.immutable.Map[String, AST.TypeDescriptor] =
      if (unit.imports == null) scala.collection.immutable.Map.empty
      else unit.imports.mapping.collect {
        case (alias, "java.lang.String")
            if alias != "String" && !own.contains(alias) && !currentModuleTypeNames.contains(alias) =>
          alias -> (AST.ReferenceType("java.lang.String", true): AST.TypeDescriptor)
      }.toMap
    moduleAliases.filter { case (name, target) => !own.contains(name) && unambiguous(target) } ++ importedStrings ++ own
  }

  // See AST.CompilationUnit.needsBodyRewrite: the only body-level transforms are do-notation
  // and trait method calls, and most units have neither.
  private var bodyRewriteNeeded: Boolean = true

  def rewrite(unit: AST.CompilationUnit): AST.CompilationUnit = {
    bodyRewriteNeeded = unit.needsBodyRewrite
    checkInstanceCoherence(unit.toplevels)
    checkExtensionCoherence(unit.toplevels)
    val newToplevels = Buffer.empty[AST.Toplevel]
    for (top <- unit.toplevels) top match {
      case declaration: AST.ClassDeclaration =>
        newToplevels += rewriteClassDeclaration(declaration)
      case declaration: AST.InterfaceDeclaration =>
        newToplevels += rewriteInterfaceDeclaration(declaration)
      case declaration: AST.RecordDeclaration =>
        newToplevels += rewriteRecordDeclaration(declaration)
      case declaration: AST.InstanceDeclaration =>
        newToplevels += rewriteClassDeclaration(lowerInstanceDeclaration(declaration))
      case declaration: AST.FunctionDeclaration =>
        newToplevels += rewriteFunctionDeclaration(declaration)
      case declaration: AST.GlobalVariableDeclaration =>
        newToplevels += rewriteGlobalVariableDeclaration(declaration)
      case declaration: AST.EnumDeclaration if declaration.constants.exists(_.isCase) =>
        // Scala-3-style ADT enum: replace it with the desugared sealed interface +
        // one record per case. A homogeneous enum has no
        // `case` constants and falls through to `otherwise`, untouched.
        AdtEnumLowering.lower(declaration).foreach { top => newToplevels += rewriteToplevelDeclaration(top) }
      case declaration: AST.EnumDeclaration if declaration.typeParameters.nonEmpty =>
        // A homogeneous enum compiles to a java.lang.Enum, which the JVM does
        // not allow to be generic. The grammar accepts the type parameters so
        // this can say why instead of failing as a bare syntax error (#311).
        throw new CompilationException(Seq(CompileError("", declaration.location,
          Message("error.semantic.homogeneousEnumWithTypeParameters", Array[Any](declaration.name)),
          Some(HOMOGENEOUS_ENUM_WITH_TYPE_PARAMETERS.errorCode))))
      case declaration: AST.EnumDeclaration =>
        // A homogeneous enum's constant arguments, parameter defaults and methods are
        // expressions like a class's; without this, `do[M]` in them reached typing raw (#3063).
        newToplevels += rewriteEnumDeclaration(declaration)
      case declaration: AST.ExtensionDeclaration =>
        newToplevels += declaration.copy(methods = declaration.methods.map(rewriteMethodDeclaration))
      case element: AST.BlockElement =>
        // Top-level statements need desugaring too (do-notation et al.);
        // they previously passed through untouched, so a DoExpression
        // reached typing and the whole statement vanished silently
        newToplevels += rewriteBlockElement(element)
      case otherwise =>
        newToplevels += otherwise
    }
    appendToolCliMain(newToplevels)
    appendAutoCliCall(newToplevels)
    unit.copy(toplevels = newToplevels.toList)
  }

  /** Runs the appropriate rewriter over a freshly-desugared top-level declaration
    * (so its method/constructor bodies get the usual do-notation etc. treatment). */
  private def rewriteToplevelDeclaration(top: AST.Toplevel): AST.Toplevel = top match {
    case d: AST.InterfaceDeclaration => rewriteInterfaceDeclaration(d)
    case d: AST.RecordDeclaration    => rewriteRecordDeclaration(d)
    case d: AST.ClassDeclaration     => rewriteClassDeclaration(d)
    case other                       => other
  }


  /**
   * Auto-CLI: a top-level `def main(p1: T1, p2: T2 = default, ...)` whose
   * parameters are all CLI-convertible (String / Int / Long / Double / Float /
   * Boolean / Short / Byte) gets a synthesized trailing statement that parses
   * `args` via onion.Cli and calls main with the converted values. Required
   * params are positional; defaulted params become --name flags (Boolean
   * defaults become switches), with the default expression evaluated
   * in-language when the flag is absent.
   */
  /** Whether a parameter type is `String[]` (the rest collector for auto-CLI). */
  private def isStringArrayParam(typeRef: AST.TypeNode): Boolean =
    typeRef != null && (dealiasForCli(typeRef).desc match {
      case AST.ArrayType(AST.ReferenceType("String", _)) => true
      case AST.ArrayType(AST.ReferenceType("java.lang.String", _)) => true
      case _ => false
    })

  // A varargs parameter's typeRef is its ELEMENT type (`files: String...` has typeRef
  // `String`), so checking the typeRef alone read it as one scalar argument: `files.length`
  // was always 1 and `--contract` said `"type":"String"` (issue #2460). The command line
  // fills neither a varargs main nor a varargs tool, so these see `T...` as unreadable.
  private def cliKindOfArg(a: AST.Argument): Option[String] =
    if (a.isVararg) None else cliKindOf(a.typeRef)

  private def isStringArrayArg(a: AST.Argument): Boolean =
    !a.isVararg && isStringArrayParam(a.typeRef)

  /** Whether a parameter is `List[String]`: the rest collector may be written as a list too (#2576). */
  private def isStringListArg(a: AST.Argument): Boolean =
    !a.isVararg && a.typeRef != null && (dealiasForCli(a.typeRef).desc match {
      case AST.ParameterizedType(AST.ReferenceType(n, _), List(AST.ReferenceType(e, _))) =>
        (n == "List" || n == "java.util.List") && (e == "String" || e == "java.lang.String")
      case _ => false
    })

  // A `List[..]` or array parameter (not varargs): the author wants a list of arguments,
  // which a `tool` cannot take yet (issue #2254), so the message says that.
  private def isListArg(a: AST.Argument): Boolean =
    !a.isVararg && a.typeRef != null && (dealiasForCli(a.typeRef).desc match {
      case _: AST.ArrayType => true
      case AST.ParameterizedType(AST.ReferenceType(n, _), _) => n == "List" || n == "java.util.List"
      case _ => false
    })

  /** The parameter's type as written, `String...` for varargs, for CLI diagnostics. */
  private def cliTypeDesc(a: AST.Argument): String =
    (if (a.typeRef == null) "(none)" else a.typeRef.desc.toString) + (if (a.isVararg) "..." else "")

  /**
   * Tool CLI synthesis (issue #358). A script whose top level declares `tool`s and has
   * neither a user `main` nor executable top-level statements gets a synthesized
   * `main(args: String[]): Int` that hands argv plus the tools' contract — a JSON
   * string built here, from the declarations — to `onion.ToolCli.dispatch`. The
   * contract is the single source: `--contract` prints it verbatim, `--help` and all
   * parsing are derived from it at runtime, and this method derives the typed call
   * from the same declarations. No spec string, no `System.exit` on this path.
   */
  private def appendToolCliMain(toplevels: Buffer[AST.Toplevel]): Unit = {
    def isTool(f: AST.FunctionDeclaration): Boolean = f.annotations.exists(_.name == "onion.tool")
    val tools = toplevels.collect { case f: AST.FunctionDeclaration if isTool(f) => f }.toList
    if (tools.isEmpty) return
    // A user main or a top-level statement keeps script semantics untouched.
    if (toplevels.exists { case f: AST.FunctionDeclaration => f.name == "main"; case _ => false }) return
    if (toplevels.exists(_.isInstanceOf[AST.BlockElement])) return
    // Every parameter of every tool must be CLI-convertible, or the CLI cannot be
    // derived. A `tool`-only script has no `main` and no top-level statements, so
    // silently leaving the tools as uncalled plain functions would compile the
    // whole script down to a no-op (issue #424); report the offending parameter
    // instead.
    // Overloading is fine for functions, but the CLI selects a tool by NAME alone, so a
    // second tool with the same name is unreachable and the contract lists it twice
    // with no way to address either (issue #436). Reject it here.
    val duplicateNames = tools.groupBy(_.name).collect { case (_, ts) if ts.size > 1 => ts.tail }.flatten
    if (duplicateNames.nonEmpty) {
      throw new CompilationException(duplicateNames.toSeq.map { t =>
        CompileError("", t.location,
          Message("error.semantic.duplicateToolName", t.name),
          Some(DUPLICATE_TOOL_NAME.errorCode))
      })
    }
    // One report per offending parameter, not just the first: fixing them should not
    // be a one-per-compile game. E0081 carries EN+JA messages like every other code.
    val badParams = for {
      t <- tools
      a <- t.args
      if cliKindOfArg(a).isEmpty
    } yield CompileError("", a.location,
      if (isListArg(a)) Message("error.semantic.toolListParameter", Array[Any](t.name, a.name, cliTypeDesc(a)))
      else Message("error.semantic.toolParameterNotCliConvertible",
        Array[Any](t.name, a.name, cliTypeDesc(a), ScalarConversions.supportedNames)),
      Some(TOOL_PARAMETER_NOT_CLI_CONVERTIBLE.errorCode))
    if (badParams.nonEmpty) throw new CompilationException(badParams)
    val collisions = tools.flatMap(t => flagSpellingCollisions(t.name, t.args))
    if (collisions.nonEmpty) throw new CompilationException(collisions)

    val loc = tools.head.location
    val contractJson = tools.map(toolContractJson).mkString("[", ",", "]")

    val toolCliType = AST.TypeNode(loc, AST.ReferenceType("onion.ToolCli", true), false)
    val resVar = "__toolCli"
    val res = AST.Id(loc, resVar)
    val statements = Buffer[AST.BlockElement](
      AST.LocalVariableDeclaration(loc, AST.M_FINAL, resVar, null,
        AST.StaticMethodCall(loc, toolCliType, "dispatch",
          List(AST.Id(loc, "args"), AST.StringLiteral(loc, contractJson)))),
      AST.IfExpression(loc,
        AST.MethodCall(loc, res, "isExit", Nil),
        AST.BlockExpression(loc, List(AST.ReturnExpression(loc, AST.MethodCall(loc, res, "exitCode", Nil)))),
        null)
    )
    for ((tool, index) <- tools.zipWithIndex) {
      val bound = boundCliArguments(loc, tool.args, "__toolArg")
      val callArgs = tool.args.zipWithIndex.map { case (a, j) =>
        val raw = AST.MethodCall(loc, res, "value", List(AST.IntegerLiteral(loc, j)))
        val cast = syntheticCast(loc, raw, a.typeRef)
        if (a.defaultValue == null) cast
        else AST.IfExpression(loc,
          AST.Equal(loc, raw, AST.NullLiteral(loc)),
          AST.BlockExpression(loc, defaultBlock(loc, tool.args, j, bound, cliKindOfArg(a))),
          AST.BlockExpression(loc, List(cast)))
      }
      val (bindings, finalArgs) = bindCliArguments(loc, tool.args, callArgs, bound)
      val call = AST.UnqualifiedMethodCall(loc, tool.name, finalArgs)
      // An Int-returning tool's result is the exit code. Any other non-void result is
      // printed on stdout, then the tool exits 0 (#3579): before, it was dropped silently.
      val isVoid = tool.returnType == null || (tool.returnType.desc match {
        case AST.PrimitiveType(AST.KVoid) => true
        case _ => false
      })
      val ioType = AST.TypeNode(loc, AST.ReferenceType("onion.IO", true), false)
      val body = bindings ++ (
        if (cliKindOf(tool.returnType).contains("Int"))
          List(AST.ReturnExpression(loc, call))
        else if (isVoid)
          List(call, AST.ReturnExpression(loc, AST.IntegerLiteral(loc, 0)))
        else
          List(AST.StaticMethodCall(loc, ioType, "println", List(call)),
            AST.ReturnExpression(loc, AST.IntegerLiteral(loc, 0))))
      statements += AST.IfExpression(loc,
        AST.Equal(loc, AST.MethodCall(loc, res, "tool", Nil), AST.IntegerLiteral(loc, index)),
        AST.BlockExpression(loc, body),
        null)
    }
    statements += AST.ReturnExpression(loc, AST.IntegerLiteral(loc, 0))

    toplevels += AST.FunctionDeclaration(
      loc, 0, "main",
      List(AST.Argument(loc, "args",
        AST.TypeNode(loc, AST.ArrayType(AST.ReferenceType("String", false)), false))),
      AST.TypeNode(loc, AST.PrimitiveType(AST.KInt), false),
      AST.BlockExpression(loc, statements.toList),
      Nil, Nil, Nil)
  }

  /** One tool's contract entry: everything an agent (or `--help`) needs to call it. */
  private def toolContractJson(tool: AST.FunctionDeclaration): String = {
    def esc(s: String): String =
      s.flatMap {
        case '"'  => "\\\""
        case '\\' => "\\\\"
        case '\n' => "\\n"
        case '\r' => "\\r"
        case '\t' => "\\t"
        case c if c < ' ' => f"\\u${c.toInt}%04x"
        case c    => c.toString
      }
    // A default's rendering is either a literal value the contract can quote
    // verbatim, or None for anything else (a computed expression) -- the contract
    // must never present a made-up placeholder string as if it were the real
    // default value (issue: `--contract`/`--help`/`--plan` all quoted the literal
    // text "<computed>" as though it were the tool's actual default, which is
    // indistinguishable from a genuine default of that string and, in `--plan`,
    // reads as the bound argument value rather than a description of it).
    def defaultRendering(e: AST.Expression): Option[String] = e match {
      case AST.IntegerLiteral(_, v, _) => Some(v.toString)
      case AST.LongLiteral(_, v)      => Some(v.toString)
      case AST.DoubleLiteral(_, v)    => Some(v.toString)
      case AST.FloatLiteral(_, v)     => Some(v.toString)
      case AST.BooleanLiteral(_, v)   => Some(v.toString)
      case AST.StringLiteral(_, v)    => Some(v)
      case AST.CharacterLiteral(_, v) => Some(v.toString)
      case _                          => None
    }
    val params = tool.args.map { a =>
      val kind = cliKindOf(a.typeRef).get
      val role =
        if (a.defaultValue == null) "positional"
        else if (kind == "Boolean") "switch"
        else "flag"
      val dflt = Option(a.defaultValue) match {
        case None => ""
        case Some(e) =>
          defaultRendering(e) match {
            case Some(d) => s""","default":"${esc(d)}""""
            case None    => ""","defaultComputed":true"""
          }
      }
      s"""{"name":"${esc(a.name)}","type":"$kind","role":"$role"$dflt}"""
    }.mkString("[", ",", "]")
    val returns = cliKindOf(tool.returnType).getOrElse(
      if (tool.returnType == null) "void" else esc(tool.returnType.desc.toString))
    val caps = tool.annotations.collect {
      case AST.Annotation(_, name) if name.startsWith("requires:") =>
        s""""${esc(name.stripPrefix("requires:"))}""""
    }.mkString("[", ",", "]")
    s"""{"tool":"${esc(tool.name)}","params":$params,"returns":"$returns","capabilities":$caps}"""
  }

  private def appendAutoCliCall(toplevels: Buffer[AST.Toplevel]): Unit = {
    cliEnumsAllowed = true
    try appendAutoCliCall0(toplevels)
    finally cliEnumsAllowed = false
  }

  private def appendAutoCliCall0(toplevels: Buffer[AST.Toplevel]): Unit = {
    val allScalar = (f: AST.FunctionDeclaration) => f.args.forall(a => cliKindOfArg(a).isDefined)
    // A main with required leading scalar parameters and a trailing String[] that
    // collects the remaining arguments, e.g. `def main(cmd: String, files: String[])`.
    // A lone `List[String]` is a rest collector with no leading parameters: unlike a lone
    // `String[]` (raw argv, the JVM entry point itself) it needs the conversion call.
    val restPattern = (f: AST.FunctionDeclaration) =>
      (f.args.length >= 2 && isStringArrayArg(f.args.last) || f.args.nonEmpty && isStringListArg(f.args.last)) &&
        f.args.last.defaultValue == null &&
        f.args.init.forall(a => cliKindOfArg(a).isDefined && a.defaultValue == null)

    // A top-level `main` with parameters must fit one of the supported shapes:
    // a single `String[]` (raw argv), all scalars (auto-CLI parses each), or a
    // scalar prefix + trailing `String[]` rest collector. Any other list — e.g.
    // `main(args: String[], flag: Boolean)` with `String[]` first — cannot be
    // wired to the entry point and used to compile to a SILENT no-op (the body
    // landed on an unreachable overload). Reject it with a clear error instead.
    val singleStringArray = (f: AST.FunctionDeclaration) =>
      f.args.length == 1 && isStringArrayArg(f.args(0))
    toplevels.collectFirst {
      case f: AST.FunctionDeclaration if f.name == "main" && f.args.nonEmpty &&
        !singleStringArray(f) && !allScalar(f) && !restPattern(f) => f
    }.foreach { f =>
      // Diagnose at the specific offending parameter, not at the `def`. Prefer
      // naming a parameter whose type auto-CLI simply cannot read (e.g. a
      // `List[String]` reached for instead of a rest collector, issue #1998) --
      // that is what the author actually got wrong. Only once every parameter's
      // type is individually supported (scalar, or String[]) do we fall back to
      // diagnosing the shape: a String[] that isn't alone or last.
      val badType = f.args.zipWithIndex.collectFirst {
        case (a, _) if cliKindOfArg(a).isEmpty && !isStringArrayArg(a) && !isStringListArg(a) => a
      }
      badType match {
        case Some(a) =>
          throw new CompilationException(Seq(CompileError("", a.location,
            Message("error.semantic.mainParameterNotCliConvertible",
              Array[Any](a.name, cliTypeDesc(a), ScalarConversions.supportedNames)),
            Some(MAIN_PARAMETER_NOT_CLI_CONVERTIBLE.errorCode))))
        case None =>
          val lastIdx = f.args.length - 1
          val culprit = f.args.zipWithIndex.collectFirst {
            case (a, i) if (isStringArrayArg(a) || isStringListArg(a)) && i != lastIdx => a
          }.getOrElse(f.args.last)
          throw new CompilationException(Seq(CompileError("", culprit.location,
            Message("error.semantic.mainParameterMisplacedArray", Array[Any](culprit.name)),
            Some(MAIN_PARAMETER_MISPLACED_ARRAY.errorCode))))
      }
    }

    val restMatch = toplevels.collectFirst {
      case f: AST.FunctionDeclaration if f.name == "main" && !allScalar(f) && restPattern(f) => f
    }
    restMatch match {
      case Some(f) =>
        val loc = f.location
        val k = f.args.length - 1
        val usage = (f.args.init.map(a => "<" + a.name + ">") :+ ("<" + f.args.last.name + ">...")).mkString(" ")
        toplevels += AST.StaticMethodCall(
          loc,
          AST.TypeNode(loc, AST.ReferenceType("onion.Cli", true), false),
          "requireArgs",
          List(AST.Id(loc, "args"), AST.IntegerLiteral(loc, k), AST.StringLiteral(loc, usage))
        )
        val argExprs = f.args.zipWithIndex.map { case (a, i) =>
          if (i < k) convertCliValue(loc, cliKindOf(a.typeRef).get, "<" + a.name + ">", AST.Indexing(loc, AST.Id(loc, "args"), AST.IntegerLiteral(loc, i)))
          else {
            val rest = AST.StaticMethodCall(
              loc,
              AST.TypeNode(loc, AST.ReferenceType("onion.Cli", true), false),
              "rest",
              List(AST.Id(loc, "args"), AST.IntegerLiteral(loc, k))
            )
            if (isStringListArg(a))
              AST.StaticMethodCall(loc, AST.TypeNode(loc, AST.ReferenceType("onion.Colls", true), false), "toList", List(rest))
            else rest
          }
        }
        toplevels += AST.UnqualifiedMethodCall(loc, "main", argExprs)

      case None =>
        val mainFn = toplevels.collectFirst {
          case f: AST.FunctionDeclaration if f.name == "main" && allScalar(f) => f
        }
        mainFn.foreach { f =>
          val loc = f.location
          // Zero-arg main: emit a direct call with no CLI preamble
          if (f.args.isEmpty) {
            toplevels += AST.UnqualifiedMethodCall(loc, "main", Nil)
          } else {
            val collisions = flagSpellingCollisions("main", f.args)
            if (collisions.nonEmpty) throw new CompilationException(collisions)
            val cliVar = "__cliArgs"
            val spec = f.args.map { a =>
              val kind = cliKindOf(a.typeRef).get
              if (a.defaultValue == null) a.name
              else if (kind == "Boolean") a.name + "?"
              else a.name + "="
            }.mkString(",")
            val parseCall = AST.StaticMethodCall(
              loc,
              AST.TypeNode(loc, AST.ReferenceType("onion.Cli", true), false),
              "parse",
              List(AST.Id(loc, "args"), AST.StringLiteral(loc, spec))
            )
            val decl = AST.LocalVariableDeclaration(loc, AST.M_FINAL, cliVar, null, parseCall)
            val bound = boundCliArguments(loc, f.args, "__cliArg")
            val argExprs = f.args.zipWithIndex.map { case (a, i) =>
              val raw = AST.Indexing(loc, AST.Id(loc, cliVar), AST.IntegerLiteral(loc, i))
              // A positional is named `<a>` in its error, as the usage line shows it (#3591).
              val label = if (a.defaultValue == null) "<" + a.name + ">" else a.name
              val converted = convertCliValue(loc, cliKindOf(a.typeRef).get, label, raw)
              if (a.defaultValue == null) converted
              else AST.IfExpression(
                loc,
                AST.Equal(loc, AST.Indexing(loc, AST.Id(loc, cliVar), AST.IntegerLiteral(loc, i)), AST.NullLiteral(loc)),
                AST.BlockExpression(loc, defaultBlock(loc, f.args, i, bound, cliKindOf(a.typeRef))),
                AST.BlockExpression(loc, List(converted))
              )
            }
            val (bindings, finalArgs) = bindCliArguments(loc, f.args, argExprs, bound)
            toplevels += decl
            toplevels ++= bindings
            toplevels += AST.UnqualifiedMethodCall(loc, "main", finalArgs)
          }
        }
    }
  }

  /**
   * A default may read an earlier parameter (`b: Int = a * 2`), as it may on any function
   * (#2398). The synthesized call evaluates defaults at the call site, where those
   * parameters do not exist (#2575), so when any default reads one, every argument is
   * first bound to a local, in order: `None` when no default needs that.
   */
  private def boundCliArguments(loc: Location, args: List[AST.Argument], prefix: String): Option[List[String]] =
    val needed = args.zipWithIndex.exists { case (a, i) =>
      a.defaultValue != null && earlierReferenced(args, i).nonEmpty
    }
    if needed then Some(args.indices.map(i => s"$prefix$i").toList) else None

  /** The indices of the parameters before `i` whose names parameter `i`'s default mentions. */
  private def earlierReferenced(args: List[AST.Argument], i: Int): List[Int] =
    val names = scala.collection.mutable.Set[String]()
    def visit(n: AST.Node): Unit =
      n match
        case id: AST.Id => names += id.name
        case _ => ()
      ASTWalk.visitChildren(n)(visit)
    visit(args(i).defaultValue)
    args.take(i).zipWithIndex.collect { case (a, j) if names.contains(a.name) => j }

  /** Parameter `i`'s default, preceded by the earlier parameters it reads, bound to their values. */
  private def defaultBlock(
    loc: Location, args: List[AST.Argument], i: Int, bound: Option[List[String]], kind: Option[String]
  ): List[AST.BlockElement] =
    val earlier = bound.toList.flatMap { locals =>
      earlierReferenced(args, i).map { j =>
        AST.LocalVariableDeclaration(args(j).location, AST.M_FINAL, args(j).name, args(j).typeRef, AST.Id(loc, locals(j)))
      }
    }
    earlier :+ narrowedDefault(loc, args(i), kind)

  /** The declarations binding each argument to its local, and the call's arguments. */
  private def bindCliArguments(
    loc: Location, args: List[AST.Argument], exprs: List[AST.Expression], bound: Option[List[String]]
  ): (List[AST.BlockElement], List[AST.Expression]) =
    bound match
      case None => (Nil, exprs)
      case Some(locals) =>
        val decls = args.indices.map { i =>
          AST.LocalVariableDeclaration(loc, AST.M_FINAL, locals(i), args(i).typeRef, exprs(i))
        }.toList
        (decls, locals.map(n => AST.Id(loc, n)))

  /**
   * A `Short`/`Byte` parameter's default is written as an Int literal (`s: Short = 3`),
   * which a direct call narrows; the synthesized call passes it as an Int, so cast it.
   */
  /** A cast the compiler writes itself; W0011 is for casts the user wrote (#2665). */
  private def syntheticCast(loc: Location, src: AST.Expression, to: AST.TypeNode): AST.Cast =
    AST.Cast(loc, src, to, synthetic = true)

  private def narrowedDefault(loc: Location, a: AST.Argument, kind: Option[String]): AST.Expression = {
    val d = rewriteExpression(a.defaultValue)
    if (kind.exists(k => k == "Short" || k == "Byte")) syntheticCast(loc, d, a.typeRef) else d
  }

  /**
   * A command-line flag answers to the parameter's own name and to its kebab-case
   * spelling (`makeSample`: `--makeSample`, `--make-sample`; FRICTION F13), computed by
   * `onion.Cli.kebab` so the compiler and the runtime cannot disagree. Two flag
   * parameters whose spellings overlap (`parseURL` and `parseUrl` are both
   * `--parse-url`) would make one of them unreachable, so that is reported here, at the
   * second parameter, rather than resolved silently at run time. Positionals have no
   * flag and are not checked.
   */
  private def flagSpellingCollisions(owner: String, args: List[AST.Argument]): List[CompileError] = {
    def spellings(a: AST.Argument): Set[String] = Set(a.name, onion.Cli.kebab(a.name))
    val flags = args.filter(_.defaultValue != null)
    flags.zipWithIndex.flatMap { case (b, j) =>
      flags.take(j).find(a => (spellings(a) & spellings(b)).nonEmpty).map { a =>
        val shared = (spellings(a) & spellings(b)).toSeq.sorted.head
        CompileError("", b.location,
          Message("error.semantic.cliFlagSpellingCollision", Array[Any](owner, a.name, b.name, shared)),
          Some(CLI_FLAG_SPELLING_COLLISION.errorCode))
      }
    }
  }

  /** The CLI conversion kind for a parameter type, or None when unsupported. */
  private def cliKindOf(typeRef: AST.TypeNode): Option[String] = {
    val t = dealiasForCli(typeRef)
    // A `Char` and an optional `String?` flag read from the command line too (#2576): the raw
    // text is already a `String?` (null when the flag is omitted), so `String?` needs no conversion.
    if (t != null) t.desc match {
      case AST.PrimitiveType(AST.KChar) => return Some("Char")
      case AST.ReferenceType(n, _) if cliEnumsAllowed && cliEnums.contains(n) => return Some("enum:" + n)
      case AST.NullableType(inner @ (AST.ReferenceType("String", _) | AST.ReferenceType("java.lang.String", _))) =>
        return Some("String")
      case _ =>
    }
    ScalarConversions.ofAst(t).map(_.tag)
  }

  /** The scalar kind of a type as written (record synthesis dealiases its components first). */
  private def scalarKindOf(typeRef: AST.TypeNode): Option[String] =
    ScalarConversions.ofAst(typeRef).map(_.tag)

  /** Builds the AST converting a raw CLI string to the parameter's type.
   *  For numeric types, delegates to onion.Cli.parseInt/parseLong/... which
   *  produce friendly error messages instead of leaking NumberFormatException.
   */
  private def convertCliValue(loc: Location, kind: String, paramName: String, raw: AST.Expression): AST.Expression = {
    val cliType = AST.TypeNode(loc, AST.ReferenceType("onion.Cli", true), false)
    def parseViaCli(method: String): AST.Expression =
      AST.StaticMethodCall(loc, cliType, method, List(AST.StringLiteral(loc, paramName), raw))
    if (kind == "Char") return parseViaCli("parseChar")
    if (kind.startsWith("enum:")) {
      // The flag names a constant, matched without regard to case; a bad one lists the choices.
      val name = kind.stripPrefix("enum:")
      val choices = AST.ListLiteral(loc, cliEnums(name).map(AST.StringLiteral(loc, _)))
      val chosen = AST.StaticMethodCall(loc, cliType, "choice", List(AST.StringLiteral(loc, paramName), raw, choices))
      return AST.StaticMethodCall(loc, AST.TypeNode(loc, AST.ReferenceType(name, false), false), "valueOf", List(chosen))
    }
    ScalarConversions.byTag(kind) match {
      case Some(k) if !ScalarConversions.isIdentity(k) => parseViaCli(k.cliParseMethod)
      case _                                           => raw
    }
  }

  /** Builds the AST converting a regex capture (String) to a record component's
   *  type for `record ... from re""` synthesis. Unlike convertCliValue (which
   *  routes through onion.Cli helpers that print a message and exit), this uses
   *  the raw wrapper parse methods so a conversion failure throws
   *  NumberFormatException — which the synthesized parse() catches to return null.
   */
  private def convertCapturedValue(loc: Location, kind: String, raw: AST.Expression): AST.Expression = {
    def parseWith(wrapper: String, method: String): AST.Expression =
      AST.StaticMethodCall(loc, AST.TypeNode(loc, AST.ReferenceType(wrapper, true), false), method, List(raw))
    ScalarConversions.byTag(kind) match {
      case Some(k) if !ScalarConversions.isIdentity(k) => parseWith(k.wrapper, k.parseMethod)
      case _                                           => raw
    }
  }

  def rewriteClassDeclaration(declaration: ClassDeclaration): ClassDeclaration =
    withTypeParams(declaration.typeParameters.map(_.name)) {
      val newDefaultSection = declaration.defaultSection.map(rewriteAccessSection)
      val newSections = declaration.sections.map(rewriteAccessSection)
      declaration.copy(defaultSection = newDefaultSection, sections = newSections)
    }

  private def rewriteEnumDeclaration(declaration: AST.EnumDeclaration): AST.EnumDeclaration = {
    val newConstants = declaration.constants.map(c => c.copy(args = c.args.map(rewriteExpression)))
    declaration.copy(params = rewriteDefaults(declaration.params), constants = newConstants,
      sections = declaration.sections.map(rewriteAccessSection))
  }

  def rewriteInterfaceDeclaration(declaration: AST.InterfaceDeclaration): InterfaceDeclaration = {
    val newMethods = declaration.methods.map(rewriteMethodDeclaration)
    declaration.copy(methods = newMethods)
  }

  /**
   * Lowers `instance Trait[Type] { methods }` to a public class implementing the
   * trait interface. The class name is derived from the trait application
   * (`Numeric[Integer]` -> `Numeric$$Integer`) so distinct instances get distinct
   * classes. Instance registration, coherence, and the dictionary singleton are
   * layered on in later stages; for now this just makes an instance a well-formed
   * implementing class.
   */
  /**
   * Type-class coherence: at most one `instance` per (trait, type) within a
   * compilation unit. Two instances for the same trait application would lower to
   * the same class; catching it here gives a clear message instead of leaking the
   * internal mangled name via a duplicate-class error. (Cross-unit duplicates are
   * still caught later, since they redefine the same class.)
   */
  private def checkInstanceCoherence(toplevels: List[AST.Toplevel]): Unit = {
    val seen = scala.collection.mutable.Map.empty[String, AST.InstanceDeclaration]
    toplevels.foreach {
      case inst: AST.InstanceDeclaration =>
        val key = mangleInstanceClassName(inst.traitType.desc)
        if (seen.contains(key)) {
          throw new CompilationException(Seq(CompileError("", inst.location,
            Message("error.semantic.duplicateTraitInstance", Array[Any](inst.traitType.desc)),
            Some(DUPLICATE_TRAIT_INSTANCE.errorCode))))
        }
        seen(key) = inst
      case _ =>
    }
  }

  /**
   * Two `extension` blocks for the same receiver type within a compilation
   * unit would lower to the same mangled container class name
   * (`registerExtension` in TypingHeaderPass); catching it here gives a clear
   * message instead of leaking the internal mangled name via a
   * duplicate-class error, and avoids the misleading "method not found" that
   * follows once the second block's own methods are silently dropped
   * (issue #2204). (Cross-unit duplicates are still caught later, since they
   * redefine the same class.)
   */
  private def checkExtensionCoherence(toplevels: List[AST.Toplevel]): Unit = {
    val seen = scala.collection.mutable.Map.empty[String, AST.ExtensionDeclaration]
    toplevels.foreach {
      case ext: AST.ExtensionDeclaration =>
        val key = mangleExtensionClassName(ext.receiverType.desc)
        if (seen.contains(key)) {
          throw new CompilationException(Seq(CompileError("", ext.location,
            Message("error.semantic.duplicateExtensionBlock", Array[Any](ext.receiverType.desc)),
            Some(DUPLICATE_EXTENSION_BLOCK.errorCode))))
        }
        seen(key) = ext
      case _ =>
    }
  }

  /** Mirrors TypingHeaderPass.registerExtension's own container-class naming,
    * so this pre-check flags exactly the cases that would otherwise collide
    * there as a generic DUPLICATE_CLASS -- no more, no less. */
  private def mangleExtensionClassName(desc: AST.TypeDescriptor): String = desc match {
    case AST.ReferenceType(name, _) => name.replace(".", "_")
    case AST.ParameterizedType(component, params) =>
      mangleExtensionClassName(component) + "_" + params.map(mangleExtensionClassName).mkString("_")
    case AST.ArrayType(component) => mangleExtensionClassName(component) + "_Array"
    case AST.PrimitiveType(kind) => kind.toString
    case _ => "Unknown"
  }

  private def lowerInstanceDeclaration(declaration: AST.InstanceDeclaration): AST.ClassDeclaration = {
    val section = AST.AccessSection(declaration.location, AST.M_PUBLIC, declaration.methods)
    AST.ClassDeclaration(
      declaration.location, declaration.modifiers, mangleInstanceClassName(declaration.traitType.desc),
      null, List(declaration.traitType), None, List(section), Nil,
      loweredInstance = Some(declaration.traitType)
    )
  }

  /** Deterministic class name for the instance of a trait application, e.g.
    * `Numeric[Integer]` -> `Numeric$$Integer`. Must agree between the instance
    * lowering and the `Trait[..]::method` dictionary-access lowering. */
  private def boxedPrimitiveName(kind: AST.PrimitiveTypeKind): String = kind match {
    case AST.KInt => "Integer"; case AST.KLong => "Long"; case AST.KDouble => "Double"
    case AST.KFloat => "Float"; case AST.KBoolean => "Boolean"; case AST.KByte => "Byte"
    case AST.KShort => "Short"; case AST.KChar => "Character"; case other => other.name
  }
  /** Canonical instance-class name for a trait application. Primitive type
    * arguments are normalized to their boxed simple name (`Long` not `long`) so it
    * agrees with call-site resolution, where a type argument is always boxed. Must
    * stay in sync with the instance-class name in OnionInvocationBuilder.on. */
  private def mangleInstanceClassName(applied: AST.TypeDescriptor): String = applied match {
    case AST.PrimitiveType(k) => boxedPrimitiveName(k)
    case AST.ReferenceType(n, _) =>
      // An import alias (`import { lib.Sh as S }`) names the same trait or type, so it mangles
      // to the real name, which is what call-site resolution sees (#2990).
      val real = currentImports.collectFirst { case (alias, q) if alias == n => q }.getOrElse(n)
      val i = real.lastIndexOf('.'); if (i >= 0) real.substring(i + 1) else real
    case AST.ParameterizedType(c, ps) => mangleInstanceClassName(c) + "$$" + ps.map(mangleInstanceArgument).mkString("$")
    case AST.ArrayType(c) => mangleInstanceClassName(c) + "Array"
    case AST.NullableType(i) => mangleInstanceClassName(i)
    case other => other.toString.replace("[", "$$").replace("]", "").replace(",", "$").replace(" ", "").replace(".", "_")
  }

  /** A trait application's type argument. A qualified name (`java.sql.Date`, or one an
    * explicit import resolves to) keeps its package, so `Show[java.util.Date]` and
    * `Show[java.sql.Date]` lower to two classes (#3082). A simple name keeps the short form. */
  private def mangleInstanceArgument(arg: AST.TypeDescriptor): String = arg match {
    case AST.ReferenceType(n, _) =>
      val real = currentImports.collectFirst { case (alias, q) if alias == n => q }.getOrElse(n)
      // `java.lang.String` and `String` name one type (java.lang is always imported), so they
      // mangle alike; otherwise `Show[String]::show` misses `instance Show[java.lang.String]` (#3424).
      val canonical =
        if (real.startsWith("java.lang.") && !real.substring(10).contains('.')) real.substring(10) else real
      if (canonical.contains('.')) canonical.replace('.', '_') else canonical
    case other => mangleInstanceClassName(other)
  }

  /** `Trait[TypeArgs]::method(args)` -> `new <mangled instance>().method(args)`.
    * Works for ground type arguments (the instance class exists); an abstract type
    * parameter yields a "class not found" error until dictionary passing lands. */
  private def lowerToInstanceClass(node: AST.TraitMethodCall, rewrittenArgs: List[AST.Expression]): AST.Expression = {
    val applied = AST.ParameterizedType(node.traitType.desc, node.typeArgs.map(_.desc))
    val classNode = AST.TypeNode(node.location, AST.ReferenceType(mangleInstanceClassName(applied), false), false)
    AST.MethodCall(node.location, AST.NewObject(node.location, classNode, Nil), node.name, rewrittenArgs, Nil)
  }

  private def lowerTraitMethodCall(node: AST.TraitMethodCall): AST.Expression = {
    val rewrittenArgs = node.args.map(rewriteExpression)
    val abstractTypeParam = node.typeArgs match {
      case single :: Nil if descReferencesTypeParam(single.desc) =>
        single.desc match { case AST.ReferenceType(n, _) => Some(n); case _ => None }
      case _ => None
    }
    abstractTypeParam.flatMap(tp => dictScope.get((node.traitType.desc.toString, tp))) match {
      case Some(dictParamName) =>
        // Abstract `Trait[T]::m(args)` -> `dict$Trait$T!!.m(args)`, a call on the
        // synthesized dictionary parameter (never null: filled at the call site).
        val dictRef = AST.NotNullAssertion(node.location, AST.Id(node.location, dictParamName))
        AST.MethodCall(node.location, dictRef, node.name, rewrittenArgs, Nil)
      case None =>
        // Ground (or an abstract param with no dictionary in scope, which yields a
        // clean error via the missing instance class).
        lowerToInstanceClass(node, rewrittenArgs)
    }
  }

  def rewriteRecordDeclaration(written: AST.RecordDeclaration): RecordDeclaration = withTypeParams(written.typeParameters.map(_.name)) {
    // Components are synthesized from, and checked against, their alias-free types, so
    // `port: Port` (`type Port = Int`) converts like `port: Int` (issue #2507). The record
    // itself keeps the types as written (restored below): typing resolves them in the
    // alias's own scope, so its constructor and accessors are exactly what `main` built.
    val declaration = written.copy(args = written.args.map(a => a.copy(typeRef = dealiasDeep(a.typeRef))))
    // A componentless record has nothing to derive into, so don't synthesize methods.
    val fromMethods = declaration.fromPattern match {
      case Some(pattern) if declaration.args.nonEmpty => synthesizeFromMethods(declaration, pattern)
      case _ => Nil
    }
    val hasJson = declaration.derives.contains("Json")
    val hasYaml = declaration.derives.contains("Yaml")
    val derivable = declaration.args.nonEmpty
    // Format-agnostic core (toMap/fromMap) synthesized once when any data format is
    // requested, then thin per-format sugar layered on top.
    val dataMethods = if ((hasJson || hasYaml) && derivable) synthesizeDataMethods(declaration) else Nil
    val jsonMethods = if (hasJson && derivable) synthesizeFormatMethods(declaration, "Json", "Json") :+ synthesizeFromListMethod(declaration, "fromJsonList", "Json") else Nil
    val yamlMethods = if (hasYaml && derivable) synthesizeFormatMethods(declaration, "Yaml", "Yaml") :+ synthesizeFromListMethod(declaration, "fromYamlList", "Yaml") else Nil
    val shapeMethods = declaration.shapes.flatMap(sc => synthesizeShapeMethod(declaration, sc))
    // A record with a json shape can be a component of another json shape; the nesting
    // record reaches it through this one hidden method rather than by the shape's name.
    val hiddenJsonShape = JsonShapeComponents.firstJsonClause(declaration)
      .filter(sc => shapeMethods.exists(_.name == sc.name))
      .map(sc => synthesizeHiddenJsonShape(declaration, sc)).toList
    // A generic record's synthesized statics take and return `R[T, ...]`, so each one is
    // generic over the record's own type parameters, as a hand-written `static def
    // mk[T](..): R[T]` would be (#2321).
    val generated = (fromMethods ++ dataMethods ++ jsonMethods ++ yamlMethods ++ shapeMethods ++ hiddenJsonShape)
      .map(m => if (declaration.typeParameters.isEmpty) m else m.copy(typeParameters = declaration.typeParameters.map(_.copy(constraints = Nil))))
    val all = generated
    // A record's own user-written methods (e.g. `def f(): ... { do[Option] { ... } }`) need
    // the same body-level rewriting (do-notation desugaring, trait method lowering) that a
    // class's sections get in rewriteClassDeclaration - otherwise those constructs reach
    // typing unrewritten inside a record method.
    val newSections = declaration.sections.map(rewriteAccessSection)
    val synthesisArgTypes = declaration.args.map(_.typeRef)
    // A component default is an expression like a parameter default: `do[M]` in it needs
    // the same desugaring (#3224).
    val newArgs = rewriteDefaults(written.args)
    if (all.isEmpty) written.copy(args = newArgs, sections = newSections)
    // `shapes` is deliberately kept: typing validates each pattern (E0059) and its
    // capture-group count against the components (E0060), which the `from` synthesis gets
    // for free by routing through a regex select pattern and this one does not.
    else written.copy(args = newArgs, sections = newSections, synthesizedMethods = all,
      synthesisArgTypes = synthesisArgTypes)
  }

  /**
   * `shape name = re"..."` -> `static def name(): Shape[R]`, returning a Shapes.regex
   * built from the record's own components.
   *
   * Unlike the `from re"..."` synthesis this replaces, the result is an ordinary value
   * rather than a fixed set of statics, so a record can carry several shapes and the
   * failure it reports is an `Outcome` carrying positioned defects instead of a bare
   * `null` that cannot distinguish a non-match from a broken field (issue #350).
   *
   * The printer is supplied only when the pattern is invertible -- the same
   * `formatSegments` analysis `format` already used. A read-only shape says so through
   * `canPrint()`, rather than the method silently not existing.
   *
   * A method rather than a field: it needs no static-initializer ordering, at the cost of
   * rebuilding the shape per call. Bind it to a val when reading many inputs.
   */
  private def synthesizeShapeMethod(declaration: AST.RecordDeclaration, clause: AST.ShapeClause): Option[AST.MethodDeclaration] = {
    if (declaration.args.isEmpty) return None
    clause.source match {
      case AST.RegexSource(pattern) => synthesizeRegexShape(declaration, clause, pattern)
      case AST.FormatSource(format) => synthesizeFormatShape(declaration, clause, format)
    }
  }

  /** The record as a type: `R`, or `R[T, ...]` over its own type parameters when generic. */
  private def recordDescriptor(declaration: AST.RecordDeclaration): AST.TypeDescriptor = {
    val raw = AST.ReferenceType(declaration.name, false)
    if (declaration.typeParameters.isEmpty) raw
    else AST.ParameterizedType(raw, declaration.typeParameters.map(tp => AST.ReferenceType(tp.name, false)))
  }

  /**
   * `shape name = json` (or `yaml`) -> `static def name(): Shape[R]` over a document whose
   * keys are the component names.
   *
   * The difference from the regex form is what printing means: a regex drops values into
   * the gaps between literals, a document pairs each name with its value. So this passes
   * an *explode* function -- the component values in declaration order -- and lets the
   * format render the map.
   */
  private def synthesizeFormatShape(declaration: AST.RecordDeclaration, clause: AST.ShapeClause, format: String): Option[AST.MethodDeclaration] = {
    val loc = clause.location
    val recordType = AST.TypeNode(loc, recordDescriptor(declaration), false)
    val shapeType = AST.TypeNode(loc, AST.ParameterizedType(
      AST.ReferenceType("onion.Shape", true), List(recordDescriptor(declaration))), false)
    val factory = ShapeFormats.factoryFor(format) match {
      case Some(f) => f
      case None    => return None // typing reports the unknown format
    }
    // A json shape also reads lists, nested records and absent keys (JsonShapeComponents).
    // A yaml or config shape reads a nullable (`T?`) scalar too -- a missing key becomes
    // `null` -- now that `MappedShape` (yaml, shared with json) and `ConfigShape` both
    // give an absent key a real `null` (#1969). Typing reports what cannot be read (E0061).
    val kinds =
      if (JsonShapeComponents.isJsonFormat(format)) declaration.args.map(a => JsonShapeComponents.tagOfAst(a.typeRef))
      else declaration.args.map(a => scalarShapeTag(a.typeRef))
    if (kinds.exists(_.isEmpty)) return None
    val tags = kinds.map(_.get)
    // A trailing "?" marks nullability, not structure: strip it before asking whether the
    // component is a plain scalar, so a nullable scalar (yaml, json) does not wrongly look
    // "structured" and reach for the nested-shape list that only `Shapes.json`'s extra
    // overload accepts (`Shapes.yaml` has none).
    val structured = !tags.forall(t => JsonShapeComponents.isPlainScalar(if (t.endsWith("?")) t.dropRight(1) else t))
    // explode: { __v => [__v.c0(), __v.c1(), ...] }  (boxing is automatic into the list)
    val exploded = AST.ListLiteral(loc, declaration.args.map(a => AST.MethodCall(loc, AST.Id(loc, "__v"), a.name, Nil)))
    val explodeLambda = AST.ClosureExpression(loc,
      AST.TypeNode(loc, AST.ReferenceType("onion.Function1", true), true), "call",
      List(AST.Argument(loc, "__v", recordType)), null,
      AST.BlockExpression(loc, List(AST.ReturnExpression(loc, exploded))))
    // An all-scalar record lowers exactly as before; only a structured one needs the
    // nested-shape list, whose entries are thunks so that a record may contain itself.
    // Each entry is cast to Object so the literal is a List[Object], which is what the
    // runtime parameter takes (type arguments are invariant).
    val objectType = AST.TypeNode(loc, AST.ReferenceType("java.lang.Object", true), false)
    val nested =
      if (structured) List(AST.ListLiteral(loc, declaration.args.map { a =>
        JsonShapeComponents.nestedRecordOfAst(a.typeRef) match {
          case Some(desc) => syntheticCast(loc, nestedShapeThunk(loc, desc), objectType)
          case None       => syntheticCast(loc, AST.NullLiteral(loc), objectType)
        }
      }))
      else Nil
    val call = AST.StaticMethodCall(loc,
      AST.TypeNode(loc, AST.ReferenceType("onion.Shapes", true), false), factory,
      List(
        shapeStringList(loc, declaration.args.map(_.name)),
        shapeStringList(loc, tags)
      ) ++ nested ++ List(
        shapeBuildLambda(loc, declaration, recordType, tags),
        explodeLambda
      ))
    Some(AST.MethodDeclaration(loc, AST.M_PUBLIC | AST.M_STATIC, clause.name, Nil, shapeType,
      AST.BlockExpression(loc, List(AST.ReturnExpression(loc, call)))))
  }

  /** `{ -> Inner::onion$$jsonShape() }` -- resolved by the runtime on first use. */
  private def nestedShapeThunk(loc: Location, record: AST.TypeDescriptor): AST.Expression = {
    val call = AST.StaticMethodCall(loc, AST.TypeNode(loc, record, false), JsonShapeComponents.HiddenShapeMethod, Nil)
    AST.ClosureExpression(loc,
      AST.TypeNode(loc, AST.ReferenceType("onion.Function0", true), true), "call",
      Nil, null, AST.BlockExpression(loc, List(AST.ReturnExpression(loc, call))))
  }

  /**
   * `static def onion$$jsonShape(): Shape[R] = R::<first json shape>()` -- what a record
   * nesting this one calls. The first json clause in declaration order is the one used;
   * a record with several names the one it wants nested first.
   */
  private def synthesizeHiddenJsonShape(declaration: AST.RecordDeclaration, clause: AST.ShapeClause): AST.MethodDeclaration = {
    val loc = clause.location
    val recordRef = AST.TypeNode(loc, AST.ReferenceType(declaration.name, false), false)
    val shapeType = AST.TypeNode(loc, AST.ParameterizedType(
      AST.ReferenceType("onion.Shape", true), List(recordDescriptor(declaration))), false)
    val call = AST.StaticMethodCall(loc, recordRef, clause.name, Nil)
    AST.MethodDeclaration(loc, AST.M_PUBLIC | AST.M_STATIC, JsonShapeComponents.HiddenShapeMethod, Nil, shapeType,
      AST.BlockExpression(loc, List(AST.ReturnExpression(loc, call))))
  }

  private def shapeStringList(loc: Location, values: List[String]): AST.Expression =
    AST.ListLiteral(loc, values.map(v => AST.StringLiteral(loc, v)))

  /** `{ __p => new R(__p[0] as K0, ...) }` — shared by every shape source. */
  private def shapeBuildLambda(loc: Location, declaration: AST.RecordDeclaration, recordType: AST.TypeNode, tags: List[String]): AST.Expression = {
    val partsName = "__p"
    val ctorArgs = declaration.args.zipWithIndex.map { case (a, i) =>
      syntheticCast(loc, AST.Indexing(loc, AST.Id(loc, partsName), AST.IntegerLiteral(loc, i)), partTypeNodeFor(loc, a, tags(i)))
    }
    AST.ClosureExpression(loc,
      AST.TypeNode(loc, AST.ReferenceType("onion.Function1", true), true), "call",
      List(AST.Argument(loc, partsName,
        AST.TypeNode(loc, AST.ParameterizedType(AST.ReferenceType("java.util.List", true),
          List(AST.ReferenceType("java.lang.Object", true))), false))),
      null,
      AST.BlockExpression(loc, List(AST.ReturnExpression(loc, AST.NewObject(loc, recordType, ctorArgs)))))
  }

  /**
   * The scalar tag for a regex shape component: the plain tag, or tag+"?" for a
   * nullable scalar (`String?`, `Int?`, ...). `partTypeNodeFor` already understands the
   * "?" suffix (it strips it to find the boxed part type), and `RegexShape.parse` reads
   * it to give a real `null` for an unmatched optional group (#1969).
   */
  private def scalarShapeTag(typeRef: AST.TypeNode): Option[String] = typeRef.desc match {
    case AST.NullableType(inner) =>
      ScalarConversions.ofAst(AST.TypeNode(typeRef.location, inner, typeRef.isRelaxed)).map(_.tag + "?")
    case _ =>
      ScalarConversions.ofAst(typeRef).map(_.tag)
  }

  private def synthesizeRegexShape(declaration: AST.RecordDeclaration, clause: AST.ShapeClause, pattern: String): Option[AST.MethodDeclaration] = {
    val loc = clause.location
    val recordType = AST.TypeNode(loc, recordDescriptor(declaration), false)
    val shapeType = AST.TypeNode(loc, AST.ParameterizedType(
      AST.ReferenceType("onion.Shape", true), List(recordDescriptor(declaration))), false)

    // Every component must be a known scalar, or `T?` of one; typing reports the ones
    // that are not, the same way it does for `from` (E0061). A nullable tag carries a
    // trailing "?", read by RegexShape.parse as "give null for an unmatched group"
    // instead of converting the non-null "" sentinel (#1969, mirroring #1967's `from`).
    val kinds = declaration.args.map(a => scalarShapeTag(a.typeRef))
    if (kinds.exists(_.isEmpty)) return None
    val tags = kinds.map(_.get)
    val buildLambda = shapeBuildLambda(loc, declaration, recordType, tags)

    // printer: { __v => "" + lit + __v.c0() + lit + ... }, only when invertible. A
    // non-invertible pattern omits the argument rather than passing a literal `null`:
    // `Shapes.regex`'s own doc sanctions `null` there for "no unique rendering", but a
    // `null` written into the synthesized call is ours, not the user's, and it would trip
    // the W0012 null-to-non-nullable warning onto the user's `shape` clause for code they
    // never wrote. The four-argument `Shapes.regex` overload supplies that `null` from
    // Java instead, where it is unremarkable.
    val printerExpr: Option[AST.Expression] = formatSegments(pattern) match {
      case Some(segs) if segs.count(_.isEmpty) == declaration.args.length =>
        var slot = 0
        val parts: List[AST.Expression] = segs.map {
          case Some(literal) => AST.StringLiteral(loc, literal)
          case None =>
            val comp = declaration.args(slot); slot += 1
            AST.MethodCall(loc, AST.Id(loc, "__v"), comp.name, Nil)
        }
        val chain = (AST.StringLiteral(loc, "") :: parts).reduceLeft((a, b) => AST.Addition(loc, a, b))
        val body = AST.BlockExpression(loc, List(AST.ReturnExpression(loc, chain)))
        Some(AST.ClosureExpression(loc,
          AST.TypeNode(loc, AST.ReferenceType("onion.Function1", true), true), "call",
          List(AST.Argument(loc, "__v", recordType)), null, body))
      case _ => None
    }

    val call = AST.StaticMethodCall(loc,
      AST.TypeNode(loc, AST.ReferenceType("onion.Shapes", true), false), "regex",
      List(
        AST.StringLiteral(loc, pattern),
        shapeStringList(loc, declaration.args.map(_.name)),
        shapeStringList(loc, tags),
        buildLambda
      ) ++ printerExpr)
    Some(AST.MethodDeclaration(loc, AST.M_PUBLIC | AST.M_STATIC, clause.name, Nil, shapeType,
      AST.BlockExpression(loc, List(AST.ReturnExpression(loc, call)))))
  }

  /**
   * The type a component arrives as inside the erased parts list: the boxed scalar, or --
   * for a json shape's list or nested record -- the component's own written type, minus
   * a `?` (a cast lets null through, and the constructor parameter keeps its nullability).
   */
  private def partTypeNodeFor(loc: Location, arg: AST.Argument, tag: String): AST.TypeNode = {
    val base = tag.stripSuffix("?")
    if (ScalarConversions.byTag(base).isDefined) boxedTypeNodeFor(loc, base)
    else arg.typeRef.desc match {
      case AST.NullableType(inner) => AST.TypeNode(loc, inner, false)
      case d                       => AST.TypeNode(loc, d, false)
    }
  }

  /** The boxed type a component of `tag` arrives as inside the erased parts list. */
  private def boxedTypeNodeFor(loc: Location, tag: String): AST.TypeNode = {
    val name = tag match {
      case "Int"     => "java.lang.Integer"
      case "Long"    => "java.lang.Long"
      case "Double"  => "java.lang.Double"
      case "Float"   => "java.lang.Float"
      case "Boolean" => "java.lang.Boolean"
      case "Short"   => "java.lang.Short"
      case "Byte"    => "java.lang.Byte"
      case _         => "java.lang.String"
    }
    AST.TypeNode(loc, AST.ReferenceType(name, true), false)
  }

  /**
   * Pattern-attached records: `record Name(c1: T1, ...) from re"..."` derives a typed
   * parser from the record shape. We synthesize two static methods as ordinary AST so
   * they go through normal typing (which also reuses the regex select-pattern's compile-time
   * E0059/E0060 checks):
   *
   *   static def parse(s: String): Name? {
   *     try {
   *       return select s {
   *         case re"<pattern>" (g0, g1, ...): new Name(convert(g0), convert(g1), ...)
   *         else: null
   *       }
   *     } catch __e: NumberFormatException { return null }
   *   }
   *
   *   static def parseAll(text: String): List[Name] {
   *     val __acc: ArrayList = new ArrayList
   *     foreach __line: String in Strings::lines(text) {
   *       val __r: Name? = Name::parse(__line)
   *       if __r != null { __acc.add(__r) }
   *     }
   *     return __acc
   *   }
   *
   * Conversions reuse the auto-CLI wrapper-parse helpers (Integer::parseInt, ...). Bad
   * component types and regex/group-count issues are reported at typing time, so any
   * record reaches typing intact even when its `from` clause is invalid.
   */
  private def synthesizeFromMethods(declaration: AST.RecordDeclaration, pattern: String): List[AST.MethodDeclaration] = {
    val loc = declaration.location
    val recordType = AST.TypeNode(loc, recordDescriptor(declaration), false)
    val recordRef = AST.TypeNode(loc, AST.ReferenceType(declaration.name, false), false)
    val nullableRecordType = AST.TypeNode(loc, AST.NullableType(recordDescriptor(declaration)), false)
    val stringType = AST.TypeNode(loc, AST.ReferenceType("String", false), false)

    // --- parse(s: String): Name? ---
    val groupNames = declaration.args.indices.map(i => s"__g$i").toList
    val regexPattern = AST.RegexPattern(loc, pattern, groupNames)
    val regexClassType = AST.TypeNode(loc, AST.ReferenceType("onion.Regex", true), false)
    val nullableStringType = AST.TypeNode(loc, AST.NullableType(AST.ReferenceType("String", false)), false)
    // A nullable component (`T?`) cannot read its value off the `__gN` binding: that
    // binding comes from `Regex::matchGroups`, which turns an unmatched group into the
    // non-null sentinel `""` for the unrelated `case re"..." (a, b):` select pattern, which
    // needs non-null String bindings. `Regex::captureGroup` re-runs the (cached) anchored
    // match to read the same group without that substitution, so `T?` gets a real `null`.
    val nullableDecls = Buffer.empty[AST.LocalVariableDeclaration]
    val ctorArgs = declaration.args.zip(groupNames).zipWithIndex.map { case ((arg, gName), idx) =>
      arg.typeRef.desc match {
        case AST.NullableType(inner) =>
          val innerTypeRef = AST.TypeNode(arg.typeRef.location, inner, arg.typeRef.isRelaxed)
          val declName = s"__opt$idx"
          val captured = AST.StaticMethodCall(loc, regexClassType, "captureGroup",
            List(AST.Id(loc, "__s"), AST.StringLiteral(loc, pattern), AST.IntegerLiteral(loc, idx + 1)))
          nullableDecls += AST.LocalVariableDeclaration(loc, AST.M_FINAL, declName, nullableStringType, captured)
          val declRef = AST.Id(loc, declName)
          val convertedNonNull = scalarKindOf(innerTypeRef) match {
            case Some(kind) => convertCapturedValue(loc, kind, declRef)
            case None       => declRef // unsupported inner type; typing reports the error
          }
          AST.IfExpression(
            loc, AST.NotEqual(loc, declRef, AST.NullLiteral(loc)),
            AST.BlockExpression(loc, List(convertedNonNull)),
            AST.BlockExpression(loc, List(AST.NullLiteral(loc)))
          )
        case _ =>
          val raw = AST.Id(loc, gName)
          scalarKindOf(arg.typeRef) match {
            case Some(kind) => convertCapturedValue(loc, kind, raw)
            case None       => raw // unsupported component type; typing reports the error
          }
      }
    }
    // Build to Name? so the select unifies cleanly with the `else: null` branch
    // (avoids a spurious "null assigned where non-nullable" warning at synthesis).
    val buildExpr = syntheticCast(loc, AST.NewObject(loc, recordType, ctorArgs), nullableRecordType)
    val matchedCaseBody = AST.BlockExpression(loc, nullableDecls.toList :+ buildExpr)
    val selectExpr = AST.SelectExpression(
      loc,
      AST.Id(loc, "__s"),
      List((List(regexPattern), matchedCaseBody)),
      AST.BlockExpression(loc, List(AST.NullLiteral(loc)))
    )
    val tryBody = AST.BlockExpression(loc, List(AST.ReturnExpression(loc, selectExpr)))
    // IllegalArgumentException rather than NumberFormatException: the latter is a subtype,
    // so numeric behaviour is unchanged, but a strict Boolean conversion (onion.Scalars)
    // reports a malformed field this way too (issue #349).
    val catchArg = AST.Argument(loc, "__nfe", AST.TypeNode(loc, AST.ReferenceType("IllegalArgumentException", false), false))
    val catchBody = AST.BlockExpression(loc, List(AST.ReturnExpression(loc, AST.NullLiteral(loc))))
    val parseTry = AST.TryExpression(loc, Nil, tryBody, List((catchArg, catchBody)), null)
    val parseBody = AST.BlockExpression(loc, List(parseTry))
    val parseMethod = AST.MethodDeclaration(
      loc, AST.M_PUBLIC | AST.M_STATIC, "parse",
      List(AST.Argument(loc, "__s", stringType)), nullableRecordType, parseBody
    )

    // --- parseAll(text: String): List[Name] ---
    val listType = AST.TypeNode(loc, AST.ParameterizedType(AST.ReferenceType("List", false), List(recordDescriptor(declaration))), false)
    val arrayListType = AST.TypeNode(loc, AST.ParameterizedType(AST.ReferenceType("ArrayList", false), List(recordDescriptor(declaration))), false)
    // Declare the accumulator with the List[Name] return type and widen the freshly
    // built ArrayList to it via a cast, so `return __acc` matches without E0000.
    val accInit = syntheticCast(loc, AST.NewObject(loc, arrayListType, Nil), listType)
    val accDecl = AST.LocalVariableDeclaration(loc, AST.M_FINAL, "__acc", listType, accInit)
    val linesCall = AST.StaticMethodCall(loc, AST.TypeNode(loc, AST.ReferenceType("Strings", false), false), "lines", List(AST.Id(loc, "__text")))
    val parseCall = AST.StaticMethodCall(loc, recordRef, "parse", List(AST.Id(loc, "__line")))
    val rDecl = AST.LocalVariableDeclaration(loc, AST.M_FINAL, "__r", nullableRecordType, parseCall)
    val addCall = AST.MethodCall(loc, AST.Id(loc, "__acc"), "add", List(AST.Id(loc, "__r")))
    val guardedAdd = AST.IfExpression(
      loc,
      AST.NotEqual(loc, AST.Id(loc, "__r"), AST.NullLiteral(loc)),
      AST.BlockExpression(loc, List(addCall)),
      null
    )
    val foreachBody = AST.BlockExpression(loc, List(rDecl, guardedAdd))
    val foreach = AST.ForeachExpression(loc, AST.Argument(loc, "__line", stringType), linesCall, foreachBody)
    val parseAllBody = AST.BlockExpression(loc, List(accDecl, foreach, AST.ReturnExpression(loc, AST.Id(loc, "__acc"))))
    val parseAllMethod = AST.MethodDeclaration(
      loc, AST.M_PUBLIC | AST.M_STATIC, "parseAll",
      List(AST.Argument(loc, "__text", stringType)), listType, parseAllBody
    )

    // --- format(v: Name): String --- (the inverse direction, when invertible)
    // A pattern is invertible when it is purely literal text + flat top-level
    // capture groups: then format renders the record by dropping each component
    // string into its group's slot. parse(format(x)) == x for data that doesn't
    // collide with the literals. Non-literal separators (\s+, ., alternation,
    // quantified/nested/non-capturing groups) have no unique rendering, so we
    // skip format rather than guess (see formatSegments).
    val formatMethodOpt = formatSegments(pattern).flatMap { segs =>
      if (segs.count(_.isEmpty) != declaration.args.length) None
      else {
        var slot = 0
        val parts: List[AST.Expression] = segs.map {
          case Some(literal) => AST.StringLiteral(loc, literal)
          case None =>
            val comp = declaration.args(slot); slot += 1
            AST.MethodCall(loc, AST.Id(loc, "__v"), comp.name, Nil)
        }
        // Lead with "" so the whole chain is String-typed even when the first
        // segment is a slot or a non-String component.
        val chain = parts match {
          case (_: AST.StringLiteral) :: _ => parts
          case _ => AST.StringLiteral(loc, "") :: parts
        }
        val body = chain.reduceLeft((a, b) => AST.Addition(loc, a, b))
        Some(AST.MethodDeclaration(
          loc, AST.M_PUBLIC | AST.M_STATIC, "format",
          List(AST.Argument(loc, "__v", recordType)), stringType,
          AST.BlockExpression(loc, List(AST.ReturnExpression(loc, body)))
        ))
      }
    }

    List(parseMethod, parseAllMethod) ++ formatMethodOpt
  }

  /** Maps a record component kind (from cliKindOf) to its Json static getter. */
  private def jsonGetterOf(kind: String): String =
    // getString is also the fallback for an unsupported component; typing rejects those
    // before synthesis runs (E0062).
    ScalarConversions.byTag(kind).map(_.jsonGetter).getOrElse("getString")

  /**
   * `derive!(Json)` / `derive!(Yaml)` records: synthesize a format-agnostic core
   * (toMap/fromMap) once, plus thin per-format wrappers, so a record's shape yields
   * both directions of every requested format:
   *
   *   static def toMap(__v: User): Map {
   *     val __m: Map = Json::object()
   *     __m.put("name", __v.name()); __m.put("age", __v.age())
   *     return __m
   *   }
   *   static def fromMap(__m: Object): User? {
   *     try { return (new User(Json::getString(__m,"name"), Json::getInt(__m,"age")) as User?) }
   *     catch __e: Exception { return null }
   *   }
   *   static def fromJson(__s: String): User? {
   *     try { return User::fromMap(Json::parse(__s)) } catch __e: Exception { return null }
   *   }
   *   static def toJson(__v: User): String { return Json::stringify(User::toMap(__v)) }
   *   // ...and fromYaml/toYaml the same way over Yaml::parse / Yaml::stringify.
   *
   * `Json::object()` is a neutral LinkedHashMap factory and `Json::getXxx(obj, key)` reads
   * the shared Map intermediate, so both are reused for Yaml — the intermediate
   * representation is format-agnostic. Two-level catch: fromMap catches the unbox NPE from
   * a missing/wrong-typed numeric key, the fromXxx wrapper catches the parser's checked
   * exception. Both collapse to null (same "failure -> null" contract as parse()). A new
   * format needs only an stdlib type with parse/stringify over the Map — no macro change.
   * Unsupported component types are reported (E0062) at typing time, skipping registration.
   *
   * A nullable component (`T?`) gets `__m.put("nickname", __v.nickname())` in toMap
   * unchanged (a null value serializes as a real JSON/YAML null, not an omitted key --
   * `Json`/`Yaml`'s own writers already support that), and a dedicated branch in fromMap's
   * `ctorArgs` build (#1969): the raw value is read once to tell "absent/null" (ok, the
   * component is `null`) apart from "present with the wrong type" (still fails the whole
   * record, via a thrown `IllegalArgumentException` the catch above converts to `null`).
   */
  private def synthesizeDataMethods(declaration: AST.RecordDeclaration): List[AST.MethodDeclaration] = {
    val loc = declaration.location
    val recordType = AST.TypeNode(loc, recordDescriptor(declaration), false)
    val nullableRecordType = AST.TypeNode(loc, AST.NullableType(recordDescriptor(declaration)), false)
    val objectType = AST.TypeNode(loc, AST.ReferenceType("Object", false), false)
    val mapType = AST.TypeNode(loc, AST.ParameterizedType(AST.ReferenceType("Map", false), List(AST.ReferenceType("String", false), AST.ReferenceType("Object", false))), false)
    val jsonType = AST.TypeNode(loc, AST.ReferenceType("Json", false), false)

    // --- toMap(v: Name): Map[String, Object] ---  (record -> shared Map intermediate)
    val objCall = AST.StaticMethodCall(loc, jsonType, "object", Nil)
    val mapDecl = AST.LocalVariableDeclaration(loc, AST.M_FINAL, "__m", mapType, objCall)
    val putCalls: List[AST.Expression] = declaration.args.map { arg =>
      AST.MethodCall(loc, AST.Id(loc, "__m"), "put",
        List(AST.StringLiteral(loc, arg.name), AST.MethodCall(loc, AST.Id(loc, "__v"), arg.name, Nil)))
    }
    val toMapElems: List[AST.BlockElement] = (mapDecl :: putCalls) :+ AST.ReturnExpression(loc, AST.Id(loc, "__m"))
    val toMapMethod = AST.MethodDeclaration(
      loc, AST.M_PUBLIC | AST.M_STATIC, "toMap",
      List(AST.Argument(loc, "__v", recordType)), mapType,
      AST.BlockExpression(loc, toMapElems)
    )

    // --- fromMap(m: Object): Name? ---  (shared Map intermediate -> record)
    // A missing/wrong-typed key's getter returns null either way, but only a reference-
    // typed component (String -- the one scalar tag that isn't a boxed primitive) lets
    // that null reach the constructor uncaught: every other tag auto-unboxes into a
    // primitive parameter, so a missing numeric/boolean key already fails via the
    // unboxing NPE the catch below catches. A String component needs its own explicit
    // null check first, or a record's non-nullable `String` field silently ends up
    // holding Java null instead of fromMap reporting "doesn't convert" (null).
    val stringType = AST.TypeNode(loc, AST.ReferenceType("String", false), false)
    val illegalArgType = AST.TypeNode(loc, AST.ReferenceType("IllegalArgumentException", false), false)
    var nextTmp = 0
    val getterStmts = scala.collection.mutable.ListBuffer[AST.BlockElement]()
    val ctorArgs: List[AST.Expression] = declaration.args.map { arg =>
      arg.typeRef.desc match {
        case AST.NullableType(inner) =>
          // A nullable component's missing/JSON-null key is a valid value -- `null` --
          // the same as `shape`/`from re"..."`'s nullable support (#1969); a key that is
          // *present* with the wrong type must still fail the whole record, same as a
          // non-nullable component. The typed getter below returns null for both
          // "absent/null" and "wrong type" alike, so the raw value is read separately
          // first, only to tell the two apart.
          val innerTypeRef = AST.TypeNode(arg.typeRef.location, inner, arg.typeRef.isRelaxed)
          val getter = scalarKindOf(innerTypeRef).map(jsonGetterOf).getOrElse("getString")
          val rawCall = AST.StaticMethodCall(loc, jsonType, "get", List(AST.Id(loc, "__m"), AST.StringLiteral(loc, arg.name)))
          val getCall = AST.StaticMethodCall(loc, jsonType, getter, List(AST.Id(loc, "__m"), AST.StringLiteral(loc, arg.name)))
          val rawTmp = s"__raw${nextTmp}"
          val gotTmp = s"__got${nextTmp}"
          nextTmp += 1
          getterStmts += AST.LocalVariableDeclaration(loc, AST.M_FINAL, rawTmp, objectType, rawCall)
          getterStmts += AST.LocalVariableDeclaration(loc, AST.M_FINAL, gotTmp, arg.typeRef, getCall)
          val wrongType = AST.LogicalAnd(loc,
            AST.NotEqual(loc, AST.Id(loc, rawTmp), AST.NullLiteral(loc)),
            AST.Equal(loc, AST.Id(loc, gotTmp), AST.NullLiteral(loc)))
          val throwStmt = AST.ThrowExpression(loc, AST.NewObject(loc, illegalArgType,
            List(AST.StringLiteral(loc, s"${arg.name}: wrong type"))))
          getterStmts += AST.IfExpression(loc, wrongType, AST.BlockExpression(loc, List(throwStmt)), null)
          AST.Id(loc, gotTmp)
        case _ =>
          val tag = scalarKindOf(arg.typeRef)
          val getter = tag.map(jsonGetterOf).getOrElse("getString")
          val getCall = AST.StaticMethodCall(loc, jsonType, getter, List(AST.Id(loc, "__m"), AST.StringLiteral(loc, arg.name)))
          if (tag.contains("String")) {
            val tmp = s"__f${nextTmp}"; nextTmp += 1
            getterStmts += AST.LocalVariableDeclaration(loc, AST.M_FINAL, tmp, stringType, getCall)
            getterStmts += AST.IfExpression(loc, AST.Equal(loc, AST.Id(loc, tmp), AST.NullLiteral(loc)),
              AST.BlockExpression(loc, List(AST.ReturnExpression(loc, AST.NullLiteral(loc)))), null)
            AST.Id(loc, tmp)
          } else {
            getCall
          }
      }
    }
    val buildExpr = syntheticCast(loc, AST.NewObject(loc, recordType, ctorArgs), nullableRecordType)
    val tryBody = AST.BlockExpression(loc, getterStmts.toList :+ AST.ReturnExpression(loc, buildExpr))
    val catchArg = AST.Argument(loc, "__e", AST.TypeNode(loc, AST.ReferenceType("Exception", false), false))
    val catchBody = AST.BlockExpression(loc, List(AST.ReturnExpression(loc, AST.NullLiteral(loc))))
    val fromMapTry = AST.TryExpression(loc, Nil, tryBody, List((catchArg, catchBody)), null)
    val fromMapMethod = AST.MethodDeclaration(
      loc, AST.M_PUBLIC | AST.M_STATIC, "fromMap",
      List(AST.Argument(loc, "__m", objectType)), nullableRecordType,
      AST.BlockExpression(loc, List(fromMapTry))
    )

    List(toMapMethod, fromMapMethod)
  }

  /**
   * Per-format sugar over toMap/fromMap: `fromXxx(s) = fromMap(Xxx::parse(s))` and
   * `toXxx(v) = Xxx::stringify(toMap(v))`. `format` is the method-name suffix and
   * `typeName` the stdlib type (both "Json" or "Yaml"). The fromXxx wrapper carries its
   * own catch for the parser's checked exception (fromMap already catches unbox NPEs).
   */
  private def synthesizeFormatMethods(declaration: AST.RecordDeclaration, format: String, typeName: String): List[AST.MethodDeclaration] = {
    val loc = declaration.location
    val recordType = AST.TypeNode(loc, recordDescriptor(declaration), false)
    val recordRef = AST.TypeNode(loc, AST.ReferenceType(declaration.name, false), false)
    val nullableRecordType = AST.TypeNode(loc, AST.NullableType(recordDescriptor(declaration)), false)
    val stringType = AST.TypeNode(loc, AST.ReferenceType("String", false), false)
    val fmtType = AST.TypeNode(loc, AST.ReferenceType(typeName, false), false)

    // fromXxx(s: String): Name?  ==  fromMap(Xxx::parse(s))
    val parseCall = AST.StaticMethodCall(loc, fmtType, "parse", List(AST.Id(loc, "__s")))
    val fromMapCall = AST.StaticMethodCall(loc, recordRef, "fromMap", List(parseCall))
    val fromTryBody = AST.BlockExpression(loc, List(AST.ReturnExpression(loc, fromMapCall)))
    val fromCatchArg = AST.Argument(loc, "__e", AST.TypeNode(loc, AST.ReferenceType("Exception", false), false))
    val fromCatchBody = AST.BlockExpression(loc, List(AST.ReturnExpression(loc, AST.NullLiteral(loc))))
    val fromTry = AST.TryExpression(loc, Nil, fromTryBody, List((fromCatchArg, fromCatchBody)), null)
    val fromMethod = AST.MethodDeclaration(
      loc, AST.M_PUBLIC | AST.M_STATIC, s"from$format",
      List(AST.Argument(loc, "__s", stringType)), nullableRecordType,
      AST.BlockExpression(loc, List(fromTry))
    )

    // toXxx(v: Name): String  ==  Xxx::stringify(toMap(v))
    val toMapCall = AST.StaticMethodCall(loc, recordRef, "toMap", List(AST.Id(loc, "__v")))
    val stringifyCall = AST.StaticMethodCall(loc, fmtType, "stringify", List(toMapCall))
    val toMethod = AST.MethodDeclaration(
      loc, AST.M_PUBLIC | AST.M_STATIC, s"to$format",
      List(AST.Argument(loc, "__v", recordType)), stringType,
      AST.BlockExpression(loc, List(AST.ReturnExpression(loc, stringifyCall)))
    )

    List(fromMethod, toMethod)
  }

  /**
   * `derive!(Json)`/`derive!(Yaml)`: `R::fromJsonList(s: String): List[R]` and
   * `R::fromYamlList(s: String): List[R]` each read a top-level sequence (a JSON array,
   * or a YAML block sequence of flat mappings), converting each element through the
   * already-synthesized `fromMap` and skipping (rather than failing on) any element that
   * isn't an object/mapping or doesn't convert -- the same "skip what doesn't fit"
   * contract `from re"..."`'s `parseAll` has. Malformed input or a non-sequence top level
   * yields an empty list, never a failure. `methodName` is `fromJsonList`/`fromYamlList`,
   * `parseTypeName` the stdlib type whose `parseOrNull` reads the text (`Json`/`Yaml`);
   * the cast to a `List` afterwards always goes through `Json::asArray`, a format-agnostic
   * check against the shared `List` intermediate both formats parse into.
   *
   *   static def fromJsonList(__s: String): List[R] {
   *     val __acc: List[R] = new ArrayList[R]() as List[R]
   *     val __arr: List[Object] = Json::asArray(Json::parseOrNull(__s))
   *     if __arr != null {
   *       foreach __elem: Object in __arr {
   *         val __r: R? = R::fromMap(__elem)
   *         if __r != null { __acc.add(__r) }
   *       }
   *     }
   *     return __acc
   *   }
   */
  private def synthesizeFromListMethod(declaration: AST.RecordDeclaration, methodName: String, parseTypeName: String): AST.MethodDeclaration = {
    val loc = declaration.location
    val recordType = AST.TypeNode(loc, recordDescriptor(declaration), false)
    val recordRef = AST.TypeNode(loc, AST.ReferenceType(declaration.name, false), false)
    val nullableRecordType = AST.TypeNode(loc, AST.NullableType(recordDescriptor(declaration)), false)
    val objectType = AST.TypeNode(loc, AST.ReferenceType("Object", false), false)
    val stringType = AST.TypeNode(loc, AST.ReferenceType("String", false), false)
    val jsonType = AST.TypeNode(loc, AST.ReferenceType("Json", false), false)
    val parseType = AST.TypeNode(loc, AST.ReferenceType(parseTypeName, false), false)
    val listType = AST.TypeNode(loc, AST.ParameterizedType(AST.ReferenceType("List", false), List(recordDescriptor(declaration))), false)
    val arrayListType = AST.TypeNode(loc, AST.ParameterizedType(AST.ReferenceType("ArrayList", false), List(recordDescriptor(declaration))), false)
    val objectListType = AST.TypeNode(loc, AST.ParameterizedType(AST.ReferenceType("List", false), List(AST.ReferenceType("Object", false))), false)

    val accInit = syntheticCast(loc, AST.NewObject(loc, arrayListType, Nil), listType)
    val accDecl = AST.LocalVariableDeclaration(loc, AST.M_FINAL, "__acc", listType, accInit)
    val parseOrNullCall = AST.StaticMethodCall(loc, parseType, "parseOrNull", List(AST.Id(loc, "__s")))
    val asArrayCall = AST.StaticMethodCall(loc, jsonType, "asArray", List(parseOrNullCall))
    val arrDecl = AST.LocalVariableDeclaration(loc, AST.M_FINAL, "__arr", objectListType, asArrayCall)

    val fromMapCall = AST.StaticMethodCall(loc, recordRef, "fromMap", List(AST.Id(loc, "__elem")))
    val rDecl = AST.LocalVariableDeclaration(loc, AST.M_FINAL, "__r", nullableRecordType, fromMapCall)
    val addCall = AST.MethodCall(loc, AST.Id(loc, "__acc"), "add", List(AST.Id(loc, "__r")))
    val guardedAdd = AST.IfExpression(
      loc,
      AST.NotEqual(loc, AST.Id(loc, "__r"), AST.NullLiteral(loc)),
      AST.BlockExpression(loc, List(addCall)),
      null
    )
    val foreachBody = AST.BlockExpression(loc, List(rDecl, guardedAdd))
    val foreach = AST.ForeachExpression(loc, AST.Argument(loc, "__elem", objectType), AST.Id(loc, "__arr"), foreachBody)
    val guardedForeach = AST.IfExpression(
      loc,
      AST.NotEqual(loc, AST.Id(loc, "__arr"), AST.NullLiteral(loc)),
      AST.BlockExpression(loc, List(foreach)),
      null
    )
    val body = AST.BlockExpression(loc, List(accDecl, arrDecl, guardedForeach, AST.ReturnExpression(loc, AST.Id(loc, "__acc"))))
    AST.MethodDeclaration(
      loc, AST.M_PUBLIC | AST.M_STATIC, methodName,
      List(AST.Argument(loc, "__s", stringType)), listType, body
    )
  }

  /**
   * Decompose a regex into an ordered list of segments for `format` synthesis:
   * `Some(text)` is a literal fragment (unescaped), `None` is a capture-group
   * slot. Returns None — meaning "not invertible, don't synthesize format" —
   * when the pattern contains anything whose rendering isn't unique: a
   * character class / shorthand outside a group (`.`, `\d`, `[...]`), a
   * quantifier or alternation outside a group, a non-capturing/lookaround
   * group, a nested group, or a quantifier applied to a group.
   */
  private def formatSegments(pattern: String): Option[List[Option[String]]] = {
    val segs = scala.collection.mutable.ListBuffer[Option[String]]()
    val lit = new StringBuilder
    def flush(): Unit = { if (lit.nonEmpty) { segs += Some(lit.toString); lit.setLength(0) } }
    val literalEscapes = ".()[]{}+*?|^$\\/-"
    var i = 0
    val n = pattern.length
    while (i < n) {
      pattern.charAt(i) match {
        case '\\' =>
          if (i + 1 >= n) return None
          val nx = pattern.charAt(i + 1)
          if (literalEscapes.indexOf(nx.toInt) >= 0) { lit.append(nx); i += 2 }
          else return None // \d \w \s ... — a class, no unique rendering
        case '(' =>
          if (i + 1 < n && pattern.charAt(i + 1) == '?') return None // non-capturing / lookaround
          flush()
          var j = i + 1
          var closed = false
          while (j < n && !closed) {
            pattern.charAt(j) match {
              case '\\' => j += 2
              case '(' => return None // nested group breaks the flat slot model
              case ')' => closed = true
              case _ => j += 1
            }
          }
          if (!closed) return None
          segs += None
          i = j + 1
          if (i < n && "*+?{".indexOf(pattern.charAt(i).toInt) >= 0) return None // quantified group
        case '^' | '$' => i += 1 // zero-width anchor, contributes no text
        case c if ".[]{}*+?|".indexOf(c.toInt) >= 0 => return None // metachar outside a group
        case c => lit.append(c); i += 1
      }
    }
    flush()
    Some(segs.toList)
  }

  def rewriteFunctionDeclaration(declaration: AST.FunctionDeclaration): AST.FunctionDeclaration = {
    val (dictParams, dicts) = dictionaryParametersFor(declaration.location, declaration.typeParameters)
    val newBlock = withDictScope(declaration.typeParameters.map(_.name), dicts) {
      rewriteBlockWithReturnHint(declaration.block, declaration.returnType)
    }
    declaration.copy(args = rewriteDefaults(declaration.args) ++ dictParams, block = newBlock)
  }

  /** A default argument is an expression like any other: `do[M]` in it needs desugaring too (#3050). */
  private def rewriteDefaults(args: List[AST.Argument]): List[AST.Argument] =
    args.map { a =>
      a.defaultValue match
        case null => a
        case doExpr: AST.DoExpression =>
          a.copy(defaultValue = desugarDoExpression(doExpr, elementTypeHintFor(doExpr.monadType, a.typeRef)))
        case d => a.copy(defaultValue = rewriteExpression(d))
    }

  /**
   * Like `rewriteBlockExpression`, but when the body is exactly `return do[M] {...}`
   * (as produced by an expression-bodied `def f(): M[E] = do[M] {...}`), thread the
   * declared element type `E` into the do desugaring so an under-determined bind
   * (e.g. `Option::none()`) is pinned to `E` instead of defaulting to Object
   * (issue #279). Every other body shape is rewritten exactly as before.
   */
  private def rewriteBlockWithReturnHint(block: AST.BlockExpression, returnType: AST.TypeNode): AST.BlockExpression = {
    if (block == null) return null
    block.elements match {
      case List(AST.ReturnExpression(loc, doExpr: AST.DoExpression)) =>
        val desugared = desugarDoExpression(doExpr, elementTypeHintFor(doExpr.monadType, returnType))
        block.copy(elements = List(AST.ReturnExpression(loc, desugared)))
      case _ => rewriteBlockExpression(block)
    }
  }

  def rewriteGlobalVariableDeclaration(declaration: AST.GlobalVariableDeclaration): AST.GlobalVariableDeclaration = {
    val newInit = Option(declaration.init).map(rewriteExpression).orNull
    declaration.copy(init = newInit)
  }

  def rewriteAccessSection(section: AST.AccessSection): AST.AccessSection = {
    val newMembers = section.members.map(rewriteMemberDeclaration)
    section.copy(members = newMembers)
  }

  def rewriteMemberDeclaration(member: AST.MemberDeclaration): AST.MemberDeclaration = member match {
    case m: AST.MethodDeclaration => rewriteMethodDeclaration(m)
    case f: AST.FieldDeclaration => rewriteFieldDeclaration(f)
    case d: AST.DelegatedFieldDeclaration => rewriteDelegatedFieldDeclaration(d)
    case c: AST.ConstructorDeclaration => rewriteConstructorDeclaration(c)
  }

  def rewriteMethodDeclaration(method: AST.MethodDeclaration): AST.MethodDeclaration = {
    val (dictParams, dicts) = dictionaryParametersFor(method.location, method.typeParameters)
    val newBlock = if (method.block != null) withDictScope(method.typeParameters.map(_.name), dicts) { rewriteBlockWithReturnHint(method.block, method.returnType) } else null
    method.copy(args = rewriteDefaults(method.args) ++ dictParams, block = newBlock)
  }

  def rewriteFieldDeclaration(field: AST.FieldDeclaration): AST.FieldDeclaration = {
    val newInit = Option(field.init).map(rewriteExpression).orNull
    field.copy(init = newInit)
  }

  def rewriteDelegatedFieldDeclaration(field: AST.DelegatedFieldDeclaration): AST.DelegatedFieldDeclaration = {
    // The initializer is optional (forward val n: List;) — don't rewrite null
    val newInit = if (field.init == null) null else rewriteExpression(field.init)
    field.copy(init = newInit)
  }

  def rewriteConstructorDeclaration(constructor: AST.ConstructorDeclaration): AST.ConstructorDeclaration = {
    val newSuperInits = constructor.superInits.map(rewriteExpression)
    val newBlock = rewriteBlockExpression(constructor.block)
    constructor.copy(args = rewriteDefaults(constructor.args), superInits = newSuperInits, block = newBlock)
  }

  def rewriteBlockExpression(block: AST.BlockExpression): AST.BlockExpression = {
    if (!bodyRewriteNeeded) return block
    if (block == null) return null
    val newElements = block.elements.map(rewriteBlockElement)
    block.copy(elements = newElements)
  }

  def rewriteBlockElement(element: AST.BlockElement): AST.BlockElement = if (!bodyRewriteNeeded) element else element match {
    case AST.LocalVariableDeclaration(loc, modifiers, name, typeRef, init) =>
      val rewrittenInit = init match {
        // `val r: M[E] = do[M] { ... }` — thread the declared element type E into
        // the do desugaring so a throw-only bind RHS (whose body infers to bottom
        // and would otherwise default to Object) can be pinned (issue #284).
        case doExpr: AST.DoExpression =>
          desugarDoExpression(doExpr, elementTypeHintFor(doExpr.monadType, typeRef))
        case other => Option(other).map(rewriteExpression).orNull
      }
      AST.LocalVariableDeclaration(loc, modifiers, name, typeRef, rewrittenInit)
    case AST.DestructuringDeclaration(loc, modifiers, names, init) =>
      AST.DestructuringDeclaration(loc, modifiers, names, rewriteExpression(init))
    case expr: AST.Expression =>
      rewriteExpression(expr)
  }

  def rewriteForInitializer(init: AST.ForInitializer): AST.ForInitializer = init match {
    case AST.ForInitDeclaration(declaration) =>
      AST.ForInitDeclaration(rewriteBlockElement(declaration).asInstanceOf[AST.LocalVariableDeclaration])
    case AST.ForInitExpression(expression) =>
      AST.ForInitExpression(rewriteExpression(expression))
    case empty: AST.ForInitEmpty =>
      empty
  }

  def rewriteExpression(expr: AST.Expression): AST.Expression = if (!bodyRewriteNeeded) expr else expr match {
    // Do notation desugaring - the main transformation
    case doExpr: AST.DoExpression => desugarDoExpression(doExpr)
    case AST.YieldStatement(loc, e) => AST.YieldStatement(loc, rewriteExpression(e))
    case b: AST.BlockExpression => rewriteBlockExpression(b)
    case _: AST.BreakExpression | _: AST.ContinueExpression => expr
    case AST.ForeachExpression(loc, arg, collection, statement) =>
      AST.ForeachExpression(loc, arg, rewriteExpression(collection), rewriteBlockExpression(statement))
    case AST.ForExpression(loc, init, condition, update, block) =>
      AST.ForExpression(loc, rewriteForInitializer(init),
        Option(condition).map(rewriteExpression).orNull,
        Option(update).map(rewriteExpression).orNull,
        rewriteBlockExpression(block))
    case AST.IfExpression(loc, condition, thenBlock, elseBlock) =>
      AST.IfExpression(loc, rewriteExpression(condition),
        rewriteBlockExpression(thenBlock),
        Option(elseBlock).map(rewriteBlockExpression).orNull)
    case AST.ReturnExpression(loc, result) =>
      AST.ReturnExpression(loc, Option(result).map(rewriteExpression).orNull)
    case AST.SelectExpression(loc, condition, cases, elseBlock) =>
      AST.SelectExpression(loc, rewriteExpression(condition),
        cases.map { case (patterns, block) => (patterns, rewriteBlockExpression(block)) },
        Option(elseBlock).map(rewriteBlockExpression).orNull)
    case AST.SynchronizedExpression(loc, condition, block) =>
      AST.SynchronizedExpression(loc, rewriteExpression(condition), rewriteBlockExpression(block))
    case AST.ThrowExpression(loc, target) =>
      AST.ThrowExpression(loc, rewriteExpression(target))
    case AST.TryExpression(loc, resources, tryBlock, recClauses, finBlock) =>
      AST.TryExpression(loc,
        resources.map(r => rewriteBlockElement(r).asInstanceOf[AST.LocalVariableDeclaration]),
        rewriteBlockExpression(tryBlock),
        recClauses.map { case (arg, block) => (arg, rewriteBlockExpression(block)) },
        Option(finBlock).map(rewriteBlockExpression).orNull)
    case AST.WhileExpression(loc, condition, block) =>
      AST.WhileExpression(loc, rewriteExpression(condition), rewriteBlockExpression(block))
    case AST.DoWhileExpression(loc, block, condition) =>
      AST.DoWhileExpression(loc, rewriteBlockExpression(block), rewriteExpression(condition))
    case AST.LabeledLoop(loc, name, loop) =>
      AST.LabeledLoop(loc, name, rewriteExpression(loop))

    // Binary expressions
    case AST.Addition(loc, lhs, rhs) => AST.Addition(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.AdditionAssignment(loc, lhs, rhs) => AST.AdditionAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.Assignment(loc, lhs, rhs) => AST.Assignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.BitAnd(loc, lhs, rhs) => AST.BitAnd(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.BitAndAssignment(loc, lhs, rhs) => AST.BitAndAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.BitOr(loc, lhs, rhs) => AST.BitOr(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.BitOrAssignment(loc, lhs, rhs) => AST.BitOrAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.Division(loc, lhs, rhs) => AST.Division(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.DivisionAssignment(loc, lhs, rhs) => AST.DivisionAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.Elvis(loc, lhs, rhs) => AST.Elvis(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.Equal(loc, lhs, rhs) => AST.Equal(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.GreaterOrEqual(loc, lhs, rhs) => AST.GreaterOrEqual(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.GreaterThan(loc, lhs, rhs) => AST.GreaterThan(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.Indexing(loc, lhs, rhs) => AST.Indexing(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.SafeIndexing(loc, lhs, rhs) => AST.SafeIndexing(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.NotNullAssertion(loc, term) => AST.NotNullAssertion(loc, rewriteExpression(term))
    case AST.BitNot(loc, term) => AST.BitNot(loc, rewriteExpression(term))
    case AST.LessOrEqual(loc, lhs, rhs) => AST.LessOrEqual(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.LeftShiftAssignment(loc, lhs, rhs) => AST.LeftShiftAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.LessThan(loc, lhs, rhs) => AST.LessThan(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.LogicalAnd(loc, lhs, rhs) => AST.LogicalAnd(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.LogicalOr(loc, lhs, rhs) => AST.LogicalOr(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.LogicalRightShift(loc, lhs, rhs) => AST.LogicalRightShift(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.LogicalRightShiftAssignment(loc, lhs, rhs) => AST.LogicalRightShiftAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.MathLeftShift(loc, lhs, rhs) => AST.MathLeftShift(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.MathRightShift(loc, lhs, rhs) => AST.MathRightShift(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.MathRightShiftAssignment(loc, lhs, rhs) => AST.MathRightShiftAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.Modulo(loc, lhs, rhs) => AST.Modulo(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.ModuloAssignment(loc, lhs, rhs) => AST.ModuloAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.Multiplication(loc, lhs, rhs) => AST.Multiplication(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.MultiplicationAssignment(loc, lhs, rhs) => AST.MultiplicationAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.NotEqual(loc, lhs, rhs) => AST.NotEqual(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.ReferenceEqual(loc, lhs, rhs) => AST.ReferenceEqual(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.ReferenceNotEqual(loc, lhs, rhs) => AST.ReferenceNotEqual(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.Subtraction(loc, lhs, rhs) => AST.Subtraction(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.SubtractionAssignment(loc, lhs, rhs) => AST.SubtractionAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.XOR(loc, lhs, rhs) => AST.XOR(loc, rewriteExpression(lhs), rewriteExpression(rhs))
    case AST.XorAssignment(loc, lhs, rhs) => AST.XorAssignment(loc, rewriteExpression(lhs), rewriteExpression(rhs))

    // Unary expressions
    case AST.Negate(loc, term) => AST.Negate(loc, rewriteExpression(term))
    case AST.Not(loc, term) => AST.Not(loc, rewriteExpression(term))
    case AST.Posit(loc, term) => AST.Posit(loc, rewriteExpression(term))
    case AST.PostDecrement(loc, term) => AST.PostDecrement(loc, rewriteExpression(term))
    case AST.PostIncrement(loc, term) => AST.PostIncrement(loc, rewriteExpression(term))

    // Literals (no rewriting needed)
    case _: AST.BooleanLiteral | _: AST.ByteLiteral | _: AST.CharacterLiteral |
         _: AST.DoubleLiteral | _: AST.FloatLiteral | _: AST.IntegerLiteral |
         _: AST.LongLiteral | _: AST.ShortLiteral | _: AST.StringLiteral |
         _: AST.NullLiteral => expr

    // Other expressions
    case c: AST.Cast => c.copy(src = rewriteExpression(c.src))
    case AST.ClosureExpression(loc, typeRef, mname, args, returns, body) =>
      AST.ClosureExpression(loc, typeRef, mname, args, returns, rewriteBlockExpression(body))
    case AST.CurrentInstance(_) => expr
    case AST.Id(_, name) => expr
    case AST.IsInstance(loc, target, typeRef) => AST.IsInstance(loc, rewriteExpression(target), typeRef)
    case AST.ListLiteral(loc, elements) => AST.ListLiteral(loc, elements.map(rewriteExpression))
    case AST.MapLiteral(loc, entries) =>
      AST.MapLiteral(loc, entries.map { case (k, v) => (rewriteExpression(k), rewriteExpression(v)) })
    case AST.MemberSelection(loc, target, name) =>
      AST.MemberSelection(loc, Option(target).map(rewriteExpression).orNull, name)
    case AST.MethodCall(loc, target, name, args, typeArgs) =>
      AST.MethodCall(loc, Option(target).map(rewriteExpression).orNull, name, args.map(rewriteExpression), typeArgs)
    // Safe call (null-safe)
    case AST.SafeMemberSelection(loc, target, name) =>
      AST.SafeMemberSelection(loc, rewriteExpression(target), name)
    case AST.SafeMethodCall(loc, target, name, args, typeArgs) =>
      AST.SafeMethodCall(loc, rewriteExpression(target), name, args.map(rewriteExpression), typeArgs)
    case AST.NewArray(loc, typeRef, args) => AST.NewArray(loc, typeRef, args.map(rewriteExpression))
    case AST.NewArrayWithValues(loc, typeRef, values) => AST.NewArrayWithValues(loc, typeRef, values.map(rewriteExpression))
    case AST.NewObject(loc, typeRef, args) => AST.NewObject(loc, typeRef, args.map(rewriteExpression))
    case AST.UnqualifiedFieldReference(_, name) => expr
    case AST.UnqualifiedMethodCall(loc, name, args, typeArgs) =>
      AST.UnqualifiedMethodCall(loc, name, args.map(rewriteExpression), typeArgs)
    case AST.NamedArgument(loc, name, value) => AST.NamedArgument(loc, name, rewriteExpression(value))
    case AST.StaticMemberSelection(_, typeRef, name) => expr
    case AST.ClassLiteral(_, _) => expr
    case AST.StaticMethodCall(loc, typeRef, name, args, typeArgs) =>
      AST.StaticMethodCall(loc, typeRef, name, args.map(rewriteExpression), typeArgs)
    case node: AST.TraitMethodCall =>
      lowerTraitMethodCall(node)
    case AST.StringInterpolation(loc, parts, expressions) =>
      AST.StringInterpolation(loc, parts, expressions.map(rewriteExpression))
    case AST.SuperMethodCall(loc, name, args, typeArgs) =>
      AST.SuperMethodCall(loc, name, args.map(rewriteExpression), typeArgs)

  }

  /**
   * Desugars do notation into explicit monadic operations.
   *
   * Do notation provides a clean syntax for chaining monadic operations.
   * This method transforms the syntactic sugar into explicit method calls.
   *
   * == Transformation Rules ==
   *
   * {{{
   * do[M] { x <- e1; rest }  =>  e1.bind((x) -> { do[M] { rest } })
   * do[M] { yield e }        =>  M::successful(e)
   * do[M] { e }              =>  M::successful(e)  (final expression)
   * }}}
   *
   * == Requirements ==
   *
   * The monad type `M` must provide:
   *   - A static method `successful(value)` that wraps a value in the monad
   *   - An instance method `bind(f)` that chains operations
   *
   * @param doExpr The do expression AST node to desugar
   * @return The desugared expression using explicit bind/successful calls
   * @throws CompilationException if the do expression is empty or malformed
   */
  def desugarDoExpression(doExpr: AST.DoExpression): AST.Expression =
    desugarDoExpression(doExpr, None)

  def desugarDoExpression(doExpr: AST.DoExpression, elementHint: Option[AST.TypeNode]): AST.Expression = {
    val monadType = doExpr.monadType
    val statements = doExpr.statements

    if (statements.isEmpty) {
      throw new CompilationException(Seq(
        CompileError("", doExpr.location, "Do expression cannot be empty")
      ))
    }

    // `yield` gives the do-block's final value and must be the last statement.
    // A `yield` in any earlier position (e.g. two `yield`s) is malformed and would
    // otherwise desugar into invalid bytecode, so reject it up front.
    val strayRet = statements.dropRight(1).collectFirst {
      case r: AST.YieldStatement => r
    }
    strayRet.foreach { r =>
      throw new CompilationException(Seq(
        CompileError("", r.location, "yield must be the final statement of a do block")
      ))
    }

    val pinned = pinThrowOnlyGenerativeBinds(pinEmptyBindElementTypes(statements, elementHint), elementHint)
    desugarDoStatements(doExpr.location, monadType, pinned, leading = true)
  }

  /**
   * When the declared result type of `val r: M[E] = do[M] { ... }` gives us the
   * element type `E`, a bind whose RHS is a generative call with a single
   * throw-only lambda argument (e.g. `Future::async(() -> { throw ... })`) can be
   * pinned with that element type. Without it, the throw-only lambda body infers
   * to bottom, which is widened to Object, so the generative call's type argument
   * defaults to Object and the bound variable is unusable (issue #284, same family
   * as #230/#233 but surfaced through do-notation desugaring). Pinning
   * `Future::async[E](...)` threads `E` into the call's type-argument inference.
   *
   * Only untyped generative calls (no explicit type arguments) whose sole argument
   * is a throw-only lambda are pinned; every other bind is left untouched, so this
   * never changes an already-typeable program.
   */
  private def pinThrowOnlyGenerativeBinds(
    statements: List[Any],
    elementHint: Option[AST.TypeNode]
  ): List[Any] = elementHint match {
    case None => statements
    case Some(typeNode) =>
      statements.map {
        case AST.DoBinding(loc, name, expr) if isThrowOnlyGenerativeCall(expr) =>
          AST.DoBinding(loc, name, withTypeArgument(expr, typeNode))
        case other => other
      }
  }

  /**
   * The element type `E` of a declared monad result type `M[E]`, when `typeRef`
   * is exactly `monadType[E]` (a single-argument application of the same monad
   * constructor as the `do[M]` block). Returns None for a bare `M`, a differently
   * named constructor, a multi-argument application, or a null/absent annotation,
   * so the pinning below only fires when the element type is unambiguous.
   */
  private def elementTypeHintFor(monadType: AST.TypeNode, typeRef: AST.TypeNode): Option[AST.TypeNode] = {
    def simpleName(desc: AST.TypeDescriptor): Option[String] = desc match {
      case AST.ReferenceType(name, _) => Some(name.substring(name.lastIndexOf('.') + 1))
      case _ => None
    }
    if (typeRef == null || monadType == null) None
    else typeRef.desc match {
      case AST.ParameterizedType(component, List(param)) =>
        for {
          declared <- simpleName(component)
          monad <- simpleName(monadType.desc)
          if declared == monad
        } yield AST.TypeNode(typeRef.location, param, false)
      case _ => None
    }
  }

  /**
   * True for a generative call (`C::name(lambda)` or `name(lambda)`) with no
   * explicit type arguments whose sole argument is a throw-only lambda — a lambda
   * whose body is (or ends in) a bare `throw`.
   */
  private def isThrowOnlyGenerativeCall(expr: AST.Expression): Boolean = {
    def check(args: List[AST.Expression], typeArgs: List[AST.TypeNode]): Boolean =
      typeArgs.isEmpty && (args match {
        case List(c: AST.ClosureExpression) => isThrowOnlyClosure(c)
        case _ => false
      })
    expr match {
      case c: AST.StaticMethodCall      => check(c.args, c.typeArgs)
      case c: AST.UnqualifiedMethodCall => check(c.args, c.typeArgs)
      case _ => false
    }
  }

  /** A lambda whose body is a throw-only block (its final element is a `throw`). */
  private def isThrowOnlyClosure(c: AST.ClosureExpression): Boolean =
    c.body.elements.lastOption.exists {
      case _: AST.ThrowExpression => true
      case _ => false
    }

  /**
   * A generative empty bind such as `x <- Option::none()` carries no argument to
   * infer its element type from, so on its own it defaults to `Option[Object]`
   * and any later arithmetic on `x` fails with E0001 (issue #279). Within a
   * `do[M]` block the sibling binds tell us the intended element type: when a
   * nullary, type-argument-less generative call (e.g. `M::none()` / `M::empty()`)
   * appears as a bind RHS, pin its element type from a sibling non-empty bind
   * (`M::some(e)` / `M::successful(e)`, using that sibling's explicit type
   * argument if present, otherwise the structural type of its literal argument).
   *
   * The bound variable of an empty bind is dead — the monad short-circuits at the
   * empty value — so pinning its static type only lets the block type-check and
   * never changes runtime behaviour. When no element type is structurally
   * derivable from a sibling, the caller-supplied `elementHint` (the do-block's
   * expected element type `E`, e.g. from `val r: M[E] = ...` or a `def f(): M[E]`
   * return; issue #279) is used as a fallback. When neither is available the
   * statements are returned unchanged, preserving today's behaviour (and its
   * E0001) rather than guessing.
   */
  private def pinEmptyBindElementTypes(
    statements: List[Any],
    elementHint: Option[AST.TypeNode]
  ): List[Any] = {
    // Derive a candidate element type from the first non-empty generative bind,
    // falling back to the expected element type hint when there is no sibling.
    val derived: Option[AST.TypeNode] = statements.iterator.collect {
      case AST.DoBinding(_, _, expr) => expr
    }.flatMap(elementTypeOfNonEmptyBind).nextOption().orElse(elementHint)

    derived match {
      case None => statements
      case Some(typeNode) =>
        statements.map {
          case _ @ AST.DoBinding(loc, name, expr) if isEmptyGenerativeCall(expr) =>
            AST.DoBinding(loc, name, withTypeArgument(expr, typeNode))
          case other => other
        }
    }
  }

  /** The generative-empty factory method names that take no value argument. */
  private def isEmptyGenerativeName(name: String): Boolean =
    name == "none" || name == "empty" || name == "nothing"

  /** True for a nullary, type-argument-less generative empty call like `M::none()`. */
  private def isEmptyGenerativeCall(expr: AST.Expression): Boolean = expr match {
    case c: AST.StaticMethodCall =>
      isEmptyGenerativeName(c.name) && c.args.isEmpty && c.typeArgs.isEmpty
    case c: AST.UnqualifiedMethodCall =>
      isEmptyGenerativeName(c.name) && c.args.isEmpty && c.typeArgs.isEmpty
    case _ => false
  }

  /** Attach `typeNode` as the sole explicit type argument of a generative call. */
  private def withTypeArgument(expr: AST.Expression, typeNode: AST.TypeNode): AST.Expression = expr match {
    case c: AST.StaticMethodCall => c.copy(typeArgs = List(typeNode))
    case c: AST.UnqualifiedMethodCall => c.copy(typeArgs = List(typeNode))
    case _ => expr
  }

  /**
   * The element type of a non-empty generative bind (`M::some(e)` /
   * `M::successful(e)` / `M::of(e)`), preferring an explicit type argument and
   * otherwise the structural type of a literal argument. Returns None when the
   * element type cannot be determined without full type inference.
   */
  private def elementTypeOfNonEmptyBind(expr: AST.Expression): Option[AST.TypeNode] = {
    def fromCall(name: String, args: List[AST.Expression], typeArgs: List[AST.TypeNode]): Option[AST.TypeNode] =
      if (!(name == "some" || name == "successful" || name == "of" || name == "pure")) None
      else typeArgs.headOption.orElse(args.headOption.flatMap(literalTypeNode))
    expr match {
      case c: AST.StaticMethodCall => fromCall(c.name, c.args, c.typeArgs)
      case c: AST.UnqualifiedMethodCall => fromCall(c.name, c.args, c.typeArgs)
      case _ => None
    }
  }

  /** The structural type of a literal expression, when it has one. */
  private def literalTypeNode(expr: AST.Expression): Option[AST.TypeNode] = {
    def prim(kind: AST.PrimitiveTypeKind): AST.TypeNode =
      AST.TypeNode(expr.location, AST.PrimitiveType(kind), false)
    def ref(name: String): AST.TypeNode =
      AST.TypeNode(expr.location, AST.ReferenceType(name, false), false)
    expr match {
      case _: AST.IntegerLiteral   => Some(prim(AST.KInt))
      case _: AST.LongLiteral      => Some(prim(AST.KLong))
      case _: AST.DoubleLiteral    => Some(prim(AST.KDouble))
      case _: AST.FloatLiteral     => Some(prim(AST.KFloat))
      case _: AST.ShortLiteral     => Some(prim(AST.KShort))
      case _: AST.ByteLiteral      => Some(prim(AST.KByte))
      case _: AST.CharacterLiteral => Some(prim(AST.KChar))
      case _: AST.BooleanLiteral   => Some(prim(AST.KBoolean))
      case _: AST.StringLiteral    => Some(ref("String"))
      case _ => None
    }
  }

  /** True when the written type `desc` names `onion.Result`, decided as the typer's
    * NameResolver would: a type parameter, a class of the unit's own module (from source or
    * from the classpath) and an explicit import all outrank the default `onion.*` import. */
  private def namesOnionResult(desc: AST.TypeDescriptor): Boolean = desc match {
    case AST.ReferenceType("onion.Result", _) => true
    case AST.ReferenceType("Result", false) =>
      !typeParamsInScope.contains("Result") &&
        !currentModuleTypeNames.contains("Result") &&
        !currentImports.exists { case (key, value) => key == "Result" && value != "onion.Result" } &&
        !onClasspath(if (currentModuleName.isEmpty) "Result" else currentModuleName + ".Result")
    case _ => false
  }

  private def onClasspath(fqcn: String): Boolean =
    classpathLoader.getResource(fqcn.replace('.', '/') + ".class") != null

  private lazy val classpathLoader: java.net.URLClassLoader = {
    val urls = config.classPath.iterator.filter(p => p != null && p.nonEmpty).flatMap { p =>
      scala.util.Try(new java.io.File(p).toURI.toURL).toOption
    }.toArray
    new java.net.URLClassLoader(urls, null: ClassLoader)
  }

  /** True for `Result::successful(e)` or `Result::ok(e)` (no type arguments) bound inside
    * `do[Result]`, where both `Result`s name `onion.Result`. */
  private def isResultUnitBind(expr: AST.Expression, monadType: AST.TypeNode): Boolean = expr match {
    case c: AST.StaticMethodCall =>
      (c.name == "successful" || c.name == "ok") && c.args.size == 1 && c.typeArgs.isEmpty &&
        namesOnionResult(c.typeRef.desc) && namesOnionResult(monadType.desc)
    case _ => false
  }

  /** `val x = e` for the unit bind `x <- Result::ok(e)`. */
  private def unitBindDeclaration(binding: AST.DoBinding): AST.LocalVariableDeclaration = {
    val call = binding.expr.asInstanceOf[AST.StaticMethodCall]
    AST.LocalVariableDeclaration(binding.location, AST.M_FINAL | AST.M_DO_BINDING, binding.name, null, rewriteExpression(call.args.head))
  }

  /** When `statements` is zero or more Result unit binds followed by the final `yield`,
    * those binds and the `yield`. */
  private def unitBindsThenYield(statements: List[Any], monadType: AST.TypeNode): Option[(List[AST.DoBinding], AST.YieldStatement)] = {
    val (binds, tail) = statements.span {
      case b: AST.DoBinding => isResultUnitBind(b.expr, monadType)
      case _ => false
    }
    tail match {
      case List(y: AST.YieldStatement) => Some((binds.map(_.asInstanceOf[AST.DoBinding]), y))
      case _ => None
    }
  }

  private def desugarDoStatements(loc: Location, monadType: AST.TypeNode, statements: List[Any], leading: Boolean = false): AST.Expression = {
    statements match {
      // Final expression: yield e => M::successful(e)
      // The synthesized call is anchored at yield's own location, not the caller-supplied
      // `loc` (the enclosing do[M] { line), so a type mismatch in `e` is reported where
      // `yield` actually is.
      case List(AST.YieldStatement(yieldLoc, expr)) =>
        val rewritten = rewriteExpression(expr)
        AST.StaticMethodCall(yieldLoc, monadType, "successful", List(rewritten))

      // Final expression without yield: e => M::successful(e)
      case List(expr: AST.Expression) =>
        val rewritten = rewriteExpression(expr)
        AST.StaticMethodCall(loc, monadType, "successful", List(rewritten))

      // `x <- Result::successful(e); rest` (or `Result::ok(e)`) => `val x = e; rest` (left identity:
      // unit(e).bind(f) == f(e)). `Result::successful(e)` alone cannot pin its error
      // type, so left as a bind it types as `Result[T, Object]` (#2537).
      // Not when nothing is bound before them and only unit binds lie between the block's start
      // and `yield`: there main builds `Result::ok(e).map((y) -> v)` and types a wrong `yield`
      // with one correct error, so that block stays as main desugars it (#2537).
      case (binding: AST.DoBinding) :: rest
          if rest.nonEmpty && isResultUnitBind(binding.expr, monadType) &&
            !(leading && unitBindsThenYield(statements, monadType).isDefined) =>
        AST.BlockExpression(binding.location, List(unitBindDeclaration(binding), desugarDoStatements(binding.location, monadType, rest)))

      // Binding followed directly by the final yield: x <- e1; yield e2
      // => e1.map((x) -> e2). Using map instead of bind+M::successful means
      // a monad only needs map/bind instance (or extension) methods — no
      // static successful — which is what lets do[List] work over plain
      // java.util.List via the Colls extension methods.
      // Result unit binds between them (`x <- e1; y <- Result::ok(e); yield e2`) are left out,
      // as the case above leaves them out: the block desugars as if they were not written,
      // so `e1.map((x) -> { val y = e; e2 })`, the shape main gives `x <- e1; yield e2` (#2537).
      case (binding: AST.DoBinding) :: rest if unitBindsThenYield(rest, monadType).isDefined =>
        val (unitBinds, AST.YieldStatement(yieldLoc, retExpr)) = unitBindsThenYield(rest, monadType).get: @unchecked
        val bindExpr = rewriteExpression(binding.expr)
        val decls = unitBinds.map(unitBindDeclaration)
        val rewrittenRet = rewriteExpression(retExpr)
        val arg = AST.Argument(binding.location, binding.name, null, null, false)
        // The closure body is anchored at ret's own location, not the preceding binding's,
        // so a type mismatch in `retExpr` is reported at `ret`, not at `x <- e1`.
        // Each `val` gets its own nested block, as a bind's lambda parameter gets its own
        // scope, so a later bind may reuse an earlier one's name (`y <- ok(1); y <- ok(y + 1)`).
        val closureBody = decls.foldRight(AST.BlockExpression(yieldLoc, List(rewrittenRet))) { (decl, inner) =>
          AST.BlockExpression(yieldLoc, List(decl, inner))
        }
        val closureType = AST.TypeNode(binding.location, AST.ReferenceType("onion.Function1", true), true)
        val closure = AST.ClosureExpression(binding.location, closureType, "call", List(arg), null, closureBody).asDoStep().inDoMonad(monadType)
        AST.MethodCall(binding.location, bindExpr, "map", List(closure))

      // Binding: x <- e1; rest => e1.bind((x) -> { rest })
      case (binding: AST.DoBinding) :: rest =>
        val bindExpr = rewriteExpression(binding.expr)
        val restExpr = desugarDoStatements(binding.location, monadType, rest)

        // Create closure: (x) -> { restExpr }
        val arg = AST.Argument(binding.location, binding.name, null, null, false)
        val closureBody = AST.BlockExpression(binding.location, List(restExpr))
        val closureType = AST.TypeNode(binding.location, AST.ReferenceType("onion.Function1", true), true)
        val closure = AST.ClosureExpression(binding.location, closureType, "call", List(arg), null, closureBody).asDoBind().asDoStep().inDoMonad(monadType)

        // e1.bind(closure)
        AST.MethodCall(binding.location, bindExpr, "bind", List(closure))

      // Intermediate expression (side effect): e; rest => e.bind((_) -> { rest })
      case (expr: AST.Expression) :: rest =>
        val rewrittenExpr = rewriteExpression(expr)
        val exprLoc = expr.location
        val restExpr = desugarDoStatements(exprLoc, monadType, rest)

        // Create closure: (_) -> { restExpr }
        val arg = AST.Argument(exprLoc, AST.DoStatementParameter, null, null, false)
        val closureBody = AST.BlockExpression(exprLoc, List(restExpr))
        val closureType = AST.TypeNode(exprLoc, AST.ReferenceType("onion.Function1", true), true)
        val closure = AST.ClosureExpression(exprLoc, closureType, "call", List(arg), null, closureBody).inDoMonad(monadType)

        // expr.bind(closure)
        AST.MethodCall(exprLoc, rewrittenExpr, "bind", List(closure))

      case _ =>
        throw new CompilationException(Seq(
          CompileError("", loc, s"Invalid do notation statement")
        ))
    }
  }
}
