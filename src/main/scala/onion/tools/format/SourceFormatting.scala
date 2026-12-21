package onion.tools.format

/**
 * The formatter behind `onion fmt` and the language server's format-on-save, written in Onion
 * (`src/main/onion-late/onion/tools/format/OnionSourceFormatting.on`, a late source loaded by
 * name). Neither tool runs while the compiler builds its late sources, so nothing stands in
 * for it: a compiler without the class cannot format.
 */
trait SourceFormatting {
  /** The formatted text of `source`; the same text when no rule applies. */
  def format(source: String): String
  /** Every token and comment, in order, as `(kind, image)` pairs (`-1` for a comment). */
  def signature(source: String): java.util.List[Object]
}

object SourceFormatting {
  /** The formatter; loaded on first use. */
  lazy val rules: SourceFormatting =
    try Class.forName("onion.tools.format.OnionSourceFormatting").getConstructor().newInstance().asInstanceOf[SourceFormatting]
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException("this compiler was built without its formatter (onion.tools.format.OnionSourceFormatting)", e)
    }

  /** A `(kind, image)` pair for [[SourceFormatting.signature]]. */
  def pair(kind: Int, image: String): Object = (kind, image)
}
