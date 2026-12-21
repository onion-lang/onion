package onion.compiler

import onion.compiler.diagnostics.Diagnostic
import onion.compiler.pipeline.DebugArtifacts
import java.util.{List as JList, Set as JSet}
import scala.jdk.CollectionConverters.*
import scala.language.implicitConversions

/** Keep Scala assertions and collection literals at the test boundary. */
object CompilerTestApi:
  implicit def javaList[A](values: Seq[A]): JList[A] = values.asJava
  implicit def javaSet[A](values: Set[A]): JSet[A] = values.asJava
  implicit def scalaSeq[A](values: JList[A]): Seq[A] = values.asScala.toSeq

  object CompileSucceeded:
    def unapply(result: CompilationOutcome.Success): Some[Seq[CompiledClass]] =
      Some(result.classes().asScala.toSeq)

  object CompileFailed:
    def unapply(result: CompilationOutcome.Failure): Some[Seq[CompileError]] =
      Some(result.errors().asScala.toSeq)

  extension (diagnostic: Diagnostic)
    def code: Option[String] = Option(diagnostic.codeOrNull())

  extension (error: CompileError)
    def errorCode: Option[String] = Option(error.errorCodeOrNull())
    def context: Option[CompilationContext] = Option(error.contextOrNull())

  extension (context: CompilationContext)
    def currentClass: Option[String] = Option(context.currentClassOrNull())
    def currentMethod: Option[String] = Option(context.currentMethodOrNull())
    def formatContext: Option[String] = Option(context.formatContextOrNull())

  extension (location: Location)
    def endLine: Option[Integer] = Option.when(location.endLineOrNone() >= 0)(Integer.valueOf(location.endLineOrNone()))
    def endColumn: Option[Integer] = Option.when(location.endColumnOrNone() >= 0)(Integer.valueOf(location.endColumnOrNone()))

  extension (artifacts: DebugArtifacts)
    def parsedUnits: Option[Seq[AST.CompilationUnit]] = Option(artifacts.parsedUnitsOrNull()).map(_.asScala.toSeq)
    def rewrittenUnits: Option[Seq[AST.CompilationUnit]] = Option(artifacts.rewrittenUnitsOrNull()).map(_.asScala.toSeq)
    def typedClasses: Option[Seq[TypedAST.ClassDefinition]] = Option(artifacts.typedClassesOrNull()).map(_.asScala.toSeq)
    def typedBindings: Option[java.util.Map[AST.Node, TypedAST.Node]] = Option(artifacts.typedBindingsOrNull())
