package onion.tools.doc

import onion.compiler.StandIns

/**
 * `oniondoc`'s work as the tool calls the part written in Onion
 * (`src/main/onion-late/onion/tools/doc/OnionDocGeneration.on`, a late source loaded by name):
 * reading doc comments, building the model of a file, rendering markdown and the pages.
 *
 * [[DocComment]], [[DocModel]], [[Markdown]], [[SignatureRenderer]] and [[HtmlWriter]] keep
 * their Scala bodies as the stand-in for a build without the Onion class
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
  private val chosen: DocGeneration =
    if (System.getProperty("onion.doc", "onion") == "scala") null
    else
      try Class.forName("onion.tools.doc.OnionDocGeneration").getConstructor().newInstance().asInstanceOf[DocGeneration]
      catch { case _: ClassNotFoundException => null }

  /** The Onion code; null in a build without it, with `-Donion.doc=scala` and inside [[StandIns.run]]. */
  def inOnion: DocGeneration = if (chosen == null || StandIns.forced) null else chosen

  /** The Onion answer, held to the stand-in's under `-Donion.standins=check`. */
  def answer[A](inOnion: DocGeneration => A, standIn: => A): A = {
    val onion = DocGeneration.inOnion
    if (onion == null) standIn
    else {
      val result = inOnion(onion)
      if (StandIns.checking) {
        val expected = StandIns.run(standIn)
        if (result != expected)
          throw new IllegalStateException(s"the parts written in Onion and their Scala stand-ins disagree: oniondoc gave\n$result\nagainst\n$expected")
      }
      result
    }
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
