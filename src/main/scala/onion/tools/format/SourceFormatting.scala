package onion.tools.format

import onion.compiler.StandIns

/**
 * The formatter behind `onion fmt` and the language server's format-on-save, as the tools
 * call the part written in Onion (`src/main/onion-late/onion/tools/format/OnionSourceFormatting.on`,
 * a late source loaded by name). [[OnionFormatter]] keeps its Scala `standIn...` bodies as the
 * stand-in for a compiler built without the Onion class.
 */
trait SourceFormatting {
  /** The formatted text of `source`; the same text when no rule applies. */
  def format(source: String): String
  /** Every token and comment, in order, as `(kind, image)` pairs (`-1` for a comment). */
  def signature(source: String): java.util.List[Object]
}

object SourceFormatting {
  private val chosen: SourceFormatting =
    if (System.getProperty("onion.formatter", "onion") == "scala") null
    else
      try Class.forName("onion.tools.format.OnionSourceFormatting").getConstructor().newInstance().asInstanceOf[SourceFormatting]
      catch { case _: ClassNotFoundException => null }

  /** The formatter written in Onion; null in the build step that compiles it, with `-Donion.formatter=scala` and inside [[StandIns.run]]. */
  def inOnion: SourceFormatting = if (chosen == null || StandIns.forced) null else chosen

  /** The Onion answer, held to the stand-in's under `-Donion.standins=check`. */
  def choose[A](inOnion: SourceFormatting => A, standIn: => A): A = {
    val onion = SourceFormatting.inOnion
    if (onion == null) standIn
    else {
      val answer = inOnion(onion)
      if (StandIns.checking) {
        val expected = StandIns.run(standIn)
        if (answer != expected)
          throw new IllegalStateException(s"the parts written in Onion and their Scala stand-ins disagree: the format\n$answer\nagainst\n$expected")
      }
      answer
    }
  }

  /** A `(kind, image)` pair for [[SourceFormatting.signature]]. */
  def pair(kind: Int, image: String): Object = (kind, image)
}
