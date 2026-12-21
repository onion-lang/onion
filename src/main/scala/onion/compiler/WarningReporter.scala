/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

import scala.jdk.CollectionConverters.*

/**
 * The warnings of one compilation, kept by Onion code
 * (`src/main/onion-late/onion/compiler/OnionWarningLog.on`, a late source loaded by name).
 * Each category has its own method, which words the message.
 */
trait WarningLog {
  def setSourceFile(file: String): Unit
  /** `source` overrides the current source file when not null. */
  def report(category: WarningCategory, location: Location, message: String, source: String): Unit
  /** How many warnings there are now: a mark for [[dropSince]]. */
  def mark(): Int
  /** Forgets the warnings reported after `mark`. */
  def dropSince(mark: Int): Unit
  def warnings: java.util.List[CompileWarning]
  def clear(): Unit
  /** W0004; `alternative` is null when there is none. */
  def deprecatedFeature(location: Location, feature: String, alternative: String): Unit
  def unusedVariable(location: Location, name: String): Unit
  def unusedImport(location: Location, importName: String): Unit
  def unreachableCode(location: Location): Unit
  def shadowedVariable(location: Location, name: String, originalLocation: Location): Unit
  def unusedParameter(location: Location, name: String): Unit
  def emptyBlock(location: Location, blockType: String): Unit
  def redundantCast(location: Location, fromType: String, toType: String): Unit
  def possibleNullDereference(location: Location, expression: String): Unit
  def unnecessaryConversion(location: Location, fromType: String, toType: String): Unit
  def nullToNonNullable(location: Location, typeName: String): Unit
  def uncheckedCast(location: Location, fromType: String, toType: String): Unit
  def suspiciousInterpolation(location: Location, snippet: String): Unit
  def discardedTopLevelStatements(location: Location, count: Int): Unit
  def platformUnboxing(location: Location, boxedTypeName: String, primitiveTypeName: String): Unit
  def discardedBuilderResult(location: Location, className: String, methodName: String): Unit
  def extensionMethodShadowed(location: Location, receiverName: String, methodName: String, arity: Int): Unit
  def libraryEffectTableMalformed(source: String, location: Location, message: String): Unit
  def libraryEffectTableForeignClass(source: String, location: Location, message: String): Unit
}

/**
 * Collects and manages compiler warnings. The warnings are kept, and their messages
 * worded, by the [[WarningLog]] written in Onion.
 *
 * @param level The warning level (Off, On, Error)
 * @param suppressedCategories Categories to suppress
 */
class WarningReporter(
  level: WarningLevel = WarningLevel.On,
  suppressedCategories: Set[WarningCategory] = Set.empty
) {
  private val log: WarningLog = WarningReporter.create(level == WarningLevel.Off, suppressedCategories.asJava)

  def setSourceFile(file: String): Unit = log.setSourceFile(file)

  /** `source` overrides the current source file, for a warning about some other file
   *  (a library jar's effect table). The same warning at the same place is reported once:
   *  a lambda body can be typed more than once while overloads are tried against it (#2452). */
  def report(category: WarningCategory, location: Location, message: String, source: String = null): Unit =
    log.report(category, location, message, source)

  /** Runs `block` and forgets the warnings it reported: for typing that is only a try
   *  (an overload a lambda is tried against), whose chosen result is typed again (#2452). */
  def discarding[A](block: => A): A = {
    val before = log.mark()
    try block
    finally log.dropSince(before)
  }

  def deprecatedFeature(location: Location, feature: String, alternative: Option[String] = None): Unit =
    log.deprecatedFeature(location, feature, alternative.orNull)
  def unusedVariable(location: Location, name: String): Unit = log.unusedVariable(location, name)
  def unusedImport(location: Location, importName: String): Unit = log.unusedImport(location, importName)
  def unreachableCode(location: Location): Unit = log.unreachableCode(location)
  def shadowedVariable(location: Location, name: String, originalLocation: Location): Unit = log.shadowedVariable(location, name, originalLocation)
  def unusedParameter(location: Location, name: String): Unit = log.unusedParameter(location, name)
  def emptyBlock(location: Location, blockType: String): Unit = log.emptyBlock(location, blockType)
  def redundantCast(location: Location, fromType: String, toType: String): Unit = log.redundantCast(location, fromType, toType)
  def possibleNullDereference(location: Location, expression: String): Unit = log.possibleNullDereference(location, expression)
  def unnecessaryConversion(location: Location, fromType: String, toType: String): Unit = log.unnecessaryConversion(location, fromType, toType)
  def nullToNonNullable(location: Location, typeName: String): Unit = log.nullToNonNullable(location, typeName)
  def uncheckedCast(location: Location, fromType: String, toType: String): Unit = log.uncheckedCast(location, fromType, toType)
  def suspiciousInterpolation(location: Location, snippet: String): Unit = log.suspiciousInterpolation(location, snippet)
  def discardedTopLevelStatements(location: Location, count: Int): Unit = log.discardedTopLevelStatements(location, count)
  def platformUnboxing(location: Location, boxedTypeName: String, primitiveTypeName: String): Unit = log.platformUnboxing(location, boxedTypeName, primitiveTypeName)
  def discardedBuilderResult(location: Location, className: String, methodName: String): Unit = log.discardedBuilderResult(location, className, methodName)
  def extensionMethodShadowed(location: Location, receiverName: String, methodName: String, arity: Int): Unit = log.extensionMethodShadowed(location, receiverName, methodName, arity)
  def libraryEffectTableMalformed(source: String, location: Location, message: String): Unit = log.libraryEffectTableMalformed(source, location, message)
  def libraryEffectTableForeignClass(source: String, location: Location, message: String): Unit = log.libraryEffectTableForeignClass(source, location, message)

  def getWarnings: Seq[CompileWarning] = log.warnings.asScala.toSeq

  def hasWarnings: Boolean = !log.warnings.isEmpty

  def warningCount: Int = log.warnings.size

  /** Returns true if warnings should be treated as errors. */
  def treatAsErrors: Boolean = level == WarningLevel.Error

  /** Prints all warnings to stderr. */
  def printWarnings(): Unit = {
    val all = getWarnings
    all.foreach(w => System.err.println(w.formatted))
    if (all.nonEmpty) System.err.println(s"${all.size} warning(s)")
  }

  def clear(): Unit = log.clear()
}

object WarningReporter {
  private lazy val implementation: java.lang.reflect.Constructor[?] =
    try Class.forName("onion.compiler.OnionWarningLog").getConstructor(classOf[Boolean], classOf[java.util.Set[?]])
    catch { case e: ClassNotFoundException => throw new IllegalStateException(s"internal error: ${e.getMessage} is not on the classpath", e) }

  private def create(off: Boolean, suppressed: java.util.Set[WarningCategory]): WarningLog =
    implementation.newInstance(java.lang.Boolean.valueOf(off), suppressed).asInstanceOf[WarningLog]

  /**
   * Creates a WarningReporter that suppresses all warnings.
   */
  def silent: WarningReporter = new WarningReporter(WarningLevel.Off)

  /**
   * Creates a WarningReporter with default settings.
   */
  def default: WarningReporter = new WarningReporter(WarningLevel.On)

  /**
   * Creates a WarningReporter that treats warnings as errors.
   */
  def strict: WarningReporter = new WarningReporter(WarningLevel.Error)
}
