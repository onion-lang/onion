package onion.tools.migrate

import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import org.scalatest.funspec.AnyFunSpec
import scala.jdk.CollectionConverters.*

/**
 * The rewrite rules behind `onion migrate` are written in Onion (`OnionMigrationRules`, a
 * late source). `Migrator` keeps its Scala bodies as the stand-in; this spec runs both over
 * the same sources and compares every edit, note and rewritten text: one sample per rule and
 * per case the rules tell apart, and every Onion source in the repository.
 */
class MigrationRulesParitySpec extends AnyFunSpec {
  private def same(source: String): Unit = {
    val onion = MigrationRules.inOnion
    val declared = Migrator.standInDeclaredTypes(source)
    assert(onion.declaredTypes(source).asScala.toSet == declared, s"declared types differ on:\n$source")
    assert(onion.signature(source).asScala.toSeq == Migrator.standInSignature(source), s"signature differs on:\n$source")
    Seq(Set.empty[String], Set("Rand", "Function1")).foreach { names =>
      assert(onion.functionTypes(source, names.asJava).asScala.toSeq == Migrator.FunctionTypeToArrow.standInFind(source, names),
        s"function types differ on:\n$source")
    }
    val everywhere = Migrator.standInMigrate(source, Set.empty, None)
    val reported = Seq(None, Some(Set.empty[(Int, Int)]), Some(everywhere.edits.flatMap(_.allPlaces).toSet))
    for (names <- Seq(Set.empty[String], Set("Rand")); places <- reported) {
      val javaPlaces = places.map(p => p.map((l, c) => s"$l:$c").asJava).orNull
      assert(onion.migrate(source, names.asJava, javaPlaces) == Migrator.standInMigrate(source, names, places),
        s"migration differs on:\n$source")
    }
  }

  private def sources(dir: String): Seq[File] = {
    val root = new File(dir)
    if (!root.exists) Seq.empty
    else Files.walk(root.toPath).iterator().asScala.map(_.toFile).filter(_.getName.endsWith(".on")).toSeq
  }

  private val samples = Seq(
    "", "   \n",
    // ret -> yield
    "val r = do[Option] { a <- f(); ret a + 1 }\n",
    "val r = do[Option] {\n  a <- f()\n  ret a\n    .trim()\n}\n",
    "val r = do[List] { ret 1; b <- g() }\n",
    "val s = \"#{do[Option] { x <- f(); ret x }}\"\n",
    "val r = do[Option] { x <- ret; ret x }\n",
    // self -> this
    "class A {\n  var n: Int\npublic:\n  def f(): Int = self.n\n  def g(): String = \"#{self.n} \\#{self}\"\n}\n",
    "val `self` = 1 // self\n",
    // randomInt
    "IO::println(OnionMath::randomInt(1, 6))\n",
    "val a = OnionMath::randomInt(0, n - 1)\nval b = onion.OnionMath::randomInt(0, xs.size)\n",
    "val c = OnionMath::randomInt(0, 2147483647)\nval d = OnionMath::randomInt(0, 1 << 4)\n",
    "val e = OnionMath::randomInt(0, a ?: b)\nval f = OnionMath::randomInt(0, OnionMath::randomInt(1, self.n))\n",
    "import { onion.OnionMath as OM; }\nval g = OM::randomInt(1, 10_000)\n",
    "import { onion.OnionMath::* }\nval h = randomInt(1, 3)\n",
    "import { onion.OnionMath::* }\ndef randomInt(a: Int, b: Int): Int = a\nval h = randomInt(1, 3)\n",
    "class Rand {}\nval i = OnionMath::randomInt(1, Math::abs(n))\n",
    "val j = \"#{OnionMath::randomInt(1, 6)} and #{OnionMath::randomInt(0, k)}\"\n",
    "val k = OnionMath::randomInt(0, Long::MAX_VALUE as Int)\n",
    // FunctionN
    "val f: Function1[Int, Int] = null\nval g: Function2[Int, Function1[Int, Int], String]? = null\n",
    "val h: Function0[Int] = null\nval k: Function1[Function1[Int, Int], Int] -> Int = null\nval m: onion.Function1[Int, Int] = null\n",
    "val n: Function1[Int] = null\nval p: Function10[A, B, C, D, E, F, G, H, I, J, K] = null\n",
    // law / example
    "record P(x: Int, y: Int) {\n  law sym(a: Int) { a == a }\n  example { new P(1, 2).x() == 1 }\n  example named { val p = new P(1, 2)\n    p.y() == 2 }\n}\n",
    "record Q(x: Int) {\npublic:\n  def f(): Int = x\n  example { x == x }\nprivate:\n  def g(): Int = 1\n}\n",
    "record R(x: Int) from re\"(\\d+)\"\n  conforms Comparable[R] {\n  def h(): Int = 1\n  example { return true }\n  def k(): Int = 2\n}\n",
    "example { 1 + 1 == 2 }\nexample two { return 2 == 2 }\n",
    "def example(f: () -> Boolean): void { }\nexample { true }\n",
    "import { lib.Lib::* }\nexample { true }\n",
    "record S(x: Int) { example {} }\n"
  )

  describe("the migration rules written in Onion match the Scala stand-in") {
    it("are the rules this build uses") {
      assert(MigrationRules.inOnion != null, "onion.tools.migrate.OnionMigrationRules is not on the classpath")
    }

    it("on one sample per rule") {
      samples.foreach(same)
    }

    it("on every Onion source in the repository") {
      val all = Seq("run", "src/test/run", "src/main/onion", "src/main/onion-late", "samples", "examples").flatMap(sources)
      assert(all.size > 100)
      all.foreach(f => same(new String(Files.readAllBytes(f.toPath), StandardCharsets.UTF_8)))
    }
  }
}
