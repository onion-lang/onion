package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

/** `x as T`, `x is T` and `x!!` typed. `OnionCasts.on` implements it. */
trait Casts {
  /** The typed expression; null when it fails (its error reported). */
  def typeCast(node: AST.Cast, context: LocalContext): Term
  def typeIsInstance(node: AST.IsInstance, context: LocalContext): Term
  def typeNotNullAssertion(node: AST.NotNullAssertion, context: LocalContext): Term
  def castTerm(term: Term, destination: Type): Term
  def isValidCast(source: Type, destination: Type): Boolean
}

/** `a ?: b` typed. `OnionElvis.on` implements it. */
trait Elvises {
  /** The typed expression; null when it fails (its error reported). */
  def typeElvis(node: AST.Elvis, context: LocalContext, expected: Type): Term
}

object Elvises {
  private val chosen: Class[?] =
    Class.forName("onion.compiler.typing.OnionElvis")
  def create(host: BodyHost): Elvises =
    chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[Elvises]
}

object Casts {
  private val chosen: Class[?] =
    Class.forName("onion.compiler.typing.OnionCasts")
  def create(host: BodyHost): Casts =
    chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[Casts]
}

final class ExpressionFormTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {
  private val constructionTyping = new ConstructionTyping(typing, bodyContext, body)
  private val stringInterpolationTyping = new StringInterpolationTyping(bodyContext, body)
  private val casts: Casts = Casts.create(new BodyHost(bodyContext, body))
  private def onion: Casts = casts
  private val elvises: Elvises = Elvises.create(new BodyHost(bodyContext, body))

  def typeIndexing(node: AST.Indexing, context: LocalContext): Option[Term] =
    constructionTyping.typeIndexing(node, context)

  def typeSafeIndexing(node: AST.SafeIndexing, context: LocalContext): Option[Term] =
    constructionTyping.typeSafeIndexing(node, context)

  def typeNewArray(node: AST.NewArray, context: LocalContext): Option[Term] =
    constructionTyping.typeNewArray(node, context)

  def typeNewArrayWithValues(node: AST.NewArrayWithValues, context: LocalContext): Option[Term] =
    constructionTyping.typeNewArrayWithValues(node, context)

  def resolveConstructorWithNamedArgs(
    node: AST.Node, args: List[AST.Expression], typeRef: ClassType, context: LocalContext,
    positional: Array[Term] = null
  ): Option[(ConstructorDefinition, Array[Term], Array[AST.Node])] =
    constructionTyping.resolveConstructorWithNamedArgs(node, args, typeRef, context, positional)

  def typeNewObject(node: AST.NewObject, context: LocalContext, expected: Type = null): Option[Term] =
    constructionTyping.typeNewObject(node, context, expected)

  def typeStringInterpolation(node: AST.StringInterpolation, context: LocalContext): Option[Term] =
    stringInterpolationTyping.typeStringInterpolation(node, context)

  def typeElvis(node: AST.Elvis, context: LocalContext, expected: Type = null): Option[Term] =
    Option(elvises.typeElvis(node, context, expected))

  /**
   * Non-null assertion expr!!: strips one level of nullability, trading a
   * possible NullPointerException at the assertion site. Primitives can't
   * be null, so the assertion is a no-op for them.
   */
  def typeNotNullAssertion(node: AST.NotNullAssertion, context: LocalContext): Option[Term] =
    Option(onion.typeNotNullAssertion(node, context))

  def typeCast(node: AST.Cast, context: LocalContext): Option[Term] =
    Option(onion.typeCast(node, context))

  /** `i as Long?` with `i: Int` converts the primitive first and then boxes it, as
    * `val l: Long? = i` does; a single cast would check an `Integer` against `Long` (#2730). */
  private[typing] def castTerm(term: Term, destination: Type): Term =
    onion.castTerm(term, destination)

  /**
   * Determine whether a cast from `source` to `destination` is statically valid.
   * Allows reference-to-reference casts along the type hierarchy, boxing/unboxing
   * between a primitive and its single boxed counterpart, and casts from Object
   * (which may fail at runtime). Rejects unrelated casts such as String -> Int.
   */
  private[typing] def isValidCast(source: Type, destination: Type): Boolean =
    onion.isValidCast(source, destination)

  // `ct` is a supertype of the box `boxed`. The box is a raw class, which an applied
  // type accepts by erasure, so an applied `ct` is matched against the box's own view
  // of that class instead: `Comparable[JInteger]` fits `Integer`, `Comparable[String]`
  // does not.
  private def boxSupertypeAccepts(ct: ClassType, boxed: ClassType): Boolean =
    TypeRelations.boxSupertypeAccepts(bodyContext.table, ct, boxed)

  // The numeric primitives codegen unboxes through `java.lang.Number` (not Char).
  private val numericCastTypes: Seq[BasicType] =
    Seq(BasicType.INT, BasicType.LONG, BasicType.SHORT, BasicType.BYTE, BasicType.FLOAT, BasicType.DOUBLE)

  def typeIsInstance(node: AST.IsInstance, context: LocalContext): Option[Term] =
    Option(onion.typeIsInstance(node, context))

  private def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)
}
