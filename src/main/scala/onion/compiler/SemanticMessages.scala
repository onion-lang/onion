package onion.compiler

/** Scala-only types and operations used when wording semantic diagnostics. */
object SemanticMessages {
  def isDoStatementVoidHint(item: AnyRef): Boolean = item == SemanticErrorReporter.DoStatementVoidHint

  def recordComponentClash(item: AnyRef): SemanticErrorReporter.RecordComponentClash = item match {
    case c: SemanticErrorReporter.RecordComponentClash => c
    case _ => null
  }

  def recordAccessorRedefined(item: AnyRef): SemanticErrorReporter.RecordAccessorRedefined = item match {
    case r: SemanticErrorReporter.RecordAccessorRedefined => r
    case _ => null
  }

  def recordObjectMethodClash(item: AnyRef): SemanticErrorReporter.RecordObjectMethodClash = item match {
    case r: SemanticErrorReporter.RecordObjectMethodClash => r
    case _ => null
  }

  def generatedMethodClashesComponent(item: AnyRef): SemanticErrorReporter.GeneratedMethodClashesComponent = item match {
    case g: SemanticErrorReporter.GeneratedMethodClashesComponent => g
    case _ => null
  }

  def isHexDigitBHint(item: AnyRef): Boolean = item == SemanticErrorReporter.HexDigitBHint
  def isDoBindErrorTypeHint(item: AnyRef): Boolean = item == SemanticErrorReporter.DoBindErrorTypeHint
  def isPrimitiveTypeArgumentNullHint(item: AnyRef): Boolean = item == SemanticErrorReporter.PrimitiveTypeArgumentNullHint
  def isLambdaOverloadHint(item: AnyRef): Boolean = item == SemanticErrorReporter.LambdaOverloadHint

  def castSource(item: AnyRef): SemanticErrorReporter.CastSource = item match {
    case c: SemanticErrorReporter.CastSource => c
    case _ => null
  }

  def contractClauseHint(item: AnyRef): SemanticErrorReporter.ContractClauseHint = item match {
    case c: SemanticErrorReporter.ContractClauseHint => c
    case _ => null
  }

  def widenToIterableHint(item: AnyRef): SemanticErrorReporter.WidenToIterableHint = item match {
    case w: SemanticErrorReporter.WidenToIterableHint => w
    case _ => null
  }

  def voidInitializerHint(item: AnyRef): SemanticErrorReporter.VoidInitializerHint = item match {
    case v: SemanticErrorReporter.VoidInitializerHint => v
    case _ => null
  }

  def ambiguousCallArguments(item: AnyRef): SemanticErrorReporter.AmbiguousCallArguments = item match {
    case a: SemanticErrorReporter.AmbiguousCallArguments => a
    case _ => null
  }

  /** Whether `left` takes a value of type `right` (the typing rule, a nested Scala object). */
  def isSuperType(left: TypedAST.Type, right: TypedAST.Type): Boolean = TypedAST.TypeRules.isSuperType(left, right)

  /** Whether `name` is one of the builtin array pipelines (`map`, `filter`, ...). */
  def isArrayPipeline(name: String): Boolean =
    Typing.builtinExtensions.getOrElse(Typing.ArrayExtensionReceiver, Nil).exists(_.name == name)

  /** A wildcard's lower bound (`? super T`); null for none. */
  def lowerBoundOf(wildcard: TypedAST.WildcardType): TypedAST.Type = wildcard.lowerBound.orNull

  /** A Scala `Seq` of names as a Java list; an empty one for null. */
  def stringList(names: Seq[String]): java.util.List[String] =
    scala.jdk.javaapi.CollectionConverters.asJava(if (names == null) Seq.empty else names)

  /** A Scala `Seq` of methods as a Java list, in the same order. */
  def methodList(methods: Seq[TypedAST.Method]): java.util.List[TypedAST.Method] =
    scala.jdk.javaapi.CollectionConverters.asJava(methods)

  /** An `Int` item as Scala's `asInstanceOf[Int]` reads it: null is 0. */
  def intOf(item: AnyRef): Int = item.asInstanceOf[Int]
}
