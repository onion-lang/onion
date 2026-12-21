package onion.compiler.diagnostics

import onion.compiler.CompilerTestApi.*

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

  describe("every warning text (#3542)") {
    import scala.jdk.CollectionConverters.*
    val keys = en.keySet().asScala.filter(_.matches("warning\\.W\\d{4}.*")).toSeq.sorted

    it("covers the warnings reported by the compiler") {
      for (code <- Seq("W0001", "W0003", "W0013", "W0014.one", "W0016.lone", "W0020", "W0026", "W0027", "W0028", "W0031", "W0032", "W0033"))
        assert(keys.contains("warning." + code), code)
    }

    it("has a Japanese text for each English one") {
      for (k <- keys) {
        assert(ja.keySet().contains(k), k)
        assert(en.getString(k) != ja.getString(k), k)
      }
    }

    it("keeps the English wording the compiler printed before") {
      val r = new onion.compiler.WarningReporter()
      r.suspiciousInterpolation(null, "${x}")
      r.discardedTopLevelStatements(null, 1000)
      r.extensionMethodShadowed(null, "String", "trim", 0)
      val ms = r.getWarnings.map(_.message)
      if (onion.compiler.toolbox.Message.language != "ja") {
        assert(ms(0) == "'${x}' looks like shell/Kotlin-style interpolation but is emitted literally; Onion interpolates with '#{expr}'")
        assert(ms(1).startsWith("1000 top-level statements are ignored"))
        assert(ms(2).startsWith("extension method 'trim' (0-arg) on 'String'"))
      } else {
        assert(ms(0).contains("'#{expr}'") && ms(1).contains("1000"))
      }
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
