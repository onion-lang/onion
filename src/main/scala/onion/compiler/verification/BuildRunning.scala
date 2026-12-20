package onion.compiler.verification

import onion.compiler.{AST, Location, StandIns}

/**
 * What the build runs of a program, as the compiler calls the code written in Onion
 * (`src/main/onion-late/onion/compiler/verification/OnionBuildRunning.on`, a late source loaded by
 * name): finding the closed and sampled predicates and running them ([[ClosedPredicatePhase]]),
 * replaying a history counterexample ([[HistoryReproPhase]]), and the round-trip a `Shape` owes
 * ([[ShapeContractPhase]]). The phases keep deciding what may run ([[BuildRun]]) and how long
 * to wait, and keep their Scala bodies as the stand-in for a compiler built without the Onion
 * class (docs/design/self-hosting-bootstrap.md, "Late sources").
 *
 * Every answer that can be absent is `null` here, never an `Option`.
 */
trait BuildRunning {
  /** The predicates of `unit`: each `static def p(...): Boolean ensures result`, and each top-level one. */
  def candidates(unit: AST.CompilationUnit): java.util.List[PredicateCandidate]

  /**
   * Runs a predicate: on every sample when it has parameters. `classes` are the compiled classes'
   * names; the answer is [[Finding.None]] when it holds or cannot be found, [[Finding.NotChecked]]
   * with a parameter type that cannot be sampled, or [[Finding.Broken]] with why it is false.
   */
  def runPredicate(candidate: PredicateCandidate, classes: java.util.List[String], loader: ClassLoader,
                   samples: Int, seed: Long): Finding

  /** Whether running the method from the solver's state breaks the history; false when it cannot be run.
   *  `owner` is the class whose body holds the method: a contract guard raised there counts as the break. */
  def reproduce(className: String, before: java.util.Map[String, Integer], argNames: java.util.List[String],
                methodName: String, owner: String, field: String, op: String, loader: ClassLoader): Boolean

  /** Whether `c` is a class (not an interface, not abstract) that implements `shape` itself. */
  def isConcreteShape(c: Class[?], shape: String): Boolean
  /** The `T` of `Shape<T>` as the class declares it, or null when it is not a plain class. */
  def valueType(c: Class[?], shape: String): Class[?]

  /**
   * The round-trip of a `Shape`: [[Finding.None]] when it holds or the shape cannot print,
   * [[Finding.NotChecked]] with why it was not checked, [[Finding.Broken]] with how it broke.
   */
  def runRoundTrip(c: Class[?], valueType: Class[?], shape: String, canPrint: String, printable: String,
                   print: String, parse: String, samples: Int, seed: Long): Finding
}

/** A predicate the build runs. `owner` is the class to look in; `readsGlobal` is a top-level variable it reads, or null. */
final class PredicateCandidate(val owner: String, val name: String, val arity: Int, val sourceFile: String,
                               val location: Location, val topLevel: Boolean, val readsGlobal: String)

/** What a run found: [[Finding.None]], [[Finding.NotChecked]] or [[Finding.Broken]], with its text. */
final class Finding(val kind: Int, val text: String) {
  def toOption: Option[Either[String, String]] = kind match {
    case Finding.NotChecked => Some(Left(text))
    case Finding.Broken     => Some(Right(text))
    case _                  => None
  }
}

object Finding {
  final val None = 0
  final val NotChecked = 1
  final val Broken = 2
}

object BuildRunning {
  private val chosen: BuildRunning =
    if (System.getProperty("onion.buildrunning", "onion") == "scala") null
    else available

  /** The runner written in Onion; null in the build step that compiles it, with `-Donion.buildrunning=scala` and inside [[StandIns.run]]. */
  def inOnion: BuildRunning = if (chosen == null || StandIns.forced) null else chosen

  /**
   * The Onion answer, held to the stand-in's under `-Donion.standins=check`: a finding only reaches
   * a message, which the class-file comparison does not see. Text that shows an identity hash
   * (`Foo@1b6d3586`) differs between two runs of the same code, so only its kind is compared.
   */
  def checked[A](inOnion: A, standIn: => A, what: String): A = {
    if (StandIns.checking) {
      val expected = StandIns.run(standIn)
      def comparable(a: A): Any = a match {
        case Some(Left(t: String)) if t.contains("@")  => "not checked"
        case Some(Right(t: String)) if t.contains("@") => "broken"
        case other                                     => other
      }
      if (comparable(expected) != comparable(inOnion))
        throw new IllegalStateException(s"the parts written in Onion and their Scala stand-ins disagree: $what: $inOnion against $expected")
    }
    inOnion
  }

  /** The runner written in Onion, whatever the property says; null only in the build step that compiles it. */
  lazy val available: BuildRunning =
    try Class.forName("onion.compiler.verification.OnionBuildRunning").getConstructor().newInstance().asInstanceOf[BuildRunning]
    catch { case _: ClassNotFoundException => null }
}
