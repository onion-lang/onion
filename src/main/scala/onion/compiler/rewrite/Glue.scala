package onion.compiler.rewrite

import onion.compiler.{AST, CompileError, CompilerConfig, JsonShapeComponents, Location, ScalarConversion, ScalarConversions, SemanticError, ShapeFormats}
import onion.compiler.exceptions.CompilationException
import onion.compiler.toolbox.MessageBundle

import scala.jdk.CollectionConverters._

/**
 * What the rewriting phase written in Onion needs from Scala: views of the remaining
 * Scala collections, diagnostics and scalar conversions.
 */
object Glue {
  def list[A](xs: List[A]): java.util.List[A] = xs.asJava
  def orNull[A](option: Option[A]): A = if (option.isDefined) option.get else null.asInstanceOf[A]
  def names(set: Set[String]): java.util.Set[String] = if (set == null) null else set.asJava

  def error(location: Location, key: String, arguments: java.util.List[AnyRef], code: String): CompileError =
    CompileError("", location, MessageBundle.apply(key, arguments.asScala.toArray[AnyRef]), Some(code))
  def failure(errors: java.util.List[CompileError]): CompilationException =
    new CompilationException(errors.asScala.toSeq)
  /** The same errors, each one that names no source file given `sourceFile`. */
  def located(e: CompilationException, sourceFile: String): CompilationException =
    new CompilationException(e.problems.map { p =>
      if (p.sourceFile == null || p.sourceFile.isEmpty) p.withSourceFile(sourceFile) else p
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

  def firstJsonClause(record: AST.RecordDeclaration): AST.ShapeClause = JsonShapeComponents.firstJsonClause(record).orNull
  def shapeFactoryFor(format: String): String = ShapeFormats.factoryFor(format).orNull
  def isJsonFormat(format: String): Boolean = JsonShapeComponents.isJsonFormat(format)
  def jsonTagOf(typeRef: AST.TypeNode): String = JsonShapeComponents.tagOfAst(typeRef).orNull
  def isPlainJsonScalar(tag: String): Boolean = JsonShapeComponents.isPlainScalar(tag)
  def nestedJsonRecordOf(typeRef: AST.TypeNode): AST.TypeDescriptor = JsonShapeComponents.nestedRecordOfAst(typeRef).orNull
  def hiddenShapeMethod: String = JsonShapeComponents.HiddenShapeMethod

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
