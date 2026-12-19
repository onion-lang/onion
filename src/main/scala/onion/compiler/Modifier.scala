package onion.compiler;
/* ************************************************************** *
* *
* Copyright (c) 2016-, Kota Mizushima, All rights reserved. *
* *
* *
* This software is distributed under the modified BSD License. *
* ************************************************************** */

/**
* @author Kota Mizushima
*
*/
object Modifier {

  final val INTERNAL = 1
  final val SYNCHRONIZED = 2
  final val FINAL = 4
  final val ABSTRACT = 8
  final val VOLATILE = 16
  final val STATIC = 32
  final val INHERITED = 64
  final val PUBLIC = 128
  final val PROTECTED = 256
  final val PRIVATE = 512
  final val FORWARDED = 1024
  final val SEALED = 2048
  final val ENUM = 4096
  final val SYNTHETIC_RECORD = 8192  // Auto-generated record methods
  final val SYNTHETIC_INTERFACE_FORWARD = 16384  // Forwards to a superinterface's default method
  final val SYNTHETIC = 32768  // Compiler-generated member the source never names (ACC_SYNTHETIC)
  // A type declared in another type's body, by the access of the section it was written in.
  // Bit 16 is taken by AST.M_DO_BINDING.
  final val NESTED_PUBLIC = 1 << 17
  final val NESTED_PROTECTED = 1 << 18
  final val NESTED_PRIVATE = 1 << 19
  final val NESTED = NESTED_PUBLIC | NESTED_PROTECTED | NESTED_PRIVATE

  /** The modifier bit of a nested type written in a section of this access (PUBLIC, PROTECTED or PRIVATE). */
  def nestedIn(sectionAccess: Int): Int =
    if (isPublic(sectionAccess)) NESTED_PUBLIC
    else if (isProtected(sectionAccess)) NESTED_PROTECTED
    else NESTED_PRIVATE

  def isNested(modifier: Int): Boolean = check(modifier, NESTED)

  def check(modifier: Int, bitFlag: Int): Boolean = {
     (modifier & bitFlag) != 0
  }

  def isInternal(modifier: Int): Boolean = {
     check(modifier, INTERNAL)
  }

  def isStatic(modifier: Int): Boolean = {
     check(modifier, STATIC)
  }

  def isSynchronized(modifier: Int): Boolean = {
     check(modifier, SYNCHRONIZED)
  }

  def isFinal(modifier: Int): Boolean = {
     check(modifier, FINAL)
  }

  def isAbstract(modifier: Int): Boolean = {
     check(modifier, ABSTRACT)
  }

  def isVolatile(modifier: Int): Boolean = {
     check(modifier, VOLATILE)
  }

  def isInherited(modifier: Int): Boolean = {
     check(modifier, INHERITED)
  }

  def isPublic(modifier: Int): Boolean = {
     check(modifier, PUBLIC)
  }

  def isProtected(modifier: Int): Boolean = {
     check(modifier, PROTECTED)
  }

  def isPrivate(modifier: Int): Boolean = {
     check(modifier, PRIVATE)
  }

  def isForwarded(modifier: Int): Boolean = {
     check(modifier, FORWARDED)
  }

  def isSealed(modifier: Int): Boolean = {
     check(modifier, SEALED)
  }

  def isEnum(modifier: Int): Boolean = {
     check(modifier, ENUM)
  }

  def isSyntheticRecord(modifier: Int): Boolean = {
     check(modifier, SYNTHETIC_RECORD)
  }

  def isSyntheticInterfaceForward(modifier: Int): Boolean = {
     check(modifier, SYNTHETIC_INTERFACE_FORWARD)
  }

  def isSynthetic(modifier: Int): Boolean = {
     check(modifier, SYNTHETIC)
  }

}
