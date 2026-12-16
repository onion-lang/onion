/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

import onion.compiler.diagnostics.Diagnostic

/**
 * Warning levels for compiler diagnostics.
 */
enum WarningLevel:
  case Off     // No warnings
  case On      // Warnings displayed but don't fail compilation
  case Error   // Warnings treated as errors

/**
 * Warning categories that can be individually suppressed.
 */
enum WarningCategory(val code: String, val description: String):
  case UnusedVariable      extends WarningCategory("W0001", "Unused variable")
  case UnusedImport        extends WarningCategory("W0002", "Unused import")
  case UnreachableCode     extends WarningCategory("W0003", "Unreachable code")
  case DeprecatedFeature   extends WarningCategory("W0004", "Deprecated feature")
  case ShadowedVariable    extends WarningCategory("W0005", "Shadowed variable")
  case UnusedParameter     extends WarningCategory("W0006", "Unused parameter")
  case EmptyBlock          extends WarningCategory("W0007", "Empty block")
  case RedundantCast       extends WarningCategory("W0008", "Redundant cast")
  case PossibleNullDeref   extends WarningCategory("W0009", "Possible null dereference")
  case UnnecessaryConversion extends WarningCategory("W0010", "Unnecessary type conversion")
  case UncheckedCast       extends WarningCategory("W0011", "Unchecked cast")
  case NullToNonNullable   extends WarningCategory("W0012", "Null assigned to non-nullable type")
  case SuspiciousInterpolation extends WarningCategory("W0013", "Suspicious string interpolation syntax")
  case DiscardedTopLevelStmts extends WarningCategory("W0014", "Top-level statements ignored because a main is defined")
  case PlatformUnboxing     extends WarningCategory("W0015", "Boxed platform value implicitly unboxed to a non-null primitive")
  case IneffectiveTailRecursive extends WarningCategory("W0016", "@TailRecursive annotation present but its mutual-recursion group could not be optimized")
  case LibraryEffectTableMalformed extends WarningCategory("W0017", "A library jar's effect table is malformed and was ignored")
  case LibraryEffectTableForeignClass extends WarningCategory("W0018", "A library jar's effect table names classes outside the jar; those entries were ignored")
  case DiscardedBuilderResult extends WarningCategory("W0019", "The result of an immutable builder method is discarded, so the call has no effect")
  case ExtensionMethodShadowed extends WarningCategory("W0020", "An extension method's name and arity exactly match an existing member, so the extension is never called")
  case HistoryNotProved extends WarningCategory("W0021", "A method can break a history; the solver found a counterexample")
  case PredicateNotRun extends WarningCategory("W0023", "The build did not run a contract predicate: it reaches the outside world, or it did not finish in time")
  case ShapeNotSampled extends WarningCategory("W0022", "The contract of a Shape was not checked: its value type cannot be sampled")
  case ContractNotEnforced extends WarningCategory("W0026", "A contract clause is not enforced at run time by --contracts runtime")
  case ContractTrusted extends WarningCategory("W0027", "A contract is relied on without being verified (@Trusted)")
  case HistoryNotChecked extends WarningCategory("W0024", "A method writes a field that a history names, and no check settled whether the history still holds")
  case EnsuresNotProved extends WarningCategory("W0028", "A method can break its ensures; the solver found a counterexample")
  case OverrideBreaksContract extends WarningCategory("W0025", "An override can break the contract it inherits; the solver found a counterexample")
  // W0029 is retired (#3291): `--Wno W0029` and its alias name W0030.
  case UnmarkedNullableOverload extends WarningCategory("W0030", "A method without `override` looks like an override of an inherited one that differs only by `?` or boxing, but is an overload")
  case UnknownImportPackage extends WarningCategory("W0031", "A wildcard import names a package that holds no class")
  case TopLevelValOtherEntry extends WarningCategory("W0032", "A class reads a top-level val that is set only when its own file's script runs; with several files another entry point sees the default value")
  case FunctionTypeSpelling extends WarningCategory("W0033", "A function type is written `FunctionN[...]` instead of with an arrow")

object WarningCategory:
  private val aliases: Map[String, WarningCategory] = Map(
    "unused-variable" -> WarningCategory.UnusedVariable,
    "unused-import" -> WarningCategory.UnusedImport,
    "unreachable-code" -> WarningCategory.UnreachableCode,
    "deprecated" -> WarningCategory.DeprecatedFeature,
    "deprecated-feature" -> WarningCategory.DeprecatedFeature,
    "shadowed-variable" -> WarningCategory.ShadowedVariable,
    "unused-parameter" -> WarningCategory.UnusedParameter,
    "empty-block" -> WarningCategory.EmptyBlock,
    "redundant-cast" -> WarningCategory.RedundantCast,
    "possible-null-deref" -> WarningCategory.PossibleNullDeref,
    "null-deref" -> WarningCategory.PossibleNullDeref,
    "unnecessary-conversion" -> WarningCategory.UnnecessaryConversion,
    "unchecked-cast" -> WarningCategory.UncheckedCast,
    "null-to-non-nullable" -> WarningCategory.NullToNonNullable,
    "suspicious-interpolation" -> WarningCategory.SuspiciousInterpolation,
    "discarded-toplevel" -> WarningCategory.DiscardedTopLevelStmts,
    "platform-unboxing" -> WarningCategory.PlatformUnboxing,
    "ineffective-tail-recursive" -> WarningCategory.IneffectiveTailRecursive,
    "malformed-effect-table" -> WarningCategory.LibraryEffectTableMalformed,
    "foreign-effect-entry" -> WarningCategory.LibraryEffectTableForeignClass,
    "discarded-builder-result" -> WarningCategory.DiscardedBuilderResult,
    "extension-method-shadowed" -> WarningCategory.ExtensionMethodShadowed,
    "history-not-proved" -> WarningCategory.HistoryNotProved,
    "predicate-not-run" -> WarningCategory.PredicateNotRun,
    "shape-not-sampled" -> WarningCategory.ShapeNotSampled,
    "history-not-checked" -> WarningCategory.HistoryNotChecked,
    "override-breaks-contract" -> WarningCategory.OverrideBreaksContract,
    "contract-not-enforced" -> WarningCategory.ContractNotEnforced,
    "contract-trusted" -> WarningCategory.ContractTrusted,
    "ensures-not-proved" -> WarningCategory.EnsuresNotProved,
    "w0029" -> WarningCategory.UnmarkedNullableOverload,
    "unmarked-nullable-override" -> WarningCategory.UnmarkedNullableOverload,
    "unmarked-nullable-overload" -> WarningCategory.UnmarkedNullableOverload,
    "unknown-import-package" -> WarningCategory.UnknownImportPackage,
    "top-level-val-other-entry" -> WarningCategory.TopLevelValOtherEntry,
    "function-type-spelling" -> WarningCategory.FunctionTypeSpelling
  )

  def fromString(value: String): Option[WarningCategory] =
    val key = value.trim.toLowerCase
    if key.isEmpty then None
    else
      WarningCategory.values.find(_.code.equalsIgnoreCase(key))
        .orElse(WarningCategory.values.find(_.toString.toLowerCase == key))
        .orElse(aliases.get(key))

/**
 * A compiler warning with location and message.
 */
case class CompileWarning(
  sourceFile: String,
  location: Location,
  category: WarningCategory,
  message: String
) extends Diagnostic:
  override def code: Option[String] = Some(category.code)

  def formatted: String =
    val loc = if location != null then s"${location.line}:${location.column}" else "?"
    s"[${category.code}] $sourceFile:$loc: warning: $message"
