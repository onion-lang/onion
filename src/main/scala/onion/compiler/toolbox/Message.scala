/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler.toolbox

/** Scala callers pass boxed and unboxed values as Any. */
object Message:
  def language: String = MessageBundle.language()
  def apply(property: String): String = MessageBundle.apply(property)
  def apply(property: String, arguments: Array[Any]): String =
    MessageBundle.apply(property, arguments.asInstanceOf[Array[AnyRef]])
  def apply(property: String, arg1: Any): String =
    MessageBundle.apply(property, arg1.asInstanceOf[AnyRef])
  def apply(property: String, arg1: Any, arg2: Any): String =
    MessageBundle.apply(property, arg1.asInstanceOf[AnyRef], arg2.asInstanceOf[AnyRef])
