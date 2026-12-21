package onion.compiler.pipeline

import java.io.{File, PrintStream}

/**
 * The text of a compile-time profile, as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/pipeline/OnionProfileText.on`, a late source loaded by
 * name). [[CompileProfileReporter]] delegates here.
 */
trait ProfileText {
  def verbose(profile: CompileProfile): String
  def text(profile: CompileProfile): String
  def json(profile: CompileProfile): String
}

object ProfileText {
  /** The version written in Onion. */
  val inOnion: ProfileText =
    try Class.forName("onion.compiler.pipeline.OnionProfileText").getConstructor().newInstance().asInstanceOf[ProfileText]
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: the compiler's Onion classes are missing (OnionProfileText)", e) }
}

object CompileProfileReporter {
  def report(profile: CompileProfile, settings: CompileProfileSettings): Unit = {
    if (!settings.enabled) return
    settings.output match
      case Some(path) if path.equalsIgnoreCase("stdout") =>
        Console.out.println(render(profile, settings.format))
      case Some(path) if path.equalsIgnoreCase("stderr") =>
        Console.err.println(render(profile, settings.format))
      case Some(path) =>
        writeToFile(path, render(profile, settings.format))
      case None =>
        Console.err.println(render(profile, settings.format))
  }

  def render(profile: CompileProfile, format: CompileProfileFormat): String =
    format match
      case CompileProfileFormat.Text => renderText(profile)
      case CompileProfileFormat.Json => renderJson(profile)

  def renderVerbose(profile: CompileProfile): String = ProfileText.inOnion.verbose(profile)

  private def renderText(profile: CompileProfile): String = ProfileText.inOnion.text(profile)

  private def renderJson(profile: CompileProfile): String = ProfileText.inOnion.json(profile)

  private def writeToFile(path: String, content: String): Unit = {
    val file = new File(path)
    val parent = file.getParentFile
    if (parent != null) parent.mkdirs()
    val out = new PrintStream(file)
    try out.print(content)
    finally out.close()
  }
}
