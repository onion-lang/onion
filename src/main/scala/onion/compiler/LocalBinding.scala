/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

/**
 * @author Kota Mizushima
 * @param index Variable index
 * @param tp Variable type
 * @param isMutable Whether the variable is mutable
 * @param isBoxed Whether the variable is boxed (for closure capture of mutable vars)
 */
case class LocalBinding(index: Int, tp: TypedAST.Type, isMutable: Boolean, isBoxed: Boolean = false) {
  /**
   * An immutable local whose boxed value is known never to be null (#3610): it was
   * initialized from a non-null element read (`xs[0]` of a `List[Int]`) or it is the
   * element of such a list in `foreach`. Not part of equality.
   */
  var knownNonNull: Boolean = false
  /**
   * An immutable local holding a collection Onion made (a literal, a range, an Onion or
   * `onion.*` result), so its non-null type argument can be trusted (RFC #3612).
   */
  var elementsNonNull: Boolean = false
  /** A local declared with `def` in a block: its name shadows outer functions in a call (#3684). */
  var isLocalFunction: Boolean = false
}
