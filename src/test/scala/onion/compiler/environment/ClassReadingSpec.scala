package onion.compiler.environment

import onion.compiler.{ClassTable, TypedAST}

import java.net.URI
import java.nio.file.{FileSystems, Files, Path}
import org.scalatest.funspec.AnyFunSpec
import scala.jdk.CollectionConverters.*

class ClassReadingSpec extends AnyFunSpec {
  private val classPath = System.getProperty("java.class.path")

  private def shown(t: TypedAST.Type): String = if (t == null) "null" else t.name

  private def shownParams(tps: Array[TypedAST.TypeParameter]): String =
    tps.map(tp => s"${tp.name}<:${Option(tp.upperBound.orElse(null)).map(shown).getOrElse("-")}${tp.constraints.asScala.map(_.name).mkString("{", ",", "}")}").mkString("[", ",", "]")

  /** What the checker sees of a class, as text. */
  private def render(c: TypedAST.ClassType): String =
    try renderClass(c) catch { case _: StackOverflowError => "stack overflow" }

  private def renderClass(c: TypedAST.ClassType): String = {
    if (c == null) return "absent"
    val out = new StringBuilder
    out ++= s"${c.name} mod=${c.modifier} iface=${c.isInterface} ${shownParams(c.typeParameters)}\n"
    out ++= s"  super ${shown(c.superClass)}; interfaces ${c.interfaces.asScala.map(shown).mkString(",")}\n"
    out ++= s"  members ${c.memberClassNames.asScala.mkString(",")}; permits ${c.javaPermittedSubclassNames.asScala.mkString(",")}\n"
    c.methods.asScala.map { m =>
      val defaults = m.argumentsWithDefaults.map(a => s"${a.name}:${shown(a.argType)}${if (a.defaultValue.isPresent) "=" else ""}").mkString(",")
      val contract = m match {
        case a: AsmRefs.AsmMethodRef => s" contract=${a.contract}"
        case _                       => ""
      }
      s"  def ${m.name}${shownParams(m.typeParameters)}(${m.arguments.map(shown).mkString(",")}): ${shown(m.returnType)} " +
        s"mod=${m.modifier} vararg=${m.isVararg} java=${m.isJavaOrigin} [$defaults]$contract"
    }.sorted.foreach(line => out ++= line + "\n")
    c.fields.map(f => s"  field ${f.name}: ${shown(f.`type`)} mod=${f.modifier}").sorted.foreach(line => out ++= line + "\n")
    c.constructors.map(k => s"  new${shownParams(k.typeParameters)}(${k.getArgs.map(shown).mkString(",")}) mod=${k.modifier} vararg=${k.isVararg}")
      .sorted.foreach(line => out ++= line + "\n")
    out.toString
  }

  /** The public top-level classes of a few JDK packages, and every class of the compiler's runtime library. */
  private lazy val classNames: Seq[String] = {
    val jrt = FileSystems.getFileSystem(URI.create("jrt:/"))
    val jdk = Seq("java/lang", "java/util", "java/util/function", "java/util/stream", "java/io", "java/time").flatMap { pkg =>
      val dir = jrt.getPath("modules", "java.base", pkg)
      Files.list(dir).iterator().asScala.map(_.getFileName.toString)
        .filter(n => n.endsWith(".class") && !n.contains("$") && n != "module-info.class")
        .map(n => pkg.replace('/', '.') + "." + n.stripSuffix(".class")).toSeq.sorted
    }
    val io = getClass.getClassLoader.getResource("onion/IO.class")
    val runtime =
      if (io == null || io.getProtocol != "file") Nil
      else {
        val root = Path.of(io.toURI).getParent
        Files.list(root).iterator().asScala.map(_.getFileName.toString).filter(_.endsWith(".class"))
          .map(n => "onion." + n.stripSuffix(".class")).toSeq.sorted
      }
    jdk ++ runtime
  }

  describe("class reading across independent class tables") {
    it("is the reading this build runs") {
      assert(MemberTypes.reader.getClass == classOf[OnionClassReading], "onion.compiler.environment.OnionClassReading is not on the classpath")
    }

    it("finds runtime classes to compare") {
      assert(classNames.exists(_.startsWith("onion.")))
    }

    it("reads each class file alike") {
      val inOnion = new ClassTable(classPath)
      val onionViews = classNames.map(n => n -> render(inOnion.loadOrNull(n)))
      val secondViews = {
        val second = new ClassTable(classPath)
        classNames.map(n => n -> render(second.loadOrNull(n)))
      }
      onionViews.lazyZip(secondViews).foreach { case ((name, a), (_, b)) => assert(a == b, name) }
      val unread = onionViews.filter { case (_, v) => v == "absent" || v == "stack overflow" }.map(_._1)
      assert(unread.size * 20 < classNames.size, s"too few classes read: ${unread.mkString(", ")}")
      info(s"${classNames.size} classes compared; not read: ${unread.mkString(", ")}")
    }

    it("reads each class alike through reflection") {
      val reflected = Seq("java.util.HashMap", "java.util.ArrayList", "java.lang.StringBuilder", "java.lang.Integer",
        "java.util.stream.Collectors", "java.util.Optional", "java.util.concurrent.ConcurrentHashMap",
        "java.util.function.BiFunction", "onion.Result", "onion.Outcome")
      val onionViews = {
        val table = new ClassTable(classPath)
        reflected.map(n => render(onion.compiler.ScalaAstInterop.reflectedClass(Class.forName(n), table)))
      }
      val secondViews = {
        val table = new ClassTable(classPath)
        reflected.map(n => render(onion.compiler.ScalaAstInterop.reflectedClass(Class.forName(n), table)))
      }
      reflected.indices.foreach(i => assert(onionViews(i) == secondViews(i), reflected(i)))
    }

    it("finds the same packages") {
      val pkgs = Seq("java.util", "java.util.function", "onion", "onion.compiler", "scala.collection", "org.objectweb.asm",
        "no.such.pkg", "java.nothing", "org")
      val inOnion = new ClassFileTable(classPath)
      val answers = pkgs.map(inOnion.packageExists)
      val expected = {
        val second = new ClassFileTable(classPath)
        pkgs.map(second.packageExists)
      }
      assert(answers == expected)
    }
  }
}
