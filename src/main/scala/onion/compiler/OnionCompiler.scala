/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

import onion.compiler.exceptions.CompilationException
import onion.compiler.pipeline.CompilationResult

/**
 * One compilation run through the compiler's phases. The phases and the loop that runs them
 * are written in Onion (`src/main/onion-late/onion/compiler/pipeline/PipelineRunner.on`,
 * docs/design/self-hosting-pipeline.md); [[OnionCompiler]] loads them by name.
 */
trait CompilerRun {
  def compile(sources: Seq[InputSource], config: CompilerConfig): CompilationResult
}

object CompilerRun {
  private lazy val implementation: Class[?] =
    try Class.forName("onion.compiler.pipeline.DefaultCompilerRun")
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException("internal error: the compiler's phases (DefaultCompilerRun) are missing from this build", e)
    }
  def create(): CompilerRun = implementation.getConstructor().newInstance().asInstanceOf[CompilerRun]
}

/**
 * The compiler's entry point for Scala callers: compiles sources and reports the result.
 * @author Kota Mizushima
 */
class OnionCompiler(val config: CompilerConfig) {
  def compile(fileNames: Array[String]): CompilationOutcome =
    compileDetailed(fileNames).toOutcome

  def compile(srcs: Seq[InputSource]): CompilationOutcome =
    compileDetailed(srcs).toOutcome

  def compileDetailed(fileNames: Array[String]): CompilationResult =
    compileDetailed(fileNames.iterator.map(new FileInputSource(_, sourceCharset)).toSeq)

  // The configured -encoding. Files used to be read in the platform default charset
  // whatever -encoding said.
  private def sourceCharset: java.nio.charset.Charset =
    try java.nio.charset.Charset.forName(config.encoding)
    catch { case _: Exception => java.nio.charset.Charset.defaultCharset() }

  def compileDetailed(srcs: Seq[InputSource]): CompilationResult = {
    val result = runPipeline(srcs)
    if (StandIns.checking) StandIns.compare(result, StandIns.run(runPipeline(srcs)))
    result
  }

  private def runPipeline(srcs: Seq[InputSource]): CompilationResult = CompilerRun.create().compile(srcs, config)

  def compileOrThrow(fileNames: Array[String]): Seq[CompiledClass] =
    compileDetailed(fileNames) match {
      case result if !result.hasErrors => result.classes
      case result => throw new CompilationException(result.allErrors)
    }

  def compileOrThrow(srcs: Seq[InputSource]): Seq[CompiledClass] =
    compileDetailed(srcs) match {
      case result if !result.hasErrors => result.classes
      case result => throw new CompilationException(result.allErrors)
    }
}
