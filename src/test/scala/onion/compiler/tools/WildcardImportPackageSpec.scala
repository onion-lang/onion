package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource}
import org.scalatest.funspec.AnyFunSpec

/** A wildcard import of a package that holds no class is W0031, not silent (#2198). */
class WildcardImportPackageSpec extends AnyFunSpec {
  private def warnings(files: (String, String)*): Seq[String] = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    val result = new OnionCompiler(config).compileDetailed(
      files.map { case (n, s) => new StreamInputSource(() => new StringReader(s), n) })
    result.diagnostics.warnings.flatMap(_.code) ++ result.diagnostics.allErrors.flatMap(_.code)
  }

  describe("a wildcard import") {
    it("of a package that holds no class warns") {
      assert(warnings("a.on" -> "import { totally.nonexistent.pkg.* }\nprintln(1)\n").contains("W0031"))
    }
    it("of a bogus sub-package of a real root warns") {
      assert(warnings("a.on" -> "import { java.util.NoSuchPackage.* }\nprintln(1)\n").contains("W0031"))
    }
    it("of a JDK, onion or source-declared package does not") {
      val w = warnings(
        "p.on" -> "module p\nclass Q { }\n",
        "a.on" -> "import { java.util.*; java.util.concurrent.*; onion.*; p.* }\nprintln(1)\n")
      assert(!w.contains("W0031"), w)
    }
  }
}
