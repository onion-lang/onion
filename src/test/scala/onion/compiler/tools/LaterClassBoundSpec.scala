package onion.compiler.tools

import java.io.StringReader
import onion.compiler.{CompilationOutcome, CompilerConfig, OnionCompiler, StreamInputSource}
import org.scalatest.funspec.AnyFunSpec

/**
 * Issue #3087: a type argument in a method bound, a field type or a superclass argument
 * meets its bound whatever the declaration order. `Box[MyNum2]` written above
 * `class MyNum2 extends Number` used to be E0000 "Number is expected, but MyNum2 is used".
 */
class LaterClassBoundSpec extends AnyFunSpec {
  private def compile(src: String): Either[Seq[String], Unit] = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "m.on"))) match {
      case CompilationOutcome.Success(_)      => Right(())
      case CompilationOutcome.Failure(errors) => Left(errors.map(_.toString))
    }
  }

  private val rest =
    """
      |class Box[T extends Number] { }
      |class MyNum2 extends Number {
      |public:
      |  def this { }
      |  def intValue: Int = 0
      |  def longValue: Long = 0L
      |  def floatValue: Float = 0.0f
      |  def doubleValue: Double = 0.0
      |}
      |class Main { public: static def main(args: String[]): void { IO::println("ok") } }
      |""".stripMargin

  private val slots = Seq(
    "a method type-parameter bound" -> "class Y { public: def f[U extends Box[%s]](u: U): void { } }",
    "a field type"                  -> "class Y { var b: Box[%s] }",
    "a superclass argument"         -> "class Y extends Box[%s] { }"
  )

  for ((slot, line) <- slots) {
    describe(s"$slot naming a class declared later") {
      it("compiles when the class meets the bound") {
        val r = compile(line.format("MyNum2") + rest)
        assert(r.isRight, r)
      }
      it("is still E0000 when the argument breaks the bound") {
        val r = compile(line.format("String") + rest)
        assert(r.isLeft, r)
        assert(r.swap.toOption.get.exists(_.contains("E0000")), r)
      }
    }
  }
}
