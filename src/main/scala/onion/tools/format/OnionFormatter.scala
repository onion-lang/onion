package onion.tools.format

/**
 * A source formatter that normalises punctuation spacing and touches nothing else.
 *
 * The rules are written in Onion (`src/main/onion-late/onion/tools/format/OnionSourceFormatting.on`,
 * reached through [[SourceFormatting]]); this object is the entry point `onion fmt` and the
 * language server call, and the record of why the rules are what they are.
 *
 * Onion had no formatter of any kind. This one does considerably less than most, and the
 * boundary is where it is for a measured reason rather than a cautious one. The rule it
 * holds to is that '''whitespace no rule applies to is reproduced byte for byte''' — not
 * approximated, not re-derived from column numbers, copied.
 *
 * '''It does not reindent.''' The obvious design — compute indentation from brace depth —
 * was built and measured against the 171 programs in `run/`, and it rewrote 36% of their
 * lines. Almost all of that was wrong. Onion's continuations are not bracketed: an
 * expression body on the line after `=`, a method chain led by `.filter`, an expression
 * carried on by a trailing `+`, a `from re"…"` or `example { … }` clause under a record.
 * Nothing lexical distinguishes those from a misindented line, so a formatter that
 * computes indentation reindents correct code. Getting indentation right is left to the
 * parser-based formatter this is not.
 *
 * '''It does not move a line break.''' A newline can end a statement in Onion, so
 * re-wrapping is a semantic change, not a cosmetic one.
 *
 * '''It keeps runs of spaces, and tabs.''' Alignment inside a line is often deliberate, and
 * flattening it trades a real intent for a uniformity nobody asked for. What is left is the
 * punctuation that binds to what it touches: `f(a , b)` becomes `f(a, b)`, `f(- 1)` becomes
 * `f(-1)`, `"=" .rep(60)` becomes `"=".rep(60)`.
 *
 * '''No rule touches a bracket''', in either direction, and the corpus is why. Closing `f( a )`
 * up to `f(a)` reads like an improvement until you meet `new Employee( 1, …)` above
 * `new Employee(10, …)`, where the space is a right-aligned ID column. Closing `f (1)` up
 * reads like an improvement until you meet an enum whose cases are padded so their argument
 * lists line up — and there the padding is five spaces on one line and a single space on the
 * next, so not even "collapse a lone space" separates the typo from the intent. Across 182
 * sample programs those two rules fired dozens of times and every single firing was damage —
 * there was no misplaced bracket space in the corpus for them to fix. A rule with no true
 * positives is not a rule.
 *
 * What survives is small on purpose. Run over those same 182 programs the whole formatter
 * changes four lines: three stray spaces before a `.`, and one file missing its final
 * newline. That is the honest size of the problem a lexical formatter can see here.
 *
 * A missing newline at the end of the file is added, which is the one change to layout
 * outside a line it does make. An absent final newline is a defect rather than a style: it
 * is what makes a diff say `\ No newline at end of file`.
 *
 * '''Layout comes from the source text, not from newline tokens.''' Onion's lexer is
 * state-dependent and the parser drives those states, so a token manager run on its own
 * never emits the `EOL` tokens a parse would see — the first version of this produced every
 * file on a single line. Positions were the obvious substitute and are subtly wrong on their
 * own: JavaCC advances a column to the next multiple of eight for a tab, so rebuilding
 * whitespace from columns turned two tab-indented sample programs into eight-space-indented
 * ones — 110 lines of churn in one file, from a formatter that had just declared it would
 * not touch indentation. Whitespace is therefore sliced out of the original text.
 *
 * Comments survive because the lexer hands them over as special tokens attached to the
 * ''following'' token — which means a comment at the end of a file hangs off `EOF`, and an
 * implementation that stops at `EOF` deletes it without a word.
 *
 * Three properties are checked over the whole `run/` corpus rather than on toy inputs:
 * formatting is idempotent, every line break survives, and the token stream — kinds and
 * images, comments included — is unchanged, which for a whitespace-only formatter is what
 * "does not change the program" means. Note that those properties caught neither of the two
 * bugs above: dedenting a whole class body, or expanding every tab, is idempotent and
 * preserves every token. Running it over the corpus and reading the diff is what caught
 * both.
 */
object OnionFormatter:

  final case class FormatResult(text: String, changed: Boolean)

  def format(source: String): FormatResult =
    val text = SourceFormatting.rules.format(source)
    FormatResult(text, text != source)

  /** Every token and comment image, in order — the invariant a format must not disturb. */
  def signature(source: String): Seq[(Int, String)] =
    scala.jdk.javaapi.CollectionConverters.asScala(SourceFormatting.rules.signature(source)).toSeq
      .map(_.asInstanceOf[(Int, String)])
