package onion.compiler

/**
 * The switch between a compiler part written in Onion (a late source) and its Scala
 * stand-in. A part asks [[forced]] before it delegates to the Onion class; the parity
 * specs compile the same program both ways with [[run]].
 *
 * `-Donion.standins=check` does that for every compilation: the program is compiled a
 * second time with the stand-ins, and the compiler fails with an internal error when the
 * two disagree on the class files or on any error or warning (its position, code and text). It is how a newly ported part is
 * held to its Scala version over the whole test suite.
 */
object StandIns {
  private val onThisThread: ThreadLocal[java.lang.Boolean] = ThreadLocal.withInitial(() => java.lang.Boolean.FALSE)

  /** Whether this thread is asked to use the Scala stand-ins. */
  def forced: Boolean = onThisThread.get()

  /** Runs `body` with every Scala stand-in doing this thread's work. */
  def run[A](body: => A): A = {
    val before = onThisThread.get()
    onThisThread.set(java.lang.Boolean.TRUE)
    try body finally onThisThread.set(before)
  }

  /** Whether every compilation is to be repeated with the stand-ins and compared (`-Donion.standins=check`). */
  def checking: Boolean = !forced && System.getProperty("onion.standins", "") == "check"

  // A message may show an object's default `toString` (`Pt@2dbacf2d`, a sampled argument of
  // E0113), which differs from one run to the next.
  private val identityHashes = "@[0-9a-f]{4,8}\\b".r

  /** Fails when a compilation and its repeat with the stand-ins disagree. */
  def compare(inOnion: pipeline.CompilationResult, inScala: pipeline.CompilationResult): Unit = {
    def codes(r: pipeline.CompilationResult): Seq[String] = r.allErrors.map(_.code.getOrElse("")).sorted
    // Each diagnostic in full: where, which, and its text, so a reworded message counts too.
    def described(r: pipeline.CompilationResult): Seq[String] =
      (r.allErrors ++ r.diagnostics.warnings)
        .map(d => s"${d.sourceFile}:${d.location}: ${d.code.getOrElse("")} ${identityHashes.replaceAllIn(d.message, "@")}").sorted
    def classes(r: pipeline.CompilationResult): Seq[(String, Seq[Byte])] =
      r.classes.map(c => c.className -> c.content.toSeq).sortBy(_._1)
    def fail(what: String): Nothing =
      throw new IllegalStateException(s"the parts written in Onion and their Scala stand-ins disagree: $what")
    if (codes(inOnion) != codes(inScala)) fail(s"errors ${codes(inOnion).mkString(",")} against ${codes(inScala).mkString(",")}")
    val (said, saidByScala) = (described(inOnion), described(inScala))
    if (said != saidByScala) fail(s"diagnostics ${said.diff(saidByScala).mkString(" | ")} against ${saidByScala.diff(said).mkString(" | ")}")
    if (!inOnion.hasErrors) {
      val (a, b) = (classes(inOnion), classes(inScala))
      if (a.map(_._1) != b.map(_._1)) fail(s"classes ${a.map(_._1).mkString(",")} against ${b.map(_._1).mkString(",")}")
      a.lazyZip(b).foreach { case ((name, x), (_, y)) => if (x != y) fail(s"the class file of $name") }
    }
  }
}
