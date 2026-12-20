package onion.compiler.parser

/**
 * Classifies unsupported control-flow forms that have direct Onion alternatives.
 *
 * The rules are written in Onion: `src/main/onion/onion/compiler/parser/ControlFlowHintRules.on`.
 */
private[compiler] object ControlFlowSyntaxHints {
  def classify(found: String, sourceLine: String): Option[SyntaxHint] =
    SyntaxHint.of(ControlFlowHintRules.classify(found, sourceLine))
}
