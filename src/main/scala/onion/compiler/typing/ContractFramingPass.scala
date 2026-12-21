package onion.compiler.typing

import onion.compiler.{AST, Location, Modifier, SemanticError, Typing}
import onion.compiler.TypedAST.*
import onion.compiler.TermWalk

/**
 * Pass 8 of typing (RFC #2557, design 3.2, rule 1): an `invariant` or `history` may name only
 * fields whose type is a value type: a primitive, `String`, a boxed number, an enum, or a record.
 * A field that holds a mutable object can change without the owner's code running, so a clause
 * about it cannot be checked one call at a time.
 *
 * Rule 2 (#2599): such a field is written only through `this`. A write through any other
 * reference (`o.t = 0`, `cs[0].t = 0`, a factory's `val c = new C(); c.t = 0`) is E0110, wherever
 * it is made, since no check of one call at a time can follow it. The typed tree has already
 * resolved which field a write targets and whether its receiver is `this`, so nothing here
 * depends on how a name is declared.
 */
final class ContractFramingPass(typing: Typing) {
  private val valueClasses = Set("java.lang.String", "java.lang.Integer", "java.lang.Long", "java.lang.Double",
    "java.lang.Float", "java.lang.Short", "java.lang.Byte", "java.lang.Character", "java.lang.Boolean")

  def run(classes: Seq[ClassDefinition]): Unit =
    ContractPasses.inOnion.checkFraming(new ContractPassHost(typing), classes.toArray)
}
