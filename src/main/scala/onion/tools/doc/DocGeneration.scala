package onion.tools.doc

/**
 * `oniondoc`'s work as the tool calls the part written in Onion
 * (`src/main/onion-late/onion/tools/doc/OnionDocGeneration.on`, a late source loaded by name):
 * reading doc comments, building the model of a file, rendering markdown and the pages.
 *
 * It has no Scala stand-in: `oniondoc` never runs while the compiler is built
 * (docs/design/self-hosting-tools.md).
 */
trait DocGeneration {
  /** A doc comment, with or without its delimiters, read into summary, body and tags. */
  def parseComment(raw: String): DocComment
  /** The documented types of one source file. */
  def model(sourceText: String, sourceName: String): DocFile
  /** Markdown as HTML. */
  def markdown(source: String): String
  /** The whole `index.html`. */
  def indexPage(files: java.util.List[DocFile]): String
  /** The whole page of one type. */
  def typePage(docType: DocType): String
}

object DocGeneration {
  private lazy val loaded: DocGeneration =
    try Class.forName("onion.tools.doc.OnionDocGeneration").getConstructor().newInstance().asInstanceOf[DocGeneration]
    catch { case _: ClassNotFoundException => null }

  /** The Onion code. A build always has it; only the step that compiles the late sources does not. */
  def onion: DocGeneration = {
    val found = loaded
    if (found == null) throw new IllegalStateException("onion.tools.doc.OnionDocGeneration is not on the classpath")
    found
  }

  // ---- The Scala values the Onion code builds and reads ----

  def comment(summary: String, body: String, tags: java.util.List[DocTag]): DocComment =
    DocComment(summary, body, scala.jdk.javaapi.CollectionConverters.asScala(tags).toList)

  def member(kind: String, name: String, signature: String, line: Int, doc: DocComment): DocMember =
    DocMember(kind, name, signature, line, Option(doc))

  def docType(
    kind: String, name: String, signature: String, line: Int, doc: DocComment,
    constructors: java.util.List[DocMember], methods: java.util.List[DocMember], fields: java.util.List[DocMember]
  ): DocType = {
    def list(xs: java.util.List[DocMember]) = scala.jdk.javaapi.CollectionConverters.asScala(xs).toList
    DocType(kind, name, signature, line, Option(doc), list(constructors), list(methods), list(fields))
  }

  def file(sourceName: String, types: java.util.List[DocType]): DocFile =
    DocFile(sourceName, scala.jdk.javaapi.CollectionConverters.asScala(types).toList)

  /** A Scala list as a Java one, in the same order; empty for null. */
  def list[A](xs: Seq[A]): java.util.List[A] =
    scala.jdk.javaapi.CollectionConverters.asJava(if (xs == null) Seq.empty[A] else xs)

  /** An option's value; null for none. */
  def orNull[A <: AnyRef](x: Option[A]): A = x.getOrElse(null.asInstanceOf[A])
}
