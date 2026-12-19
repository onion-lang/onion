package onion.tools.readiness.benchmark

import onion.compiler.OnionCompiler
import org.jline.terminal.Terminal
import org.objectweb.asm.ClassReader
import org.objectweb.asm.commons.GeneratorAdapter
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.analysis.Analyzer
import org.objectweb.asm.util.CheckClassAdapter

import java.io.File
import java.nio.file.{Files, Path, Paths}

final case class JvmRuntime(javaExecutable: Path, classPath: String)

object JvmRuntime:
  def current(): JvmRuntime =
    val executableName =
      if System.getProperty("os.name").toLowerCase.contains("win") then "java.exe"
      else "java"
    val executable =
      Paths.get(System.getProperty("java.home"), "bin", executableName)
        .toAbsolutePath
        .normalize()
    require(Files.isRegularFile(executable), s"Java executable not found: $executable")

    val classes = Vector(
      classOf[OnionCompiler],
      // The compiler's Onion-written classes: beside the Scala ones in onion.jar, but in a
      // classpath entry of their own when run from the build.
      classOf[onion.compiler.parser.OnionScanner],
      classOf[scala.Option[?]],
      classOf[scala.deriving.Mirror],
      classOf[ClassReader],
      classOf[GeneratorAdapter],
      classOf[ClassNode],
      classOf[Analyzer[?]],
      classOf[CheckClassAdapter],
      classOf[Terminal]
    )
    // The message bundle can sit in its own classpath entry (a resources directory beside
    // the classes directory), and the REPL reads it to greet the user.
    val entries =
      (classes.flatMap(codeLocation) ++ resourceLocation("errorMessage.properties")).distinct
    require(entries.nonEmpty, "no child-JVM classpath entries were resolved")
    JvmRuntime(executable, entries.mkString(File.pathSeparator))

  private def resourceLocation(name: String): Option[String] =
    Option(classOf[OnionCompiler].getClassLoader.getResource(name)).flatMap { url =>
      url.getProtocol match
        case "file" =>
          val file = Paths.get(url.toURI).toAbsolutePath.normalize()
          val depth = name.count(_ == '/') + 1
          Option((1 to depth).foldLeft(file)((path, _) => path.getParent)).map(_.toString)
        case "jar" =>
          val spec = url.getPath
          val end = spec.indexOf("!/")
          if end < 0 then None
          else Some(Paths.get(java.net.URI.create(spec.substring(0, end))).toAbsolutePath.normalize().toString)
        case _ => None
    }

  private def codeLocation(klass: Class[?]): Option[String] =
    Option(klass.getProtectionDomain)
      .flatMap(domain => Option(domain.getCodeSource))
      .flatMap(source => Option(source.getLocation))
      .map(location => Paths.get(location.toURI).toAbsolutePath.normalize().toString)
