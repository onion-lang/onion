package onion.compiler.tools

import onion.compiler.pipeline.{CompileProfile, CompileProfileFormat, CompileProfileReporter, PhaseProfile}
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

class ProfileTextSpec extends AnyFunSpec with Matchers {
  private val profile = new CompileProfile(
    2, 3, 4,
    java.util.List.of(
      new PhaseProfile("Parsing", 3_204_511L, 2, 2),
      new PhaseProfile("Name \"with\" quotes\nand a newline", 17L, 0, 1),
      new PhaseProfile("CodeGeneration", 41_000_000_123L, 7, 4)
    ),
    41_003_204_651L
  )

  describe("the profile text written in Onion") {
    it("renders the text and JSON forms") {
      CompileProfileReporter.render(profile, CompileProfileFormat.Text) should startWith ("compile-profile")
      CompileProfileReporter.render(profile, CompileProfileFormat.Json) should include ("\"name\":\"Name \\\"with\\\" quotes\\nand a newline\"")
    }

  }
}
