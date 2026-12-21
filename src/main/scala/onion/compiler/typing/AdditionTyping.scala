package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

/**
 * Handles type checking for addition expressions.
 *
 * Addition in Onion can be:
 * 1. Numeric addition (Int + Int, Double + Double, etc.)
 * 2. String concatenation ("hello" + "world", "count: " + 42)
 *
 * Numeric types are auto-unboxed if needed (Integer + Integer -> int + int).
 * String concatenation auto-boxes primitives and calls toString().
 */
/** `a + b` typed. `OnionAdditions.on` implements it; [[AdditionTyping]] is its stand-in. */
trait Additions {
  /** The typed addition; null when it fails (its error reported). */
  def typeAddition(node: AST.Addition, context: LocalContext): Term
}

object Additions {
  private val chosen: Class[?] =
    if (System.getProperty("onion.addition", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionAdditions")
      catch { case _: ClassNotFoundException => null }
  /** A fresh Onion part for one typing pass; null when absent or forced to the stand-in. */
  def create(host: BodyHost): Additions =
    if (chosen == null) null
    else chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[Additions]
}

private[typing] class AdditionTyping(
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {
  private val inOnion: Additions = Additions.create(new BodyHost(bodyContext, body))

  /**
   * Type-check an addition expression.
   * Tries numeric addition first, falls back to string concatenation.
   */
  def typeAddition(node: AST.Addition, context: LocalContext): Option[Term] =
    if (inOnion != null && !StandIns.forced) Option(inOnion.typeAddition(node, context))
    else standInTypeAddition(node, context)

  private def standInTypeAddition(node: AST.Addition, context: LocalContext): Option[Term] = {
    val left = body.typed(node.lhs, context).getOrElse(null)
    val right = body.typed(node.rhs, context).getOrElse(null)
    if (left == null || right == null) return None

    // Operator overloading for '+': numeric first, then a user-defined
    // plus() when neither side is a String (String keeps concatenation),
    // and concatenation as the final fallback
    tryNumericAddition(node, left, right)
      .orElse(tryPlusOperator(node, left, right))
      .orElse(tryStringConcatenationOrReport(node, left, right))
  }

  private def isString(t: Term): Boolean = t.`type` match {
    case ct: ObjectType => ct.name == "java.lang.String"
    case n: NullableType => n.innerType.name == "java.lang.String"
    case _ => false
  }

  private def tryPlusOperator(node: AST.Addition, left: Term, right: Term): Option[Term] = {
    if (left.`type`.isObjectType && !isString(left) && !isString(right))
      body.operatorTyping.tryOperatorMethod(node, "+", left, right)
    else None
  }

  /**
   * Fall back to string concatenation, but only when the concat is plausibly
   * intended: at least one operand IS a String. When numeric addition failed
   * and NEITHER operand is a String (e.g. Int + Boolean), silently concatenating
   * infers a surprising String and surfaces a confusing downstream mismatch, so
   * instead report that the operand type is invalid for '+'.
   */
  private def tryStringConcatenationOrReport(node: AST.Addition, left: Term, right: Term): Option[Term] = {
    if (isString(left) || isString(right)) {
      typeStringConcatenation(node, left, right)
    } else {
      // A nullable, non-string operand (e.g. `n: Int?` or `v: Vec?` with no
      // matching `+`) would otherwise fall into the generic
      // INCOMPATIBLE_OPERAND_TYPE below; report the specific null-safety
      // diagnostic instead, mirroring the numeric/comparable/bitwise binary
      // operators in OperatorTyping.
      if (!body.operatorTyping.reportNullableOperandIfPresent(node, left, right)) {
        bodyContext.report(
          SemanticError.INCOMPATIBLE_OPERAND_TYPE, node, node.symbol,
          Array[Type](left.`type`, right.`type`)
        )
      }
      None
    }
  }

  /**
   * Try to type the expression as numeric addition.
   * Returns None if either operand is not numeric.
   */
  private def tryNumericAddition(node: AST.Addition, left: Term, right: Term): Option[Term] =
    (numericBasicType(left), numericBasicType(right)) match {
      case (Some(leftBasicType), Some(rightBasicType)) =>
        val leftTerm = if (left.isBasicType) left else Boxing.unboxing(bodyContext.table, left, leftBasicType)
        val rightTerm = if (right.isBasicType) right else Boxing.unboxing(bodyContext.table, right, rightBasicType)
        Some(body.operatorTyping.processNumericExpression(ADD, node, leftTerm, rightTerm))
      case _ => None
    }

  /**
   * Type the expression as string concatenation.
   * Boxes primitives and calls toString() on both operands, then concat().
   */
  private def typeStringConcatenation(node: AST.Addition, left: Term, right: Term): Option[Term] = {
    val leftBoxed = boxForConcat(node.lhs, left)
    val rightBoxed = boxForConcat(node.rhs, right)
    if (leftBoxed.isEmpty || rightBoxed.isEmpty) return None

    val leftString = toStringCall(leftBoxed.get)
    val rightString = toStringCall(rightBoxed.get)
    // Unwrap NullableType to get the inner type for method lookup
    val leftStringType = leftString.`type` match {
      case nullableType: NullableType => nullableType.innerType.asInstanceOf[ObjectType]
      case other => other.asInstanceOf[ObjectType]
    }
    // `"a" + b + c + ...` is the most common expression in a script, and every operand
    // resolved String.valueOf and String.concat afresh; both are fixed for a pass.
    val concatMethod =
      if (leftStringType eq stringType) {
        if (cachedConcat == null) cachedConcat = body.findMethod(node, leftStringType, "concat", Array[Term](rightString))
        cachedConcat
      } else body.findMethod(node, leftStringType, "concat", Array[Term](rightString))
    Some(new Call(leftString, concatMethod, Array[Term](rightString)))
  }

  private lazy val stringType: ObjectType = bodyContext.load("java.lang.String")
  private var cachedConcat: Method = null
  private var cachedValueOf: Method = null

  /**
   * Box a primitive type for string concatenation.
   * Returns None for void types (cannot be boxed).
   */
  private def boxForConcat(node: AST.Expression, term: Term): Option[Term] =
    if (!term.isBasicType) Some(term)
    else if (term.`type` == BasicType.VOID) {
      bodyContext.report(SemanticError.IS_NOT_BOXABLE_TYPE, node, term.`type`)
      None
    } else {
      Some(Boxing.boxing(bodyContext.table, term))
    }

  /**
   * Convert a term to String via String.valueOf(Object), which matches Java's
   * concatenation semantics for null ("a" + null == "anull") and never NPEs.
   */
  private def toStringCall(term: Term): Term = {
    val arg: Term = new AsInstanceOf(term, bodyContext.rootClass)
    // String.valueOf(Object) always exists on the JDK; the argument is always the Object
    // upcast, so the overload chosen is the same every time.
    if (cachedValueOf == null) cachedValueOf = stringType.findMethod("valueOf", Array[Term](arg))(0)
    new CallStatic(stringType, cachedValueOf, Array[Term](arg))
  }

  /**
   * Extract the numeric BasicType from a term.
   * Handles both primitive types and boxed types (Integer, Long, etc.).
   */
  private def numericBasicType(term: Term): Option[BasicType] = {
    if (term.isBasicType) {
      val basicType = term.`type`.asInstanceOf[BasicType]
      if (isNumeric(basicType)) Some(basicType) else None
    } else {
      Boxing.unboxedType(bodyContext.table, term.`type`).filter(isNumeric)
    }
  }

  /**
   * Check if a BasicType is numeric (can participate in arithmetic).
   */
  private def isNumeric(basicType: BasicType): Boolean =
    (basicType eq BasicType.BYTE) || (basicType eq BasicType.SHORT) || (basicType eq BasicType.CHAR) ||
      (basicType eq BasicType.INT) || (basicType eq BasicType.LONG) || (basicType eq BasicType.FLOAT) ||
      (basicType eq BasicType.DOUBLE)
}
