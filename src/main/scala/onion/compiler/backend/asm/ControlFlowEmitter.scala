package onion.compiler.backend.asm

import onion.compiler.TypedAST.*
import org.objectweb.asm.{Opcodes, Type => AsmType}
import org.objectweb.asm.commons.GeneratorAdapter

final class ControlFlowEmitter(
  gen: GeneratorAdapter,
  loops: LoopContext,
  localVars: LocalVarContext,
  asmType: Type => AsmType,
  visitTerm: Term => Unit,
  visitStatement: ActionStatement => Unit
) {
  // The emitter written in Onion, when this build has it: one for this method. The Scala
  // methods below (`standIn...`) are what runs in a compiler built without it.
  private val inOnion: ControlFlow = ControlFlow.create(gen, loops, localVars, t => visitTerm(t), s => visitStatement(s))

  def emitStatementBlock(node: StatementBlock): Unit =
    if inOnion != null then inOnion.emitStatementBlock(node) else standInEmitStatementBlock(node)

  def emitBreak(node: Break): Unit =
    if inOnion != null then inOnion.emitBreak(node) else standInEmitBreak(node)

  def emitContinue(node: Continue): Unit =
    if inOnion != null then inOnion.emitContinue(node) else standInEmitContinue(node)

  def emitExpressionActionStatement(node: ExpressionActionStatement): Unit =
    if inOnion != null then inOnion.emitExpressionActionStatement(node) else standInEmitExpressionActionStatement(node)

  def emitIfStatement(node: IfStatement): Unit =
    if inOnion != null then inOnion.emitIfStatement(node) else standInEmitIfStatement(node)

  def emitConditionalLoop(node: ConditionalLoop): Unit =
    if inOnion != null then inOnion.emitConditionalLoop(node) else standInEmitConditionalLoop(node)

  def emitReturn(node: Return): Unit =
    if inOnion != null then inOnion.emitReturn(node) else standInEmitReturn(node)

  def emitSynchronized(node: Synchronized): Unit =
    if inOnion != null then inOnion.emitSynchronized(node) else standInEmitSynchronized(node)

  def emitSynchronizedTerm(node: SynchronizedTerm): Unit =
    if inOnion != null then inOnion.emitSynchronizedTerm(node) else standInEmitSynchronizedTerm(node)

  def emitThrow(node: Throw): Unit =
    if inOnion != null then inOnion.emitThrow(node) else standInEmitThrow(node)

  def emitTry(node: Try): Unit =
    if inOnion != null then inOnion.emitTry(node) else standInEmitTry(node)

  // Finally blocks of enclosing try-finally regions, innermost first. A `return`
  // inside a try/catch must run these before actually returning (the JVM does not
  // do it for us); each is emitted inline on the return path.
  private var finallyStack: List[() => Unit] = Nil

  // Marks the argument thunk's emitted bytecode as a "hole" excluded from the
  // enclosing try/catch/synchronized's own handler ranges; see `withFinally`.
  private type HoleMarker = (() => Unit) => Unit

  /** Stores the exception a handler just caught (on the stack) into the catch binding and
    * returns a slot that holds the exception itself. A binding a lambda captures lives in a
    * box, as any captured local does, so the handler boxes the exception first (#2479). */
  private def storeCaughtException(binding: onion.compiler.ClosureLocalBinding): Int =
    val exceptionType = asmType(binding.tp)
    if !localVars.isBoxed(binding.index) then
      val slot = localVars.allocateSlot(binding.index, exceptionType)
      gen.storeLocal(slot)
      slot
    else
      val exceptionSlot = gen.newLocal(exceptionType)
      gen.storeLocal(exceptionSlot)
      val boxType = AsmCodeGeneration.boxAsmType(binding.tp)
      gen.newInstance(boxType)
      gen.dup()
      gen.loadLocal(exceptionSlot)
      gen.invokeConstructor(boxType, org.objectweb.asm.commons.Method("<init>", "(Ljava/lang/Object;)V"))
      gen.storeLocal(localVars.allocateSlot(binding.index, boxType))
      exceptionSlot

  private def runPendingFinallies(): Unit = runFinalliesDownTo(0)

  /** Emit the finally blocks entered since the finally-stack was `depth` deep
    * (innermost first), leaving deeper/outer ones pending. Used by return (depth 0)
    * and by break/continue (down to the target loop's entry depth). Each finally is
    * emitted with only the outer ones pending so a finally that itself exits does
    * not recurse into itself. */
  private def runFinalliesDownTo(depth: Int): Unit =
    val pending = finallyStack
    var remaining = pending
    while remaining.length > depth do
      finallyStack = remaining.tail
      remaining.head()
      remaining = remaining.tail
    finallyStack = pending

  /** Runs `body` with `emitFinally` registered as the innermost pending finally. If a
    * `return`/`break`/`continue` inside `body` runs it early (via `runFinalliesDownTo`),
    * that inline invocation happens while `body` is still being emitted -- i.e. inside
    * whatever bytecode region the caller protects with its own catch/catch-all handlers
    * for this same try/catch/synchronized construct. `emitFinally` receives a `hole`
    * marker it must wrap around the part of its own emission (typically just the user
    * `finally` block, or a monitor release / resource close standing in for one) whose
    * *own* exception must not be handed back to this same construct's handlers --
    * misrouted into a sibling `catch`, or re-run a second time by the normal exception
    * path, instead of propagating past it per JLS 14.20.2. Code emitted outside of
    * `hole` (e.g. a resource close that legitimately should be caught like a body
    * exception, per JLS 14.20.3.1) stays part of the protected region as before. Each
    * NOP-guarded (start, end) hole is collected and returned alongside `body`'s result,
    * for the caller to exclude from its own handler ranges with `catchExcluding`; the
    * trailing NOP guarantees the following span (up to the next hole or to the region's
    * end) is never zero-length, which the JVM rejects as an illegal exception table
    * range. The region's own start must likewise never be immediately followed by a
    * hole with nothing emitted in between -- callers guard that with their own leading
    * NOP (as `markTryRegion` already does). */
  private def withFinally[A](emitFinally: HoleMarker => Unit)(body: => A): (A, List[(org.objectweb.asm.Label, org.objectweb.asm.Label)]) =
    val holes = scala.collection.mutable.ListBuffer.empty[(org.objectweb.asm.Label, org.objectweb.asm.Label)]
    val markHole: HoleMarker = (f: () => Unit) => {
      val holeStart = gen.mark()
      f()
      val holeEnd = gen.mark()
      gen.visitInsn(Opcodes.NOP)
      holes += ((holeStart, holeEnd))
    }
    val guarded: () => Unit = () => emitFinally(markHole)
    finallyStack = guarded :: finallyStack
    val result = try body finally finallyStack = finallyStack.tail
    (result, holes.toList)

  /** `withFinally` where the entire `emitFinally` body is the hole (the common case: a
    * plain `finally` with no resources to close first). */
  private def withWholeFinally[A](emitFinally: () => Unit)(body: => A): (A, List[(org.objectweb.asm.Label, org.objectweb.asm.Label)]) =
    withFinally((hole: HoleMarker) => hole(emitFinally))(body)

  /** Like `gen.catchException(start, end, tp)`, but split around any `holes` (each a
    * (start, end) pair from `withFinally`) so an exception raised while re-running this
    * try/catch's own finally on an early exit is not handed to this same handler. */
  private def catchExcluding(
    start: org.objectweb.asm.Label,
    end: org.objectweb.asm.Label,
    holes: List[(org.objectweb.asm.Label, org.objectweb.asm.Label)],
    tp: AsmType
  ): Unit =
    var cur = start
    for (holeStart, holeEnd) <- holes do
      gen.catchException(cur, holeStart, tp)
      cur = holeEnd
    gen.catchException(cur, end, tp)

  private def standInEmitStatementBlock(node: StatementBlock): Unit =
    for stmt <- node.statements do
      visitStatement(stmt)

  private def tracker: Option[StackTracking] = gen match
    case d: DebugGeneratorAdapter => Option(d.stackTracker)
    case _ => None

  /** The operand stack's size now, or -1 when it is not known. */
  private def stackDepth: Int = tracker.map(_.depth).getOrElse(-1)

  /** A `break`/`continue` inside an operand (`10 + (if c { continue } else { i })`) runs
    * with the enclosing expression's operands still on the stack; the loop's labels
    * expect the stack the loop started with, so drop the rest first (#2932). */
  private def dropOperands(loopDepth: Option[Int]): Unit =
    for
      d <- loopDepth
      t <- tracker
      pops <- Option(t.popsDownTo(d))
    do pops.foreach(op => gen.visitInsn(op))

  private def standInEmitBreak(node: Break): Unit =
    val target = if (node.label != null) loops.endOf(node.label) else loops.currentEnd
    val depth = if (node.label != null) loops.finallyDepthOf(node.label) else loops.currentFinallyDepth
    target match
      case Some(label) =>
        dropOperands(if (node.label != null) loops.stackDepthOf(node.label) else loops.currentStackDepth)
        // Run any finally blocks entered inside the loop before jumping out.
        depth.foreach(runFinalliesDownTo)
        gen.goTo(label)
      case None => throw new RuntimeException("Break statement outside of loop")

  private def standInEmitContinue(node: Continue): Unit =
    val target = if (node.label != null) loops.startOf(node.label) else loops.currentStart
    val depth = if (node.label != null) loops.finallyDepthOf(node.label) else loops.currentFinallyDepth
    target match
      case Some(label) =>
        dropOperands(if (node.label != null) loops.stackDepthOf(node.label) else loops.currentStackDepth)
        depth.foreach(runFinalliesDownTo)
        gen.goTo(label)
      case None => throw new RuntimeException("Continue statement outside of loop")

  private def standInEmitExpressionActionStatement(node: ExpressionActionStatement): Unit =
    node.term match
      case cast: AsInstanceOf if !cast.target.`type`.isBasicType && cast.destination.isBasicType =>
        // The result is discarded, so the cast's only effect would be to unbox
        // a reference to a primitive -- which NPEs when a generic method's
        // erased type-variable return is null (e.g. Map[String,Int].put
        // returning the absent previous value). Emit the underlying reference
        // and pop it (one slot) instead of unboxing.
        visitTerm(cast.target)
        gen.pop()
      case term =>
        visitTerm(term)
        term.`type` match
          // A bottom type reaches here two ways. A wrapped statement
          // (`throw`/`return`/`break`/`continue`) transfers control and leaves
          // nothing on the stack. But a bottom-typed *value* -- an erased
          // generic call whose type argument was inferred as bottom, e.g.
          // `f.call()` on a throw-only closure -- does leave a reference, and
          // skipping the pop there desynchronizes the stackmap (issue #314).
          case t if t.isBottomType =>
            term match
              case _: StatementTerm => ()
              case _ => gen.pop()
          case BasicType.VOID => ()
          case BasicType.LONG | BasicType.DOUBLE => gen.pop2()
          case _ => gen.pop()

  private def standInEmitIfStatement(node: IfStatement): Unit =
    val elseLabel = gen.newLabel()
    val endLabel = gen.newLabel()

    visitTerm(node.condition)
    gen.visitJumpInsn(Opcodes.IFEQ, elseLabel)

    visitStatement(node.thenStatement)
    gen.visitJumpInsn(Opcodes.GOTO, endLabel)

    gen.visitLabel(elseLabel)
    if node.elseStatement != null then
      visitStatement(node.elseStatement)

    gen.visitLabel(endLabel)

  private def standInEmitConditionalLoop(node: ConditionalLoop): Unit =
    if node.isPostTest then
      // do { body } while cond — body first; continue jumps to the check
      val bodyLabel = gen.newLabel()
      val condLabel = gen.newLabel()
      val endLabel = gen.newLabel()
      loops.push(node.label, condLabel, endLabel, finallyStack.length, stackDepth)
      try
        gen.visitLabel(bodyLabel)
        visitStatement(node.stmt)
        gen.visitLabel(condLabel)
        visitTerm(node.condition)
        gen.visitJumpInsn(Opcodes.IFNE, bodyLabel)
        gen.visitLabel(endLabel)
      finally
        loops.pop()
    else if node.update != null then
      // for loop: continue runs the update before re-testing the condition
      val condLabel = gen.newLabel()
      val continueLabel = gen.newLabel()
      val endLabel = gen.newLabel()
      loops.push(node.label, continueLabel, endLabel, finallyStack.length, stackDepth)
      try
        gen.visitLabel(condLabel)
        visitTerm(node.condition)
        gen.visitJumpInsn(Opcodes.IFEQ, endLabel)
        visitStatement(node.stmt)
        gen.visitLabel(continueLabel)
        visitStatement(node.update)
        gen.visitJumpInsn(Opcodes.GOTO, condLabel)
        gen.visitLabel(endLabel)
      finally
        loops.pop()
    else
      val startLabel = gen.newLabel()
      val endLabel = gen.newLabel()
      loops.push(node.label, startLabel, endLabel, finallyStack.length, stackDepth)
      try
        gen.visitLabel(startLabel)
        visitTerm(node.condition)
        gen.visitJumpInsn(Opcodes.IFEQ, endLabel)
        visitStatement(node.stmt)
        gen.visitJumpInsn(Opcodes.GOTO, startLabel)
        gen.visitLabel(endLabel)
      finally
        loops.pop()

  def emitNOP(node: NOP): Unit = ()

  private def standInEmitReturn(node: Return): Unit =
    if node.term != null then
      visitTerm(node.term)
      // A StatementTerm with BottomType has already transferred control on every
      // path (via inner `return`/`throw` nodes). The operand stack is empty after
      // it and emitting `gen.returnValue()` would place a dead `areturn` on an
      // empty stack, which the JVM verifier rejects as "Operand stack underflow".
      // Each inner Return node already runs finallyStack entries on its own path,
      // so there is nothing left to do here.
      node.term match
        case _: StatementTerm if node.term.`type`.isBottomType => return
        case _ =>
    if finallyStack.nonEmpty then
      // Run enclosing finally blocks before returning; stash the result across them.
      val slot = if node.term != null then storeResultIfNeeded(node.term.`type`) else None
      runPendingFinallies()
      slot.foreach(gen.loadLocal)
    gen.returnValue()

  private def storeResultIfNeeded(resultType: Type): Option[Int] =
    if (resultType == BasicType.VOID || resultType.isBottomType) None
    else {
      val slot = gen.newLocal(asmType(resultType))
      gen.storeLocal(slot)
      Some(slot)
    }

  private def emitSynchronizedBlock(lockTerm: Term, resultType: Type)(emitBody: => Unit): Unit =
    // Store lock object in a local variable to avoid re-evaluating the expression
    val lockSlot = gen.newLocal(AsmType.getType(classOf[Object]))
    visitTerm(lockTerm)
    gen.storeLocal(lockSlot)

    gen.loadLocal(lockSlot)
    gen.monitorEnter()

    val tryStart = gen.mark()
    // Guard against a zero-length first segment if `emitBody`'s very first statement
    // is the return/break/continue that runs the finally below (see markTryRegion).
    gen.visitInsn(Opcodes.NOP)
    // Release the monitor on a non-local exit too: a `return`/`break`/`continue`
    // inside the body must run monitorExit, or the monitor leaks (and the codegen
    // throws IllegalMonitorStateException). Same mechanism as try-finally.
    val (_, holes) = withWholeFinally(() => { gen.loadLocal(lockSlot); gen.monitorExit() }) { emitBody }
    val tryEnd = gen.mark()

    val resultSlot = storeResultIfNeeded(resultType)

    // Normal exit: release monitor and restore result (if any)
    gen.loadLocal(lockSlot)
    gen.monitorExit()
    resultSlot.foreach(gen.loadLocal)
    val endLabel = gen.newLabel()
    gen.goTo(endLabel)

    // Exception handler: release monitor and rethrow
    // catchException creates label and registers handler at current position
    catchExcluding(tryStart, tryEnd, holes, AsmType.getType(classOf[Throwable]))
    gen.loadLocal(lockSlot)
    gen.monitorExit()
    gen.throwException()

    gen.visitLabel(endLabel)

  private def standInEmitSynchronized(node: Synchronized): Unit =
    emitSynchronizedBlock(node.term, BasicType.VOID) {
      visitStatement(node.statement)
    }

  private def standInEmitSynchronizedTerm(node: SynchronizedTerm): Unit =
    emitSynchronizedBlock(node.lock, node.`type`) {
      // Evaluate body as an expression (leaves result on stack)
      visitTerm(node.body)
    }

  private def standInEmitThrow(node: Throw): Unit =
    visitTerm(node.term)
    gen.throwException()

  private def standInEmitTry(node: Try): Unit =
    // リソース用のスロットを予約し、いずれも未初期化状態(null)にしておく。実際の
    // 初期化子(initializer)の評価は emitResourceInit で保護領域の内側に遅延する
    // -- 初期化子自体が例外を投げた場合も、この try 文自身の catch/finally や、
    // 既に初期化済みの前のリソースの close() が確実に実行されるようにするため
    // (JLS 14.20.3.1: リソースの初期化も保護領域の一部)。null 初期化しておくこと
    // で、初期化子未実行のスロットも emitCloseResources の ifNull チェックで安全
    // にスキップされる。
    val resourceSlots = new Array[Int](node.resources.length)
    // A resource a lambda captures lives in a box, as any captured local does (#3031). Its
    // binding then maps to the box slot, while `resourceSlots` keeps the resource itself for
    // the close() calls. -1 marks a resource that is not captured.
    val resourceBoxSlots = Array.fill(node.resources.length)(-1)
    for i <- node.resources.indices do
      val (binding, _) = node.resources(i)
      val resourceType = asmType(binding.tp)
      if localVars.isBoxed(binding.index) then
        val slot = gen.newLocal(resourceType)
        resourceSlots(i) = slot
        gen.visitInsn(Opcodes.ACONST_NULL)
        gen.storeLocal(slot)
        val boxType = AsmCodeGeneration.boxAsmType(binding.tp)
        gen.newInstance(boxType)
        gen.dup()
        gen.visitInsn(Opcodes.ACONST_NULL)
        gen.invokeConstructor(boxType, org.objectweb.asm.commons.Method("<init>", "(Ljava/lang/Object;)V"))
        val boxSlot = localVars.allocateSlot(binding.index, boxType)
        gen.storeLocal(boxSlot)
        resourceBoxSlots(i) = boxSlot
      else
        // Use getOrAllocateSlot to register the mapping from typing index to bytecode slot
        // This allows user code in the try block to reference the resource variable
        val slot = localVars.getOrAllocateSlot(binding.index, resourceType)
        resourceSlots(i) = slot
        gen.visitInsn(Opcodes.ACONST_NULL)
        gen.storeLocal(slot)

    // リソースの初期化子を実際に評価してスロットへ格納する。保護領域の内側
    // (markTryRegionWithResourceClose の先頭)で呼び出される。
    def emitResourceInit(): Unit =
      for i <- node.resources.indices do
        val (binding, init) = node.resources(i)
        visitTerm(init)
        gen.storeLocal(resourceSlots(i))
        val boxSlot = resourceBoxSlots(i)
        if boxSlot >= 0 then
          gen.loadLocal(boxSlot)
          gen.loadLocal(resourceSlots(i))
          gen.putField(AsmCodeGeneration.boxAsmType(binding.tp), "value", AsmType.getType(classOf[Object]))

    // リソースを逆順でclose()するコードを生成するヘルパー。
    // `primarySlot` が渡された場合はそのスロットに既に伝播中の例外(primary)が
    // 入っている前提で、close()が投げた例外は Throwable.addSuppressed で primary
    // に付加するだけで primary 自体は変えない(Java の try-with-resources と同じ
    // 挙動)。`primarySlot` が無い場合(通常完了パス)はこのメソッド自身が最初の
    // close失敗を保持し、全リソースを試した後にそれを投げる。
    // いずれの場合も、あるリソースの close() が例外を投げても残りのリソース
    // (より前に宣言されたもの)の close() は必ず試みられる ― 1つ前の実装では
    // close() の例外がループを直接中断させ、それより前に宣言されたリソースが
    // close() されないままリークしていた。
    def emitCloseResources(primarySlot: Int = -1): Unit =
      if node.resources.isEmpty then return
      val throwableType = AsmType.getType(classOf[Throwable])
      val ownsPendingSlot = primarySlot < 0
      val pendingSlot =
        if ownsPendingSlot then
          val s = gen.newLocal(throwableType)
          gen.visitInsn(Opcodes.ACONST_NULL)
          gen.storeLocal(s)
          s
        else primarySlot

      for i <- (node.resources.length - 1) to 0 by -1 do
        val slot = resourceSlots(i)
        // if (resource != null) resource.close()
        val skipClose = gen.newLabel()
        gen.loadLocal(slot)
        gen.ifNull(skipClose)

        val closeStart = gen.mark()
        gen.loadLocal(slot)
        // AutoCloseableのclose()を呼び出し
        gen.invokeInterface(
          AsmType.getType(classOf[AutoCloseable]),
          new org.objectweb.asm.commons.Method("close", "()V")
        )
        val closeEnd = gen.mark()
        val afterClose = gen.newLabel()
        gen.goTo(afterClose)

        // close()が例外を投げても後続(=より前に宣言された)リソースのclose()は続行する
        gen.catchException(closeStart, closeEnd, throwableType)
        val caughtSlot = gen.newLocal(throwableType)
        gen.storeLocal(caughtSlot)
        // A primary handed in is the exception already caught, so it is never null. Storing
        // the close failure into its slot would also widen the slot to Throwable, and the
        // catch body could no longer use `e` at its declared type (VerifyError).
        if ownsPendingSlot then
          val hasPending = gen.newLabel()
          gen.loadLocal(pendingSlot)
          gen.ifNonNull(hasPending)
          gen.loadLocal(caughtSlot)
          gen.storeLocal(pendingSlot)
          gen.goTo(afterClose)
          gen.visitLabel(hasPending)
        gen.loadLocal(pendingSlot)
        gen.loadLocal(caughtSlot)
        gen.invokeVirtual(
          throwableType,
          new org.objectweb.asm.commons.Method("addSuppressed", "(Ljava/lang/Throwable;)V")
        )
        gen.visitLabel(afterClose)

        gen.visitLabel(skipClose)

      if ownsPendingSlot then
        val noPending = gen.newLabel()
        gen.loadLocal(pendingSlot)
        gen.ifNull(noPending)
        gen.loadLocal(pendingSlot)
        gen.throwException()
        gen.visitLabel(noPending)

    // ユーザー定義のfinallyと組み合わせ
    // Java spec: resources are closed before finally block
    def emitFinallyWithResources(primarySlot: Int = -1): Unit =
      emitCloseResources(primarySlot)
      if (node.finallyStatement != null) then visitStatement(node.finallyStatement)

    // Emit the protected region and return its [start, end) labels. A NOP is
    // emitted at the top so the region is never empty: an empty try body would
    // make start == end, which the JVM rejects at class-load time with
    // "Illegal exception table range". The NOP is unreachable-cost (never
    // throws) and keeps the exception table well-formed for empty `try {}`.
    def markTryRegion(): (org.objectweb.asm.Label, org.objectweb.asm.Label) =
      val start = gen.mark()
      gen.visitInsn(Opcodes.NOP)
      visitStatement(node.tryStatement)
      val end = gen.mark()
      (start, end)

    // Like markTryRegion, but additionally attempts the normal-completion resource
    // close *inside* the protected region, so a close() failure there is subject to
    // this try statement's own catch/finally exactly like a body exception would be
    // (JLS 14.20.3.1) instead of silently bypassing them. `closedFlag` is set to 1
    // right before the close attempt so the exception handler(s) below know the
    // resources were already attempted and must not be closed a second time.
    def markTryRegionWithResourceClose(closedFlag: Int): (org.objectweb.asm.Label, org.objectweb.asm.Label) =
      val start = gen.mark()
      gen.visitInsn(Opcodes.NOP)
      emitResourceInit()
      visitStatement(node.tryStatement)
      gen.push(1)
      gen.storeLocal(closedFlag)
      emitCloseResources()
      val end = gen.mark()
      (start, end)

    if (node.resources.isEmpty && node.finallyStatement == null) {
      // Simple try-catch without finally and resources
      val (tryStart, tryEnd) = markTryRegion()

      val endLabel = gen.newLabel()
      gen.goTo(endLabel)

      for i <- node.catchTypes.indices do
        val catchType = node.catchTypes(i)
        val catchStmt = node.catchStatements(i)
        gen.catchException(tryStart, tryEnd, asmType(catchType.tp))
        storeCaughtException(catchType)
        visitStatement(catchStmt)
        gen.goTo(endLabel)

      gen.visitLabel(endLabel)
    } else if (node.catchTypes.length == 0) {
      // Try-finally (with or without resources)
      if (node.resources.isEmpty) {
        val ((tryStart, tryEnd), holes) = withWholeFinally(() => emitFinallyWithResources()) { markTryRegion() }

        // Normal completion: execute finally and jump to end
        emitFinallyWithResources()
        val endLabel = gen.newLabel()
        gen.goTo(endLabel)

        // Exception handler: save exception, execute finally, rethrow
        catchExcluding(tryStart, tryEnd, holes, AsmType.getType(classOf[Throwable]))
        val exSlot = gen.newLocal(AsmType.getType(classOf[Throwable]))
        gen.storeLocal(exSlot)
        emitFinallyWithResources(exSlot)
        gen.loadLocal(exSlot)
        gen.throwException()

        gen.visitLabel(endLabel)
      } else {
        val closedFlag = gen.newLocal(AsmType.INT_TYPE)
        gen.push(0)
        gen.storeLocal(closedFlag)
        // A `return`/`break`/`continue` inside the try body exits early via this
        // finallyStack entry rather than through markTryRegionWithResourceClose's own
        // post-body close, so it must set closedFlag itself before attempting the
        // close -- otherwise a close() failure here lands in the exception handler
        // below with the flag still 0, and the resources get closed a second time.
        // Only the user `finally` block itself (not the resource close) is marked as
        // a hole: a close() failure here must still reach this try's own handler
        // exactly like the normal-completion close path does (JLS 14.20.3.1), but the
        // `finally` block's own throw must not (JLS 14.20.2).
        val ((tryStart, tryEnd), holes) =
          withFinally((hole: HoleMarker) => {
            gen.push(1); gen.storeLocal(closedFlag)
            emitCloseResources()
            if (node.finallyStatement != null) then hole(() => visitStatement(node.finallyStatement))
          }) {
            markTryRegionWithResourceClose(closedFlag)
          }

        // Normal completion: resources were already closed above; just run finally.
        if (node.finallyStatement != null) then visitStatement(node.finallyStatement)
        val endLabel = gen.newLabel()
        gen.goTo(endLabel)

        // Exception handler: covers both a body exception (resources still open,
        // so close them here) and a close() exception from the normal-completion
        // attempt above (resources already closed -- closedFlag guards against
        // closing them a second time).
        catchExcluding(tryStart, tryEnd, holes, AsmType.getType(classOf[Throwable]))
        val exSlot = gen.newLocal(AsmType.getType(classOf[Throwable]))
        gen.storeLocal(exSlot)
        val alreadyClosed = gen.newLabel()
        gen.loadLocal(closedFlag)
        gen.ifZCmp(GeneratorAdapter.NE, alreadyClosed)
        emitCloseResources(exSlot)
        gen.visitLabel(alreadyClosed)
        if (node.finallyStatement != null) then visitStatement(node.finallyStatement)
        gen.loadLocal(exSlot)
        gen.throwException()

        gen.visitLabel(endLabel)
      }
    } else {
      // Try-catch-finally (with or without resources)
      if (node.resources.isEmpty) {
        val ((tryStart, tryEnd), holes) = withWholeFinally(() => emitFinallyWithResources()) { markTryRegion() }

        // Normal completion: execute finally and jump to end
        emitFinallyWithResources()
        val endLabel = gen.newLabel()
        gen.goTo(endLabel)

        // The user finally (resources are already closed before a catch runs).
        def emitCatchFinally(): Unit =
          if (node.finallyStatement != null) then visitStatement(node.finallyStatement)

        // Catch handlers for specific exceptions
        for i <- node.catchTypes.indices do
          val catchType = node.catchTypes(i)
          val catchStmt = node.catchStatements(i)
          catchExcluding(tryStart, tryEnd, holes, asmType(catchType.tp))
          val slot = storeCaughtException(catchType)
          // Close resources before catch block (Java try-with-resources spec). Pass the
          // matched exception's slot as the primary so a close() failure is suppressed
          // onto it (and the catch body still runs) rather than replacing it.
          emitCloseResources(slot)
          // A return inside the catch must also run the user finally. And an exception
          // escaping the catch body itself (a plain throw, not just return) is just as
          // much a completion of this try statement as one from the try body or from a
          // resource close() -- JLS 14.20.2 -- so it must run the user finally too rather
          // than propagate straight past it; the catch body is wrapped in its own
          // protected region for that.
          val catchBodyStart = gen.mark()
          // Guard against a zero-length first segment (see markTryRegion/tryStart above).
          gen.visitInsn(Opcodes.NOP)
          val (_, catchHoles) = withWholeFinally(() => emitCatchFinally()) { visitStatement(catchStmt) }
          val catchBodyEnd = gen.mark()
          // Normal catch completion: execute user finally
          emitCatchFinally()
          gen.goTo(endLabel)

          catchExcluding(catchBodyStart, catchBodyEnd, catchHoles, AsmType.getType(classOf[Throwable]))
          val catchExSlot = gen.newLocal(AsmType.getType(classOf[Throwable]))
          gen.storeLocal(catchExSlot)
          emitCatchFinally()
          gen.loadLocal(catchExSlot)
          gen.throwException()

        // Catch-all handler for uncaught exceptions (finally + rethrow)
        catchExcluding(tryStart, tryEnd, holes, AsmType.getType(classOf[Throwable]))
        val exSlot = gen.newLocal(AsmType.getType(classOf[Throwable]))
        gen.storeLocal(exSlot)
        emitFinallyWithResources(exSlot)
        gen.loadLocal(exSlot)
        gen.throwException()

        gen.visitLabel(endLabel)
      } else {
        val closedFlag = gen.newLocal(AsmType.INT_TYPE)
        gen.push(0)
        gen.storeLocal(closedFlag)
        // See the no-catch resources branch above: a `return`/`break`/`continue`
        // inside the try body exits early through this finallyStack entry, so it
        // must set closedFlag itself before attempting the close. Only the user
        // `finally` block itself is marked as a hole, not the resource close.
        val ((tryStart, tryEnd), holes) =
          withFinally((hole: HoleMarker) => {
            gen.push(1); gen.storeLocal(closedFlag)
            emitCloseResources()
            if (node.finallyStatement != null) then hole(() => visitStatement(node.finallyStatement))
          }) {
            markTryRegionWithResourceClose(closedFlag)
          }

        // Normal completion: resources were already closed above; just run finally.
        if (node.finallyStatement != null) then visitStatement(node.finallyStatement)
        val endLabel = gen.newLabel()
        gen.goTo(endLabel)

        // The user finally (resources are already closed by this point either way).
        def emitCatchFinally(): Unit =
          if (node.finallyStatement != null) then visitStatement(node.finallyStatement)

        // Catch handlers for specific exceptions. tryStart/tryEnd now cover both a
        // body exception (resources still open, so close them here, matched
        // exception as primary) and a close() exception from the normal-completion
        // attempt above (resources already closed -- closedFlag guards against
        // closing them a second time, and the matched exception IS the close failure).
        for i <- node.catchTypes.indices do
          val catchType = node.catchTypes(i)
          val catchStmt = node.catchStatements(i)
          catchExcluding(tryStart, tryEnd, holes, asmType(catchType.tp))
          val slot = storeCaughtException(catchType)
          val alreadyClosed = gen.newLabel()
          gen.loadLocal(closedFlag)
          gen.ifZCmp(GeneratorAdapter.NE, alreadyClosed)
          emitCloseResources(slot)
          gen.visitLabel(alreadyClosed)
          // A return inside the catch must also run the user finally. And an exception
          // escaping the catch body itself (a plain throw, not just return) is just as
          // much a completion of this try statement as one from the try body or from a
          // resource close() -- JLS 14.20.2 -- so it must run the user finally too rather
          // than propagate straight past it; the catch body is wrapped in its own
          // protected region for that.
          val catchBodyStart = gen.mark()
          // Guard against a zero-length first segment (see markTryRegion/tryStart above).
          gen.visitInsn(Opcodes.NOP)
          val (_, catchHoles) = withWholeFinally(() => emitCatchFinally()) { visitStatement(catchStmt) }
          val catchBodyEnd = gen.mark()
          // Normal catch completion: execute user finally
          emitCatchFinally()
          gen.goTo(endLabel)

          catchExcluding(catchBodyStart, catchBodyEnd, catchHoles, AsmType.getType(classOf[Throwable]))
          val catchExSlot = gen.newLocal(AsmType.getType(classOf[Throwable]))
          gen.storeLocal(catchExSlot)
          emitCatchFinally()
          gen.loadLocal(catchExSlot)
          gen.throwException()

        // Catch-all handler for uncaught exceptions (finally + rethrow)
        catchExcluding(tryStart, tryEnd, holes, AsmType.getType(classOf[Throwable]))
        val exSlot = gen.newLocal(AsmType.getType(classOf[Throwable]))
        gen.storeLocal(exSlot)
        val alreadyClosedAll = gen.newLabel()
        gen.loadLocal(closedFlag)
        gen.ifZCmp(GeneratorAdapter.NE, alreadyClosedAll)
        emitCloseResources(exSlot)
        gen.visitLabel(alreadyClosedAll)
        if (node.finallyStatement != null) then visitStatement(node.finallyStatement)
        gen.loadLocal(exSlot)
        gen.throwException()

        gen.visitLabel(endLabel)
      }
    }
}
