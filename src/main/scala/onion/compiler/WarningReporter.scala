/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

import scala.collection.mutable.Buffer
import onion.compiler.toolbox.{Message => M}

/**
 * Collects and manages compiler warnings.
 *
 * @param level The warning level (Off, On, Error)
 * @param suppressedCategories Categories to suppress
 */
class WarningReporter(
  level: WarningLevel = WarningLevel.On,
  suppressedCategories: Set[WarningCategory] = Set.empty
) {
  private val warnings = Buffer[CompileWarning]()
  private val seen = scala.collection.mutable.HashSet[CompileWarning]()
  private var sourceFile: String = ""

  def setSourceFile(file: String): Unit = {
    sourceFile = file
  }

  /** `source` overrides the current source file, for a warning about some other file
   *  (a library jar's effect table). */
  def report(category: WarningCategory, location: Location, message: String, source: String = null): Unit = {
    if (level == WarningLevel.Off) return
    if (suppressedCategories.contains(category)) return

    // The same warning at the same place is reported once: a lambda body can be typed more
    // than once while overloads are tried against it (#2452).
    val warning = CompileWarning(if (source != null) source else sourceFile, location, category, message)
    if (seen.add(warning)) warnings += warning
  }

  /** Runs `block` and forgets the warnings it reported: for typing that is only a try
   *  (an overload a lambda is tried against), whose chosen result is typed again (#2452). */
  def discarding[A](block: => A): A = {
    val before = warnings.length
    try block
    finally {
      warnings.drop(before).foreach(seen.remove)
      warnings.dropRightInPlace(warnings.length - before)
    }
  }

  // Convenience methods for each warning category

  def unusedVariable(location: Location, name: String): Unit = {
    report(WarningCategory.UnusedVariable, location, M("warning.W0001", name))
  }

  def unusedImport(location: Location, importName: String): Unit = {
    report(WarningCategory.UnusedImport, location, M("warning.W0002", importName))
  }

  def unreachableCode(location: Location): Unit = {
    report(WarningCategory.UnreachableCode, location, M("warning.W0003"))
  }

  def deprecatedFeature(location: Location, feature: String, alternative: Option[String] = None): Unit = {
    val msg = alternative match {
      case Some(alt) => M("warning.W0004", feature, alt)
      case None => M("warning.W0004.noAlternative", feature)
    }
    report(WarningCategory.DeprecatedFeature, location, msg)
  }

  def shadowedVariable(location: Location, name: String, originalLocation: Location): Unit = {
    val origLoc = if (originalLocation != null) M("warning.W0005.original", originalLocation.line.toString) else ""
    report(WarningCategory.ShadowedVariable, location, M("warning.W0005", name, origLoc))
  }

  def unusedParameter(location: Location, name: String): Unit = {
    report(WarningCategory.UnusedParameter, location, M("warning.W0006", name))
  }

  def emptyBlock(location: Location, blockType: String): Unit = {
    report(WarningCategory.EmptyBlock, location, M("warning.W0007", blockType))
  }

  def redundantCast(location: Location, fromType: String, toType: String): Unit = {
    report(WarningCategory.RedundantCast, location, M("warning.W0008", fromType, toType))
  }

  def possibleNullDereference(location: Location, expression: String): Unit = {
    report(WarningCategory.PossibleNullDeref, location, M("warning.W0009", expression))
  }

  def unnecessaryConversion(location: Location, fromType: String, toType: String): Unit = {
    report(WarningCategory.UnnecessaryConversion, location, M("warning.W0010", fromType, toType))
  }

  def nullToNonNullable(location: Location, typeName: String): Unit = {
    report(WarningCategory.NullToNonNullable, location,
      M("warning.W0012", typeName))
  }

  def uncheckedCast(location: Location, fromType: String, toType: String): Unit = {
    report(WarningCategory.UncheckedCast, location, M("warning.W0011", fromType, toType))
  }

  def suspiciousInterpolation(location: Location, snippet: String): Unit = {
    report(WarningCategory.SuspiciousInterpolation, location,
      M("warning.W0013", snippet))
  }

  def discardedTopLevelStatements(location: Location, count: Int): Unit = {
    val key = if (count == 1) "warning.W0014.one" else "warning.W0014.many"
    report(WarningCategory.DiscardedTopLevelStmts, location,
      M(key, count.toString))
  }

  def platformUnboxing(location: Location, boxedTypeName: String, primitiveTypeName: String): Unit = {
    report(WarningCategory.PlatformUnboxing, location,
      onion.compiler.toolbox.Message("warning.W0015", boxedTypeName, primitiveTypeName))
  }

  def discardedBuilderResult(location: Location, className: String, methodName: String): Unit = {
    report(WarningCategory.DiscardedBuilderResult, location,
      M("warning.W0019", className, methodName))
  }

  def extensionMethodShadowed(location: Location, receiverName: String, methodName: String, arity: Int): Unit = {
    report(WarningCategory.ExtensionMethodShadowed, location,
      M("warning.W0020", Array[Any](receiverName, methodName, arity.toString)))
  }

  /** A library jar's `META-INF/onion/effect-table.txt` does not parse; it was ignored. */
  def libraryEffectTableMalformed(source: String, location: Location, message: String): Unit = {
    report(WarningCategory.LibraryEffectTableMalformed, location, message, source)
  }

  /** A library jar's effect table names classes outside the jar; those lines were ignored. */
  def libraryEffectTableForeignClass(source: String, location: Location, message: String): Unit = {
    report(WarningCategory.LibraryEffectTableForeignClass, location, message, source)
  }

  def getWarnings: Seq[CompileWarning] = warnings.toSeq

  def hasWarnings: Boolean = warnings.nonEmpty

  def warningCount: Int = warnings.size

  /**
   * Returns true if warnings should be treated as errors.
   */
  def treatAsErrors: Boolean = level == WarningLevel.Error

  /**
   * Prints all warnings to stderr.
   */
  def printWarnings(): Unit = {
    warnings.foreach { w =>
      System.err.println(w.formatted)
    }
    if (warnings.nonEmpty) {
      System.err.println(s"${warnings.size} warning(s)")
    }
  }

  def clear(): Unit = warnings.clear()
}

object WarningReporter {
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
