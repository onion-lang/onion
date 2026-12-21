package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

private[compiler] object AssignabilitySupport {
  /**
   * Whether a value of type `actual` may fill a slot of type `expected` with no
   * conversion: the rule `processAssignable` applies, as a plain test. A type
   * variable is checked by identity, not by erasure, so a `U` is not a `T` (#2332).
   * Collection literals use it to decide whether to adopt the expected element type.
   */
  def fitsWithoutConversion(expected: Type, actual: Type, table: ClassTable): Boolean =
    Assignability.inOnion.fitsWithoutConversion(expected, actual, table)

  /**
   * Whether `arg` may fill a parameter slot whose (substituted) type is `slot`, for a
   * slot that mentions a class type variable. Overload matching reads such a variable
   * through its bound, which accepts a `List[Number]` for `List[T]` with
   * `T extends Number`; this applies the assignment rule instead, so the argument must
   * carry that very variable. A slot with no type variable, a primitive, `null` and an
   * empty collection literal are converted or adopted later, so they always pass here.
   * Method calls (#2676) and every constructor path (#2677) share this one check.
   */
  def typeVariableSlotFits(slot: Type, arg: Term, table: ClassTable): Boolean =
    Assignability.inOnion.typeVariableSlotFits(slot, arg, table)

  /**
   * Whether a lambda typed to `term` may fill `slot`, a class type variable's slot such as
   * `() -> T`: the assignment rule of `typeVariableSlotFits`, so `() -> 5` is not a `() -> T`
   * (#3018). A lambda whose result is free also fits, since that result takes the slot's type:
   * one that never returns (`() -> throw ...`, `Function0[Nothing]`), and one whose only value
   * is `null` (`() -> { log(); null }`, widened to `Function0[Object]`), as `() -> null` into
   * `() -> T?` always did (#3003).
   */
  def lambdaSlotFits(slot: Type, term: Term, table: ClassTable): Boolean =
    typeVariableSlotFits(slot, term, table) || lambdaResultIsFree(term)

  def lambdaResultIsFree(term: Term): Boolean =
    Assignability.inOnion.lambdaResultIsFree(term)

  // `nested` is true inside a type-argument comparison, where type arguments are
  // invariant and a variable must not widen to its bound.
  def structurallyAssignable(expected: Type, actual: Type, table: ClassTable, nested: Boolean = false): Boolean =
    Assignability.inOnion.structurallyAssignable(expected, actual, table, nested)
}
