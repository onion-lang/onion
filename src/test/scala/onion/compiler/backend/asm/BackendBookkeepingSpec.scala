package onion.compiler.backend.asm

import onion.compiler.CompilerTestApi.*

import onion.compiler.TypedAST
import org.objectweb.asm.{ClassWriter, Label, Opcodes}
import org.scalatest.funspec.AnyFunSpec

import scala.collection.mutable

class BackendBookkeepingSpec extends AnyFunSpec {
  /** Feeds one random instruction stream to a tracker and writes down every answer it gives. */
  private def trace(seed: Long): String = {
    val rnd = new scala.util.Random(seed)
    val cw = new ClassWriter(0)
    cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "T", null, "java/lang/Object", null)
    val mv = OnionStackTrackers.track(cw.visitMethod(Opcodes.ACC_STATIC, "f", "(IJ)V", null, null), Opcodes.ACC_STATIC, "f", "(IJ)V")
    val labels = Array.fill(6)(new Label)
    val visited = mutable.Set[Int]()
    val out = new StringBuilder
    mv.visitCode()
    for (_ <- 0 until 40) {
      rnd.nextInt(16) match {
        case 0 => mv.visitInsn(Opcodes.ICONST_1)
        case 1 => mv.visitInsn(Opcodes.LCONST_1)
        case 2 => mv.visitInsn(Opcodes.DCONST_0)
        case 3 => mv.visitInsn(Opcodes.POP)
        case 4 => mv.visitInsn(Opcodes.POP2)
        case 5 => mv.visitJumpInsn(Opcodes.GOTO, labels(rnd.nextInt(6)))
        case 6 => mv.visitJumpInsn(Opcodes.IFEQ, labels(rnd.nextInt(6)))
        case 7 | 8 =>
          val i = rnd.nextInt(6)
          if (visited.add(i)) mv.visitLabel(labels(i))
        case 9 => mv.visitTableSwitchInsn(0, 1, labels(rnd.nextInt(6)), Array(labels(rnd.nextInt(6)), labels(rnd.nextInt(6))))
        case 10 => mv.visitLookupSwitchInsn(labels(rnd.nextInt(6)), Array(3), Array(labels(rnd.nextInt(6))))
        case 11 => mv.visitTryCatchBlock(labels(rnd.nextInt(6)), labels(rnd.nextInt(6)), labels(rnd.nextInt(6)), if (rnd.nextBoolean()) null else "java/io/IOException")
        case 12 => mv.visitVarInsn(Opcodes.LLOAD, 1)
        case 13 => mv.visitLdcInsn("s")
        case 14 => mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Math", "abs", "(J)J", false)
        case _ => mv.visitInsn(Opcodes.ATHROW)
      }
      out ++= s"${mv.depth()}:${(0 to 4).map(t => Option(mv.popsDownTo(t)).map(_.mkString(",")).getOrElse("-")).mkString("/")} "
    }
    out.toString
  }

  describe("the operand stack tracker written in Onion") {
    it("is loaded") {
      assert(classOf[org.objectweb.asm.MethodVisitor].isAssignableFrom(classOf[OnionTrackingVisitor]))
    }

    it("tracks random instruction streams deterministically") {
      val traces = (0L until 400L).map { seed =>
        val inOnion = trace(seed)
        val repeated = trace(seed)
        assert(inOnion == repeated, s"for seed $seed")
        inOnion
      }
      // The streams reach both kinds of pop, so the comparison is not of "unknown" alone.
      assert(traces.exists(_.contains(s"${Opcodes.POP2}")) && traces.exists(_.contains(s"${Opcodes.POP},")))
    }
  }

  /** Gives out slots in a random order and writes down every answer the slot table gives. */
  private def slotTrace(seed: Long): String = {
    import org.objectweb.asm.{Type as AsmType}
    val rnd = new scala.util.Random(seed)
    val cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES)
    cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "T", null, "java/lang/Object", null)
    val kinds = Array(AsmType.INT_TYPE, AsmType.LONG_TYPE, AsmType.DOUBLE_TYPE, AsmType.getType("Ljava/lang/String;"))
    val params = Array.fill(rnd.nextInt(4))(kinds(rnd.nextInt(kinds.length)))
    val isStatic = rnd.nextBoolean()
    val gen = MethodEmitter.newGenerator(cw, if (isStatic) Opcodes.ACC_STATIC else 0, "f", AsmType.VOID_TYPE, params)
    val binding = new onion.compiler.ClosureLocalBinding(0, 5, TypedAST.BasicType.INT, false, rnd.nextBoolean())
    val locals =
      if (rnd.nextBoolean()) new OnionClosureLocalVarContext(gen, "T$Closure1", Array(binding, new onion.compiler.ClosureLocalBinding(1, 2, TypedAST.BasicType.INT, true, true)))
      else new OnionLocalVarContext(gen)
    locals.withParameters(isStatic, params)
    if (!isStatic) locals.withThis("LT;")
    val out = new StringBuilder(locals.getClass.getSimpleName.contains("Closure").toString)
    for (_ <- 0 until 30) {
      val i = rnd.nextInt(40) - 2
      val tp = kinds(rnd.nextInt(kinds.length))
      val answer =
        try
          rnd.nextInt(6) match {
            case 0 => if (i >= 0) locals.getOrAllocateSlot(i, tp).toString else "-"
            case 1 => if (i >= 0) locals.allocateSlot(i, tp).toString else "-"
            case 2 => if (i >= 0) { locals.markAsBoxed(i); "boxed" } else "-"
            case 3 => s"${locals.isBoxed(i)}${locals.isParameter(i)}"
            case 4 => locals.slotIndex(i).toString
            case _ => locals match {
              case c: OnionClosureLocalVarContext => s"${Option(c.capturedAt(rnd.nextInt(2), i)).map(b => s"${b.frameIndex}:${b.index}")}/${c.capturedFieldName(1, i)}/${c.closureClassName()}"
              case _ => "plain"
            }
          }
        catch { case e: IllegalStateException => e.getMessage }
      out ++= answer += ' '
    }
    out ++= locals.debugLocalArray().mkString(",")
    out.toString
  }

  describe("the slot table written in Onion") {
    it("is loaded") {
      assert(classOf[OnionLocalVarContext].isAssignableFrom(classOf[OnionClosureLocalVarContext]))
    }

    it("gives out slots deterministically") {
      (0L until 300L).foreach { seed =>
        val slots = slotTrace(seed)
        assert(slotTrace(seed) == slots, s"for seed $seed")
      }
    }
  }

  describe("the class books written in Onion") {
    it("are loaded") {
      // Scala cannot resolve the nested TypedAST$ClassDefinition in Onion's JVM signature.
      val ctor = classOf[OnionClassBook].getConstructor(classOf[TypedAST.ClassDefinition])
      def fresh() = ctor.newInstance(null: Object)
      val book = fresh()
      assert(book.nextClosureId() == 1 && book.nextClosureId() == 2)
      assert(fresh().nextClosureId() == 1)
      assert(book.closures().isEmpty && book.accessors().isEmpty)
    }
  }

  describe("the visitor written in Onion") {
    it("can be constructed") {
      import org.objectweb.asm.{Type as AsmType}
      val cw = new ClassWriter(0)
      cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "T", null, "java/lang/Object", null)
      val gen = MethodEmitter.newGenerator(cw, Opcodes.ACC_STATIC, "f", AsmType.VOID_TYPE, Array.empty)
      val config = onion.compiler.CompilerConfig(Seq("."), null, "UTF-8", "", 10)
      val host = new GenerationVisitorHost(new OnionCodeGeneration(config))
      assert(new OnionCodeVisitor(gen, "T", new OnionLocalVarContext(gen), host) != null)
    }
  }
}
