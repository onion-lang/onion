package onion.compiler.effects

import org.scalatest.funspec.AnyFunSpec

import java.nio.file.{Files, Path}
import scala.jdk.CollectionConverters._

/**
 * Drift guard for the effect table (issue #429).
 *
 * `effect-table.txt` classifies `onion.*` stdlib classes by hand, and nothing checks
 * that it keeps up with the `.java` sources under `src/main/java/onion`. This spec fails when a stdlib
 * class has no `onion.Class#*=` wildcard and no `onion.Class#method=` entry at all,
 * which is exactly how `onion.Residue` (shipped in v0.10.0, #362) went unregistered
 * and would silently resolve every one of its (currently nonexistent) methods to
 * `Effect.Unknown`.
 *
 * The file scan only sees top-level classes, so the nested ones the stdlib hands back
 * (`Proc$Result`, `Http$Response`, `Json$Value`, ...) slipped through the same way:
 * reading a `Json::value` inside a `tool` forced `requires { unknown }`. The nested
 * classes are found by reflection instead.
 */
class EffectTableStdlibCoverageSpec extends AnyFunSpec {

  /** The stdlib classes, by source: Java ones, and those written in Onion (`module onion`). */
  private def stdlibClassNames: Set[String] = {
    val java = Files.list(Path.of("src/main/java/onion")).iterator().asScala
      .map(_.getFileName.toString)
      .filter(_.endsWith(".java"))
      .map(_.stripSuffix(".java"))
      .toSet
    val onion = Files.list(Path.of("src/main/onion/onion")).iterator().asScala
      .filter(_.getFileName.toString.endsWith(".on"))
      .filter(p => Files.readAllLines(p).asScala.exists(_.trim == "module onion"))
      .map(_.getFileName.toString.stripSuffix(".on"))
      .toSet
    java ++ onion
  }

  private def registeredClasses: Set[String] = {
    val lines = Files.readAllLines(Path.of("src/main/resources/onion/effect-table.txt")).asScala.iterator
    val parsed = EffectTable.parseLines(lines.toList.asJava)
    val fromWildcards = parsed.wildcard.keySet.asScala.toSet
    val fromExact = parsed.exact.keySet.asScala.map(_.className)
    (fromWildcards ++ fromExact)
      .filter(_.startsWith("onion."))
      .map(_.stripPrefix("onion."))
  }

  it("every src/main/java/onion/typeclass/*.java class has an effect-table.txt entry") {
    val dir = Path.of("src/main/java/onion/typeclass")
    val classes = Files.list(dir).iterator().asScala
      .map(_.getFileName.toString).filter(_.endsWith(".java")).map(n => "typeclass." + n.stripSuffix(".java")).toSet
    assert(classes.contains("typeclass.Numeric"), "source scan found no onion.typeclass classes -- the scan has rotted")
    val missing = classes -- registeredClasses
    assert(missing.isEmpty,
      s"onion.typeclass classes with no effect-table.txt entry: ${missing.toSeq.sorted.mkString(", ")}")
  }

  it("every onion.* stdlib class, written in Java or in Onion, has an effect-table.txt entry") {
    val classes = stdlibClassNames
    assert(classes.nonEmpty, "source scan found no onion.* stdlib classes — the scan has rotted")
    val missing = classes -- registeredClasses
    assert(missing.isEmpty,
      s"onion.* stdlib classes with no effect-table.txt entry (add a Class#*= or Class#method= row): ${missing.toSeq.sorted.mkString(", ")}")
  }

  /** Public nested classes of the stdlib that declare something callable, e.g. `Json$Value`. */
  private def nestedClassNames: Set[String] =
    stdlibClassNames.flatMap { outer =>
      Class.forName(s"onion.$outer").getDeclaredClasses.toSeq
        .filter(c => java.lang.reflect.Modifier.isPublic(c.getModifiers))
        .filter(c => c.getDeclaredMethods.exists(m =>
          java.lang.reflect.Modifier.isPublic(m.getModifiers) && !m.isSynthetic))
        .map(c => c.getName.stripPrefix("onion."))
    }

  it("every public nested stdlib class with methods has an effect-table.txt entry") {
    val nested = nestedClassNames
    assert(nested.contains("Json$Value"), "reflection found no nested stdlib classes -- the scan has rotted")
    val missing = nested -- registeredClasses
    assert(missing.isEmpty,
      s"nested onion.* classes with no effect-table.txt entry (add an Outer$$Inner#*= row): ${missing.toSeq.sorted.mkString(", ")}")
  }

  it("the table names no onion.* class that no longer exists") {
    val table = java.nio.file.Files.readString(
      java.nio.file.Path.of("src/main/resources/onion/effect-table.txt"))
    // Nested rows (`onion.Json$Value#...`) count toward their outer class's file here;
    // whether the nested class itself still exists is checked just below.
    val declared = """(?m)^onion\.([A-Za-z0-9_]+)[#$]""".r
      .findAllMatchIn(table).map(_.group(1)).toSet
    val present = stdlibClassNames
    assert((declared -- present).isEmpty,
      s"effect-table entries for classes that no longer exist: ${(declared -- present).mkString(", ")}")
  }

  it("the table names no nested onion.* class that no longer exists") {
    val table = java.nio.file.Files.readString(
      java.nio.file.Path.of("src/main/resources/onion/effect-table.txt"))
    val nestedRows = """(?m)^onion\.([A-Za-z0-9_]+\$[A-Za-z0-9_$]+)#""".r
      .findAllMatchIn(table).map(_.group(1)).toSet
    val gone = nestedRows.filter(n => scala.util.Try(Class.forName(s"onion.$n")).isFailure)
    assert(gone.isEmpty, s"effect-table entries for nested classes that no longer exist: ${gone.mkString(", ")}")
  }

  it("the whole table parses, so a malformed edit fails here rather than at first use") {
    import scala.jdk.CollectionConverters._
    val lines = java.nio.file.Files.readAllLines(
      java.nio.file.Path.of("src/main/resources/onion/effect-table.txt")).asScala
    EffectTable.parseLines(lines.asJava)
  }
}
