package onion.compiler.tools

import org.scalatest.funspec.AnyFunSpec

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Paths}
import scala.jdk.CollectionConverters.*

/** java.util.Properties keeps the last of two equal keys, so a duplicated key silently hides a
  * message (PR #3479: a merge left the old `(T)?` hint after the new one). */
class ErrorMessageBundleDuplicateKeySpec extends AnyFunSpec {
  private val KeyLine = """^\s*([A-Za-z0-9_.\-]+)\s*[=:].*$""".r

  for (name <- Seq("errorMessage.properties", "errorMessage_ja.properties")) {
    it(s"$name defines each key once") {
      val lines = Files.readAllLines(Paths.get("src/main/resources", name), StandardCharsets.UTF_8).asScala
      val keys = lines.collect { case KeyLine(k) => k }
      val dups = keys.groupBy(identity).collect { case (k, vs) if vs.size > 1 => k }.toSeq.sorted
      assert(dups.isEmpty, s"duplicate keys in $name: ${dups.mkString(", ")}")
    }
  }

  it("shows the function-type hint for `(String)?`") {
    // Locale-agnostic: the current hint (en and ja) advises `T?`; the stale one did not.
    val hint = java.util.ResourceBundle.getBundle("errorMessage").getString("error.parsing.hint.nullable_grouped_type")
    assert(hint.contains("`T?`"), hint)
  }
}
