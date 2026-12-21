package onion.compiler

import org.scalatest.funspec.AnyFunSpec

import scala.collection.mutable.ArrayBuffer
import scala.jdk.CollectionConverters.*

class CompilerHelpersSpec extends AnyFunSpec:
  it("resolves explicit, wildcard and default-package imports") {
    val explicit = new ImportItem("Key", java.util.List.of("app", "Key"))
    assert(explicit.resolve("Key") == "app.Key")
    assert(explicit.resolve("Other") == null)
    assert(explicit == new ImportItem("Key", Array("app", "Key")))
    assert(new ImportItem("*", java.util.List.of("app", "*")).resolve("Other") == "app.Other")
    assert(new ImportItem("*", java.util.List.of("*")).resolve("Other") == "Other")
    assert(new ImportItem("*", java.util.List.of[String]()).resolve("Other") == null)
  }

  it("reads the default imports in order without blank lines or comments") {
    val entries = DefaultStaticImports.names().asScala.toList
    assert(entries == DefaultStaticImports.classes().asScala.toList)
    assert(entries.take(2) == List("java.lang.Math", "onion.IO"))
    assert(entries.contains("onion.Strings"))
    assert(entries.forall(s => s.nonEmpty && s == s.trim && !s.startsWith("#") && !s.startsWith("//")))
  }

  it("interns symbols by name") {
    val first = Symbol("first")
    assert(first.name() == "first")
    assert(first eq Symbol(new String("first")))
    assert(first ne Symbol("second"))
  }

  it("runs each processor's hooks and creates its own environment before its body") {
    val events = ArrayBuffer.empty[String]
    val first = new Processor[String, String, String]:
      override def preprocess(s: String): Unit = events += "pre"
      def newEnvironment(s: String): String =
        events += "environment"
        s.toUpperCase(java.util.Locale.ROOT)
      def processBody(s: String, env: String): String =
        events += "body"
        s + env
      override def postprocess(s: String, result: String): Unit = events += result
    val second = new Processor[String, String, Integer]:
      def newEnvironment(s: String): Integer = s.length
      def processBody(s: String, length: Integer): String =
        events += "second"
        s + length
    assert(first.andThen(second).process("abc") == "abcABC6")
    assert(events.toList == List("pre", "environment", "body", "abcABC", "second"))
  }
