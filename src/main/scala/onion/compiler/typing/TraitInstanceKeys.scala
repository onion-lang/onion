package onion.compiler.typing

import onion.compiler.TypedAST.*

/** How a type-class instance's type argument is named when instances are compared: the
  * fully qualified, boxed class name (`java.lang.Integer` for `Int`, `pa.Point` for a record
  * in `module pa`). Both the lookup of `Trait[T]` and the E0097 coherence check use it, so
  * two types that share a simple name never share an instance (#2770). An applied type keeps
  * its own type arguments (`java.util.List[java.lang.String]`), so `Show[List[String]]` and
  * `Show[List[Integer]]` are two instances, as their two instance classes are (#2778).
  * Nullability is left out, as the instance class name leaves it out. */
private[compiler] object TraitInstanceKeys {
  def typeArgumentName(tp: Type): String = {
    val inOnion = TypingChecks.inOnion
    inOnion.typeArgumentName(tp)
  }

}
