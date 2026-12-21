package onion.tools.doc

import java.io.{File, PrintWriter}
import java.nio.charset.StandardCharsets

/**
 * Writes a small static HTML documentation site to an output directory:
 * an `index.html` listing every type and one `<TypeName>.html` per type.
 * The pages are rendered by Onion code (`OnionDocGeneration`).
 */
object HtmlWriter {

  /** Write the whole site for the given documented files into `outDir`. */
  def write(files: List[DocFile], outDir: File): Unit = {
    if (!outDir.exists()) outDir.mkdirs()
    writeFile(new File(outDir, "index.html"), indexPage(files))
    for (t <- files.flatMap(_.types)) writeFile(new File(outDir, s"${t.name}.html"), typePage(t))
  }

  /** The whole `index.html`. */
  def indexPage(files: List[DocFile]): String = DocGeneration.onion.indexPage(DocGeneration.list(files))

  /** The whole page of one type. */
  def typePage(t: DocType): String = DocGeneration.onion.typePage(t)

  private def writeFile(f: File, content: String): Unit = {
    val w = new PrintWriter(f, StandardCharsets.UTF_8.name())
    try w.write(content) finally w.close()
  }
}
