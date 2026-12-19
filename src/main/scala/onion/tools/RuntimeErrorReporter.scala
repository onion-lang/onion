package onion.tools

import onion.compiler.toolbox.Message

/**
 * Presents an uncaught runtime error the way the compiler presents a diagnostic
 * (issue #450).
 *
 * Letting the exception reach the JVM's default handler printed frames the user never
 * wrote and cannot act on — the synthesized `start`/`main` wrappers, the reflective
 * launcher, and for a `StackOverflowError` thousands of identical lines. Compile-time
 * diagnostics were polished repeatedly; this is the same information rendered with the
 * same care.
 *
 * Nothing here changes what is thrown or the exit code: it is presentation only, and
 * `--stacktrace` restores the untouched trace for when the JVM detail is the point.
 */
object RuntimeErrorReporter {

  private val hiddenPrefixes = Seq(
    "java.base/", "java.", "jdk.", "sun.", "scala.",
    "onion.tools.", "onion.compiler.",
    // The standard library: part of it is written in Onion, so its frames carry an
    // `.on` file name too, and they are no more the user's than the Java ones.
    "onion."
  )

  /**
   * A short, human-readable name for the failure, or `None` when the exception has no
   * better name than its own. Kept deliberately small: a wrong friendly name is worse
   * than a class name the user can search for.
   */
  private def friendlyName(t: Throwable): Option[String] = (t match {
    case _: ArithmeticException if isDivideByZero(t) => Some("runtime.divisionByZero")
    case _: ArrayIndexOutOfBoundsException           => Some("runtime.arrayIndexOutOfRange")
    case _: StringIndexOutOfBoundsException          => Some("runtime.stringIndexOutOfRange")
    case _: NegativeArraySizeException               => Some("runtime.negativeArraySize")
    case _: IndexOutOfBoundsException                => Some("runtime.indexOutOfRange")
    case _: NullPointerException                     => Some("runtime.nullReference")
    case _: ClassCastException                       => Some("runtime.invalidCast")
    case _: NumberFormatException                    => Some("runtime.invalidNumberFormat")
    case _: StackOverflowError                       => Some("runtime.stackOverflow")
    case _: OutOfMemoryError                         => Some("runtime.outOfMemory")
    case _                                           => None
  }).map(Message.apply)

  private def isDivideByZero(t: Throwable): Boolean =
    Option(t.getMessage).exists(_.contains("zero"))

  /**
   * Whether the JVM's message would only restate the headline. `/ by zero` after
   * "division by zero" is the clearest case; an index message ("Index 5 out of bounds
   * for length 2") genuinely adds the numbers, so it is kept.
   */
  private def messageIsRedundant(t: Throwable): Boolean = t match {
    case _: ArithmeticException if isDivideByZero(t) => true
    case _: StackOverflowError                       => true
    case _: OutOfMemoryError                         => true
    case _                                           => false
  }

  /** Extra context worth saying once, where the plain message leaves a user stuck. */
  private def note(t: Throwable): Option[String] = (t match {
    case _: StackOverflowError   => Some("runtime.stackOverflowNote")
    case _: NullPointerException => Some("runtime.nullReferenceNote")
    case _                       => None
  }).map(Message.apply)

  /**
   * Whether a stack frame is one the user's own source produced.
   *
   * A script compiles to `<name>Main` with a synthesized `start` wrapper and a
   * `main(String[])` entry point around the user's top level, so those frames repeat
   * the same file with either no line number or the line of the top-level statement
   * that started everything. Drop the ones carrying no position; keep the rest, since
   * for a script whose body IS `main` the useful line lives there.
   */
  private def isUserFrame(f: StackTraceElement): Boolean = {
    val cls = f.getClassName
    if (hiddenPrefixes.exists(cls.startsWith)) return false
    if (f.getFileName == null || !f.getFileName.endsWith(".on")) return false
    if (f.getLineNumber <= 0) return false
    // `start` is a wrapper; it is never shown as a step of the call path.
    !isStartFrame(f)
  }

  /** The synthesized `start` of a script class, with a position. */
  private def isStartFrame(f: StackTraceElement): Boolean =
    f.getClassName.endsWith("Main") && f.getMethodName == "start" &&
      f.getFileName != null && f.getFileName.endsWith(".on") && f.getLineNumber > 0 &&
      !hiddenPrefixes.exists(f.getClassName.startsWith)

  /**
   * The frame a failure is reported at: the first frame the user's own source produced.
   * Its file name is the bare name the compiler records (`summary_test.on`), not a path;
   * callers that know which file that is (the script being run, a project's test) map it
   * back to one.
   *
   * The top-level statements of a script (and so of every `onion test` file) run inside
   * the synthesized `start`, whose frame carries the line of the statement being run. It
   * is never a step of the call path, but when nothing else in the trace is the user's,
   * it IS the position: `Assert::isTrue(x)` written at the top level used to be reported
   * with no line at all (FRICTION F12). A failed `Assert::` call throws from inside
   * `onion.Assert`, whose frames the filter drops, so what is left is the assertion's line.
   */
  def firstUserFrame(t: Throwable): Option[StackTraceElement] =
    t.getStackTrace.find(f => isUserFrame(f) || isStartFrame(f))

  /** Line `line` (1-based) of `path`, without its line terminator, or None if unreadable. */
  def sourceLine(path: java.nio.file.Path, line: Int): Option[String] =
    if (line <= 0) None
    else try {
      val reader = java.nio.file.Files.newBufferedReader(path, java.nio.charset.StandardCharsets.UTF_8)
      try {
        var n = 1
        var text = reader.readLine()
        while (text != null && n < line) { text = reader.readLine(); n += 1 }
        Option(text).map(_.stripTrailing()).filter(_.trim.nonEmpty)
      } finally reader.close()
    } catch {
      case _: java.io.IOException | _: java.nio.file.InvalidPathException | _: SecurityException => None
    }

  /** The source line under a headline, the way compile diagnostics show it: `  12 | text`. */
  def excerpt(line: Int, text: String): String = s"  $line | $text"

  /**
   * Renders `t` for an end user. `scriptName` is used only when no frame carries a
   * position, so the message still says which script failed; when the first user frame
   * is in that script, its source line is shown under the headline.
   */
  def render(t: Throwable, scriptName: String): String = {
    val sb = new StringBuilder
    val headline = friendlyName(t) match {
      case Some(name) => name
      case None       => simpleName(t)
    }
    val message = Option(t.getMessage).map(withoutSlotNames).filter(_.nonEmpty)

    val located = firstUserFrame(t)
    val frames = t.getStackTrace.filter(isUserFrame)
    val where = located
      .map(f => s"${f.getFileName}:${f.getLineNumber}")
      .getOrElse(scriptName)

    sb.append(s"$where: error: $headline")
    // Only add the JVM's own message when it carries information the headline does not.
    // Comparing the two strings cannot work — the headline is localized while the JVM
    // message is always English ("ゼロ除算: / by zero"). Decide per exception type
    // instead: for these, the class alone says everything and the message is noise.
    if (!messageIsRedundant(t)) message.foreach(m => sb.append(s": $m"))
    sb.append('\n')
    // The line itself, as a compile diagnostic shows it, when the frame is in the script
    // being run (the frame records a bare file name, so match on that).
    located.foreach { f =>
      scriptPath(scriptName).filter(_.getFileName.toString == f.getFileName).foreach { path =>
        sourceLine(path, f.getLineNumber).foreach(text => sb.append(excerpt(f.getLineNumber, text)).append('\n'))
      }
    }

    // The frames below the first are the call path that reached it; a stack overflow
    // repeats them endlessly, so cap it and say so.
    val rest = frames.filterNot(f => located.exists(_ eq f))
    val shown = rest.take(10)
    shown.foreach { f =>
      sb.append("  " + Message("runtime.calledFrom",
        Array[Any](f.getFileName, Integer.valueOf(f.getLineNumber), sourceMethodName(f.getMethodName))) + "\n")
    }
    if (rest.length > shown.length) {
      sb.append("  " + Message("runtime.moreFrames",
        Integer.valueOf(rest.length - shown.length)) + "\n")
    }

    note(t).foreach(n => sb.append(s"  note: $n\n"))
    if (located.isEmpty) {
      sb.append("  note: " + Message("runtime.noUserFrames") + "\n")
    } else {
      sb.append("  " + Message("runtime.stacktraceHint") + "\n")
    }
    sb.toString
  }

  /**
   * Drops a JVM slot name (`because "<local4>" is null`) from a null message: a local with
   * no LocalVariableTable entry, such as a compiler-made temporary or any local under
   * `-g:none`, names nothing the user can find in the source (#3104).
   */
  private def withoutSlotNames(m: String): String =
    m.replaceAll(""" because "<local\d+>" is null""", "")

  /**
   * The name the user wrote for a frame's method. A default argument is computed by a
   * synthesized method (`f$default$1$A`); its frame is shown as the method it belongs to
   * (`f`), never under a name the user did not write (#2548).
   */
  def sourceMethodName(name: String): String =
    onion.compiler.toolbox.TypeFormatting.sourceMethodName(name)

  private def scriptPath(scriptName: String): Option[java.nio.file.Path] =
    try Option(java.nio.file.Paths.get(scriptName)).filter(_.getFileName != null)
    catch { case _: java.nio.file.InvalidPathException => None }

  private def simpleName(t: Throwable): String = {
    val n = t.getClass.getName
    val short = n.substring(n.lastIndexOf('.') + 1).replace('$', '.')
    short
  }
}
