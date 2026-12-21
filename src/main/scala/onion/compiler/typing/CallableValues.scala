package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

/**
 * `f(x)` where `f` is a local or field holding a function value, typed as `f.call(x)`.
 * `OnionCallableValues.on` implements it.
 * The answer is one of CallableHost's `found(term)`, `error()` or `notFound()`.
 */
trait CallableValues {
  def resolve(node: AST.UnqualifiedMethodCall, params: Array[Term], context: LocalContext, expected: Type): AnyRef
}
