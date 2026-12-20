package onion.tools.migrate

import scala.jdk.javaapi.CollectionConverters

/**
 * The rewrite rules behind `onion migrate`, as the tool calls the part written in Onion
 * (`src/main/onion-late/onion/tools/migrate/OnionMigrationRules.on`, a late source loaded by
 * name). `onion migrate` never runs while the compiler builds its late sources, so nothing
 * stands in for it. Values cross as Java collections; [[Migrator.Edit]],
 * [[Migrator.Note]] and [[Migrator.Result]] are built by the helpers below.
 */
trait MigrationRules {
  /**
   * [[Migrator.migrate]]: a [[Migrator.Result]]. `reported` holds `line:column` strings, or
   * is null when no compile has run.
   */
  def migrate(source: String, declared: java.util.Set[String], reported: java.util.Set[String]): Object
  /** [[Migrator.FunctionTypeToArrow.find]]: a list of [[Migrator.Edit]]. */
  def functionTypes(source: String, declared: java.util.Set[String]): java.util.List[Object]
  /** [[Migrator.declaredTypes]]. */
  def declaredTypes(source: String): java.util.Set[String]
  /** [[Migrator.signature]]. */
  def signature(source: String): java.util.List[String]
}

object MigrationRules {
  /** The rules; loaded on first use. */
  lazy val rules: MigrationRules =
    try Class.forName("onion.tools.migrate.OnionMigrationRules").getConstructor().newInstance().asInstanceOf[MigrationRules]
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException("this compiler was built without its migration rules (onion.tools.migrate.OnionMigrationRules)", e)
    }

  // ---- Building the Scala values from Onion ----

  /** A [[Migrator.Edit]]; `oldSpelling` empty for none, `places` as line, column, line, column, ... */
  def edit(
    offset: Int, length: Int, replacement: String, line: Int, column: Int, note: String,
    subject: String, clause: Boolean, oldSpelling: String, rewrittenAs: String,
    places: java.util.List[Integer]
  ): Object = {
    val flat = CollectionConverters.asScala(places).map(_.intValue).toSeq
    Migrator.Edit(offset, length, replacement, line, column, note, subject, clause, Option(oldSpelling).filter(_.nonEmpty), rewrittenAs,
      flat.grouped(2).map(p => (p(0), p(1))).toSeq)
  }

  def note(line: Int, column: Int, message: String): Object = Migrator.Note(line, column, message)

  def result(text: String, edits: java.util.List[Object], notes: java.util.List[Object]): Object =
    Migrator.Result(text,
      CollectionConverters.asScala(edits).map(_.asInstanceOf[Migrator.Edit]).toSeq,
      CollectionConverters.asScala(notes).map(_.asInstanceOf[Migrator.Note]).toSeq)

  /** `set` as a Java set. */
  def javaSet(set: Set[String]): java.util.Set[String] = CollectionConverters.asJava(set)
}
