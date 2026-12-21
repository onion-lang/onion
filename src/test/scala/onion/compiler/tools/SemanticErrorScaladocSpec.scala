package onion.compiler.tools

import org.scalatest.funspec.AnyFunSpec

/**
 * Drift guard for the header on [[onion.compiler.SemanticError]]: the header
 * states the code range as prose ("E0000-E00NN"), which does not update itself as new
 * codes are added. This pins the stated maximum to the true maximum declared code so a
 * future addition (without a header update) fails loudly instead of leaving stale docs.
 */
class SemanticErrorScaladocSpec extends AnyFunSpec {
  describe("SemanticError.on's header comment") {
    it("states the true highest declared error code") {
      val path = java.nio.file.Path.of("src/main/onion/onion/compiler/SemanticError.on")
      val text = java.nio.file.Files.readString(path)

      val enumStart = text.indexOf("enum SemanticError(")
      assert(enumStart >= 0, "no SemanticError declaration found")
      val header = text.substring(0, enumStart)
      val declaredCodes = onion.compiler.SemanticError.values().map(_.code())
      assert(declaredCodes.nonEmpty, "no SemanticError values found")
      val maxCode = declaredCodes.max

      val stated = """E0000-E(\d{4})""".r.findFirstMatchIn(header)
        .getOrElse(fail("header no longer states an \"E0000-Ennnn\" range — update this guard too"))
        .group(1).toInt

      assert(stated == maxCode,
        f"header says E0000-E$stated%04d but the highest declared code is E$maxCode%04d — update the header on SemanticError")
    }
  }
}
