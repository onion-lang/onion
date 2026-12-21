package onion.compiler.effects

import java.io.File
import onion.compiler.{CompilerConfig, FileInputSource, OnionCompiler, StandIns}
import org.scalatest.funspec.AnyFunSpec

/**
 * The walk that gathers a body's effects is written in Onion (`OnionEffectWalk`, a late
 * source). The Scala `Collector` in `EffectInference` stays as the stand-in in the build
 * step that compiles it, so the two must find the same for every body: the same effects,
 * the same program callees and the same call sites, in the same order. This spec compares
 * them over every body of every Onion program in the repository, with and without the
 * library call-backs the build asks for.
 */
class EffectWalkParitySpec extends AnyFunSpec {

  private def under(dir: String): Seq[File] = {
    def walk(f: File): Seq[File] =
      if (f.isDirectory) Option(f.listFiles()).getOrElse(Array.empty[File]).toSeq.sortBy(_.getName).flatMap(walk)
      else if (f.getName.endsWith(".on")) Seq(f) else Nil
    walk(new File(dir))
  }

  describe("the effect walk written in Onion matches the Scala stand-in") {
    it("is the walk this build runs") {
      assert(EffectWalks.instance != null, "onion.compiler.effects.OnionEffectWalks is not on the classpath")
    }

    Seq("run", "src/test/run", "src/main/onion").foreach { dir =>
      val files = under(dir)
      it(s"$dir: finds sources") { assert(files.nonEmpty) }
      files.foreach { f =>
        it(s"${f.getPath}: the same effects, callees and call sites in every body") {
          val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10, runContracts = false)
          val result = new OnionCompiler(config).compileDetailed(Seq(new FileInputSource(f.getPath, java.nio.charset.StandardCharsets.UTF_8)))
          val classes = result.debugArtifacts.typedClasses.getOrElse(Seq.empty)
          if (!result.hasErrors && classes.nonEmpty) {
            val table = EffectTable.builtin
            Seq(false, true).foreach { callbacks =>
              val (units, sets) = EffectInference.inferUnits(classes, table, callbacks)
              val (_, standInSets) = StandIns.run(EffectInference.inferUnits(classes, table, callbacks))
              assert(sets == standInSets, s"inferred effects (callbacks = $callbacks)")
              val all = units.keySet ++ sets.keySet
              all.foreach { unit =>
                val inOnion = EffectInference.walked(unit, units.keySet, classes, table, callbacks)
                val standIn = StandIns.run(EffectInference.walked(unit, units.keySet, classes, table, callbacks))
                val difference = inOnion.differenceFrom(standIn)
                assert(difference == null, s"$unit (callbacks = $callbacks): $difference")
              }
            }
          }
        }
      }
    }
  }
}
