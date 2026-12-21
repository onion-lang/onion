/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler.optimization

import onion.compiler._
import onion.compiler.TypedAST._

import scala.jdk.CollectionConverters._

/**
 * Mutual Recursion Optimization
 *
 * Converts mutually recursive functions marked with @TailRecursive into a state machine.
 *
 * == Strategy ==
 *
 * For methods annotated with @TailRecursive that call each other:
 * 1. Detect mutual recursion groups (strongly connected components)
 * 2. Transform group into single method with state machine
 * 3. Each original method becomes a state in switch statement
 * 4. Tail calls become state transitions
 *
 * Example:
 * {{{
 * @TailRecursive
 * def isEven(n: Int): Boolean {
 *   if (n == 0) return true
 *   return isOdd(n - 1)
 * }
 *
 * @TailRecursive
 * def isOdd(n: Int): Boolean {
 *   if (n == 0) return false
 *   return isEven(n - 1)
 * }
 *
 * // Transformed to:
 * def isEven_isOdd(n: Int, state: Int): Boolean {
 *   while (true) {
 *     switch (state) {
 *       case 0: // isEven
 *         if (n == 0) return true
 *         n = n - 1
 *         state = 1 // transition to isOdd
 *         continue
 *       case 1: // isOdd
 *         if (n == 0) return false
 *         n = n - 1
 *         state = 0 // transition to isEven
 *         continue
 *     }
 *   }
 * }
 * }}}
 */
class MutualRecursionOptimization(config: CompilerConfig)
  extends Processor[Seq[ClassDefinition], Seq[ClassDefinition]] {

  class OptimizationEnvironment
  type Environment = OptimizationEnvironment

  private var warnings: Seq[CompileWarning] = Seq.empty

  /** Warnings accumulated by the most recent `process` call (e.g. a `@TailRecursive`
    * group that could not be optimized). Read after `process` returns.
    */
  def collectedWarnings: Seq[CompileWarning] = warnings

  def newEnvironment(source: Seq[ClassDefinition]): Environment =
    new OptimizationEnvironment

  def processBody(source: Seq[ClassDefinition], environment: OptimizationEnvironment): Seq[ClassDefinition] = {
    val optimizer = MutualRecursionOptimization.create(config)
    optimizer.optimize(source.asJava)
    warnings = optimizer.warnings().asScala.toSeq
    source
  }
}

object MutualRecursionOptimization {
  // The phase is written in Onion (`OnionMutualRecursionOptimization`, a late source,
  // loaded by name); the class above is how the pipeline calls it.
  private lazy val implementation: java.lang.reflect.Constructor[?] =
    OptimizationLoader.load("onion.compiler.optimization.OnionMutualRecursionOptimization")

  /** Whether the phase written in Onion is on the classpath; an internal error when it is not. */
  def isAvailable: Boolean = implementation != null

  private def create(config: CompilerConfig): ReportingClassOptimizer =
    try implementation.newInstance(config).asInstanceOf[ReportingClassOptimizer]
    catch { case e: java.lang.reflect.InvocationTargetException => throw e.getCause }
}
