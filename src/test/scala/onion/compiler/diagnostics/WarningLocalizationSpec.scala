package onion.compiler.diagnostics

import org.scalatest.funspec.AnyFunSpec

import java.util.{Locale, ResourceBundle}

/** #3542: a warning's text comes from the message bundles, as an error's does, so a
 *  Japanese locale gets Japanese warnings. Checked per bundle, not via the JVM locale. */
class WarningLocalizationSpec extends AnyFunSpec {
  private val control = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT)
  private def bundle(locale: Locale) = ResourceBundle.getBundle("errorMessage", locale, control)
  private val en = ResourceBundle.getBundle("errorMessage", Locale.ROOT, control)
  private val ja = bundle(Locale.JAPANESE)

  describe("W0015 platform unboxing") {
    it("has an English and a Japanese text") {
      assert(en.containsKey("warning.W0015"))
      assert(ja.keySet().contains("warning.W0015"))
      assert(en.getString("warning.W0015") != ja.getString("warning.W0015"))
    }

    it("is the text the compiler reports") {
      val reporter = new onion.compiler.WarningReporter()
      reporter.platformUnboxing(null, "java.lang.Integer", "Int")
      val expected = onion.compiler.toolbox.Message("warning.W0015", "java.lang.Integer", "Int")
      assert(reporter.getWarnings.map(_.message) == Seq(expected))
      assert(expected.contains("'java.lang.Integer'"))
    }
  }

  describe("W0019 discarded builder result") {
    it("has an English and a Japanese text") {
      assert(en.containsKey("warning.W0019"))
      assert(ja.keySet().contains("warning.W0019"))
      assert(en.getString("warning.W0019") != ja.getString("warning.W0019"))
    }

    it("is the text the compiler reports") {
      val reporter = new onion.compiler.WarningReporter()
      reporter.discardedBuilderResult(null, "Http.Request", "header")
      val expected = onion.compiler.toolbox.Message("warning.W0019", "Http.Request", "header")
      assert(reporter.getWarnings.map(_.message) == Seq(expected))
      assert(expected.contains("'Http.Request.header'"))
    }
  }
}
