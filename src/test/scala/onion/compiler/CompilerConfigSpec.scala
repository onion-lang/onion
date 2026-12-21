package onion.compiler

import onion.compiler.CompilerTestApi.*
import scala.jdk.CollectionConverters.*

import org.scalatest.funsuite.AnyFunSuite

class CompilerConfigSpec extends AnyFunSuite:
  test("editor analysis never runs the current document's contracts"):
    val path = java.util.List.of("lib")
    val editor = CompilerConfig.forEditor(path)
    assert(!editor.runContracts())
    assert(editor.maxErrorReports() == 100)
    val normal = CompilerConfig.basic(path, null, "UTF-8", "", 100)
    assert(normal.runContracts())
    assert(normal.contracts() == ContractMode.Check)
    assert(normal.contractSamples() == 40 && normal.contractSeed() == 42L)
    assert(normal.contractTimeoutMillis() == 10000L && normal.emitDebugInfo())
    assert(normal.withRunContracts(false) == editor)
    assert(normal.withRunContracts(false).hashCode == editor.hashCode)
    assert(normal != editor)

  test("classpath and warning changes preserve all other settings"):
    val base = new CompilerConfig(Seq("local"), null, "UTF-8", "", 10)
      .withContracts(ContractMode.Runtime).withEmitDebugInfo(false)
    val withJar = CompilerConfig.withJars(base, java.util.List.of("extra"))
    val quiet = CompilerConfig.withWarningLevel(withJar, WarningLevel.Off)
    assert(base.classPath().asScala.toSeq == Seq("local"))
    assert(quiet.classPath().asScala.toSeq == Seq("local", "extra"))
    assert(base.warningLevel() == WarningLevel.On && quiet.warningLevel() == WarningLevel.Off)
    assert(!quiet.emitDebugInfo() && quiet.contracts() == ContractMode.Runtime)
    assert(CompilerConfig.withJars(base, java.util.List.of[String]()) eq base)

  test("the reserved verification mode parses but cannot be selected"):
    assert(Option(ContractMode.fromNameOrNull("VERIFY")) == Some(ContractMode.Verify))
    assert(!ContractMode.isAvailable(ContractMode.Verify))
    assert(Option(ContractMode.fromNameOrNull("bad")).isEmpty)
    assert(ContractMode.accepted().map(ContractMode.flagName) == Seq("off", "check", "runtime"))
