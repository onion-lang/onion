package onion.compiler.generics

import onion.compiler.TypedAST
import org.objectweb.asm.{Type as AsmType}

/** The JVM types shared by typing and code generation. AsmUtil.on implements both operations. */
trait TypeErasure:
  def erased(tp: TypedAST.Type): AsmType
  def descriptor(result: TypedAST.Type, args: Array[TypedAST.Type]): String

object Erasure:
  private lazy val types = Class.forName("onion.compiler.backend.asm.AsmUtil")
    .getConstructor().newInstance().asInstanceOf[TypeErasure]

  def asmType(tp: TypedAST.Type): AsmType = types.erased(tp)
  def methodDescriptor(ret: TypedAST.Type, args: Array[TypedAST.Type]): String = types.descriptor(ret, args)
