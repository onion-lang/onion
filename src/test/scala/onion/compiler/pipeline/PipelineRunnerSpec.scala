package onion.compiler.pipeline

import onion.compiler.CompilerTestApi.*

import onion.compiler.*
import onion.compiler.source.SourceHandle
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

import java.io.StringReader

class PipelineRunnerSpec extends AnyFunSpec with Matchers {
  private def newPhases(phases: CompilerPhase[?, ?]*): CompilationPhases =
    classOf[CompilationPhases].getConstructors.head.newInstance(phases*).asInstanceOf[CompilationPhases]

  describe("PipelineRunner") {
    it("runs the default phases in the fixed order") {
      val config = CompilerConfig(Seq("."), "", "UTF-8", "", 10)
      val request = new CompilationRequest(
        Seq(new StreamInputSource(() => new StringReader("""IO::println("ok")"""), "Order.on")),
        config
      )

      val result = new PipelineRunner(PipelineRunner.defaultPhases(config)).run(request)

      result.hasErrors shouldBe false
      result.timings.map(_.name) shouldBe Seq(
        "Parsing",
        "Rewriting",
        "Typing",
        "TailCallOptimization",
        "MutualRecursionOptimization",
        "BytecodeGeneration",
        "ContractChecks"
      )
    }

    it("stops after a failing phase and records an internal diagnostic") {
      // Built reflectively: the record's generic signature names `AST$CompilationUnit`, which Scala
      // cannot resolve as the member of the `AST` object, so a typed constructor call does not compile.
      val phases = newPhases(
        new CompilerPhase[java.util.List[SourceHandle], java.util.List[AST.CompilationUnit]] {
          override def name(): String = "Parsing"
          override def run(input: java.util.List[SourceHandle], ctx: PhaseContext): java.util.List[AST.CompilationUnit] = Seq.empty
        },
        new CompilerPhase[java.util.List[AST.CompilationUnit], java.util.List[AST.CompilationUnit]] {
          override def name(): String = "Rewriting"
          override def run(input: java.util.List[AST.CompilationUnit], ctx: PhaseContext): java.util.List[AST.CompilationUnit] =
            throw new IllegalStateException("boom")
        },
        new CompilerPhase[java.util.List[AST.CompilationUnit], onion.compiler.typing.TypingPhaseResult] {
          override def name(): String = "Typing"
          override def run(input: java.util.List[AST.CompilationUnit], ctx: PhaseContext): onion.compiler.typing.TypingPhaseResult =
            fail("typing phase should not run after a rewriting failure")
        },
        new CompilerPhase[java.util.List[TypedAST.ClassDefinition], java.util.List[TypedAST.ClassDefinition]] {
          override def name(): String = "TailCallOptimization"
          override def run(input: java.util.List[TypedAST.ClassDefinition], ctx: PhaseContext): java.util.List[TypedAST.ClassDefinition] =
            fail("tail-call optimization should not run after a rewriting failure")
        },
        new CompilerPhase[java.util.List[TypedAST.ClassDefinition], java.util.List[TypedAST.ClassDefinition]] {
          override def name(): String = "MutualRecursionOptimization"
          override def run(input: java.util.List[TypedAST.ClassDefinition], ctx: PhaseContext): java.util.List[TypedAST.ClassDefinition] =
            fail("mutual recursion optimization should not run after a rewriting failure")
        },
        new CompilerPhase[java.util.List[TypedAST.ClassDefinition], java.util.List[CompiledClass]] {
          override def name(): String = "BytecodeGeneration"
          override def run(input: java.util.List[TypedAST.ClassDefinition], ctx: PhaseContext): java.util.List[CompiledClass] =
            fail("bytecode generation should not run after a rewriting failure")
        },
        new CompilerPhase[java.util.List[CompiledClass], java.util.List[CompiledClass]] {
          override def name(): String = "LawCheck"
          override def run(input: java.util.List[CompiledClass], ctx: PhaseContext): java.util.List[CompiledClass] =
            fail("law check should not run after a rewriting failure")
        }
      )

      val result = new PipelineRunner(phases).run(
        new CompilationRequest(
          Seq(new StreamInputSource(() => new StringReader(""), "Broken.on")),
          CompilerConfig(Seq("."), "", "UTF-8", "", 10)
        )
      )

      result.hasErrors shouldBe true
      result.timings.map(_.name) shouldBe Seq("Parsing", "Rewriting")
      result.diagnostics.internals should have size 1
      result.diagnostics.internals.head.message should include ("Internal compiler error in Rewriting")
    }

    it("promotes warnings to errors when warning level is error") {
      val config = CompilerConfig(Seq("."), "", "UTF-8", "", 10).withWarningLevel(WarningLevel.Error)
      val request = new CompilationRequest(
        Seq(
          new StreamInputSource(
            () =>
              new StringReader(
                """
                  |class Main {
                  |public:
                  |  static def main(args: String[]): String {
                  |    return "ok"
                  |  }
                  |}
                  |""".stripMargin
              ),
            "WarnAsError.on"
          )
        ),
        config
      )

      val result = new PipelineRunner(PipelineRunner.defaultPhases(config)).run(request)

      result.diagnostics.warnings should not be empty
      result.hasErrors shouldBe true
      result.classes shouldBe empty
    }
  }
}
