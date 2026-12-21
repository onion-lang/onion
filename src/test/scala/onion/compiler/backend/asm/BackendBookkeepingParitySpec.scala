package onion.compiler.backend.asm

import onion.compiler.{ClassTable, StandIns, TypedAST}
import org.objectweb.asm.{ClassWriter, Label, MethodVisitor, Opcodes}
import org.scalatest.funspec.AnyFunSpec

import scala.collection.mutable

/**
 * The parts of code generation's bookkeeping written in Onion (late sources) answer exactly
 * as their Scala stand-ins. Code generation itself is compared class file by class file under
 * `-Donion.standins=check`; this spec drives each part directly, with inputs no program
 * produces (malformed attribute text, odd stack shapes).
 */
class BackendBookkeepingParitySpec extends AnyFunSpec {
  private val table = new ClassTable("")
  private val root = table.loadRequired("java.lang.Object")
  private val variables = Map(
    "T" -> new TypedAST.TypeVariableType("T", root, TypedAST.Nullability.Nullable),
    "U" -> new TypedAST.TypeVariableType("U", root))

  /** A resolver that writes down every question asked of it, so the order of lookups is compared too. */
  private final class LoggingResolver extends SignatureResolver {
    val log = mutable.ArrayBuffer[String]()
    def loadClass(name: String): TypedAST.ClassType = { log += s"class $name"; table.loadOrNull(name) }
    def typeVariable(name: String): TypedAST.TypeVariableType = { log += s"var $name"; variables.getOrElse(name, null) }
    def array(component: TypedAST.Type, dimension: Int): TypedAST.Type = { log += s"array ${component.name} $dimension"; table.loadArray(component, dimension) }
    def root: TypedAST.ClassType = { log += "root"; BackendBookkeepingParitySpec.this.root }
  }

  private def shown(t: TypedAST.Type): String = t match {
    case null => "null"
    case w: TypedAST.WildcardType => s"wild(${shown(w.upperBound)},${w.lowerBound.map(shown).getOrElse("-")})"
    case tv: TypedAST.TypeVariableType => s"${tv.name}/${tv.nullability}"
    case n: TypedAST.NullableType => s"?${shown(n.innerType)}"
    case a: TypedAST.AppliedClassType => s"${a.raw.name}<${a.typeArguments.map(shown).mkString(",")}>"
    case other => other.name
  }

  private def readBoth[A](read: SignatureResolver => A, show: A => String): (String, String) = {
    val inOnion = new LoggingResolver
    val inScala = new LoggingResolver
    val a = show(read(inOnion))
    val b = StandIns.run(show(read(inScala)))
    (a + " " + inOnion.log.mkString(";"), b + " " + inScala.log.mkString(";"))
  }

  private val samples = Seq(
    "1:(Ljava/lang/String;)?Ljava/lang/String;" -> "(Ljava/lang/String;)Ljava/lang/String;",
    "1:()Ljava/util/List<?Ljava/lang/String;>;" -> "()Ljava/util/List;",
    "1:(Ljava/util/List<TT;>;)?TT;" -> "(Ljava/util/List;)Ljava/lang/Object;",
    "1:(?Ljava/lang/String;)?I" -> "(Ljava/lang/String;)Ljava/lang/Integer;",
    "1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;" -> "(Ljava/util/List;I)Ljava/util/Map;",
    "1:()Ljava/util/Map<*+Ljava/lang/Number;>;" -> "()Ljava/util/Map;",
    "1:()Ljava/util/List<-!TT;>;" -> "()Ljava/util/List;",
    "1:(?[[?I)V" -> "([[Ljava/lang/Integer;)V",
    "1:()N" -> "()V",
    "1:?Ljava/lang/String;" -> "Ljava/lang/String;",
    "1:?[[?I" -> "[[Ljava/lang/Integer;",
    "1:?TT;" -> "Ljava/lang/Object;",
    "1:!TU;" -> "Ljava/lang/Object;",
    "1:Ljava/util/List<La/Missing;Ljava/lang/String;TZ;>;" -> "Ljava/util/List;",
    "1:(La/Missing;TZ;)V" -> "(La/Missing;)V",
    "2:?Ljava/lang/String;" -> "Ljava/lang/String;",
    "1:?V" -> "V", "1:?N" -> "V", "1:??I" -> "I", ":I" -> "I", "1234567890:I" -> "I", "x:I" -> "I",
    "1:" -> "", "1:(" -> "()V", "1:L;" -> "", "1:Ljava/util/List<>;" -> "", "1:TT" -> "", "1:IV" -> "I"
  )

  /** Every sample, every prefix of it, and every one-character change to it. */
  private val texts: Seq[(String, String)] = samples.flatMap { case (text, desc) =>
    val prefixes = (0 to text.length).map(n => text.substring(0, n) -> desc)
    val changed = for { i <- text.indices; c <- "?!N[L;<>*+-T()VI" } yield (text.substring(0, i) + c + text.substring(i + 1)) -> desc
    prefixes ++ changed
  }.distinct :+ (null.asInstanceOf[String] -> "V")

  describe("the OnionSignature reader written in Onion") {
    it("is loaded") {
      assert(SignatureReader.inOnion != null)
    }

    it("reads a method's types as the Scala reader does") {
      texts.foreach { case (text, desc) =>
        val (a, b) = readBoth(r => OnionSignature.readMethod(text, desc, r), (o: Option[(Array[TypedAST.Type], TypedAST.Type)]) =>
          o.map { case (args, ret) => args.map(shown).mkString("(", ",", ")") + shown(ret) }.toString)
        assert(a == b, s"for $text")
      }
    }

    it("reads a field's type as the Scala reader does") {
      texts.foreach { case (text, desc) =>
        val (a, b) = readBoth(r => OnionSignature.readField(text, desc, r), (o: Option[TypedAST.Type]) => o.map(shown).toString)
        assert(a == b, s"for $text")
      }
    }

    it("takes the member's types from a well-formed text") {
      val read = OnionSignature.readMethod("1:(?Ljava/lang/String;)?I", "(Ljava/lang/String;)Ljava/lang/Integer;", new LoggingResolver)
      assert(read.map { case (args, ret) => args.map(shown).mkString(",") + ":" + shown(ret) } == Some("?java.lang.String:?int"))
    }
  }

  /** Feeds one random instruction stream to a tracker and writes down every answer it gives. */
  private def trace(seed: Long): String = {
    val rnd = new scala.util.Random(seed)
    val cw = new ClassWriter(0)
    cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "T", null, "java/lang/Object", null)
    val mv = StackTrackers.track(cw.visitMethod(Opcodes.ACC_STATIC, "f", "(IJ)V", null, null), Opcodes.ACC_STATIC, "f", "(IJ)V")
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
        case 9 => mv.visitTableSwitchInsn(0, 1, labels(rnd.nextInt(6)), labels(rnd.nextInt(6)), labels(rnd.nextInt(6)))
        case 10 => mv.visitLookupSwitchInsn(labels(rnd.nextInt(6)), Array(3), Array(labels(rnd.nextInt(6))))
        case 11 => mv.visitTryCatchBlock(labels(rnd.nextInt(6)), labels(rnd.nextInt(6)), labels(rnd.nextInt(6)), if (rnd.nextBoolean()) null else "java/io/IOException")
        case 12 => mv.visitVarInsn(Opcodes.LLOAD, 1)
        case 13 => mv.visitLdcInsn("s")
        case 14 => mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Math", "abs", "(J)J", false)
        case _ => mv.visitInsn(Opcodes.ATHROW)
      }
      out ++= s"${mv.depth}:${(0 to 4).map(t => Option(mv.popsDownTo(t)).map(_.mkString(",")).getOrElse("-")).mkString("/")} "
    }
    out.toString
  }

  describe("the operand stack tracker written in Onion") {
    it("is loaded") {
      assert(StackTrackers.inOnion != null)
    }

    it("follows random instruction streams as the Scala tracker does") {
      val traces = (0L until 400L).map { seed =>
        val inOnion = trace(seed)
        val inScala = StandIns.run(trace(seed))
        assert(inOnion == inScala, s"for seed $seed")
        inOnion
      }
      // The streams reach both kinds of pop, so the comparison is not of "unknown" alone.
      assert(traces.exists(_.contains(s"${Opcodes.POP2}")) && traces.exists(_.contains(s"${Opcodes.POP},")))
    }
  }
}
