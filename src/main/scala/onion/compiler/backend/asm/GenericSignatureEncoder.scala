package onion.compiler.backend.asm

import onion.compiler.TypedAST
import onion.compiler.TypedAST.{
  AppliedClassType,
  ArrayType,
  BasicType,
  BottomType,
  ClassType,
  NullType,
  NullableType,
  Type,
  TypeParameter,
  TypeVariableType,
  WildcardType
}

/**
 * Encodes Onion [[TypedAST.Type]] values and type-parameter lists into JVM
 * generic signature strings (JVMS 4.7.9.1). This is the emission counterpart of
 * the decoding done in [[onion.compiler.environment.AsmRefs]] (which reads
 * signatures written into `.class` files back into typed AST). Without an
 * emitted signature the generic shape is erased and separate compilation cannot
 * see a class's type parameters.
 *
 * All encoders return `null` when the entity carries no generic content so that
 * non-generic bytecode stays byte-for-byte unchanged (the ASM `visit*` calls
 * treat a `null` signature as "same as the erased descriptor").
 *
 * The encoder itself is written in Onion ([[SignatureEncoder]]).
 */
object GenericSignatureEncoder:
  import scala.jdk.CollectionConverters._

  def typeSignature(tp: Type): String = SignatureEncoder.inOnion.typeSignature(tp)

  def classSignature(typeParameters: Array[TypeParameter], superClass: ClassType, interfaces: Seq[ClassType]): String =
    SignatureEncoder.inOnion.classSignature(typeParameters, superClass, if interfaces == null then null else interfaces.asJava)

  def methodSignature(typeParameters: Array[TypeParameter], argumentTypes: Array[Type], returnType: Type): String =
    SignatureEncoder.inOnion.methodSignature(typeParameters, argumentTypes, returnType)

  def fieldSignature(fieldType: Type): String = SignatureEncoder.inOnion.fieldSignature(fieldType)
