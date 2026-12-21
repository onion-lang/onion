/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

import org.objectweb.asm.Type

/**
 * Reads a JVM class as an Onion type, written in Onion (`OnionTypeConversions.on`, see
 * [[toolbox.TypeConversions]]).
 *
 * @author Kota Mizushima
 */
class OnionTypeConversion(table: ClassTable) {
  def toOnionType(klass: Class[?]): TypedAST.Type =
    toolbox.TypeConversions.inOnion.fromClass(table, klass.asInstanceOf[Class[AnyRef]])

  def toOnionType(asmType: Type): TypedAST.Type =
    toolbox.TypeConversions.inOnion.fromAsm(table, asmType)
}
