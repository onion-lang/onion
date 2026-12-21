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
