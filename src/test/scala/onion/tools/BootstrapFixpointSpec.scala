package onion.tools

import java.nio.file.{Files, Path, Paths}
import scala.jdk.CollectionConverters.*
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

/**
 * The bootstrap's fixpoint (docs/design/self-hosting-bootstrap.md).
 *
 * The classes under test were produced by stage 1: this build's compiler, running on the
 * stage 0 classes, compiled src/main/onion. Here the same compiler, now running on its own
 * stage 1 output, compiles the same sources again (stage 2). The two must agree byte for
 * byte: a difference means the compiler's output depends on which compiler built its
 * library, which is exactly the miscompile a bootstrap can hide.
 */
class BootstrapFixpointSpec extends AnyFunSuite with Matchers:

  private val sourceRoot: Path = Paths.get("src", "main", "onion")

  private def walk(root: Path, suffix: String): List[Path] =
    val stream = Files.walk(root)
    try stream.iterator().asScala.filter(p => Files.isRegularFile(p) && p.toString.endsWith(suffix)).toList.sorted
    finally stream.close()

  test("stage 2 reproduces the stage 1 class files byte for byte"):
    assume(Files.isDirectory(sourceRoot), s"$sourceRoot is not here; run from the repository root")
    val sources = walk(sourceRoot, ".on")
    sources should not be empty

    val stage2 = Files.createTempDirectory("onion-stage2")
    new CompilerFrontend().run(("-d" :: stage2.toString :: sources.map(_.toString)).toArray) shouldBe 0

    val produced = walk(stage2, ".class")
    produced should not be empty
    val loader = classOf[CompilerFrontend].getClassLoader
    val differing = produced.flatMap: file =>
      val name = stage2.relativize(file).iterator().asScala.mkString("/")
      val in = loader.getResourceAsStream(name)
      if in == null then Some(s"$name: missing from stage 1")
      else
        val stage1 = try in.readAllBytes() finally in.close()
        if java.util.Arrays.equals(stage1, Files.readAllBytes(file)) then None
        else Some(s"$name: stage 1 and stage 2 differ")
    differing shouldBe empty
