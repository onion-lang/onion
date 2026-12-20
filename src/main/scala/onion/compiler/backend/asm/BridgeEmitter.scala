package onion.compiler.backend.asm

import onion.compiler.TypedAST
import onion.compiler.toolbox.Boxing
import org.objectweb.asm.{ClassWriter, Type => AsmType}
import org.objectweb.asm.commons.GeneratorAdapter

import scala.jdk.CollectionConverters._

/**
 * The bridge methods of a class, as code generation asks the emitter written in Onion
 * for them (`src/main/onion-late/onion/compiler/backend/asm/OnionBridgeMethods.on`, a
 * late source loaded by name). One instance serves one code generation: it remembers
 * what each superclass inherits.
 */
trait BridgeEmitter {
  def emitBridges(cw: ClassWriter, classDef: TypedAST.ClassDefinition): Unit
}

object BridgeEmitter {
  private val implementation: java.lang.reflect.Constructor[?] =
    if (System.getProperty("onion.bridges", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionBridgeMethods").getConstructor()
      catch { case _: ClassNotFoundException => null }

  /**
   * A fresh emitter written in Onion; null in the build step that compiles it, with
   * `-Donion.bridges=scala` and inside `StandIns.run`.
   */
  def create(): BridgeEmitter =
    if (implementation == null || onion.compiler.StandIns.forced) null
    else implementation.newInstance().asInstanceOf[BridgeEmitter]
}

/** What the code generation written in Onion asks of the Scala side. */
object CodegenGlue {
  def asmType(tp: TypedAST.Type): AsmType = AsmCodeGeneration.asmType(tp)
  def objectType(name: String): AsmType = AsmUtil.objectType(name)
  def newGenerator(cw: ClassWriter, access: Int, name: String, returnType: AsmType, argTypes: Array[AsmType]): GeneratorAdapter =
    MethodEmitter.newGenerator(cw, access, name, returnType, argTypes)
  def isSuperType(left: TypedAST.Type, right: TypedAST.Type): Boolean = TypedAST.TypeRules.isSuperType(left, right)
  def applied(raw: TypedAST.ClassType, arguments: java.util.List[TypedAST.Type]): TypedAST.Type =
    TypedAST.AppliedClassType(raw, arguments.asScala.toList)
  def nullable(tp: TypedAST.Type): TypedAST.Type = TypedAST.NullableType.of(tp)
  def internalName(name: String): String = AsmUtil.internalName(name)
  def methodDescriptor(returnType: AsmType, argTypes: Array[AsmType]): String = AsmType.getMethodDescriptor(returnType, argTypes*)
  def ensureReturn(gen: GeneratorAdapter, returnType: AsmType, hasReturn: Boolean): Unit =
    MethodEmitter.ensureReturn(gen, returnType, hasReturn)

  /** The locals of a closure's method: its parameters, what it captured, and which of its own locals live in a box. */
  def closureLocals(gen: GeneratorAdapter, className: String, captured: java.util.List[onion.compiler.ClosureLocalBinding],
                    argTypes: Array[AsmType], frame: onion.compiler.LocalFrame): LocalVarContext =
    new ClosureLocalVarContext(gen, className, captured.asScala.toSeq)
      .withParameters(isStatic = false, argTypes)
      .withBoxedVariables(frame)

  def methodSignature(typeParameters: Array[TypedAST.TypeParameter], arguments: Array[TypedAST.Type], returnType: TypedAST.Type): String =
    GenericSignatureEncoder.methodSignature(typeParameters, arguments, returnType)
  /** Starts a method of the class `cw` writes; `exceptions` and `signature` may be null. */
  def newMethod(cw: ClassWriter, access: Int, name: String, returnType: AsmType, argTypes: Array[AsmType],
                exceptions: Array[String], signature: String): DebugGeneratorAdapter =
    MethodEmitter.newGenerator(cw, access, name, returnType, argTypes, exceptions, signature)
  /** The locals a tail-recursive method loops over, as their indexes; null for any other method. */
  def tcoIndexes(node: TypedAST.MethodDefinition): Array[Int] = node.getTcoLoopVars.map(_.map(_._1).toArray).orNull
  def tcoTypes(node: TypedAST.MethodDefinition): Array[TypedAST.Type] = node.getTcoLoopVars.map(_.map(_._2).toArray).orNull
  /** The locals to describe in a method's LocalVariableTable. */
  def debugLocals(localVars: LocalVarContext): Array[DebugLocal] = localVars.declaredLocals.toArray
  /** A record's components, in order: their names and their types. */
  def recordNames(classDef: TypedAST.ClassDefinition): Array[String] =
    classDef.recordComponents.getOrElse(Array.empty[(String, TypedAST.Type)]).map(_._1)
  def recordTypes(classDef: TypedAST.ClassDefinition): Array[TypedAST.Type] =
    classDef.recordComponents.getOrElse(Array.empty[(String, TypedAST.Type)]).map(_._2)

  /** The slot of a local, or -1 when it has none yet. */
  def slotOf(localVars: LocalVarContext, index: Int): Int = localVars.slotOf(index).getOrElse(-1)
  /** The slot of a local, given one of this type when it has none yet. */
  def slot(localVars: LocalVarContext, index: Int, tp: AsmType): Int =
    localVars.slotOf(index).getOrElse(localVars.getOrAllocateSlot(index, tp))
  /** The variable a closure captured as this local of an enclosing frame; null when it is the closure's own. */
  def captured(closure: ClosureLocalVarContext, frame: Int, index: Int): onion.compiler.ClosureLocalBinding =
    closure.capturedBinding(frame, index).orNull

  /** Says whether the method about to be emitted may contain a `try`; the answer of [[leaveMethod]]'s argument. */
  def enterMethod(mayContainTry: Boolean): AnyRef = TermContainsTry.enter(mayContainTry)
  def leaveMethod(previous: AnyRef): Unit = TermContainsTry.leave(previous)

  /** The class of the box a captured local of this type lives in. */
  def boxAsmType(tp: TypedAST.Type): AsmType = AsmCodeGeneration.boxAsmType(tp)

  /** The label of a loop lookup, or null. */
  def label(found: Option[org.objectweb.asm.Label]): org.objectweb.asm.Label = found.orNull
  /** The depth of a loop lookup, or `absent`. */
  def depth(found: Option[Int], absent: Int): Int = found.getOrElse(absent)

  private def tracker(gen: GeneratorAdapter): OperandStackTracker = gen match {
    case d: DebugGeneratorAdapter => d.stackTracker
    case _ => null
  }

  /** The operand stack's size now, or -1 when it is not known. */
  def stackDepth(gen: GeneratorAdapter): Int = {
    val t = tracker(gen)
    if (t == null) -1 else t.depth
  }

  /** The instructions that drop what is on the operand stack above `loopDepth`; none when either is unknown. */
  def popsDownTo(gen: GeneratorAdapter, loopDepth: Option[Int]): Array[Int] = {
    val t = tracker(gen)
    if (t == null || loopDepth.isEmpty) Array.emptyIntArray
    else t.popsDownTo(loopDepth.get).map(_.toArray).getOrElse(Array.emptyIntArray)
  }

  /** `java.lang.Integer` for `Int`; null for `void`. */
  def boxedClassName(primitive: TypedAST.BasicType): String = Boxing.boxedClassName(primitive).orNull
}
