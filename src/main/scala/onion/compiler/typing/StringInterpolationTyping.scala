package onion.compiler.typing

import scala.util.boundary
import scala.util.boundary.break

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

/** `"a #{x} b"` typed. `OnionStringInterpolations.on` implements it. */
trait StringInterpolations {
  /** The `StringBuilder` chain; null when a part fails to type (its error reported). */
  def typeInterpolation(node: AST.StringInterpolation, context: LocalContext): Term
}

object StringInterpolations {
  private val chosen: Class[?] =
    Class.forName("onion.compiler.typing.OnionStringInterpolations")
  /** A fresh Onion part for one typing pass. */
  def create(host: BodyHost): StringInterpolations =
    chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[StringInterpolations]
}

final class StringInterpolationTyping(
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {
  private val inOnion: StringInterpolations = StringInterpolations.create(new BodyHost(bodyContext, body))

  // `StringBuilder.append` has a dozen overloads and every interpolated part resolved
  // them from scratch; the overload depends only on the part's type, so it is kept per
  // type for the pass. Same for the final `toString`.
  private val appendMemo = new java.util.HashMap[Type, Array[Method]]()
  private var sbToStringMemo: Array[Method] = null

  private lazy val cachedStringType: ClassType = bodyContext.load("java.lang.String")
  private lazy val cachedSbType: ClassType = bodyContext.load("java.lang.StringBuilder")
  private lazy val cachedNoArgConstructor: ConstructorRef = {
    val constructors = cachedSbType.findConstructor(Array[Term]())
    if (constructors.isEmpty) null else constructors(0)
  }

  def typeStringInterpolation(node: AST.StringInterpolation, context: LocalContext): Option[Term] =
    Option(inOnion.typeInterpolation(node, context))

  private def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)
}
