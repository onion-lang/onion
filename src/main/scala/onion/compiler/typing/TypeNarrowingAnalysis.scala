package onion.compiler.typing

import onion.compiler.AST
import onion.compiler.LocalContext
import onion.compiler.TypedAST.{Nullability, NullableType, Type, TypeVariableType}

/**
 * Type narrowing analysis for smart casts in if-expressions.
 *
 * Analyzes condition expressions to extract type narrowing information
 * that can be used to narrow variable types in then/else branches.
 *
 * Examples:
 * - `x is SomeType` -> narrow x to SomeType in then-branch
 * - `x != null` -> narrow x from T? to T in then-branch
 * - `x == null` -> narrow x from T? to T in else-branch
 */
private[typing] object TypeNarrowingAnalysis {

  /**
   * Type narrowing information extracted from a condition.
   *
   * @param positive Narrowings to apply in the then-branch (condition is true)
   * @param negative Narrowings to apply in the else-branch (condition is false)
   * @param mutablePositive Like `positive` but for reassignable (`var`) locals
   *                        (issues #288/#289). These are only safe to apply if
   *                        the var is not reassigned in the condition or within
   *                        the guarded region, so the caller must gate them
   *                        (they are applied as flow-sensitive narrowings).
   * @param mutableNegative Like `negative` but for reassignable (`var`) locals.
   */
  case class NarrowingInfo(
    positive: Map[String, Type],
    negative: Map[String, Type],
    mutablePositive: Map[String, Type] = Map.empty,
    mutableNegative: Map[String, Type] = Map.empty
  )

  object NarrowingInfo {
    val empty: NarrowingInfo = NarrowingInfo(Map.empty, Map.empty)
  }

  /**
   * Extracts type narrowing information from a condition expression.
   *
   * @param condition The condition expression to analyze
   * @param context The local context for variable lookup
   * @param typeResolver Function to resolve AST type nodes to types
   * @return NarrowingInfo with positive and negative narrowings
   */
  def extractNarrowing(
    condition: AST.Expression,
    context: LocalContext,
    typeResolver: AST.TypeNode => Option[Type],
    fieldNarrow: String => Option[Type] = _ => None,
    fieldFlowNarrow: String => Option[Type] = _ => None
  ): NarrowingInfo = {
    val inOnion = Narrowings.inOnion
    inOnion.extract(condition, context, new NarrowingQuestions {
        def typeOf(node: AST.TypeNode): Type = typeResolver(node).orNull
        def fieldNarrowed(name: String): Type = fieldNarrow(name).orNull
        def fieldFlowNarrowed(name: String): Type = fieldFlowNarrow(name).orNull
      })
  }

  /**
   * Matches the operand of a null-check that this analysis can narrow: a bare
   * identifier `x`, an explicit current-instance field access `this.field` /
   * `self.field`, or a bare `this`/`self` (nullable only for a `self` receiver
   * on `extension T? { ... }`, bound as the ordinary immutable local "this").
   * Returns the target name and whether the form was an explicit `this`-field
   * selection (in which case only a field, never a local of the same name, is
   * eligible for narrowing).
   */
  private object NullCheckTarget {
    def unapply(expr: AST.Expression): Option[(String, Boolean)] = expr match {
      case ref: AST.Id => Some((ref.name, false))
      case m: AST.MemberSelection if m.target.isInstanceOf[AST.CurrentInstance] => Some((m.name, true))
      case _: AST.CurrentInstance => Some(("this", false))
      case _ => None
    }
  }

}
