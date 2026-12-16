package onion.compiler.backend.asm

import onion.compiler.TypedAST.Type
import org.objectweb.asm.MethodVisitor

/**
 * Class-retention marker annotations on parameters. An annotation class need not exist:
 * nothing loads it at run time, and [[onion.compiler.environment.AsmRefs]] reads it back by
 * descriptor.
 */
object NullabilityMetadata:
  /**
   * Marked a parameter declared nullable (`T?`). No longer written: the [[OnionSignature]]
   * attribute records every type of a member, parameters included. Still read, so a class
   * file an older compiler wrote keeps its nullable parameters.
   */
  val NullableDescriptor: String = "Lonion/internal/Nullable;"

  /**
   * Marks a type-class dictionary parameter: one of the trailing parameters a `[T: Trait]`
   * method carries, one per (type parameter, trait) in declaration order (#2768). A separate
   * compilation reads the constraint back from it and fills the slot at each call, as it does
   * within one compilation.
   */
  val DictionaryDescriptor: String = "Lonion/internal/Dictionary;"

  def emitParameters(mv: MethodVisitor, arguments: Array[Type], dictionaryCount: Int): Unit =
    if arguments != null && dictionaryCount > 0 then
      mv.visitAnnotableParameterCount(arguments.length, false)
      val firstDictionary = arguments.length - dictionaryCount
      for i <- firstDictionary until arguments.length do
        mv.visitParameterAnnotation(i, DictionaryDescriptor, false).visitEnd()
