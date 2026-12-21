package onion.compiler.backend.asm

import org.objectweb.asm.{Type => AsmType}
import onion.compiler.{BytecodeGenerator, CompiledClass, CompilerConfig, TypedAST}

/** Generates the class files of one compilation: every class, then every closure class. */
trait ClassGenerator {
  def generate(classes: Array[TypedAST.ClassDefinition]): Array[CompiledClass]
}

/**
 * ASM-based bytecode generator for the Onion language. The generator is written in Onion
 * (`src/main/onion-late/onion/compiler/backend/asm/OnionCodeGeneration.on`, a late source
 * loaded by name); this class hands it the classes.
 */
class AsmCodeGeneration(config: CompilerConfig) extends BytecodeGenerator:
  private val inOnion: ClassGenerator = AsmCodeGeneration.create(config)

  override def process(classes: Seq[TypedAST.ClassDefinition]): Seq[CompiledClass] =
    inOnion.generate(classes.toArray).toSeq

/**
 * Companion object for static type conversion methods.
 * These are used by both AsmCodeGeneration and other packages (e.g., generics.Erasure).
 */
object AsmCodeGeneration:
  import org.objectweb.asm.commons.{Method => AsmMethod}
  import TypedAST._

  private lazy val generator: java.lang.reflect.Constructor[?] =
    try Class.forName("onion.compiler.backend.asm.OnionCodeGeneration").getConstructor(classOf[CompilerConfig])
    catch { case e: ClassNotFoundException => throw BackendLoader.missing(e) }

  /** The generator written in Onion, for this configuration. */
  def create(config: CompilerConfig): ClassGenerator =
    generator.newInstance(config).asInstanceOf[ClassGenerator]


  /** Parallel class generation; `-Donion.codegen.sequential=true` forces sequential. */
  val parallelClasses: Boolean =
    !java.lang.Boolean.getBoolean("onion.codegen.sequential") && Runtime.getRuntime.availableProcessors > 1

  private[compiler] val LongBoxedType: AsmType = AsmType.getType(classOf[java.lang.Long])
  private[compiler] val DoubleBoxedType: AsmType = AsmType.getType(classOf[java.lang.Double])
  private[compiler] val LongValueOfMethod: AsmMethod = AsmMethod.getMethod("Long valueOf(long)")
  private[compiler] val DoubleValueOfMethod: AsmMethod = AsmMethod.getMethod("Double valueOf(double)")

  def asmType(tp: TypedAST.Type): AsmType = tp match
    case BasicType.VOID    => AsmType.VOID_TYPE
    case BasicType.BOOLEAN => AsmType.BOOLEAN_TYPE
    case BasicType.BYTE    => AsmType.BYTE_TYPE
    case BasicType.SHORT   => AsmType.SHORT_TYPE
    case BasicType.CHAR    => AsmType.CHAR_TYPE
    case BasicType.INT     => AsmType.INT_TYPE
    case BasicType.LONG    => AsmType.LONG_TYPE
    case BasicType.FLOAT   => AsmType.FLOAT_TYPE
    case BasicType.DOUBLE  => AsmType.DOUBLE_TYPE
    case tv: TypeVariableType => asmType(tv.upperBound)
    case ap: AppliedClassType => asmType(ap.raw)
    case w: WildcardType      => asmType(w.upperBound)
    case nt: NullableType     =>
      // NullableType at runtime uses the boxed form for primitives, same type for objects
      nt.innerType match
        case BasicType.VOID    => AsmUtil.objectType(AsmUtil.JavaLangObject)
        case BasicType.BOOLEAN => AsmUtil.objectType("java.lang.Boolean")
        case BasicType.BYTE    => AsmUtil.objectType("java.lang.Byte")
        case BasicType.SHORT   => AsmUtil.objectType("java.lang.Short")
        case BasicType.CHAR    => AsmUtil.objectType("java.lang.Character")
        case BasicType.INT     => AsmUtil.objectType("java.lang.Integer")
        case BasicType.LONG    => AsmUtil.objectType("java.lang.Long")
        case BasicType.FLOAT   => AsmUtil.objectType("java.lang.Float")
        case BasicType.DOUBLE  => AsmUtil.objectType("java.lang.Double")
        case other => asmType(other)
    case ct: ClassType     =>
      val cached = ct.asmTypeCache
      if cached != null then cached.asInstanceOf[AsmType]
      else
        val fresh = AsmUtil.objectType(ct.name)
        ct.asmTypeCache = fresh
        fresh
    case at: ArrayType     =>
      val cached = at.asmTypeCache
      if cached != null then cached.asInstanceOf[AsmType]
      else
        // Build descriptor with correct number of dimensions
        val componentDescriptor = asmType(at.component).getDescriptor
        val fresh = AsmType.getType("[" * at.dimension + componentDescriptor)
        at.asmTypeCache = fresh
        fresh
    case _: NullType       => AsmUtil.objectType(AsmUtil.JavaLangObject)
    case _: BottomType     => AsmType.VOID_TYPE
    case _ =>
      // Defensive fallback: unknown types should not reach codegen, but emitting
      // java.lang.Object keeps the compiler from crashing with an internal error.
      AsmUtil.objectType(AsmUtil.JavaLangObject)

  /**
   * Get the box class name for a given type (for boxed mutable variables)
   */
  def boxClassName(tp: TypedAST.Type): String = tp match
    case BasicType.INT | BasicType.BOOLEAN | BasicType.BYTE | BasicType.SHORT | BasicType.CHAR =>
      "onion/runtime/IntBox"
    case BasicType.LONG    => "onion/runtime/LongBox"
    case BasicType.DOUBLE  => "onion/runtime/DoubleBox"
    case BasicType.FLOAT   => "onion/runtime/FloatBox"
    case _                 => "onion/runtime/ObjectBox"

  def boxAsmType(tp: TypedAST.Type): AsmType =
    AsmType.getObjectType(boxClassName(tp))
