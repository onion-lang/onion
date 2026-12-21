package onion.compiler.backend.asm

import org.objectweb.asm.{ClassWriter, Opcodes, Type => AsmType}
import org.objectweb.asm.commons.{GeneratorAdapter, Method => AsmMethod}
import onion.compiler.{BytecodeGenerator, CompiledClass, CompilerConfig, Modifier, TypedAST}
import scala.collection.mutable
import scala.jdk.CollectionConverters.*

/**
 * ASM-based bytecode generator for the Onion language.
 * Generates JVM bytecode from the typed AST.
 */
class AsmCodeGeneration(config: CompilerConfig) extends BytecodeGenerator:
  import TypedAST._
  import AsmCodeGeneration._


  private[compiler] def toAsmModifier(mod: Int): Int =
    var access = 0
    if Modifier.isPublic(mod) then access |= Opcodes.ACC_PUBLIC
    if Modifier.isProtected(mod) then access |= Opcodes.ACC_PROTECTED
    if Modifier.isPrivate(mod) then access |= Opcodes.ACC_PRIVATE
    if Modifier.isStatic(mod) then access |= Opcodes.ACC_STATIC
    if Modifier.isFinal(mod) then access |= Opcodes.ACC_FINAL
    if Modifier.isAbstract(mod) then access |= Opcodes.ACC_ABSTRACT
    if Modifier.isSynchronized(mod) then access |= Opcodes.ACC_SYNCHRONIZED
    if Modifier.isSynthetic(mod) then access |= Opcodes.ACC_SYNTHETIC
    access

  // Delegate to companion object
  def asmType(tp: TypedAST.Type): AsmType = AsmCodeGeneration.asmType(tp)
  def boxClassName(tp: TypedAST.Type): String = AsmCodeGeneration.boxClassName(tp)
  def boxAsmType(tp: TypedAST.Type): AsmType = AsmCodeGeneration.boxAsmType(tp)

  private[compiler] def isReferenceAsmType(tp: AsmType): Boolean =
    tp.getSort == AsmType.OBJECT || tp.getSort == AsmType.ARRAY

  private[compiler] def adaptValueOnStack(gen: GeneratorAdapter, actual: TypedAST.Type, expected: AsmType): Unit =
    actual match
      case bt: BasicType if isReferenceAsmType(expected) =>
        val primitiveType = asmType(bt)
        // long/double are 2-slot types - ASM's valueOf() doesn't handle them correctly
        // Call the static valueOf methods directly instead
        primitiveType.getSort match
          case AsmType.LONG =>
            gen.invokeStatic(
              AsmCodeGeneration.LongBoxedType,
              AsmCodeGeneration.LongValueOfMethod
            )
          case AsmType.DOUBLE =>
            gen.invokeStatic(
              AsmCodeGeneration.DoubleBoxedType,
              AsmCodeGeneration.DoubleValueOfMethod
            )
          case _ =>
            gen.valueOf(primitiveType)
      case _ if !actual.isBasicType && !isReferenceAsmType(expected) =>
        gen.unbox(expected)
      case _ =>
        ()

  /**
   * The mutable state of generating ONE class: its closure counter, the closure classes it
   * produced, the closure emitter bound to them, and the visitor cache. Classes are
   * generated in parallel (see `process`), so this lives in a thread-local slot set for
   * the duration of one `generateClass` -- nested closure generation stays on the same
   * thread. Closure classes are numbered per host class (`Host$Closure1`, ...), which is
   * deterministic regardless of the order classes finish in.
   */
  private final class ClassGenState(val host: TypedAST.ClassDefinition) {
    /** The closures and accessors of this class (`ClassBook`). */
    val book: ClassBook = ClassBooks.book(host)
    val closureCodegen: ClosureCodegen =
      new ClosureCodegen(AsmCodeGeneration.this, config.outputDirectory, () => book.nextClosureId(), compiled => book.addClosure(compiled), sourceFileName(host))
    var lastVisitor: CodeVisitor = null
    var lastVisitorGen: GeneratorAdapter = null
    var lastVisitorLocals: LocalVarContext = null
    var lastVisitorClass: String = null
  }

  private val genState = new ThreadLocal[ClassGenState]()
  private def state: ClassGenState = genState.get
  private def closureCodegen: ClosureCodegen = state.closureCodegen
  private def generatedClosures: Seq[CompiledClass] = state.book.closures.asScala.toSeq

  private val bridgeMethodEmitter = new BridgeMethodEmitter(this)

  /** The name of the host-class accessor a closure must call for `method` on the enclosing
   *  instance (typed `targetType`), or None when a direct call is legal (`ClassBook.methodAccessor`). */
  private[asm] def protectedAccessorFor(method: TypedAST.Method, targetType: TypedAST.Type): Option[String] =
    val st = state
    if st == null then None else Option(st.book.methodAccessor(method, targetType))

  /** The name of the static host-class accessor a closure must call to read (`write = false`)
   *  or write a protected field of a foreign-package superclass, or None when a direct access
   *  is legal (`ClassBook.fieldAccessor`). A read accessor takes the instance (if any) and
   *  returns the value; a write accessor takes the instance (if any) and the value. */
  private[asm] def protectedFieldAccessorFor(field: TypedAST.FieldRef, owner: String, write: Boolean, target: Option[TypedAST.Type]): Option[String] =
    val st = state
    if st == null then None else Option(st.book.fieldAccessor(field, owner, write, target.orNull))

  /** The descriptor of the accessor `protectedFieldAccessorFor` names. */
  private[asm] def protectedFieldAccessorDescriptor(field: TypedAST.FieldRef, write: Boolean): String =
    val fieldType = asmType(field.`type`)
    val self = if Modifier.isStatic(field.modifier) then Nil else List(AsmUtil.objectType(state.host.name))
    if write then AsmType.getMethodDescriptor(AsmType.VOID_TYPE, (self :+ fieldType)*)
    else AsmType.getMethodDescriptor(fieldType, self*)

  /** The class whose code (methods and closures) is being generated. */
  private[asm] def currentHostName: String = state.host.name

  /** The method a `super.f(...)` call must run when the direct superclass `superClass`
   *  fills `method`'s slot with a `?` bridge (`B.f(Int?)` over `A.f(Int)`): that bridge's
   *  target, or None for a plain `invokespecial`. Calling the slot itself would reach the
   *  bridge, which dispatches virtually back into the caller's own override (#2896). */
  private[asm] def superCallTarget(superClass: TypedAST.ClassType, method: TypedAST.Method): Option[TypedAST.Method] =
    None

  private def generateClassIsolated(classDef: TypedAST.ClassDefinition): (CompiledClass, Seq[CompiledClass]) =
    val st = new ClassGenState(classDef)
    val previous = genState.get
    genState.set(st)
    TermContainsTry.reset()
    CapturedVariableCollector.reset()
    try
      val main = generateClass(classDef)
      (main, st.book.closures.asScala.toSeq)
    finally
      TermContainsTry.reset()
      CapturedVariableCollector.reset()
      if previous == null then genState.remove() else genState.set(previous)

  /** The nested types of this compilation, by the JVM name of the type whose body declares them. */
  @volatile private var nestedTypesByHost: Map[String, Seq[TypedAST.ClassDefinition]] = Map.empty

  private def hostName(nestedName: String): String = nestedName.substring(0, nestedName.lastIndexOf('$'))

  override def process(classes: Seq[TypedAST.ClassDefinition]): Seq[CompiledClass] =
    nestedTypesByHost = classes.filter(c => Modifier.isNested(c.modifier)).groupBy(c => hostName(c.name))
    ClassBooks.scheduler.generateAll(classes.toArray, AsmCodeGeneration.parallelClasses, cd => {
      val (main, closures) = generateClassIsolated(cd)
      (main +: closures).toArray
    }).toSeq

  /**
   * The SourceFile attribute. TypingHeaderPass records the unit a class came from, so
   * prefer it: synthesizing `<SimpleName>.on` names a file that need not exist, which
   * misdirects both JVM stack traces and anything reading the attribute back (issue
   * #346). Falls back to the synthesized name for classes with no recorded unit.
   */
  private def sourceFileName(classDef: ClassDefinition): String =
    Option(classDef.getSourceFile).filter(_.nonEmpty).getOrElse {
      val simpleName = classDef.name.split('.').last
      s"$simpleName.on"
    }

  private def generateClass(classDef: ClassDefinition): CompiledClass =
    CompiledClass(classDef.name, config.outputDirectory, classesInOnion.emitClass(classDef))

  /** values(): build a fresh array of the enum constants. */

  private[compiler] def hasReturn(stmts: Array[ActionStatement]): Boolean =
    stmts.exists {
      case _: Return => true
      case ifStmt: IfStatement =>
        ifStmt.elseStatement != null &&
        (ifStmt.thenStatement match {
          case block: StatementBlock => hasReturn(block.statements)
          case _ => false
        }) &&
        (ifStmt.elseStatement match {
          case block: StatementBlock => hasReturn(block.statements)
          case _ => false
        })
      case _ => false
    }

  // =====================================================
  // Synthetic Record Methods: equals, hashCode, toString, copy
  // =====================================================

  // One visitor per (generator, locals): local-variable emission re-enters here mid-body,
  // and a fresh visitor each time threw away its per-method caches (call shapes, the last
  // emitted line) and re-allocated its emitters.
  private def withVisitor(gen: GeneratorAdapter, className: String, localVars: LocalVarContext)(action: CodeVisitor => Unit): Unit =
    val st = state
    if (st.lastVisitor != null) && (st.lastVisitorGen eq gen) && (st.lastVisitorLocals eq localVars) && (st.lastVisitorClass == className) then
      action(st.lastVisitor)
    else
      // A nested emission (a lambda body, with its own gen) must not evict the enclosing
      // method's visitor: that visitor holds the open loops, and a later `continue` or
      // `break` emitted through a fresh one would find none (#2913). Put it back afterwards.
      val (outer, outerGen, outerLocals, outerClass) = (st.lastVisitor, st.lastVisitorGen, st.lastVisitorLocals, st.lastVisitorClass)
      val v = CodeVisitors.inOnion(gen, className, localVars, visitorHost)
      st.lastVisitor = v; st.lastVisitorGen = gen; st.lastVisitorLocals = localVars; st.lastVisitorClass = className
      try action(v)
      finally
        if outer != null then
          st.lastVisitor = outer; st.lastVisitorGen = outerGen; st.lastVisitorLocals = outerLocals; st.lastVisitorClass = outerClass

  private def emitStatementsWithContext(gen: GeneratorAdapter, stmts: Array[ActionStatement], className: String, localVars: LocalVarContext): Unit =
    withVisitor(gen, className, localVars)(visitor => stmts.foreach(visitor.visitStatement))

  private[compiler] def emitStatementWithContext(gen: GeneratorAdapter, stmt: ActionStatement, className: String, localVars: LocalVarContext): Unit =
    emitStatementsWithContext(gen, Array(stmt), className, localVars)
    
  private def emitExpressionWithContext(gen: GeneratorAdapter, expr: Term, className: String, localVars: LocalVarContext): Unit =
    withVisitor(gen, className, localVars)(_.visitTerm(expr))


  /** The accessors and super-call targets the call emitter asks for, in the method `gen` writes. */
  private[asm] def callHost(gen: GeneratorAdapter, localVars: LocalVarContext): CallHost = new CallHost {
    private def inClosure = localVars.isInstanceOf[ClosureLocalVarContext]
    def adapt(actual: TypedAST.Type, expected: AsmType): Unit = adaptValueOnStack(gen, actual, expected)
    def methodAccessor(method: TypedAST.Method, targetType: TypedAST.Type): String =
      if inClosure then protectedAccessorFor(method, targetType).orNull else null
    def fieldAccessor(field: TypedAST.FieldRef, owner: String, write: Boolean, targetType: TypedAST.Type): String =
      if inClosure then protectedFieldAccessorFor(field, owner, write, Option(targetType)).orNull else null
    def fieldAccessorDescriptor(field: TypedAST.FieldRef, write: Boolean): String = protectedFieldAccessorDescriptor(field, write)
    def hostName: String = currentHostName
    def superTarget(superClass: TypedAST.ClassType, method: TypedAST.Method): TypedAST.Method = superCallTarget(superClass, method).orNull
  }

  // What the visitor written in Onion asks of this class.
  private val visitorHost: VisitorHost = new VisitorHost {
    def emitRefLocal(gen: GeneratorAdapter, ref: RefLocal, localVars: LocalVarContext): Unit =
      AsmCodeGeneration.this.emitRefLocal(gen, ref, localVars)
    def emitSetLocal(gen: GeneratorAdapter, set: SetLocal, className: String, localVars: LocalVarContext): Unit =
      AsmCodeGeneration.this.emitSetLocal(gen, set, className, localVars)
    def emitNewClosure(gen: GeneratorAdapter, closure: NewClosure, className: String, localVars: LocalVarContext): Unit =
      AsmCodeGeneration.this.emitNewClosure(gen, closure, className, localVars)
    def emitStatement(gen: GeneratorAdapter, statement: ActionStatement, className: String, localVars: LocalVarContext): Unit =
      emitStatementWithContext(gen, statement, className, localVars)
    def callHost(gen: GeneratorAdapter, localVars: LocalVarContext): CallHost = AsmCodeGeneration.this.callHost(gen, localVars)
  }

  // What the parts written in Onion ask of this class.
  private val memberHost: ClassHost = new ClassHost {
    def emitValue(gen: GeneratorAdapter, value: Term, className: String, localVars: LocalVarContext): Unit =
      emitExpressionWithContext(gen, value, className, localVars)
    def emitStatements(gen: GeneratorAdapter, statements: Array[ActionStatement], className: String, localVars: LocalVarContext): Unit =
      emitStatementsWithContext(gen, statements, className, localVars)
    def adapt(gen: GeneratorAdapter, actual: TypedAST.Type, expected: AsmType): Unit = adaptValueOnStack(gen, actual, expected)
    def access(modifier: Int): Int = toAsmModifier(modifier)
    def hasReturn(statements: Array[ActionStatement]): Boolean = AsmCodeGeneration.this.hasReturn(statements)
    def verbose: Boolean = config.verbose
    def debugInfo: Boolean = config.emitDebugInfo
    def declaredIn(hostName: String): java.util.List[ClassDefinition] =
      java.util.Arrays.asList(nestedTypesByHost.getOrElse(hostName, Nil)*)
    def nestedType(name: String): ClassDefinition = nestedTypesByHost.valuesIterator.flatten.find(_.name == name).orNull
    def emitBridges(cw: ClassWriter, classDef: ClassDefinition): Unit = bridgeMethodEmitter.emitBridges(cw, classDef)
    def accessors: java.util.List[MemberAccessor] = state.book.accessors
    def fieldAccessorDescriptor(field: TypedAST.FieldRef, write: Boolean): String = protectedFieldAccessorDescriptor(field, write)
    def closureNames: java.util.List[String] = java.util.Arrays.asList(generatedClosures.map(_.className).toSeq*)
  }
  private val classesInOnion: ClassEmitter = ClassEmitter.create(memberHost)
  // The emitters written in Onion.
  private val localsInOnion: LocalEmitter = LocalEmitter.create(memberHost)

  // Helper methods for visitor pattern
  def emitRefLocal(gen: GeneratorAdapter, ref: RefLocal, localVars: LocalVarContext): Unit =
    localsInOnion.emitRefLocal(gen, ref, localVars)

  def emitSetLocal(gen: GeneratorAdapter, set: SetLocal, className: String, localVars: LocalVarContext): Unit =
    localsInOnion.emitSetLocal(gen, set, className, localVars)

  def emitNewClosure(gen: GeneratorAdapter, closure: NewClosure, className: String, localVars: LocalVarContext): Unit =
    closureCodegen.emitNewClosure(gen, closure, className, localVars)

/**
 * Companion object for static type conversion methods.
 * These are used by both AsmCodeGeneration and other packages (e.g., generics.Erasure).
 */
object AsmCodeGeneration:
  import org.objectweb.asm.commons.{Method => AsmMethod}
  import TypedAST._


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
