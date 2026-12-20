package onion.compiler.backend.asm

import onion.compiler.*
import onion.compiler.TypedAST.*
import org.objectweb.asm.{ClassWriter, Opcodes, Type as AsmType}
import org.objectweb.asm.commons.{GeneratorAdapter, Method as AsmMethod}

final class ClosureCodegen(
  asmCodeGen: onion.compiler.backend.asm.AsmCodeGeneration,
  outputDirectory: String,
  nextClosureId: () => Int,
  registerCompiledClass: CompiledClass => Unit,
  sourceFile: String
) {
  private def asmType(tp: TypedAST.Type): AsmType = asmCodeGen.asmType(tp)
  private def boxAsmType(tp: TypedAST.Type): AsmType = asmCodeGen.boxAsmType(tp)

  private def capturedFieldType(capturedVar: ClosureLocalBinding): AsmType =
    if capturedVar.isBoxed then boxAsmType(capturedVar.tp) else asmType(capturedVar.tp)

  // The emitter written in Onion, when this build has it: one for the closures of this class.
  private val inOnion: ClosureEmitter = ClosureEmitter.create(new ClosureHost {
    def nextClosureId(): Int = ClosureCodegen.this.nextClosureId()
    def register(className: String, bytes: Array[Byte]): Unit =
      registerCompiledClass(CompiledClass(className, outputDirectory, bytes))
    def sourceFile: String = ClosureCodegen.this.sourceFile
    def emitRefLocal(gen: GeneratorAdapter, ref: RefLocal, localVars: LocalVarContext): Unit =
      asmCodeGen.emitRefLocal(gen, ref, localVars)
    def emitBody(gen: GeneratorAdapter, body: ActionStatement, className: String, localVars: LocalVarContext): Unit =
      asmCodeGen.emitStatementWithContext(gen, body, className, localVars)
    def hasReturn(body: ActionStatement): Boolean = asmCodeGen.hasReturn(Array(body))
  })

  def emitNewClosure(gen: GeneratorAdapter, closure: NewClosure, className: String, localVars: LocalVarContext): Unit =
    if inOnion != null then inOnion.emitNewClosure(gen, closure, className, localVars)
    else standIn(gen, closure, className, localVars)

  /** The emitter in Scala: what emits closures in a compiler built without the Onion one. */
  private def standIn(gen: GeneratorAdapter, closure: NewClosure, className: String, localVars: LocalVarContext): Unit = {
    val closureClassName = s"${className}$$Closure${nextClosureId()}"
    val interfaceType = closure.`type`

    // Capture outer-scope locals actually referenced by the closure body.
    // (Do not capture the closure's own parameters/locals.)
    val rawCapturedVars = CapturedVariableCollector.collect(closure.block, closure.frame)

    // Correct the isBoxed flags using localVars (which has the correct info from parent scope).
    // `v.frameIndex` is relative to the closure being created; adjusting by one
    // level closer gives its meaning in the CURRENT (enclosing) context. When
    // that adjusted frame is > 0, the variable is not the enclosing closure's
    // own local -- it is itself a variable the enclosing closure captured (and
    // is merely relaying), so its boxed-ness lives in that closure's own
    // capturedBinding table, keyed by (frame, index). `LocalVarContext.isBoxed`
    // only tracks frame-0 locals (via boxedSet), so calling it here for a
    // relayed capture always answered false, silently un-boxing any variable
    // captured through two or more levels of closure nesting -- which then
    // either dropped a nested closure's mutation on the floor or (when paired
    // with a `try`/`catch` RHS) crashed codegen (the same operand-stack-
    // clearing issue as #745/#669, but reached via a different unguarded path).
    val capturedVars = rawCapturedVars.map { v =>
      val adjustedFrame = v.frameIndex - 1
      val isBoxed = localVars match
        case closureCtx: ClosureLocalVarContext if adjustedFrame > 0 =>
          closureCtx.capturedBinding(adjustedFrame, v.index).exists(_.isBoxed)
        case _ =>
          localVars.isBoxed(v.index)
      new ClosureLocalBinding(v.frameIndex, v.index, v.tp, v.isMutable, isBoxed)
    }

    val outerThisType = CapturedVariableCollector.findOuterThis(closure.block)

    val closureBytes = TermContainsTry.withKnown(closure.mayContainTry) {
      generateClosureClass(closureClassName, interfaceType, closure.method, closure.block, closure.frame, capturedVars, outerThisType)
    }
    registerCompiledClass(CompiledClass(closureClassName.replace('/', '.'), outputDirectory, closureBytes))

    val closureType = AsmUtil.objectType(closureClassName)
    gen.newInstance(closureType)
    gen.dup()

    // Pass the enclosing instance first so unqualified instance calls
    // (typed as OuterThis) work inside the closure. In a nested closure the
    // enclosing instance lives in the enclosing closure's own this$0 field.
    for outerType <- outerThisType do
      localVars match
        case closureCtx: ClosureLocalVarContext =>
          gen.loadThis()
          gen.getField(AsmUtil.objectType(closureCtx.closureClassName), "this$0", asmType(outerType))
        case _ =>
          gen.loadThis()

    // When emitting code to capture a variable:
    // - capturedVar.frameIndex is relative to the NEW closure being created
    // - In the CURRENT context (where we're generating code), we need to adjust
    // - frame=1 in new closure means frame=0 in current closure (one level closer)
    for capturedVar <- capturedVars do
      val adjustedFrame = capturedVar.frameIndex - 1
      if capturedVar.isBoxed then
        // For boxed variables, load the box object itself (not the value inside)
        val boxType = boxAsmType(capturedVar.tp)
        localVars match
          case closureCtx: ClosureLocalVarContext =>
            closureCtx.capturedBinding(adjustedFrame, capturedVar.index) match
              case Some(binding) =>
                gen.loadThis()
                gen.getField(
                  AsmUtil.objectType(closureCtx.closureClassName),
                  closureCtx.capturedFieldName(binding),
                  boxType
                )
              case None =>
                val slot = localVars.slotOf(capturedVar.index).getOrElse(
                  throw new IllegalStateException(s"Boxed variable ${capturedVar.index} not found")
                )
                gen.loadLocal(slot)
          case _ =>
            val slot = localVars.slotOf(capturedVar.index).getOrElse(
              throw new IllegalStateException(s"Boxed variable ${capturedVar.index} not found")
            )
            gen.loadLocal(slot)
      else
        val ref = new RefLocal(adjustedFrame, capturedVar.index, capturedVar.tp)
        asmCodeGen.emitRefLocal(gen, ref, localVars)

    val ctorParamTypes = outerThisType.map(asmType).toSeq ++ capturedVars.map(capturedFieldType)
    val ctorDesc = AsmType.getMethodDescriptor(
      AsmType.VOID_TYPE,
      ctorParamTypes.toArray*
    )

    gen.visitMethodInsn(
      Opcodes.INVOKESPECIAL,
      closureClassName,
      "<init>",
      ctorDesc,
      false
    )
  }

  private def generateClosureClass(
    className: String,
    interfaceType: ClassType,
    method: TypedAST.Method,
    block: ActionStatement,
    frame: onion.compiler.LocalFrame,
    capturedVars: Seq[ClosureLocalBinding],
    outerThisType: Option[ClassType]
  ): Array[Byte] = {
    val cw = new RobustClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS)

    cw.visit(
      Opcodes.V17,
      Opcodes.ACC_PUBLIC,
      className,
      null,
      AsmUtil.internalName(AsmUtil.JavaLangObject),
      Array(AsmUtil.internalName(interfaceType.name))
    )

    // The closure's line numbers are lines of its host's source file. Without this
    // attribute the JVM prints `Unknown Source` for its frames, and the runtime error
    // report skips them, naming the line that called the lambda instead (#2804).
    cw.visitSource(sourceFile, null)

    // Join the enclosing class's nest so private members stay accessible
    val nestHostEnd = className.indexOf("$Closure")
    cw.visitNestHost(if (nestHostEnd >= 0) className.substring(0, nestHostEnd) else className)

    for outerType <- outerThisType do
      cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "this$0", asmType(outerType).getDescriptor, null, null)

    for capturedVar <- capturedVars do
      val fieldType = capturedFieldType(capturedVar)
      cw.visitField(
        Opcodes.ACC_PRIVATE,
        s"captured_${capturedVar.frameIndex}_${capturedVar.index}",
        fieldType.getDescriptor,
        null,
        null
      )

    generateClosureConstructor(cw, className, capturedVars, outerThisType)
    generateClosureMethod(cw, className, method, block, frame, capturedVars)
    generateBridgeMethod(cw, className, interfaceType, method)

    cw.visitEnd()
    cw.toByteArray
  }

  // The erased signature the bridge must implement. An inherited SAM (`UnaryOperator`'s
  // `apply`, declared on `Function`) is found on the superinterface (#2844).
  private def findInterfaceMethod(interfaceType: ClassType, name: String, argCount: Int): Option[TypedAST.Method] =
    if interfaceType == null then None
    else
      interfaceType.methods(name).find(_.arguments.length == argCount)
        .orElse(interfaceType.interfaces.iterator.map(findInterfaceMethod(_, name, argCount)).collectFirst { case Some(m) => m })

  private def generateBridgeMethod(
    cw: ClassWriter,
    className: String,
    interfaceType: ClassType,
    implMethod: TypedAST.Method
  ): Unit = {
    val rawMethodOpt = findInterfaceMethod(interfaceType, implMethod.name, implMethod.arguments.length)
    rawMethodOpt match
      case Some(rawMethod) if (rawMethod.modifier & AST.M_STATIC) == 0 =>
        val bridgeArgTypes = rawMethod.arguments.map(asmType)
        val bridgeReturnType = asmType(rawMethod.returnType)
        val implArgTypes = implMethod.arguments.map(asmType)
        val implReturnType = asmType(implMethod.returnType)

        val bridgeDesc = AsmType.getMethodDescriptor(bridgeReturnType, bridgeArgTypes*)
        val implDesc = AsmType.getMethodDescriptor(implReturnType, implArgTypes*)
        if bridgeDesc != implDesc then
          val access = Opcodes.ACC_PUBLIC | Opcodes.ACC_BRIDGE | Opcodes.ACC_SYNTHETIC
          val gen = MethodEmitter.newGenerator(cw, access, implMethod.name, bridgeReturnType, bridgeArgTypes)

          val ownerType = AsmUtil.objectType(className)
          gen.loadThis()
          var i = 0
          while i < bridgeArgTypes.length do
            gen.loadArg(i)
            val desired = implArgTypes(i)
            val provided = bridgeArgTypes(i)
            if desired != provided then
              if asmCodeGen.isReferenceAsmType(provided) && !asmCodeGen.isReferenceAsmType(desired) then
                gen.unbox(desired)
              else if !asmCodeGen.isReferenceAsmType(provided) && asmCodeGen.isReferenceAsmType(desired) then
                gen.valueOf(provided)
              else if asmCodeGen.isReferenceAsmType(desired) then
                gen.checkCast(desired)
              else
                gen.cast(provided, desired)
            i += 1

          gen.invokeVirtual(ownerType, AsmMethod(implMethod.name, implDesc))
          if implReturnType != AsmType.VOID_TYPE &&
            !asmCodeGen.isReferenceAsmType(implReturnType) &&
            asmCodeGen.isReferenceAsmType(bridgeReturnType)
          then
            gen.valueOf(implReturnType)
          gen.returnValue()
          gen.endMethod()
      case _ => ()
  }

  private def generateClosureConstructor(cw: ClassWriter, className: String, capturedVars: Seq[ClosureLocalBinding], outerThisType: Option[ClassType]): Unit = {
    val ctorParamTypes = outerThisType.map(asmType).toSeq ++ capturedVars.map(capturedFieldType)
    val ctorDesc = AsmType.getMethodDescriptor(
      AsmType.VOID_TYPE,
      ctorParamTypes.toArray*
    )

    val mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", ctorDesc, null, null)
    val gen = new GeneratorAdapter(mv, Opcodes.ACC_PUBLIC, "<init>", ctorDesc)

    gen.visitCode()
    gen.loadThis()
    gen.invokeConstructor(AsmUtil.objectType(AsmUtil.JavaLangObject), AsmMethod.getMethod("void <init>()"))

    val paramOffset = if (outerThisType.isDefined) 1 else 0
    for outerType <- outerThisType do
      gen.loadThis()
      gen.loadArg(0)
      gen.putField(AsmUtil.objectType(className), "this$0", asmType(outerType))

    for (capturedVar, paramIndex) <- capturedVars.zipWithIndex do
      gen.loadThis()
      gen.loadArg(paramOffset + paramIndex)
      gen.putField(
        AsmUtil.objectType(className),
        s"captured_${capturedVar.frameIndex}_${capturedVar.index}",
        capturedFieldType(capturedVar)
      )

    gen.returnValue()
    gen.endMethod()
  }

  private def generateClosureMethod(
    cw: ClassWriter,
    className: String,
    method: TypedAST.Method,
    block: ActionStatement,
    frame: onion.compiler.LocalFrame,
    capturedVars: Seq[ClosureLocalBinding]
  ): Unit = {
    val argTypes = method.arguments.map(asmType)
    val returnType = asmType(method.returnType)

    val gen = MethodEmitter.newGenerator(
      cw,
      Opcodes.ACC_PUBLIC,
      method.name,
      returnType,
      argTypes
    )

    val closureLocalVars = new ClosureLocalVarContext(gen, className, capturedVars)
      .withParameters(isStatic = false, argTypes)
      .withBoxedVariables(frame)

    asmCodeGen.emitStatementWithContext(gen, block, className, closureLocalVars)

    val needsDefault = method.returnType != BasicType.VOID && !asmCodeGen.hasReturn(Array(block))
    MethodEmitter.ensureReturn(gen, returnType, !needsDefault)
    gen.endMethod()
  }
}
