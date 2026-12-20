package onion.compiler.backend.asm

import org.objectweb.asm.{ClassWriter, Opcodes, Type => AsmType}
import org.objectweb.asm.commons.{GeneratorAdapter, Method => AsmMethod}
import onion.compiler.{BytecodeGenerator, CompiledClass, CompilerConfig, Modifier, TypedAST}
import scala.collection.mutable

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

  private def boxedValueType(tp: TypedAST.Type): AsmType = tp match
    case BasicType.INT | BasicType.BOOLEAN | BasicType.BYTE | BasicType.SHORT | BasicType.CHAR =>
      AsmType.INT_TYPE // sub-int values are ints on the JVM stack, so they share IntBox
    case BasicType.LONG    => AsmType.LONG_TYPE
    case BasicType.DOUBLE  => AsmType.DOUBLE_TYPE
    case BasicType.FLOAT   => AsmType.FLOAT_TYPE
    case _                 => AsmUtil.objectType(AsmUtil.JavaLangObject)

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
    var closureCounter = 0
    val closures = mutable.ArrayBuffer[CompiledClass]()
    val closureCodegen: ClosureCodegen =
      new ClosureCodegen(AsmCodeGeneration.this, config.outputDirectory, () => { closureCounter += 1; closureCounter }, compiled => closures += compiled, sourceFileName(host))
    /** Protected methods of a foreign-package superclass that a closure of this class calls on
     *  the enclosing instance: the closure class is not a subclass, so the JVM refuses the call
     *  (#2910). Each gets a synthetic accessor on the host, emitted with the host's methods. */
    val protectedAccessors = mutable.LinkedHashMap[TypedAST.Method, String]()
    /** The same for protected fields a closure reads or writes (#3218): keyed by the field,
     *  the class the access names, and whether it is a write. */
    val protectedFieldAccessors = mutable.LinkedHashMap[(TypedAST.FieldRef, String, Boolean), String]()
    var lastVisitor: AsmCodeGenerationVisitor = null
    var lastVisitorGen: GeneratorAdapter = null
    var lastVisitorLocals: LocalVarContext = null
    var lastVisitorClass: String = null
  }

  private val genState = new ThreadLocal[ClassGenState]()
  private def state: ClassGenState = genState.get
  private def closureCodegen: ClosureCodegen = state.closureCodegen
  private def generatedClosures: mutable.ArrayBuffer[CompiledClass] = state.closures

  private val bridgeMethodEmitter = new BridgeMethodEmitter(this)

  private def packageOf(className: String): String =
    val i = className.lastIndexOf('.')
    if i < 0 then "" else className.substring(0, i)

  /** The name of the host-class accessor a closure must call for `method` on the enclosing
   *  instance (typed `targetType`), or None when a direct call is legal: the method is not
   *  protected, shares the host's package, or is called on something other than the host. */
  private[asm] def protectedAccessorFor(method: TypedAST.Method, targetType: TypedAST.Type): Option[String] =
    val st = state
    if st == null || !Modifier.isProtected(method.modifier) || Modifier.isStatic(method.modifier) then None
    else targetType match
      case ct: TypedAST.ClassType if ct.name == st.host.name && !method.affiliation.isInterface
          && packageOf(method.affiliation.name) != packageOf(st.host.name) =>
        Some(st.protectedAccessors.getOrElseUpdate(method, "access$" + method.name + "$" + st.protectedAccessors.size))
      case _ => None

  /** The name of the static host-class accessor a closure must call to read (`write = false`)
   *  or write a protected field of a foreign-package superclass, or None when a direct access
   *  is legal. `owner` is the class the access names. An instance field qualifies only when it
   *  is reached through the host instance (`target` is the host type), as for methods.
   *  A read accessor takes the instance (if any) and returns the value; a write accessor takes
   *  the instance (if any) and the value, and returns nothing. */
  private[asm] def protectedFieldAccessorFor(field: TypedAST.FieldRef, owner: String, write: Boolean, target: Option[TypedAST.Type]): Option[String] =
    val st = state
    val isStatic = Modifier.isStatic(field.modifier)
    def throughHost = target.exists {
      case ct: TypedAST.ClassType => ct.name == st.host.name
      case _ => false
    }
    if st == null || !Modifier.isProtected(field.modifier) || st.host.isInterface then None
    else if packageOf(field.affiliation.name) == packageOf(st.host.name) then None
    else if !isStatic && !throughHost then None
    else
      val key = (field, owner, write)
      Some(st.protectedFieldAccessors.getOrElseUpdate(key,
        "access$" + (if write then "set$" else "get$") + field.name + "$" + st.protectedFieldAccessors.size))

  /** The descriptor of the accessor `protectedFieldAccessorFor` names. */
  private[asm] def protectedFieldAccessorDescriptor(field: TypedAST.FieldRef, write: Boolean): String =
    val fieldType = asmType(field.`type`)
    val self = if Modifier.isStatic(field.modifier) then Nil else List(AsmUtil.objectType(state.host.name))
    if write then AsmType.getMethodDescriptor(AsmType.VOID_TYPE, (self :+ fieldType)*)
    else AsmType.getMethodDescriptor(fieldType, self*)

  /** The class whose code (methods and closures) is being generated. */
  private[asm] def currentHostName: String = state.host.name

  private def emitProtectedAccessors(cw: ClassWriter, hostName: String): Unit =
    for ((field, owner, write), accessor) <- state.protectedFieldAccessors do
      val fieldType = asmType(field.`type`)
      val ownerType = AsmUtil.objectType(owner)
      val isStatic = Modifier.isStatic(field.modifier)
      val desc = protectedFieldAccessorDescriptor(field, write)
      val access = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC
      val gen = MethodEmitter.newGenerator(cw, access, accessor, AsmType.getReturnType(desc), AsmType.getArgumentTypes(desc))
      gen.visitCode()
      if !isStatic then gen.loadArg(0)
      if write then
        gen.loadArg(if isStatic then 0 else 1)
        if isStatic then gen.putStatic(ownerType, field.name, fieldType) else gen.putField(ownerType, field.name, fieldType)
      else
        if isStatic then gen.getStatic(ownerType, field.name, fieldType) else gen.getField(ownerType, field.name, fieldType)
      gen.returnValue()
      gen.endMethod()
    for (method, accessor) <- state.protectedAccessors do
      val argTypes = method.arguments.map(asmType)
      val ret = asmType(method.returnType)
      val desc = AsmType.getMethodDescriptor(ret, argTypes*)
      val gen = MethodEmitter.newGenerator(cw, Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, accessor, ret, argTypes)
      gen.visitCode()
      gen.loadThis()
      gen.loadArgs()
      gen.invokeVirtual(AsmUtil.objectType(hostName), new AsmMethod(method.name, desc))
      gen.returnValue()
      gen.endMethod()

  /** The method a `super.f(...)` call must run when the direct superclass `superClass`
   *  fills `method`'s slot with a `?` bridge (`B.f(Int?)` over `A.f(Int)`): that bridge's
   *  target, or None for a plain `invokespecial`. Calling the slot itself would reach the
   *  bridge, which dispatches virtually back into the caller's own override (#2896). */
  private[asm] def superCallTarget(superClass: TypedAST.ClassType, method: TypedAST.Method): Option[TypedAST.Method] =
    bridgeMethodEmitter.superSlotTarget(superClass, method)

  private def generateClassIsolated(classDef: TypedAST.ClassDefinition): (CompiledClass, Seq[CompiledClass]) =
    val st = new ClassGenState(classDef)
    val previous = genState.get
    genState.set(st)
    TermContainsTry.reset()
    CapturedVariableCollector.reset()
    try
      val main = generateClass(classDef)
      (main, st.closures.toSeq)
    finally
      TermContainsTry.reset()
      CapturedVariableCollector.reset()
      if previous == null then genState.remove() else genState.set(previous)

  /** The nested types of this compilation, by the JVM name of the type whose body declares them. */
  @volatile private var nestedTypesByHost: Map[String, Seq[TypedAST.ClassDefinition]] = Map.empty

  private def hostName(nestedName: String): String = nestedName.substring(0, nestedName.lastIndexOf('$'))

  /**
   * The InnerClasses entries of a class: itself and each class enclosing it, outermost first,
   * when it is a nested type, then the types its own body declares. Java reads these to
   * resolve `Outer.Inner`, and reflection for `getSimpleName`/`getDeclaringClass`.
   */
  private def emitInnerClasses(cw: ClassWriter, classDef: ClassDefinition): Unit =
    def entry(nested: ClassDefinition): Unit =
      val internal = AsmUtil.internalName(nested.name)
      var access = Opcodes.ACC_STATIC
      if (nested.modifier & Modifier.NESTED_PUBLIC) != 0 then access |= Opcodes.ACC_PUBLIC
      else if (nested.modifier & Modifier.NESTED_PROTECTED) != 0 then access |= Opcodes.ACC_PROTECTED
      else access |= Opcodes.ACC_PRIVATE
      if nested.isInterface then access |= Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT
      else
        if Modifier.isFinal(nested.modifier) then access |= Opcodes.ACC_FINAL
        if Modifier.isAbstract(nested.modifier) then access |= Opcodes.ACC_ABSTRACT
        if Modifier.isEnum(nested.modifier) then access |= Opcodes.ACC_ENUM
      val host = internal.substring(0, internal.lastIndexOf('$'))
      cw.visitInnerClass(internal, host, internal.substring(host.length + 1), access)
    def enclosing(nested: ClassDefinition): List[ClassDefinition] =
      if !Modifier.isNested(nested.modifier) then Nil
      else
        val hosts = nestedTypesByHost.valuesIterator.flatten.find(_.name == hostName(nested.name)).toList
        hosts.flatMap(enclosing) :+ nested
    enclosing(classDef).foreach(entry)
    nestedTypesByHost.getOrElse(classDef.name, Nil).foreach(entry)

  override def process(classes: Seq[TypedAST.ClassDefinition]): Seq[CompiledClass] =
    nestedTypesByHost = classes.filter(c => Modifier.isNested(c.modifier)).groupBy(c => hostName(c.name))
    // Each class is generated against read-only typed structures and its own state, so
    // classes of one compilation are generated in parallel when there are enough of them
    // to pay for the hand-off; output order is the declaration order either way.
    val results: Seq[(CompiledClass, Seq[CompiledClass])] =
      if classes.length >= 2 && AsmCodeGeneration.parallelClasses then
        val arr = classes.toArray
        // A worker thread does this thread's work, so it uses the Scala stand-ins when
        // this thread is asked to (`StandIns.run`, a per-thread switch).
        val standIns = onion.compiler.StandIns.forced
        def generate(cd: TypedAST.ClassDefinition) =
          if standIns then onion.compiler.StandIns.run(generateClassIsolated(cd)) else generateClassIsolated(cd)
        try
          java.util.Arrays.stream(arr).parallel().map(cd => generate(cd)).toArray.toSeq
            .asInstanceOf[Seq[(CompiledClass, Seq[CompiledClass])]]
        catch
          case e: java.util.concurrent.CompletionException if e.getCause != null => throw e.getCause
      else classes.map(generateClassIsolated)
    results.map(_._1) ++ results.flatMap(_._2)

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
    if classesInOnion != null && !onion.compiler.StandIns.forced then
      CompiledClass(classDef.name, config.outputDirectory, classesInOnion.emitClass(classDef))
    else standInGenerateClass(classDef)

  private def standInGenerateClass(classDef: ClassDefinition): CompiledClass =
    val cw = new RobustClassWriter(ClassWriter.COMPUTE_FRAMES)
    
    // Generate class header
    // If class has no visibility modifiers, default to public
    // An `internal` type is visible in its module only: package-private on the JVM
    val classModifier = if (classDef.modifier & (Modifier.PUBLIC | Modifier.PROTECTED | Modifier.PRIVATE | Modifier.INTERNAL)) == 0 
      then classDef.modifier | Modifier.PUBLIC 
      else classDef.modifier
    
    val access = if classDef.isInterface then
      toAsmModifier(classModifier) | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT
    else if Modifier.isEnum(classDef.modifier) then
      // java.lang.Enum.valueOf insists on the ACC_ENUM class flag
      toAsmModifier(classModifier) | Opcodes.ACC_SUPER | Opcodes.ACC_ENUM
    else
      toAsmModifier(classModifier) | Opcodes.ACC_SUPER
      
    val name = AsmUtil.internalName(classDef.name)
    val superName = if classDef.isInterface then
      "java/lang/Object"
    else if classDef.superClass != null then 
      AsmUtil.internalName(classDef.superClass.name) 
    else 
      "java/lang/Object"
    val interfaces: Array[String] = classDef.interfaces.map(i => AsmUtil.internalName(i.name)).toArray(using TypedAST.stringTag)

    val classSignature =
      if classDef.isInterface then
        // Interfaces have no superclass in a class signature; encode with an
        // implicit java/lang/Object superclass.
        GenericSignatureEncoder.classSignature(classDef.typeParameters, null, classDef.interfaces)
      else
        GenericSignatureEncoder.classSignature(classDef.typeParameters, classDef.superClass, classDef.interfaces)

    cw.visit(Opcodes.V17, access, name, classSignature, superName, interfaces)
    cw.visitSource(sourceFileName(classDef), null)
    emitInnerClasses(cw, classDef)

    // Tag every record with its component names, in declaration order, via a runtime
    // annotation rather than an interface: onion.Json::stringify (and other reflection-
    // based runtime code) needs a reliable way to recognize a record value from a plain
    // Object and read its fields by name, but adding a marker *interface* to every record
    // class made it a second candidate supertype alongside a case-enum record's own sealed
    // interface, so two case records' common-ancestor LUB (`if b { North } else { South }`)
    // became ambiguous and silently fell back to Object instead of the sealed interface
    // (#2072's draft attempt, caught by SampleCompilesSpec). An annotation carries the same
    // information without touching the class's supertype hierarchy at all.
    if classDef.isRecord then
      val annotationVisitor = cw.visitAnnotation("Lonion/OnionRecordMarker;", true)
      val namesVisitor = annotationVisitor.visitArray("value")
      classDef.recordComponents.foreach(_.foreach { case (componentName, _) =>
        namesVisitor.visit(null, componentName)
      })
      namesVisitor.visitEnd()
      annotationVisitor.visitEnd()

    // Generate fields (enum constants carry ACC_ENUM)
    val classIsEnum = Modifier.isEnum(classDef.modifier)
    for field <- classDef.fields do
      var fieldAccess = toAsmModifier(field.modifier)
      // `volatile` is a field's flag only (on a method the same bit means a bridge), and
      // the JVM refuses it together with final
      if Modifier.isVolatile(field.modifier) && !Modifier.isFinal(field.modifier) then
        fieldAccess |= Opcodes.ACC_VOLATILE
      if classIsEnum && Modifier.isStatic(field.modifier) && field.`type`.name == classDef.name then
        fieldAccess |= Opcodes.ACC_ENUM
      val fieldType = asmType(field.`type`)
      val fieldSignature = GenericSignatureEncoder.fieldSignature(field.`type`)
      val constant: AnyRef = field match
        case fd: FieldDefinition if fd.constantValue != null && Modifier.isStatic(field.modifier) => fd.constantValue
        case _ => null
      val fv = cw.visitField(fieldAccess, field.name, fieldType.getDescriptor, fieldSignature, constant)
      OnionSignature.emitField(fv, field.`type`)
      fv.visitEnd()
    
    // Generate constructors (not for interfaces)
    if !classDef.isInterface then
      for ctorRef <- classDef.constructors do
        val ctor = ctorRef.asInstanceOf[ConstructorDefinition]
        if members != null then members.emitConstructor(cw, ctor, name) else codeConstructor(cw, ctor, name)

    // Enum constant initialization arrives as ordinary static-initializer
    // statements from typing (FIELD = new EnumType(name, ordinal, args...))
    val staticInitializers = classDef.staticInitializers
    if staticInitializers.nonEmpty then
      if members != null then members.emitStaticInitializer(cw, name, staticInitializers)
      else codeStaticInitializer(cw, name, staticInitializers)

    // Generate methods. An interface method with a body is a JVM default
    // method: emitted with code and without ACC_ABSTRACT.
    for method <- classDef.methods do
      val methodDef = method.asInstanceOf[MethodDefinition]
      if Modifier.isAbstract(methodDef.modifier) || (classDef.isInterface && methodDef.getBlock == null) then
        if members != null then members.emitAbstractMethod(cw, methodDef) else codeInterfaceMethod(cw, methodDef)
      else if members != null then members.emitMethod(cw, methodDef, name)
      else codeMethod(cw, methodDef, name)

    bridgeMethodEmitter.emitBridges(cw, classDef)
    // After the methods: emitting them is what generates the closures that register accessors
    emitProtectedAccessors(cw, name)

    // Closures generated for this class are nest members so they can reach
    // the host's private members (JEP 181); see ClosureCodegen.visitNestHost
    val internalName = name.replace('.', '/')
    for closure <- generatedClosures do
      val closureInternal = closure.className.replace('.', '/')
      if closureInternal.startsWith(internalName + "$Closure") then
        cw.visitNestMember(closureInternal)

    cw.visitEnd()
    
    // Return compiled class with output directory path from config
    val outputPath = config.outputDirectory
    CompiledClass(classDef.name, outputPath, cw.toByteArray)

  /**
   * The declared parameter names, as the `MethodParameters` attribute, so a class read back from its
   * class file can take a named argument (#2635). Only when the names line up with the descriptor.
   */
  private def emitParameterNames(mv: org.objectweb.asm.MethodVisitor, args: Array[MethodArgument], count: Int): Unit =
    if args != null && args.length == count && count > 0 then args.foreach(a => mv.visitParameter(a.name, 0))

  private def codeConstructor(cw: ClassWriter, ctor: ConstructorDefinition, className: String): Unit =
    val argTypes = ctor.arguments.map(asmType)
    val ctorSignature =
      GenericSignatureEncoder.methodSignature(ctor.typeParameters, ctor.arguments, BasicType.VOID)
    val access = toAsmModifier(ctor.modifier) | (if ctor.isVararg then Opcodes.ACC_VARARGS else 0)
    val gen = MethodEmitter.newGenerator(cw, access, "<init>", AsmType.VOID_TYPE, argTypes, signature = ctorSignature)
    OnionSignature.emitMethod(gen, ctor.arguments, BasicType.VOID)

    // Emit line number for constructor declaration
    if ctor.location != null then
      val label = gen.mark()
      gen.visitLineNumber(ctor.location.line, label)

    val localVars = new LocalVarContext(gen).withParameters(false, argTypes).withBoxedVariables(ctor.frame)

    if ctor.superInitializer != null then
      val superArgTypes = ctor.superInitializer.arguments.map(asmType)
      val superTerms = ctor.superInitializer.terms
      if superTerms.exists(t => t.isInstanceOf[DefaultArgument] || TermContainsTry.contains(t)) then
        // `this` is `uninitializedThis` until this super/self-delegation call
        // completes, and (like visitNewObject's freshly-`new`'d instance) that
        // special verifier type cannot survive being spilled into a local
        // across a try/catch merge. So `this` is not loaded until every
        // argument has been evaluated into a plain local first.
        //
        // An omitted argument (`extends A(b = 7)`, #2659) is a DefaultArgument: it
        // calls the constructor's static default method with the arguments before it,
        // which are already in their locals by then.
        val slots = new Array[Int](superTerms.length)
        var i = 0
        while i < superTerms.length do
          val arg = superTerms(i)
          arg match
            case d: DefaultArgument =>
              val method = d.method
              if (method.modifier & Modifier.STATIC) == 0 then
                throw new IllegalStateException(s"constructor default ${method.name} is not static")
              for j <- 0 until d.index do gen.loadLocal(slots(j))
              val defaultArgTypes = method.arguments.map(asmType)
              val descriptor = AsmType.getMethodDescriptor(asmType(method.returnType), defaultArgTypes*)
              gen.visitMethodInsn(Opcodes.INVOKESTATIC, AsmUtil.internalName(method.affiliation.name), method.name, descriptor, method.affiliation.isInterface)
            case _ =>
              emitExpressionWithContext(gen, arg, className, localVars)
          adaptValueOnStack(gen, arg.`type`, superArgTypes(i))
          val slot = gen.newLocal(superArgTypes(i))
          gen.storeLocal(slot)
          slots(i) = slot
          i += 1
        gen.loadThis()
        for slot <- slots do gen.loadLocal(slot)
      else
        gen.loadThis()
        var i = 0
        while i < ctor.superInitializer.terms.length do
          val arg = ctor.superInitializer.terms(i)
          emitExpressionWithContext(gen, arg, className, localVars)
          adaptValueOnStack(gen, arg.`type`, superArgTypes(i))
          i += 1
      val targetClass =
        if ctor.superInitializer.selfDelegation then AsmUtil.internalName(ctor.classType.name)
        else if ctor.classType.superClass != null then AsmUtil.internalName(ctor.classType.superClass.name)
        else "java/lang/Object"
      gen.invokeConstructor(
        AsmUtil.objectType(targetClass),
        AsmMethod("<init>", AsmType.getMethodDescriptor(AsmType.VOID_TYPE, superArgTypes*))
      )
    else
      gen.loadThis()
      gen.invokeConstructor(AsmUtil.objectType("java/lang/Object"), AsmMethod.getMethod("void <init>()"))

    if ctor.block != null then
      emitStatementsWithContext(gen, ctor.block.statements, className, localVars)
    else
      // Synthetic constructor for records: assign parameters to fields. Record
      // component fields are always added before any body-declared field (see
      // TypingOutlinePass), so they occupy the first `ctor.arguments.length`
      // non-static slots of `fields` in argument order; a field beyond that
      // (e.g. a `var` declared directly in the record body, with no matching
      // constructor argument) has no argument to pull from and is left at its
      // JVM default value instead of indexing past the argument list.
      val classType = ctor.classType.asInstanceOf[ClassDefinition]
      val fields = classType.fields
      var argIndex = 0
      for field <- fields if (field.modifier & Modifier.STATIC) == 0 && argIndex < ctor.arguments.length do
        gen.loadThis()
        gen.loadArg(argIndex)
        gen.putField(AsmUtil.objectType(className), field.name, asmType(field.`type`))
        argIndex += 1
    gen.returnValue()
    gen.endMethod()

  /** values(): build a fresh array of the enum constants. */
  /** The names of an enum's constants (its static final fields of its own type), in declaration order. */
  private def enumConstantNames(classDef: ClassDefinition): Array[String] =
    classDef.fields.filter { field =>
      Modifier.isStatic(field.modifier) && Modifier.isFinal(field.modifier) &&
      field.`type`.name == classDef.name
    }.map(_.name).toArray

  private def emitEnumValues(gen: GeneratorAdapter, className: String, classDef: ClassDefinition): Unit =
    val enumType = AsmUtil.objectType(className)
    val constants = enumConstantNames(classDef)
    gen.push(constants.length)
    gen.newArray(enumType)
    constants.zipWithIndex.foreach { case (name, i) =>
      gen.dup()
      gen.push(i)
      gen.getStatic(enumType, name, enumType)
      gen.arrayStore(enumType)
    }

  /** valueOf(String): delegate to java.lang.Enum.valueOf with the class constant. */
  private def emitEnumValueOf(gen: GeneratorAdapter, className: String): Unit =
    val enumType = AsmUtil.objectType(className)
    gen.push(enumType)
    gen.loadArg(0)
    gen.invokeStatic(
      AsmType.getType(classOf[java.lang.Enum[?]]),
      AsmMethod.getMethod("Enum valueOf(Class, String)")
    )
    gen.checkCast(enumType)

  private def codeStaticInitializer(
    cw: ClassWriter,
    className: String,
    staticInitializers: Array[ActionStatement]
  ): Unit =
    val gen = MethodEmitter.newGenerator(cw, Opcodes.ACC_STATIC, "<clinit>", AsmType.VOID_TYPE, Array.empty)
    val localVars = new LocalVarContext(gen).withParameters(true, Array.empty)
    emitStatementsWithContext(gen, staticInitializers, className, localVars)
    gen.returnValue()
    gen.endMethod()

  private def codeInterfaceMethod(cw: ClassWriter, node: MethodDefinition): Unit =
    // Interface methods are abstract, so no method body
    var access = toAsmModifier(node.modifier) | Opcodes.ACC_ABSTRACT
    if (node.isVararg) access |= Opcodes.ACC_VARARGS
    val argTypes = node.arguments.map(asmType)
    val returnType = asmType(node.returnType)
    val desc = AsmType.getMethodDescriptor(returnType, argTypes*)

    // Convert throws types to internal names
    val exceptions = if (node.throwsTypes.isEmpty) null
                     else node.throwsTypes.map(t => AsmUtil.internalName(t.name))

    val methodSignature =
      GenericSignatureEncoder.methodSignature(node.typeParameters, node.arguments, node.returnType)

    // Just visit the method without any code (abstract method needs visitEnd but no code)
    val mv = cw.visitMethod(access, node.name, desc, methodSignature, exceptions)
    emitParameterNames(mv, node.argumentsWithDefaults, argTypes.length)
    NullabilityMetadata.emitParameters(mv, node.arguments, dictionaryCount(node))
    OnionSignature.emitMethod(mv, node.arguments, node.returnType)
    emitContract(mv, node)
    mv.visitEnd()

  /**
   * How many trailing type-class dictionary parameters a `[T: Trait]` method carries
   * (Rewriting adds one `Trait[T]?` per type parameter and trait, in order). Counted only when
   * the trailing parameters really are those: a default argument's helper method shares the
   * type parameters but not the dictionaries.
   */
  private def dictionaryCount(node: MethodDefinition): Int =
    val tps = node.typeParameters
    val args = node.arguments
    if tps == null || args == null then return 0
    val wanted = tps.toSeq.flatMap(tp => tp.constraints.map(c => (tp.name, c.name)))
    if wanted.isEmpty || wanted.size > args.length then return 0
    def isDictionary(arg: TypedAST.Type, tpName: String, traitName: String): Boolean =
      val inner = arg match
        case n: TypedAST.NullableType => n.innerType
        case other                    => other
      inner match
        case a: TypedAST.AppliedClassType =>
          a.raw.name == traitName && (a.typeArguments.toSeq match
            case Seq(tv: TypedAST.TypeVariableType) => tv.name == tpName
            case _                                  => false)
        case _ => false
    val trailing = args.toSeq.takeRight(wanted.size)
    if trailing.zip(wanted).forall { case (arg, (tp, tr)) => isDictionary(arg, tp, tr) } then wanted.size else 0

  /**
   * `@onion.Contract` on a method with contract clauses (RFC #2557): the clauses as text, so a
   * module compiled later against this class file can read them. Nothing is written when there
   * is no clause that reads back as itself.
   */
  private def emitContract(mv: org.objectweb.asm.MethodVisitor, node: MethodDefinition): Unit =
    if node.contractRequiresText.nonEmpty || node.contractEnsuresText.nonEmpty then
      val av = mv.visitAnnotation("Lonion/Contract;", false)
      def array(name: String, values: Seq[String]): Unit =
        if values.nonEmpty then
          val a = av.visitArray(name)
          values.foreach(a.visit(null, _))
          a.visitEnd()
      array("params", node.argumentsWithDefaults.map(_.name).toSeq)
      array("requires", node.contractRequiresText)
      array("ensures", node.contractEnsuresText)
      av.visitEnd()

  /**
   * Writes the LocalVariableTable, unless `-g:none` asked for a smaller class file.
   *
   * Must run before `endMethod`, which is what calls `visitMaxs`; after that the method is
   * closed and the entries would be dropped on the floor without complaint.
   */
  private def emitLocalVariableTable(
    gen: DebugGeneratorAdapter,
    localVars: LocalVarContext,
    methodStart: org.objectweb.asm.Label
  ): Unit =
    if config.emitDebugInfo then
      val methodEnd = gen.mark()
      // A compiler-made temporary (`symbol#0`) is left out: the JVM's null message would
      // otherwise name it, and it appears nowhere in the source (#3104).
      for entry <- localVars.declaredLocals if !entry.name.startsWith("symbol#") do
        gen.emitLocalVariableEntry(entry.name, entry.descriptor, methodStart, methodEnd, entry.slot)

  private def codeMethod(cw: ClassWriter, node: MethodDefinition, className: String): Unit =
    var access = toAsmModifier(node.modifier)
    if (node.isVararg) access |= Opcodes.ACC_VARARGS
    val argTypes = node.arguments.map(asmType)(using AsmUtil.asmTypeTag)
    val returnType = asmType(node.returnType)
    val exceptions = if (node.throwsTypes.isEmpty) null
                     else node.throwsTypes.map(t => AsmUtil.internalName(t.name))
    val methodSignature =
      GenericSignatureEncoder.methodSignature(node.typeParameters, node.arguments, node.returnType)
    val gen = MethodEmitter.newGenerator(cw, access, node.name, returnType, argTypes, exceptions, methodSignature)
    emitParameterNames(gen, node.argumentsWithDefaults, argTypes.length)
    NullabilityMetadata.emitParameters(gen, node.arguments, dictionaryCount(node))
    OnionSignature.emitMethod(gen, node.arguments, node.returnType)
    emitContract(gen, node)

    // Bounds for every LocalVariableTable entry. Marked before anything else is emitted,
    // so the range covers the whole body. Each slot is allocated fresh (newLocal never
    // reuses one), so whole-method scope cannot describe two variables at once.
    val methodStart = gen.mark()

    // The method's own line covers any code before its first statement. It is recorded
    // after the body, and only when the first statement does not start at the same
    // instruction: two entries there made a failure in that statement say it came from
    // the `def` line (#2800).
    val declarationLine = gen.mark()

    val isStatic = (node.modifier & Modifier.STATIC) != 0
    val localVars = new LocalVarContext(gen)
      // Names first: withParameters records debug entries as it goes, and would have
      // nothing to name them with if the frame arrived afterwards.
      .withNames(node.getFrame)
      .withParameters(isStatic, argTypes)
      .withBoxedVariables(node.getFrame)
    if !isStatic then localVars.withThis(AsmUtil.objectType(className).getDescriptor)

    // TCO: Pre-allocate JVM slots for loop variables before emitting method body
    node.getTcoLoopVars match {
      case Some(loopVars) =>
        if (config.verbose) {
          System.err.println(s"[CodeGen] Pre-allocating ${loopVars.length} TCO loop variable slots for ${node.name}")
        }
        loopVars.foreach { case (loopVarIndex, paramType) =>
          val slot = localVars.allocateSlot(loopVarIndex, asmType(paramType))
          if (config.verbose) {
            System.err.println(s"[CodeGen]   TypedAST index $loopVarIndex -> JVM slot $slot (${paramType.name})")
          }
        }
      case None =>
        // Non-TCO method, no action needed
    }

    // Synthetic getter for records: non-abstract, no block, no args, has return type, and NOT static
    val isSyntheticGetter = node.block == null && !Modifier.isAbstract(node.modifier) &&
                            node.arguments.isEmpty && node.returnType != BasicType.VOID && !isStatic &&
                            !Modifier.isSyntheticRecord(node.modifier) &&
                            !Modifier.isSyntheticInterfaceForward(node.modifier)

    // Check for synthetic record methods (equals, hashCode, toString, copy)
    val isSyntheticRecord = Modifier.isSyntheticRecord(node.modifier)

    // A record's equals/hashCode/toString that a conforms-to interface already
    // supplies as a default method (see TypingOutlinePass.processRecordDeclaration):
    // forwards to that default via INVOKESPECIAL instead of the field-based logic.
    val isSyntheticInterfaceForward = Modifier.isSyntheticInterfaceForward(node.modifier)

    // Synthetic enum helpers: values() and valueOf(String) have no block
    val enumClassDef = node.classType match
      case cd: ClassDefinition if Modifier.isEnum(cd.modifier) => cd
      case _ => null
    val isEnumHelper = node.block == null && isStatic && enumClassDef != null &&
                       (node.name == "values" || node.name == "valueOf")

    if node.block != null then
      TermContainsTry.withKnown(node.mayContainTry) {
        emitStatementsWithContext(gen, node.block.statements, className, localVars)
      }
    else if isEnumHelper then
      val inOnion = RecordMethodEmitter.inOnion
      if node.name == "values" then
        if inOnion != null then inOnion.emitEnumValues(gen, className, enumConstantNames(enumClassDef))
        else emitEnumValues(gen, className, enumClassDef)
      else if inOnion != null then inOnion.emitEnumValueOf(gen, className)
      else emitEnumValueOf(gen, className)
    else if isSyntheticRecord then
      // Generate synthetic record method bytecode
      node.classType match
        case classDef: ClassDefinition if classDef.isRecord =>
          val components = classDef.recordComponents.getOrElse(Array.empty[(String, Type)])
          // A nested record prints under its own name, not `Host$Name`
          def printed = if Modifier.isNested(classDef.modifier) then classDef.name.substring(classDef.name.lastIndexOf('$') + 1) else classDef.name
          val inOnion = RecordMethodEmitter.inOnion
          if inOnion != null then
            val names = components.map(_._1)
            val types = components.map(_._2)
            node.name match
              case "equals"   => inOnion.emitEquals(gen, className, names, types)
              case "hashCode" => inOnion.emitHashCode(gen, className, names, types)
              case "toString" => inOnion.emitToString(gen, className, printed, names, types)
              case "copy"     => inOnion.emitCopy(gen, className, types)
              case _ => // Unknown synthetic record method, no-op
          else node.name match
            case "equals"   => emitRecordEquals(gen, className, components)
            case "hashCode" => emitRecordHashCode(gen, className, components)
            case "toString" => emitRecordToString(gen, className, printed, components)
            case "copy"     => emitRecordCopy(gen, className, components)
            case _ => // Unknown synthetic record method, no-op
        case _ => // Not a record, no-op
    else if isSyntheticInterfaceForward then
      findInterfaceDefaultOwner(node.classType, node.name, node.arguments.length) match
        case Some(owner) => emitInterfaceForward(gen, node, owner, argTypes, returnType)
        case None => // Resolved earlier in TypingOutlinePass; absence here would be a compiler bug
      end match
    else if isSyntheticGetter then
      // Synthetic getter for records: return this.fieldName
      gen.loadThis()
      gen.getField(AsmUtil.objectType(className), node.name, returnType)

    if !isSyntheticGetter && !isSyntheticRecord && !isEnumHelper && !isSyntheticInterfaceForward then
      val needsDefault = node.block == null || !hasReturn(node.block.statements)
      MethodEmitter.ensureReturn(gen, returnType, !needsDefault)
    else
      gen.returnValue()
    if node.location != null && !gen.hasLineNumberAt(declarationLine) then
      gen.visitLineNumber(node.location.line, declarationLine)
    emitLocalVariableTable(gen, localVars, methodStart)
    try gen.endMethod()
    catch
      case e: Throwable =>
        val desc = AsmType.getMethodDescriptor(returnType, argTypes*)
        throw new RuntimeException(s"Bytecode generation failed at $className.${node.name}$desc", e)
    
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

  /**
   * Finds the superinterface that declares a concrete (non-abstract) method
   * of the given name/arity — the target of a `SYNTHETIC_INTERFACE_FORWARD`
   * method (see TypingOutlinePass.processRecordDeclaration). Mirrors the
   * lookup made there when the modifier was assigned, so this should always
   * find a match; `None` only on a compiler bug.
   */
  private def findInterfaceDefaultOwner(classType: TypedAST.ClassType, name: String, arity: Int): Option[TypedAST.ClassType] =
    classType.interfaces.find(_.methods(name).exists(m => !Modifier.isAbstract(m.modifier) && m.arguments.length == arity))

  /**
   * Emits `this.<name>(args...)` as a super call to `owner`'s default method
   * (`INVOKESPECIAL owner.name(desc)` with the interface flag) — the bytecode
   * `Owner.super.name(...)` would produce. A class's own method always wins
   * over an inherited interface default for the same signature, so this
   * class-level method exists solely to redirect back to the interface body
   * instead of reimplementing it.
   */
  private def emitInterfaceForward(
    gen: GeneratorAdapter,
    node: MethodDefinition,
    owner: TypedAST.ClassType,
    argTypes: Array[AsmType],
    returnType: AsmType
  ): Unit =
    val desc = AsmType.getMethodDescriptor(returnType, argTypes*)
    gen.loadThis()
    argTypes.indices.foreach(gen.loadArg)
    gen.visitMethodInsn(Opcodes.INVOKESPECIAL, AsmUtil.internalName(owner.name), node.name, desc, true)

  // =====================================================
  // Synthetic Record Methods: equals, hashCode, toString, copy
  // =====================================================

  /**
   * Generate equals method for record:
   * {{{
   * public boolean equals(Object other) {
   *   if (this == other) return true;
   *   if (other == null) return false;
   *   if (!(other instanceof ThisClass)) return false;
   *   ThisClass that = (ThisClass) other;
   *   return Objects.equals(this.field1, that.field1) && ...;
   * }
   * }}}
   */
  private def emitRecordEquals(gen: GeneratorAdapter, className: String, components: Array[(String, Type)]): Unit =
    val classType = AsmUtil.objectType(className)

    // if (this == other) return true
    gen.loadThis()
    gen.loadArg(0)
    val notSameRef = gen.newLabel()
    gen.ifCmp(AsmUtil.objectType(AsmUtil.JavaLangObject), GeneratorAdapter.NE, notSameRef)
    gen.push(true)
    gen.returnValue()
    gen.mark(notSameRef)

    // if (other == null) return false
    gen.loadArg(0)
    val notNull = gen.newLabel()
    gen.ifNonNull(notNull)
    gen.push(false)
    gen.returnValue()
    gen.mark(notNull)

    // if (!(other instanceof ThisClass)) return false
    gen.loadArg(0)
    gen.instanceOf(classType)
    val isInstance = gen.newLabel()
    gen.ifZCmp(GeneratorAdapter.NE, isInstance)
    gen.push(false)
    gen.returnValue()
    gen.mark(isInstance)

    // ThisClass that = (ThisClass) other
    gen.loadArg(0)
    gen.checkCast(classType)
    val thatLocal = gen.newLocal(classType)
    gen.storeLocal(thatLocal)

    // Compare each field
    for (name, fieldType) <- components do
      val fieldAsmType = asmType(fieldType)
      val fieldMatches = gen.newLabel()

      gen.loadThis()
      gen.getField(classType, name, fieldAsmType)
      gen.loadLocal(thatLocal)
      gen.getField(classType, name, fieldAsmType)

      if fieldType.isBasicType then
        // Primitive comparison
        gen.ifCmp(fieldAsmType, GeneratorAdapter.EQ, fieldMatches)
        gen.push(false)
        gen.returnValue()
        gen.mark(fieldMatches)
      else
        // Objects.equals(a, b)
        gen.invokeStatic(ObjectsType, ObjectsEquals)
        gen.ifZCmp(GeneratorAdapter.NE, fieldMatches)
        gen.push(false)
        gen.returnValue()
        gen.mark(fieldMatches)

    // All fields match
    gen.push(true)

  /**
   * Generate hashCode method for record:
   * {{{
   * public int hashCode() {
   *   int result = 1;
   *   result = 31 * result + Objects.hashCode(field1);
   *   result = 31 * result + field2; // for primitives
   *   ...
   *   return result;
   * }
   * }}}
   */
  private def emitRecordHashCode(gen: GeneratorAdapter, className: String, components: Array[(String, Type)]): Unit =
    val classType = AsmUtil.objectType(className)

    // int result = 1
    gen.push(1)
    val resultLocal = gen.newLocal(AsmType.INT_TYPE)
    gen.storeLocal(resultLocal)

    for (name, fieldType) <- components do
      val fieldAsmType = asmType(fieldType)

      // result = 31 * result + hashCode(field)
      gen.push(31)
      gen.loadLocal(resultLocal)
      gen.math(GeneratorAdapter.MUL, AsmType.INT_TYPE)

      gen.loadThis()
      gen.getField(classType, name, fieldAsmType)

      fieldType match
        case BasicType.INT =>
          // int hash is the value itself
        case BasicType.LONG =>
          // Long.hashCode(value) = (int)(value ^ (value >>> 32))
          gen.dup2()
          gen.push(32)
          gen.visitInsn(Opcodes.LUSHR)
          gen.visitInsn(Opcodes.LXOR)
          gen.cast(AsmType.LONG_TYPE, AsmType.INT_TYPE)
        case BasicType.DOUBLE =>
          // Double.doubleToLongBits then same as long
          gen.invokeStatic(AsmType.getType(classOf[java.lang.Double]), AsmMethod.getMethod("long doubleToLongBits(double)"))
          gen.dup2()
          gen.push(32)
          gen.visitInsn(Opcodes.LUSHR)
          gen.visitInsn(Opcodes.LXOR)
          gen.cast(AsmType.LONG_TYPE, AsmType.INT_TYPE)
        case BasicType.FLOAT =>
          // Float.floatToIntBits
          gen.invokeStatic(AsmType.getType(classOf[java.lang.Float]), AsmMethod.getMethod("int floatToIntBits(float)"))
        case BasicType.BOOLEAN =>
          // Boolean.hashCode(value) = value ? 1231 : 1237
          val trueLabel = gen.newLabel()
          val endLabel = gen.newLabel()
          gen.ifZCmp(GeneratorAdapter.NE, trueLabel)
          gen.push(1237)
          gen.goTo(endLabel)
          gen.mark(trueLabel)
          gen.push(1231)
          gen.mark(endLabel)
        case BasicType.BYTE | BasicType.SHORT | BasicType.CHAR =>
          // Cast to int
          gen.cast(fieldAsmType, AsmType.INT_TYPE)
        case _ =>
          // Objects.hashCode(obj)
          gen.invokeStatic(ObjectsType, ObjectsHashCode)

      gen.math(GeneratorAdapter.ADD, AsmType.INT_TYPE)
      gen.storeLocal(resultLocal)

    gen.loadLocal(resultLocal)

  /**
   * Generate toString method for record:
   * {{{
   * public String toString() {
   *   return "ClassName(field1=" + field1 + ", field2=" + field2 + ")";
   * }
   * }}}
   */
  private def emitRecordToString(gen: GeneratorAdapter, className: String, simpleName: String, components: Array[(String, Type)]): Unit =
    val classType = AsmUtil.objectType(className)
    val shortName = simpleName.split('.').last

    // new StringBuilder("ClassName(")
    gen.newInstance(StringBuilderType)
    gen.dup()
    gen.push(s"$shortName(")
    gen.invokeConstructor(StringBuilderType, StringBuilderInit)

    for i <- components.indices do
      val (name, fieldType) = components(i)
      val fieldAsmType = asmType(fieldType)

      // "fieldName="
      gen.push(s"$name=")
      gen.invokeVirtual(StringBuilderType, StringBuilderAppendString)

      // this.field
      gen.loadThis()
      gen.getField(classType, name, fieldAsmType)

      // append field value
      fieldType match
        case BasicType.INT | BasicType.BYTE | BasicType.SHORT =>
          gen.invokeVirtual(StringBuilderType, StringBuilderAppendInt)
        case BasicType.LONG =>
          gen.invokeVirtual(StringBuilderType, StringBuilderAppendLong)
        case BasicType.DOUBLE =>
          gen.invokeVirtual(StringBuilderType, StringBuilderAppendDouble)
        case BasicType.FLOAT =>
          gen.invokeVirtual(StringBuilderType, StringBuilderAppendFloat)
        case BasicType.BOOLEAN =>
          gen.invokeVirtual(StringBuilderType, StringBuilderAppendBoolean)
        case BasicType.CHAR =>
          gen.invokeVirtual(StringBuilderType, StringBuilderAppendChar)
        case _ =>
          gen.invokeVirtual(StringBuilderType, StringBuilderAppendObject)

      // ", " except for last
      if i < components.length - 1 then
        gen.push(", ")
        gen.invokeVirtual(StringBuilderType, StringBuilderAppendString)

    // ")"
    gen.push(")")
    gen.invokeVirtual(StringBuilderType, StringBuilderAppendString)

    // toString()
    gen.invokeVirtual(StringBuilderType, StringBuilderToString)

  /**
   * Generate copy method for record:
   * {{{
   * public ThisClass copy(T1 arg1, T2 arg2, ...) {
   *   return new ThisClass(arg1, arg2, ...);
   * }
   * }}}
   */
  private def emitRecordCopy(gen: GeneratorAdapter, className: String, components: Array[(String, Type)]): Unit =
    val classType = AsmUtil.objectType(className)
    val argTypes = components.map { case (_, tp) => asmType(tp) }

    // new ThisClass(arg0, arg1, ...)
    gen.newInstance(classType)
    gen.dup()

    for i <- components.indices do
      gen.loadArg(i)

    val ctorDesc = AsmType.getMethodDescriptor(AsmType.VOID_TYPE, argTypes*)
    gen.invokeConstructor(classType, AsmMethod("<init>", ctorDesc))

  // One visitor per (generator, locals): local-variable emission re-enters here mid-body,
  // and a fresh visitor each time threw away its per-method caches (call shapes, the last
  // emitted line) and re-allocated its emitters.
  private def withVisitor(gen: GeneratorAdapter, className: String, localVars: LocalVarContext)(action: AsmCodeGenerationVisitor => Unit): Unit =
    val st = state
    if (st.lastVisitor != null) && (st.lastVisitorGen eq gen) && (st.lastVisitorLocals eq localVars) && (st.lastVisitorClass == className) then
      action(st.lastVisitor)
    else
      // A nested emission (a lambda body, with its own gen) must not evict the enclosing
      // method's visitor: that visitor holds the open loops, and a later `continue` or
      // `break` emitted through a fresh one would find none (#2913). Put it back afterwards.
      val (outer, outerGen, outerLocals, outerClass) = (st.lastVisitor, st.lastVisitorGen, st.lastVisitorLocals, st.lastVisitorClass)
      val v = new AsmCodeGenerationVisitor(gen, className, localVars, this)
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


  /**
   * Assignment to a boxed local (one a closure captures and mutates): the box is created on
   * the first assignment and its `value` field updated afterwards, leaving the assigned value
   * on the stack. `slots` is where the box lives -- the method's own locals, or the closure
   * body's -- while `localVars` is the context the value expression is emitted in.
   */
  private def emitBoxedSet(gen: GeneratorAdapter, set: SetLocal, className: String, localVars: LocalVarContext, slots: LocalVarContext): Unit =
    val boxType = boxAsmType(set.`type`)
    val valueType = boxedValueType(set.`type`)
    slots.slotOf(set.index) match
      case Some(slot) =>
        // Update: load box, compute value, put into box.value.
        // If the value may run its own try/catch, the box reference can't
        // stay on the operand stack across it -- see the boxed-captured-
        // variable branch above for why (issue #745/#669 sibling).
        if TermContainsTry.contains(set.value) then
          emitExpressionWithContext(gen, set.value, className, localVars)
          val valueSlot = gen.newLocal(valueType)
          gen.storeLocal(valueSlot)
          gen.loadLocal(slot)
          gen.loadLocal(valueSlot)
          gen.putField(boxType, "value", valueType)
          gen.loadLocal(valueSlot)
        else
          gen.loadLocal(slot)
          emitExpressionWithContext(gen, set.value, className, localVars)
          if valueType.getSize() == 2 then
            gen.dup2X1()
          else
            gen.dupX1()
          gen.putField(boxType, "value", valueType)
      case None =>
        // Initialize: compute value, create box, store box, return value
        emitExpressionWithContext(gen, set.value, className, localVars)
        val tempSlot = gen.newLocal(valueType)
        gen.storeLocal(tempSlot)
        gen.newInstance(boxType)
        gen.dup()
        gen.loadLocal(tempSlot)
        val ctorDesc = AsmType.getMethodDescriptor(AsmType.VOID_TYPE, valueType)
        gen.invokeConstructor(boxType, AsmMethod("<init>", ctorDesc))
        val slot = slots.allocateSlot(set.index, boxType)
        gen.storeLocal(slot)
        gen.loadLocal(tempSlot) // Return the value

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
    def accessors: java.util.List[MemberAccessor] =
      val all = new java.util.ArrayList[MemberAccessor]()
      for ((field, owner, write), name) <- state.protectedFieldAccessors do all.add(new MemberAccessor(name, null, field, owner, write))
      for (method, name) <- state.protectedAccessors do all.add(new MemberAccessor(name, method, null, null, false))
      all
    def fieldAccessorDescriptor(field: TypedAST.FieldRef, write: Boolean): String = protectedFieldAccessorDescriptor(field, write)
    def closureNames: java.util.List[String] = java.util.Arrays.asList(generatedClosures.map(_.className).toSeq*)
  }
  private val classesInOnion: ClassEmitter = ClassEmitter.create(memberHost)
  // The emitters written in Onion; null where the Scala methods of this class do the work.
  private val localsInOnion: LocalEmitter = LocalEmitter.create(memberHost)
  private val membersInOnion: MemberEmitter = MemberEmitter.create(memberHost)
  private def members: MemberEmitter = if onion.compiler.StandIns.forced then null else membersInOnion

  // Helper methods for visitor pattern
  def emitRefLocal(gen: GeneratorAdapter, ref: RefLocal, localVars: LocalVarContext): Unit =
    if localsInOnion != null && !onion.compiler.StandIns.forced then localsInOnion.emitRefLocal(gen, ref, localVars)
    else standInRefLocal(gen, ref, localVars)

  private def standInRefLocal(gen: GeneratorAdapter, ref: RefLocal, localVars: LocalVarContext): Unit =
    localVars match
      case closureCtx: ClosureLocalVarContext =>
        // Use frameIndex to handle nested closures correctly
        closureCtx.capturedBinding(ref.frame, ref.index) match
          case Some(binding) =>
            gen.loadThis()
            val fieldType = if binding.isBoxed then boxAsmType(binding.tp) else asmType(binding.tp)
            gen.getField(
              AsmUtil.objectType(closureCtx.closureClassName),
              closureCtx.capturedFieldName(binding),
              fieldType
            )
            // If boxed, also get the value from the box
            if binding.isBoxed then
              gen.getField(boxAsmType(binding.tp), "value", boxedValueType(binding.tp))
              // The box stores references as Object; restore the static type
              if !binding.tp.isBasicType then gen.checkCast(asmType(binding.tp))
          case None =>
            // For frame=0 (current closure's own variables/parameters)
            if ref.frame == 0 && closureCtx.isParameter(ref.index) then
              gen.loadArg(ref.index)
            else if ref.frame == 0 && closureCtx.isBoxed(ref.index) then
              // Boxed own local (captured and mutated by a closure nested inside
              // this one): load box, then get value field, mirroring the
              // top-level-method boxed-local path below.
              val boxType = boxAsmType(ref.`type`)
              val slot = closureCtx.slotOf(ref.index).getOrElse(closureCtx.getOrAllocateSlot(ref.index, boxType))
              gen.loadLocal(slot)
              gen.getField(boxType, "value", boxedValueType(ref.`type`))
              if !ref.`type`.isBasicType then gen.checkCast(asmType(ref.`type`))
            else if ref.frame == 0 then
              val slot = closureCtx.slotOf(ref.index).getOrElse(closureCtx.getOrAllocateSlot(ref.index, asmType(ref.`type`)))
              gen.loadLocal(slot)
            else
              throw new IllegalStateException(s"Non-captured variable with frame=${ref.frame}, index=${ref.index} in closure context")
      case _ =>
        if localVars.isParameter(ref.index) then
          gen.loadArg(ref.index)
        else if localVars.isBoxed(ref.index) then
          // Boxed variable: load box, then get value field
          val boxType = boxAsmType(ref.`type`)
          val slot = localVars.slotOf(ref.index).getOrElse(localVars.getOrAllocateSlot(ref.index, boxType))
          gen.loadLocal(slot)
          gen.getField(boxType, "value", boxedValueType(ref.`type`))
          // The box stores references as Object; restore the static type
          if !ref.`type`.isBasicType then gen.checkCast(asmType(ref.`type`))
        else
          val slot = localVars.slotOf(ref.index).getOrElse(localVars.getOrAllocateSlot(ref.index, asmType(ref.`type`)))
          gen.loadLocal(slot)
          
  def emitSetLocal(gen: GeneratorAdapter, set: SetLocal, className: String, localVars: LocalVarContext): Unit =
    if localsInOnion != null && !onion.compiler.StandIns.forced then localsInOnion.emitSetLocal(gen, set, className, localVars)
    else standInSetLocal(gen, set, className, localVars)

  private def standInSetLocal(gen: GeneratorAdapter, set: SetLocal, className: String, localVars: LocalVarContext): Unit =
    localVars match
      case closureCtx: ClosureLocalVarContext =>
        // Use frameIndex to handle nested closures correctly
        closureCtx.capturedBinding(set.frame, set.index) match
          case Some(binding) if binding.isBoxed =>
            // Boxed captured variable: load box, compute value, put value into box.
            // If the value may run its own try/catch, the box reference can't stay
            // on the operand stack across it -- the JVM clears the stack when
            // dispatching to an exception handler, silently discarding the pending
            // box reference on the exceptional path (the boxed-local sibling of the
            // field/array-assignment fix for issue #745/#669).
            val boxType = boxAsmType(binding.tp)
            val valueType = boxedValueType(set.`type`)
            if TermContainsTry.contains(set.value) then
              emitExpressionWithContext(gen, set.value, className, localVars)
              val valueSlot = gen.newLocal(valueType)
              gen.storeLocal(valueSlot)
              gen.loadThis()
              gen.getField(
                AsmUtil.objectType(closureCtx.closureClassName),
                closureCtx.capturedFieldName(binding),
                boxType
              )
              gen.loadLocal(valueSlot)
              gen.putField(boxType, "value", valueType)
              gen.loadLocal(valueSlot)
            else
              gen.loadThis()
              gen.getField(
                AsmUtil.objectType(closureCtx.closureClassName),
                closureCtx.capturedFieldName(binding),
                boxType
              )
              emitExpressionWithContext(gen, set.value, className, localVars)
              if valueType.getSize() == 2 then
                gen.dup2X1()
              else
                gen.dupX1()
              gen.putField(boxType, "value", valueType)
          case Some(binding) =>
            gen.loadThis()
            emitExpressionWithContext(gen, set.value, className, localVars)
            val valueType = asmType(set.`type`)
            if valueType.getSize() == 2 then
              gen.dup2X1()
            else
              gen.dupX1()
            gen.putField(
              AsmUtil.objectType(closureCtx.closureClassName),
              closureCtx.capturedFieldName(binding),
              asmType(binding.tp)
            )
          case None =>
            // For frame=0 (current closure's own variables/parameters)
            if set.frame != 0 then
              throw new IllegalStateException(s"Non-captured variable with frame=${set.frame}, index=${set.index} in closure context")
            // Parameters take precedence over the boxed-own-local path below,
            // mirroring the top-level-method precedence a few lines down
            // (isParameter is checked before isBoxed there too): a closure's
            // own parameter slot already holds the raw argument value (from
            // withParameters), not a box, even when CapturedVariableScanner
            // marks that index boxed -- e.g. a synthetic type-cast-adaptation
            // self-assignment the closure-typing prologue inserts for a
            // generic parameter. Treating that pre-existing slot as an
            // already-allocated box would read/write through a JVM slot that
            // actually holds a plain (unboxed) value.
            if closureCtx.isParameter(set.index) then
              emitExpressionWithContext(gen, set.value, className, localVars)
              val valueType = asmType(set.`type`)
              if valueType.getSize() == 2 then gen.dup2() else gen.dup()
              gen.storeArg(set.index)
            else if closureCtx.isBoxed(set.index) then
              // Boxed own local (captured and mutated by a closure nested inside
              // this one): mirror the top-level-method boxed-local path below --
              // box-reference-then-value ordering, with the try/catch guard for
              // the same operand-stack-clearing reason as issue #745/#669.
              emitBoxedSet(gen, set, className, localVars, closureCtx)
            else
              emitExpressionWithContext(gen, set.value, className, localVars)
              val valueType = asmType(set.`type`)
              if valueType.getSize() == 2 then gen.dup2() else gen.dup()
              val slot = closureCtx.slotOf(set.index).getOrElse(closureCtx.getOrAllocateSlot(set.index, valueType))
              gen.storeLocal(slot)
      case _ =>
        val setValueType = asmType(set.`type`)
        if localVars.isParameter(set.index) then
          emitExpressionWithContext(gen, set.value, className, localVars)
          if setValueType.getSize() == 2 then gen.dup2() else gen.dup()
          gen.storeArg(set.index)
        else if localVars.isBoxed(set.index) then
          emitBoxedSet(gen, set, className, localVars, localVars)
        else
          emitExpressionWithContext(gen, set.value, className, localVars)
          if setValueType.getSize() == 2 then gen.dup2() else gen.dup()
          val slot = localVars.slotOf(set.index).getOrElse(localVars.getOrAllocateSlot(set.index, setValueType))
          gen.storeLocal(slot)

  def emitNewClosure(gen: GeneratorAdapter, closure: NewClosure, className: String, localVars: LocalVarContext): Unit =
    closureCodegen.emitNewClosure(gen, closure, className, localVars)

/**
 * Companion object for static type conversion methods.
 * These are used by both AsmCodeGeneration and other packages (e.g., generics.Erasure).
 */
object AsmCodeGeneration:
  import org.objectweb.asm.commons.{Method => AsmMethod}
  import TypedAST._

  // Immutable JVM descriptors are shared, not parsed for every compiler instance.
  private val ObjectsType: AsmType = AsmType.getType(classOf[java.util.Objects])
  private val ObjectsEquals: AsmMethod = AsmMethod.getMethod("boolean equals(Object, Object)")
  private val ObjectsHashCode: AsmMethod = AsmMethod.getMethod("int hashCode(Object)")
  private val StringBuilderType: AsmType = AsmType.getType(classOf[java.lang.StringBuilder])
  private val StringBuilderAppendString: AsmMethod = AsmMethod.getMethod("StringBuilder append(String)")
  private val StringBuilderAppendObject: AsmMethod = AsmMethod.getMethod("StringBuilder append(Object)")
  private val StringBuilderAppendInt: AsmMethod = AsmMethod.getMethod("StringBuilder append(int)")
  private val StringBuilderAppendLong: AsmMethod = AsmMethod.getMethod("StringBuilder append(long)")
  private val StringBuilderAppendDouble: AsmMethod = AsmMethod.getMethod("StringBuilder append(double)")
  private val StringBuilderAppendFloat: AsmMethod = AsmMethod.getMethod("StringBuilder append(float)")
  private val StringBuilderAppendBoolean: AsmMethod = AsmMethod.getMethod("StringBuilder append(boolean)")
  private val StringBuilderAppendChar: AsmMethod = AsmMethod.getMethod("StringBuilder append(char)")
  private val StringBuilderToString: AsmMethod = AsmMethod.getMethod("String toString()")
  private val StringBuilderInit: AsmMethod = AsmMethod.getMethod("void <init>(String)")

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
