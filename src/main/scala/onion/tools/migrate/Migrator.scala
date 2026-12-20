package onion.tools.migrate

import scala.jdk.javaapi.CollectionConverters

/**
 * The rewrite rules behind `onion migrate`: one per pre-1.0 breaking change.
 *
 * The rules are written in Onion (`src/main/onion-late/onion/tools/migrate/OnionMigrationRules.on`,
 * reached through [[MigrationRules]], with each rule's full description); this object holds
 * the values they produce and the position arithmetic [[MigrateCommand]] needs.
 *
 * A rule works on the token stream, never on raw text, so a string or a comment that happens
 * to contain the old spelling is never touched. Everything outside the rewritten tokens is
 * copied byte for byte, and the result is re-lexed and compared with the original before
 * anything is written (see [[MigrateCommand]]).
 *
 * A rule finds the places that look like the old spelling. Whether one really is the old
 * spelling depends on names the rule cannot resolve, so [[MigrateCommand]] decides by
 * compiling: a file that compiles is never changed, and a rewrite is kept only if the
 * rewritten file compiles.
 */
object Migrator:

  /**
   * One rewrite: `length` characters at `offset` become `replacement`. `subject` names the old
   * spelling for messages (`` `ret` ``, `` `law` ``, `` `example` ``). A `clause` edit replaces
   * whole tokens with a different number of tokens, so it is checked by re-lexing the pieces
   * (see [[MigrateCommand]]), not token by token.
   */
  final case class Edit(
    offset: Int,
    length: Int,
    replacement: String,
    line: Int,
    column: Int,
    note: String,
    subject: String = "`ret`",
    clause: Boolean = false,
    oldSpelling: Option[String] = None,
    rewrittenAs: String = "rewritten as a contract predicate",
    places: Seq[(Int, Int)] = Seq.empty
  ):
    /** Every position a compile error may name for this edit: its own, and those of the edits folded into it. */
    def allPlaces: Seq[(Int, Int)] = (line, column) +: places

  /** A place a rule left alone, or could not change, with why. */
  final case class Note(line: Int, column: Int, message: String)

  /**
   * `text` is the source with every edit applied. `notes` are places a rule proved are not
   * the old spelling; they are reported, but need nothing from the user.
   */
  final case class Result(text: String, edits: Seq[Edit], notes: Seq[Note]):
    def changed: Boolean = edits.nonEmpty

  /**
   * `declared` holds the type names other files named alongside declare: a rewrite never
   * writes a bare name one of them could capture.
   *
   * `reported` holds the places the compiler reported an error at in `source` as written, once
   * a compile has run. A removed library call is rewritten only at such a place (#3116 block 5):
   * a call the compiler resolved, to a user's own `OnionMath` or an inherited `randomInt`, keeps
   * its meaning however the rest of the file fails.
   */
  def migrate(source: String, declared: Set[String] = Set.empty, reported: Option[Set[(Int, Int)]] = None): Result =
    MigrationRules.rules.migrate(source, MigrationRules.javaSet(declared),
      reported.map(places => MigrationRules.javaSet(places.map((l, c) => s"$l:$c"))).orNull).asInstanceOf[Result]

  /**
   * Where the character at `line`:`column` of `result.text` was in `source`, and the edit whose
   * replacement holds it, if one does: a compile of the rewritten text reports positions in
   * that text, which was never written to disk (#2765). A position inside an edit maps to the
   * edit's own start. `None` when no character sits at that position.
   */
  def origin(source: String, result: Result, line: Int, column: Int): Option[(Int, Int, Option[Edit])] =
    offsetOf(result.text, line, column).map { at =>
      var delta = 0
      var found: Option[Either[Int, Edit]] = None
      result.edits.sortBy(_.offset).foreach { e =>
        if found.isEmpty then
          val from = e.offset + delta
          if at < from then found = Some(Left(at - delta))
          else if at < from + e.replacement.length then found = Some(Right(e))
          else delta += e.replacement.length - e.length
      }
      found.getOrElse(Left(at - delta)) match
        case Left(offset) =>
          val (l, c) = lineColumnOf(source, offset)
          (l, c, None)
        case Right(e) => (e.line, e.column, Some(e))
    }

  /** `source` with only the clause edits of `result` applied: what the `ret` edits are checked against. */
  def withClausesOnly(source: String, result: Result): String =
    apply(source, result.edits.filter(_.clause))

  /**
   * The token images of `source`, comments included, for the before/after comparison: a
   * migration may change exactly the tokens it rewrote and nothing else.
   */
  def signature(source: String): Seq[String] =
    CollectionConverters.asScala(MigrationRules.rules.signature(source)).toSeq

  private[migrate] def apply(source: String, edits: Seq[Edit]): String =
    val out = new StringBuilder
    var cursor = 0
    edits.sortBy(_.offset).foreach { edit =>
      out ++= source.substring(cursor, edit.offset)
      out ++= edit.replacement
      cursor = edit.offset + edit.length
    }
    out ++= source.substring(cursor)
    out.toString

  /** The names `source` declares a type under (`class`, `interface`, `record`, `enum`). */
  def declaredTypes(source: String): Set[String] =
    CollectionConverters.asScala(MigrationRules.rules.declaredTypes(source)).toSet

  /**
   * The character offset of a token's position. The lexer counts a tab to the next multiple
   * of eight, as JavaCC does, so the column is not a character index; this walks the line
   * with the same rule. `None` when no character sits at that column (a `\u` escape shifts
   * the lexer's columns), and the caller then leaves the token alone.
   */
  private[migrate] def offsetOf(source: String, line: Int, column: Int): Option[Int] =
    var start = 0
    var current = 1
    while current < line && start >= 0 do
      start = source.indexOf('\n', start)
      if start >= 0 then start += 1
      current += 1
    if start < 0 then None
    else
      var i = start
      var col = 0
      var found: Option[Int] = None
      while found.isEmpty && i < source.length && source.charAt(i) != '\n' do
        col += 1
        if source.charAt(i) == '\t' then
          col -= 1
          col += 8 - (col % 8)
        if col == column then found = Some(i)
        i += 1
      found

  /** The lexer's line and column of the character at `offset`: the inverse of [[offsetOf]]. */
  private[migrate] def lineColumnOf(source: String, offset: Int): (Int, Int) =
    val lineStart = source.lastIndexOf('\n', offset - 1) + 1
    val line = 1 + (0 until lineStart).count(source.charAt(_) == '\n')
    var column = 0
    (lineStart to offset).foreach { i =>
      column += 1
      if source.charAt(i) == '\t' && i < offset then
        column -= 1
        column += 8 - (column % 8)
    }
    (line, column)

  /**
   * `Function1[A, B]` → `A -> B` (RFC #3319).
   *
   * `Function0[R]` is `() -> R`, `Function2[A, B, R]` is `(A, B) -> R`, and a function type
   * that is a parameter, or is made nullable, is put in parentheses. Only a `FunctionN` token
   * followed at once by `[` with N + 1 type arguments is rewritten; a qualified name
   * (`onion.Function1[...]`) and a name a named file declares itself are left alone.
   * Unlike the other rules this one cannot turn a program into another: the two spellings are
   * one type, so `onion migrate` applies it without asking the compiler first.
   */
  object FunctionTypeToArrow:
    def find(source: String, declared: Set[String] = Set.empty): Seq[Edit] =
      CollectionConverters.asScala(MigrationRules.rules.functionTypes(source, MigrationRules.javaSet(declared)))
        .toSeq.map(_.asInstanceOf[Edit])
