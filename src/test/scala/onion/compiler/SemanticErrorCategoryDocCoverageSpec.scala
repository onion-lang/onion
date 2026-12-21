package onion.compiler

import org.scalatest.funspec.AnyFunSpec

/**
 * Drift guard for the "Error Categories" header atop `SemanticError`.
 *
 * That block sorts every declared code into a category (Type Errors, Resolution
 * Errors, ...) via a curated bullet list, but nothing ever tied it to the enum
 * declarations below it. 23 of the 89 declared codes -- including recent
 * additions like `CLASS_USED_AS_VALUE` and `NULLABLE_MEMBER_ACCESS` -- were entirely
 * absent from the categorization, and one listed range (`E0016-E0018`) included a
 * code, E0017, that was removed and never reused. This ties the doc block to the
 * enum constant list so a newly added code can't go uncategorized silently.
 */
class SemanticErrorCategoryDocCoverageSpec extends AnyFunSpec {

  private lazy val source: String =
    java.nio.file.Files.readString(
      java.nio.file.Path.of("src/main/onion/onion/compiler/SemanticError.on")
    )

  private lazy val declaredNames: Set[String] =
    SemanticError.values().map(_.name()).toSet

  private lazy val categoryDoc: String = {
    val start = source.indexOf("enum SemanticError(")
    assert(start >= 0, "no SemanticError declaration found")
    source.substring(0, start)
  }

  it("declares at least one SemanticError code (the scan has not rotted)") {
    assert(declaredNames.nonEmpty)
  }

  it("mentions every declared SemanticError code in its Error Categories doc block") {
    val missing = declaredNames.filterNot(categoryDoc.contains).toSeq.sorted
    assert(missing.isEmpty, s"Error Categories doc block does not mention: ${missing.mkString(", ")}")
  }
}
