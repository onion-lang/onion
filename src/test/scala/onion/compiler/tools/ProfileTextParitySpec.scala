package onion.compiler.tools

import onion.compiler.StandIns
import onion.compiler.pipeline.{CompileProfile, CompileProfileFormat, CompileProfileReporter, PhaseProfile}
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

class ProfileTextParitySpec extends AnyFunSpec with Matchers {
  private val profile = CompileProfile(
    sourceCount = 2,
    classpathSize = 3,
    generatedClasses = 4,
    phases = Vector(
      PhaseProfile("Parsing", 3_204_511L, 2, 2),
      PhaseProfile("Name \"with\" quotes\nand a newline", 17L, 0, 1),
      PhaseProfile("CodeGeneration", 41_000_000_123L, 7, 4)
    ),
    totalElapsedNanos = 41_003_204_651L
  )

  describe("the profile text written in Onion") {
    it("renders the text and JSON forms") {
      CompileProfileReporter.render(profile, CompileProfileFormat.Text) should startWith ("compile-profile")
      CompileProfileReporter.render(profile, CompileProfileFormat.Json) should include ("\"name\":\"Name \\\"with\\\" quotes\\nand a newline\"")
    }

    it("matches the Scala stand-in in every format") {
      val inOnion = (
        CompileProfileReporter.render(profile, CompileProfileFormat.Text),
        CompileProfileReporter.render(profile, CompileProfileFormat.Json),
        CompileProfileReporter.renderVerbose(profile))
      val inScala = StandIns.run((
        CompileProfileReporter.render(profile, CompileProfileFormat.Text),
        CompileProfileReporter.render(profile, CompileProfileFormat.Json),
        CompileProfileReporter.renderVerbose(profile)))
      inOnion shouldBe inScala
    }
  }
}
