package onion.tools

import scala.jdk.CollectionConverters.*

import onion.compiler.{CompilerConfig, ContractMode}
import onion.tools.option.CommandLineParam

/**
 * The shared `onionc`/`onion` options as specs reach them. They are written in Onion
 * (`src/main/onion-late/onion/tools/OnionCompilerOptions.on`), a late source the test
 * compile does not see, so this reaches it by name.
 */
object OnionOptions {
  private lazy val options: Class[?] = Class.forName("onion.tools.OnionCompilerOptions")

  private def constant(name: String): String =
    try options.getField(name).get(null).asInstanceOf[String]
    catch { case _: NoSuchFieldException => options.getMethod(name).invoke(null).asInstanceOf[String] }

  def DEFAULT_ENCODING: String = constant("DEFAULT_ENCODING")
  def CONTRACTS: String = constant("CONTRACTS")

  /** Whether `option` takes a value (`--contracts check`), as both front ends parse it. */
  def takesValue(option: String): Boolean =
    options.getMethod("takesValue", classOf[String]).invoke(null, option).asInstanceOf[Boolean]

  def parseContractMode(param: Option[CommandLineParam]): Option[ContractMode] =
    Option(options.getMethod("parseContractMode", classOf[CommandLineParam])
      .invoke(null, param.orNull).asInstanceOf[ContractMode])

  def configFrom(option: Map[String, CommandLineParam], outputDirectory: String, verbose: Boolean): Option[CompilerConfig] =
    Option(options.getMethod("configFrom", classOf[java.util.Map[?, ?]], classOf[String], classOf[Boolean], classOf[Boolean])
      .invoke(null, option.asJava, outputDirectory, Boolean.box(verbose), Boolean.box(true)).asInstanceOf[CompilerConfig])
}
