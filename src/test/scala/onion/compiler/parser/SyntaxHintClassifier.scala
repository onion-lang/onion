package onion.compiler.parser

import scala.jdk.CollectionConverters.*

private[compiler] final case class SyntaxHint(
  messageKey: String,
  arguments: Seq[String] = Seq.empty
)

private[compiler] object SyntaxHint {
  /** A hint as the rules give it: the message key, then its arguments; `null` is no hint. */
  def of(parts: java.util.List[String]): Option[SyntaxHint] =
    if (parts == null) None else Some(SyntaxHint(parts.get(0), parts.asScala.drop(1).toList))
}

/**
 * Classifies common foreign-syntax mistakes without parser or locale state.
 *
 * The rules are written in Onion: `src/main/onion/onion/compiler/parser/SyntaxHintRules.on`.
 */
private[compiler] object SyntaxHintClassifier {
  def classify(
    found: String,
    expected: String,
    context: String,
    sourceLine: String,
    precedingText: String = "",
    followingText: String = ""
  ): Option[SyntaxHint] =
    SyntaxHint.of(SyntaxHintRules.classify(found, expected, context, sourceLine, precedingText, followingText))
}
