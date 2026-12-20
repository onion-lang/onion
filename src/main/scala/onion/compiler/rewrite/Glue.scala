package onion.compiler.rewrite

import onion.compiler.{AST, ASTWalk, CompileError, CompilerConfig, JsonShapeComponents, Location, ScalarConversion, ScalarConversions, SemanticError, ShapeFormats}
import onion.compiler.exceptions.CompilationException
import onion.compiler.toolbox.Message

import scala.jdk.CollectionConverters._

/**
 * What the rewriting phase written in Onion needs from Scala: views of the AST's Scala
 * collections, the errors it raises, and the copies of a node with one part replaced.
 * It goes when the AST itself is written in Onion.
 */
object Glue {
  def list[A](xs: List[A]): java.util.List[A] = xs.asJava
  def orNull[A](option: Option[A]): A = if (option.isDefined) option.get else null.asInstanceOf[A]
  def names(set: Set[String]): java.util.Set[String] = if (set == null) null else set.asJava

  def error(location: Location, key: String, arguments: java.util.List[AnyRef], code: String): CompileError =
    CompileError("", location, Message(key, arguments.asScala.toArray[Any]), Some(code))
  def failure(errors: java.util.List[CompileError]): CompilationException =
    new CompilationException(errors.asScala.toSeq)
  /** The same errors, each one that names no source file given `sourceFile`. */
  def located(e: CompilationException, sourceFile: String): CompilationException =
    new CompilationException(e.problems.map { p =>
      if (p.sourceFile == null || p.sourceFile.isEmpty) p.copy(sourceFile = sourceFile) else p
    })

  def scalarOf(typeRef: AST.TypeNode): ScalarConversion = ScalarConversions.ofAst(typeRef).orNull
  def scalarByTag(tag: String): ScalarConversion = ScalarConversions.byTag(tag).orNull
  def scalarIsIdentity(kind: ScalarConversion): Boolean = ScalarConversions.isIdentity(kind)
  def scalarNames: String = ScalarConversions.supportedNames

  def homogeneousEnumWithTypeParameters: String = SemanticError.HOMOGENEOUS_ENUM_WITH_TYPE_PARAMETERS.errorCode
  def duplicateToolName: String = SemanticError.DUPLICATE_TOOL_NAME.errorCode
  def toolParameterNotCliConvertible: String = SemanticError.TOOL_PARAMETER_NOT_CLI_CONVERTIBLE.errorCode
  def mainParameterNotCliConvertible: String = SemanticError.MAIN_PARAMETER_NOT_CLI_CONVERTIBLE.errorCode
  def mainParameterMisplacedArray: String = SemanticError.MAIN_PARAMETER_MISPLACED_ARRAY.errorCode
  def cliFlagSpellingCollision: String = SemanticError.CLI_FLAG_SPELLING_COLLISION.errorCode
  def duplicateTraitInstance: String = SemanticError.DUPLICATE_TRAIT_INSTANCE.errorCode
  def duplicateExtensionBlock: String = SemanticError.DUPLICATE_EXTENSION_BLOCK.errorCode

  // Copies: a Scala `copy` takes named arguments, which Onion cannot write.
  def withDesc(typeRef: AST.TypeNode, desc: AST.TypeDescriptor): AST.TypeNode = typeRef.copy(desc = desc)
  def withToplevels(unit: AST.CompilationUnit, toplevels: java.util.List[AST.Toplevel]): AST.CompilationUnit =
    unit.copy(toplevels = AST.listOf(toplevels))
  def withMethods(extension: AST.ExtensionDeclaration, methods: java.util.List[AST.MethodDeclaration]): AST.ExtensionDeclaration =
    extension.copy(methods = AST.listOf(methods))

  def withSections(declaration: AST.ClassDeclaration, defaultSection: AST.AccessSection,
                   sections: java.util.List[AST.AccessSection]): AST.ClassDeclaration =
    declaration.copy(defaultSection = Option(defaultSection), sections = AST.listOf(sections))
  def withConstantArgs(constant: AST.EnumConstant, args: List[AST.Expression]): AST.EnumConstant =
    constant.copy(args = args)
  def withEnumParts(declaration: AST.EnumDeclaration, params: List[AST.Argument],
                    constants: java.util.List[AST.EnumConstant], sections: java.util.List[AST.AccessSection]): AST.EnumDeclaration =
    declaration.copy(params = params, constants = AST.listOf(constants), sections = AST.listOf(sections))
  def withInterfaceMethods(declaration: AST.InterfaceDeclaration, methods: java.util.List[AST.MethodDeclaration]): AST.InterfaceDeclaration =
    declaration.copy(methods = AST.listOf(methods))
  def withArgType(arg: AST.Argument, typeRef: AST.TypeNode): AST.Argument = arg.copy(typeRef = typeRef)
  def withDefault(arg: AST.Argument, defaultValue: AST.Expression): AST.Argument = arg.copy(defaultValue = defaultValue)
  def withRecordArgs(record: AST.RecordDeclaration, args: java.util.List[AST.Argument]): AST.RecordDeclaration =
    record.copy(args = AST.listOf(args))
  def withFunctionParts(declaration: AST.FunctionDeclaration, args: java.util.List[AST.Argument],
                        block: AST.BlockExpression): AST.FunctionDeclaration =
    declaration.copy(args = AST.listOf(args), block = block)
  def withMethodParts(method: AST.MethodDeclaration, args: java.util.List[AST.Argument],
                      block: AST.BlockExpression): AST.MethodDeclaration =
    method.copy(args = AST.listOf(args), block = block)

  /** A synthesized static of a generic record: generic over the record's type parameters, bounds only. */
  def genericOver(method: AST.MethodDeclaration, typeParameters: List[AST.TypeParameter]): AST.MethodDeclaration =
    method.copy(typeParameters = typeParameters.map(_.copy(constraints = Nil)))

  /** The record as rewritten: its components and sections, and what was synthesized for it. */
  def recordResult(written: AST.RecordDeclaration, declaration: AST.RecordDeclaration, args: List[AST.Argument],
                   sections: java.util.List[AST.AccessSection], all: java.util.List[AST.MethodDeclaration]): AST.RecordDeclaration =
    if (all.isEmpty) written.copy(args = args, sections = AST.listOf(sections))
    else written.copy(args = args, sections = AST.listOf(sections), synthesizedMethods = AST.listOf(all),
      synthesisArgTypes = declaration.args.map(_.typeRef))

  /** The class an `instance Trait[T]` declaration lowers to. */
  def instanceClass(declaration: AST.InstanceDeclaration, name: String): AST.ClassDeclaration = {
    val section = AST.AccessSection(declaration.location, AST.M_PUBLIC, declaration.methods)
    AST.ClassDeclaration(
      declaration.location, declaration.modifiers, name,
      null, List(declaration.traitType), None, List(section), Nil,
      loweredInstance = Some(declaration.traitType)
    )
  }

  /** The names of the identifiers under `node`, itself included. */
  def idNames(node: AST.Node): java.util.Set[String] = {
    val names = new java.util.HashSet[String]()
    def visit(n: AST.Node): Unit = {
      n match {
        case id: AST.Id => names.add(id.name)
        case _ => ()
      }
      ASTWalk.visitChildren(n)(visit)
    }
    visit(node)
    names
  }

  def firstJsonClause(record: AST.RecordDeclaration): AST.ShapeClause = JsonShapeComponents.firstJsonClause(record).orNull
  def shapeFactoryFor(format: String): String = ShapeFormats.factoryFor(format).orNull
  def isJsonFormat(format: String): Boolean = JsonShapeComponents.isJsonFormat(format)
  def jsonTagOf(typeRef: AST.TypeNode): String = JsonShapeComponents.tagOfAst(typeRef).orNull
  def isPlainJsonScalar(tag: String): Boolean = JsonShapeComponents.isPlainScalar(tag)
  def nestedJsonRecordOf(typeRef: AST.TypeNode): AST.TypeDescriptor = JsonShapeComponents.nestedRecordOfAst(typeRef).orNull
  def hiddenShapeMethod: String = JsonShapeComponents.HiddenShapeMethod

  // Scala tuples in a list, which Onion has no literal for.
  def oneCase(pattern: AST.Pattern, body: AST.BlockExpression): List[(List[AST.Pattern], AST.BlockExpression)] =
    List((List(pattern), body))
  def oneCatch(arg: AST.Argument, body: AST.BlockExpression): List[(AST.Argument, AST.BlockExpression)] =
    List((arg, body))
  def noResources: List[AST.LocalVariableDeclaration] = Nil

  def plainError(location: Location, message: String): CompileError = CompileError("", location, message)

  private val loaders = new java.util.WeakHashMap[CompilerConfig, java.net.URLClassLoader]()
  /** Whether the configured classpath (and nothing else) holds the class `fqcn`. */
  def onClasspath(config: CompilerConfig, fqcn: String): Boolean = {
    val loader = loaders.synchronized {
      var found = loaders.get(config)
      if (found == null) {
        val urls = config.classPath.iterator.filter(p => p != null && p.nonEmpty).flatMap { p =>
          scala.util.Try(new java.io.File(p).toURI.toURL).toOption
        }.toArray
        found = new java.net.URLClassLoader(urls, null: ClassLoader)
        loaders.put(config, found)
      }
      found
    }
    loader.getResource(fqcn.replace('.', '/') + ".class") != null
  }
}
