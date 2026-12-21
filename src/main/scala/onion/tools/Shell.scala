/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.tools

import java.util.List as JavaList

import scala.jdk.CollectionConverters.*

import onion.compiler.{CompiledClass, CompilerConfig}

/**
 * Compiles a script in memory and runs it. Written in Onion: `OnionShell`
 * (src/main/onion-late/onion/tools/OnionShell.on); this class is the entry point for its callers.
 */
class Shell (val classLoader: ClassLoader, val classpath: Seq[String]) {
  private val config: CompilerConfig = Shell.parts.config(classpath.asJava)

  def run(script: String, fileName: String, args: Array[String]): Shell.Result =
    Shell.parts.runScript(classLoader, classpath.asJava, config, script, fileName, args)

  /** Compile-only check: true if the script compiles with no errors (does NOT
   *  run it). Used by the sample-corpus regression test so a sample that stops
   *  compiling is caught even if it would read stdin or loop when run. */
  def compiles(script: String, fileName: String): Boolean =
    Shell.parts.compiles(classLoader, config, script, fileName)

  def run(classes: Seq[CompiledClass], args: Array[String]): Shell.Result =
    Shell.parts.runClasses(classLoader, classpath.asJava, classes.asJava, args)
}

/** [[Shell]], written in Onion. */
trait ShellParts {
  def config(classpath: JavaList[String]): CompilerConfig
  def runScript(loader: ClassLoader, classpath: JavaList[String], config: CompilerConfig, script: String, fileName: String,
                args: Array[String]): Shell.Result
  def compiles(loader: ClassLoader, config: CompilerConfig, script: String, fileName: String): Boolean
  def runClasses(loader: ClassLoader, classpath: JavaList[String], classes: JavaList[CompiledClass], args: Array[String]): Shell.Result
}

object Shell {
  def apply(classpath: Seq[String]): Shell = {
    new Shell(classOf[onion.compiler.OnionClassLoader].getClassLoader, classpath)
  }
  sealed abstract class Result
  case class Success(value: Any) extends Result
  case class Failure(code: Int) extends Result

  private[tools] lazy val parts: ShellParts =
    try Class.forName("onion.tools.OnionShell").getConstructor().newInstance().asInstanceOf[ShellParts]
    catch {
      case missing: ClassNotFoundException =>
        throw new IllegalStateException("internal error: this compiler was built without onion.tools.OnionShell", missing)
    }
}
