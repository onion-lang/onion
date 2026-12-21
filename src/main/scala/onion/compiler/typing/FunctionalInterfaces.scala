package onion.compiler.typing

import onion.compiler.Modifier
import onion.compiler.TypedAST.{AppliedClassType, ClassType, Method}

/**
 * Where a lambda's target interface declares its single abstract method.
 *
 * Java's `UnaryOperator<T>` and `BinaryOperator<T>` declare no abstract method of their own:
 * their `apply` is inherited from `Function<T, T>` / `BiFunction<T, T, T>`. A lambda typed
 * against them must implement that inherited method, at the supertype's type arguments as
 * the target pins them (#2844).
 */
private[compiler] object FunctionalInterfaces {

  /** `equals`/`hashCode`/`toString` redeclared abstract do not count (Java's rule, e.g. `Comparator.equals`). */
  def isPublicObjectMethod(m: Method): Boolean = {
    val inOnion = TypeViews.inOnion
    inOnion.isPublicObjectMethod(m)
  }

  /**
   * The type whose declared methods hold `target`'s functional method: `target` itself when it
   * declares an abstract method, or else the one superinterface that does, applied at the type
   * arguments `target` gives it (`UnaryOperator[String]` -> `Function[String, String]`).
   * `target` unchanged when it is not an interface, or when no single inherited abstract method
   * name exists, so callers keep their own handling of those cases.
   */
  def functionalView(target: ClassType): ClassType = {
    val inOnion = TypeViews.inOnion
    inOnion.functionalView(target)
  }

}
