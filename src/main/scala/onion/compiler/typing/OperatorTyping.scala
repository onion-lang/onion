package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind as BinaryKind
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.TypedAST.UnaryTerm.Kind as UnaryKind
import onion.compiler.TypedAST.UnaryTerm.Kind.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

/**
 * The binary and unary operators typed. `OnionOperatorTyping.on` implements it; [[OperatorTyping]]
 * keeps the stand-in. A kind is a `BinaryTerm.Kind` or `UnaryTerm.Kind`, passed through; a
 * result of null means the operands failed (the error is reported).
 */
trait Operators {
  def createEquals(kind: AnyRef, lhs: Term, rhs: Term): Term
  def processEquals(kind: AnyRef, node: AST.BinaryExpression, context: LocalContext): Term
  def processShiftExpression(kind: AnyRef, node: AST.BinaryExpression, context: LocalContext): Term
  def processComparableExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term]
  def processBitExpression(kind: AnyRef, node: AST.BinaryExpression, context: LocalContext): Term
  def processLogicalExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term]
  def processRefEquals(kind: AnyRef, node: AST.BinaryExpression, context: LocalContext): Term
  def typeNumericBinary(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term
  def tryOperatorMethod(node: AST.Node, symbol: String, left: Term, right: Term): Term
  def reportNullableOperandIfPresent(node: AST.BinaryExpression, left: Term, right: Term): Boolean
  def typeLogicalBinary(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term
  def typeComparableBinary(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term
  def typeUnaryNumeric(node: AST.UnaryExpression, symbol: String, kind: AnyRef, context: LocalContext): Term
  def typeUnaryIntegral(node: AST.UnaryExpression, symbol: String, kind: AnyRef, context: LocalContext): Term
  def typeUnaryBoolean(node: AST.UnaryExpression, symbol: String, kind: AnyRef, context: LocalContext): Term
  def reportNullableUnaryOperandIfPresent(node: AST.UnaryExpression, term: Term): Boolean
  def processNumericExpression(kind: AnyRef, node: AST.BinaryExpression, lt: Term, rt: Term): Term
  def typePostUpdate(node: AST.Expression, termNode: AST.Expression, symbol: String, kind: AnyRef, context: LocalContext): Term
}

object Operators {
  private val chosen: Class[?] =
    if (System.getProperty("onion.operators", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionOperatorTyping")
      catch { case _: ClassNotFoundException => null }
  def create(host: BodyHost): Operators =
    if (chosen == null) null
    else chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[Operators]
}

final class OperatorTyping(
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {
  import OperatorTyping.*

  private val operators: Operators = Operators.create(new BodyHost(bodyContext, body))
  private def onion: Operators = if (operators == null || StandIns.forced) null else operators

  def createEquals(kind: BinaryKind, lhs: Term, rhs: Term): Term =
    if (onion != null) onion.createEquals(kind, lhs, rhs) else standInCreateEquals(kind, lhs, rhs)

  private def standInCreateEquals(kind: BinaryKind, lhs: Term, rhs: Term): Term = {
    lhs.`type` match {
      case target: ObjectType =>
        val params = Array[Term](new AsInstanceOf(rhs, bodyContext.rootClass))
        val methods = target.findMethod("equals", params)
        if (methods.isEmpty) {
          referenceEquals(kind, lhs, rhs)
        } else {
          var node: Term = new Call(lhs, methods(0), params)
          if (kind == NOT_EQUAL) {
            node = new UnaryTerm(NOT, BasicType.BOOLEAN, node)
          }
          node
        }
      case _: NullableType =>
        // Nullable receiver: a direct lhs.equals(rhs) can't be emitted (and would NPE
        // when lhs is null), so route through java.util.Objects.equals for null-safe
        // value equality — both null is equal, one null is not, otherwise equals().
        nullSafeEquals(kind, lhs, rhs)
      case _ =>
        // No equals method to dispatch to (e.g. a null literal on the left):
        // fall back to reference comparison, which is the sensible semantics here.
        referenceEquals(kind, lhs, rhs)
    }
  }

  /** Null-safe value equality for a statically-nullable operand, via java.util.Objects.equals. */
  private def nullSafeEquals(kind: BinaryKind, lhs: Term, rhs: Term): Term = {
    val objectsType = bodyContext.load("java.util.Objects")
    val rootClass = bodyContext.rootClass
    val params = Array[Term](new AsInstanceOf(lhs, rootClass), new AsInstanceOf(rhs, rootClass))
    val methods = objectsType.findMethod("equals", params)
    if (methods.isEmpty) {
      referenceEquals(kind, lhs, rhs)
    } else {
      var node: Term = new CallStatic(objectsType, methods(0), params)
      if (kind == NOT_EQUAL) {
        node = new UnaryTerm(NOT, BasicType.BOOLEAN, node)
      }
      node
    }
  }

  private def referenceEquals(kind: BinaryKind, lhs: Term, rhs: Term): Term =
    new BinaryTerm(kind, BasicType.BOOLEAN, lhs, rhs)

  def processEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    if (onion != null) onion.processEquals(kind, node, context) else standInProcessEquals(kind, node, context)

  private def standInProcessEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term = {
    var left: Term = typed(node.lhs, context).getOrElse(null)
    var right: Term = typed(node.rhs, context).getOrElse(null)
    if (left == null || right == null) return null
    // A nullable operand (T?) uses null-safe value equality. Box a primitive
    // operand so a nullable primitive compares by value against a plain primitive
    // (`Int? == Int`), matching how `String? == String` already works.
    if (left.`type`.isInstanceOf[NullableType] || right.`type`.isInstanceOf[NullableType]) {
      val l = if (left.isBasicType) Boxing.boxing(bodyContext.table, left) else left
      val r = if (right.isBasicType) Boxing.boxing(bodyContext.table, right) else right
      return nullSafeEquals(kind, l, r)
    }
    // Comparing a boxed wrapper against a primitive compares values: unbox the wrapper side
    if (left.isBasicType != right.isBasicType) {
      left = tryUnboxAny(left)
      right = tryUnboxAny(right)
    }
    val leftType: Type = left.`type`
    val rightType: Type = right.`type`
    if ((left.isBasicType && (!right.isBasicType)) || ((!left.isBasicType) && (right.isBasicType))) {
      bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](leftType, rightType))
      return null
    }
    if (left.isBasicType && right.isBasicType) {
      if (hasNumericType(left) && hasNumericType(right)) {
        val resultType = promote(leftType, rightType)
        if (resultType != left.`type`) left = new AsInstanceOf(left, resultType)
        if (resultType != right.`type`) right = new AsInstanceOf(right, resultType)
      } else if (leftType != BasicType.BOOLEAN || rightType != BasicType.BOOLEAN) {
        bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](leftType, rightType))
        return null
      }
    } else if (left.isReferenceType && right.isReferenceType) {
      return createEquals(kind, left, right)
    }
    new BinaryTerm(kind, BasicType.BOOLEAN, left, right)
  }

  def processShiftExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    if (onion != null) onion.processShiftExpression(kind, node, context) else standInProcessShiftExpression(kind, node, context)

  private def standInProcessShiftExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term = {
    var left: Term = typed(node.lhs, context).getOrElse(null)
    var right: Term = typed(node.rhs, context).getOrElse(null)
    if (left == null || right == null) return null
    // Unbox wrapper operands first; non-unboxable objects (e.g. List << elem) keep the method-call path
    left = Boxing.tryUnboxToInteger(bodyContext.table, left)
    right = Boxing.tryUnboxToInteger(bodyContext.table, right)
    if (reportNullableOperandIfPresent(node, left, right)) return null
    if (!left.`type`.isBasicType) {
      left.`type` match {
        case target: ObjectType =>
          val params = Array[Term](right)
          tryFindMethod(node, target, "add", params) match {
            case Left(_) =>
              bodyContext.report(METHOD_NOT_FOUND, node, left.`type`, "add", types(params))
              return null
            case Right(method) =>
              return new Call(left, method, params)
          }
        case _ =>
          bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](left.`type`, right.`type`))
          return null
      }
    }
    if (!right.`type`.isBasicType) {
      bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](left.`type`, right.`type`))
      return null
    }
    val leftType: BasicType = left.`type`.asInstanceOf[BasicType]
    val rightType: BasicType = right.`type`.asInstanceOf[BasicType]
    if ((!leftType.isInteger) || (!rightType.isInteger)) {
      bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](left.`type`, right.`type`))
      return null
    }
    val leftResultType = promoteInteger(leftType)
    if (leftResultType != leftType) {
      left = new AsInstanceOf(left, leftResultType)
    }
    if (rightType != BasicType.INT) {
      right = new AsInstanceOf(right, BasicType.INT)
    }
    new BinaryTerm(kind, leftResultType, left, right)
  }

  def processComparableExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term] =
    if (onion != null) onion.processComparableExpression(node, context) else standInProcessComparableExpression(node, context)

  private def standInProcessComparableExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term] = {
    val leftRaw = typed(node.lhs, context).getOrElse(null)
    val rightRaw = typed(node.rhs, context).getOrElse(null)
    if (leftRaw == null || rightRaw == null) return null
    processComparableTerms(node, leftRaw, rightRaw)
  }

  /** The numeric operands of `<`/`<=`/`>`/`>=` from already-typed sides, or null (reported). */
  private def processComparableTerms(node: AST.BinaryExpression, leftRaw: Term, rightRaw: Term): Array[Term] = {
    // Try to unbox wrapper types to numeric primitives
    val left = Boxing.tryUnboxToNumeric(bodyContext.table, leftRaw, numericTypes.contains)
    val right = Boxing.tryUnboxToNumeric(bodyContext.table, rightRaw, numericTypes.contains)

    val leftType = left.`type`
    val rightType = right.`type`
    if ((!numeric(leftType)) || (!numeric(rightType))) {
      if (!reportNullableOperandIfPresent(node, left, right))
        bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](leftType, rightType))
      null
    } else {
      val resultType = promote(leftType, rightType)
      val newLeft = if (leftType != resultType) new AsInstanceOf(left, resultType) else left
      val newRight = if (rightType != resultType) new AsInstanceOf(right, resultType) else right
      Array[Term](newLeft, newRight)
    }
  }

  def processBitExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    if (onion != null) onion.processBitExpression(kind, node, context) else standInProcessBitExpression(kind, node, context)

  private def standInProcessBitExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term = {
    val leftRaw = typed(node.lhs, context).getOrElse(null)
    val rightRaw = typed(node.rhs, context).getOrElse(null)
    if (leftRaw == null || rightRaw == null) return null
    val left = tryUnboxAny(leftRaw)
    val right = tryUnboxAny(rightRaw)
    if ((!left.isBasicType) || (!right.isBasicType)) {
      if (!reportNullableOperandIfPresent(node, left, right))
        bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](left.`type`, right.`type`))
      return null
    }
    val leftType = left.`type`.asInstanceOf[BasicType]
    val rightType = right.`type`.asInstanceOf[BasicType]
    var resultType: Type = null
    if (leftType.isInteger && rightType.isInteger) {
      resultType = promote(leftType, rightType)
    } else if (leftType.isBoolean && rightType.isBoolean) {
      resultType = BasicType.BOOLEAN
    } else {
      bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](leftType, rightType))
      return null
    }
    val newLeft = if (left.`type` != resultType) new AsInstanceOf(left, resultType) else left
    val newRight = if (right.`type` != resultType) new AsInstanceOf(right, resultType) else right
    new BinaryTerm(kind, resultType, newLeft, newRight)
  }

  def processLogicalExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term] =
    if (onion != null) onion.processLogicalExpression(node, context) else standInProcessLogicalExpression(node, context)

  private def standInProcessLogicalExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term] = {
    val leftRaw = typed(node.lhs, context).getOrElse(null)
    if (leftRaw == null) return null
    val left = Boxing.tryUnboxToBoolean(bodyContext.table, leftRaw)

    // For &&, apply smart cast narrowing from left side when typing right side
    val savedNarrowings = context.saveNarrowings()
    val isAnd = node.isInstanceOf[AST.LogicalAnd]
    val isOr = node.isInstanceOf[AST.LogicalOr]
    if (isAnd) {
      val narrowing = body.extractNarrowing(node.lhs, context)
      narrowing.positive.foreach { case (name, tp) =>
        context.addNarrowing(name, tp)
      }
      // A reassignable `var` narrowed by the left operand is non-null in the
      // right operand too — they are adjacent with no reassignment between — so
      // apply the flow narrowing as well. This makes the common
      // `while (p != null && p.method())` loop work for a reassignable `p`
      // (#294); a reassignment inside the right operand clears it as usual.
      narrowing.mutablePositive.foreach { case (name, tp) =>
        context.addFlowNarrowing(name, tp)
      }
    } else if (isOr) {
      // De Morgan dual of &&: in `a || b`, the right operand `b` is only reached
      // when `a` is FALSE, so the left operand's *negative* facts hold while
      // typing `b`. Thus `x == null || x.length() == 0` narrows x to non-null in
      // the right operand (#302). Only the left operand's narrowing is applied
      // (the right operand cannot narrow itself). A reassignment inside the right
      // operand clears the flow narrowing as usual.
      val narrowing = body.extractNarrowing(node.lhs, context)
      narrowing.negative.foreach { case (name, tp) =>
        context.addNarrowing(name, tp)
      }
      narrowing.mutableNegative.foreach { case (name, tp) =>
        context.addFlowNarrowing(name, tp)
      }
    }

    val rightRaw = typed(node.rhs, context).getOrElse(null)
    context.restoreNarrowings(savedNarrowings)

    if (rightRaw == null) return null
    val right = Boxing.tryUnboxToBoolean(bodyContext.table, rightRaw)
    val leftType: Type = left.`type`
    val rightType: Type = right.`type`
    if ((leftType != BasicType.BOOLEAN) || (rightType != BasicType.BOOLEAN)) {
      bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](left.`type`, right.`type`))
      null
    } else {
      Array[Term](left, right)
    }
  }

  def processRefEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    if (onion != null) onion.processRefEquals(kind, node, context) else standInProcessRefEquals(kind, node, context)

  private def standInProcessRefEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term = {
    val leftRaw = typed(node.lhs, context).getOrElse(null)
    val rightRaw = typed(node.rhs, context).getOrElse(null)
    if (leftRaw == null || rightRaw == null) return null
    val leftType = leftRaw.`type`
    val rightType = rightRaw.`type`
    if ((leftRaw.isBasicType && (!rightRaw.isBasicType)) || ((!leftRaw.isBasicType) && (rightRaw.isBasicType))) {
      bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](leftType, rightType))
      return null
    }
    val (left, right) = if (leftRaw.isBasicType && rightRaw.isBasicType) {
      if (hasNumericType(leftRaw) && hasNumericType(rightRaw)) {
        val resultType: Type = promote(leftType, rightType)
        val newLeft = if (resultType != leftRaw.`type`) new AsInstanceOf(leftRaw, resultType) else leftRaw
        val newRight = if (resultType != rightRaw.`type`) new AsInstanceOf(rightRaw, resultType) else rightRaw
        (newLeft, newRight)
      } else if (leftType != BasicType.BOOLEAN || rightType != BasicType.BOOLEAN) {
        bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](leftType, rightType))
        return null
      } else {
        (leftRaw, rightRaw)
      }
    } else {
      (leftRaw, rightRaw)
    }
    new BinaryTerm(kind, BasicType.BOOLEAN, left, right)
  }

  def typeNumericBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    if (onion != null) Option(onion.typeNumericBinary(node, kind, context)) else standInTypeNumericBinary(node, kind, context)

  private def standInTypeNumericBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    for {
      leftRaw <- typed(node.lhs, context)
      rightRaw <- typed(node.rhs, context)
      left = Boxing.tryUnboxToNumeric(bodyContext.table, leftRaw, numericTypes.contains)
      right = Boxing.tryUnboxToNumeric(bodyContext.table, rightRaw, numericTypes.contains)
      result <- {
        // Operator overloading: when an operand is a user type rather than a
        // number, dispatch to the convention method (a - b => a.minus(b))
        if (!hasNumericType(left) || !hasNumericType(right))
          tryOperatorMethod(node, node.symbol, leftRaw, rightRaw)
            .orElse(Option(processNumericExpression(kind, node, left, right)))
        else
          Option(processNumericExpression(kind, node, left, right))
      }
    } yield result

  /**
   * Kotlin-style operator overloading: maps a binary operator to a
   * convention method on the left operand and builds the call when found.
   * Returns None when there is no mapping or no matching method, so callers
   * fall back to the primitive/concat path.
   */

  def tryOperatorMethod(node: AST.Node, symbol: String, left: Term, right: Term): Option[Term] =
    if (onion != null) Option(onion.tryOperatorMethod(node, symbol, left, right)) else standInTryOperatorMethod(node, symbol, left, right)

  private def standInTryOperatorMethod(node: AST.Node, symbol: String, left: Term, right: Term): Option[Term] =
    operatorMethodNames.get(symbol).flatMap { methodName =>
      left.`type` match {
        case targetType: ObjectType if right.`type`.isObjectType || right.`type`.isBasicType =>
          val params = Array(right)
          tryFindMethod(node, targetType, methodName, params) match {
            case Right(method) =>
              val classSubst = TypeSubstitution.classSubstitution(targetType)
              val resultType = TypeSubstitution.substituteType(method.returnType, classSubst, scala.collection.immutable.Map.empty, defaultToBound = true)
              Some(TypeSubst.withCast(new Call(left, method, params), resultType))
            case Left(_) =>
              // No member `plus`/`minus`/... — consult extension methods so an
              // operator defined via an `extension` block resolves (records have no
              // body block, so extensions are the only way to overload their
              // operators). None here lets the caller fall back to string concat.
              body.tryExtensionOperatorMethod(node, methodName, left, targetType, right, null)
          }
        case _ => None
      }
    }

  /**
   * A nullable operand (e.g. `n: Int?`) in an arithmetic, comparison, or
   * bitwise binary operator unboxes/dereferences it exactly like member
   * access (`b.field`) or indexing (`b[i]`) does, so it gets the same
   * null-safety diagnostic (E0070) those already-fixed forms report, instead
   * of the generic "operator X is not applicable" (E0001) a genuinely
   * incompatible type gets. Checks the left operand first (mirroring
   * `tryOperatorMethod`, which only ever dispatches off the left operand),
   * then the right. Returns true when it reported, so the caller can skip
   * its own generic report.
   */
  private[typing] def reportNullableOperandIfPresent(node: AST.BinaryExpression, left: Term, right: Term): Boolean =
    if (onion != null) onion.reportNullableOperandIfPresent(node, left, right) else standInReportNullableOperandIfPresent(node, left, right)

  private def standInReportNullableOperandIfPresent(node: AST.BinaryExpression, left: Term, right: Term): Boolean =
    left.`type` match {
      case nullable: NullableType =>
        bodyContext.report(NULLABLE_MEMBER_ACCESS, node.lhs, nullable.displayName, "operator")
        true
      case _ =>
        right.`type` match {
          case nullable: NullableType =>
            bodyContext.report(NULLABLE_MEMBER_ACCESS, node.rhs, nullable.displayName, "operator")
            true
          case _ => false
        }
    }

  def typeLogicalBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    if (onion != null) Option(onion.typeLogicalBinary(node, kind, context)) else standInTypeLogicalBinary(node, kind, context)

  private def standInTypeLogicalBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] = {
    val ops = processLogicalExpression(node, context)
    if (ops == null) None else Some(new BinaryTerm(kind, BasicType.BOOLEAN, ops(0), ops(1)))
  }

  def typeComparableBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    if (onion != null) Option(onion.typeComparableBinary(node, kind, context)) else standInTypeComparableBinary(node, kind, context)

  private def standInTypeComparableBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] = {
    val leftRaw = typed(node.lhs, context).getOrElse(null)
    val rightRaw = typed(node.rhs, context).getOrElse(null)
    if (leftRaw == null || rightRaw == null) return None
    comparableCall(leftRaw, rightRaw) match {
      // `a < b` on a Comparable (String, BigDecimal, LocalDate, ...) is `a.compareTo(b) < 0`, as in Kotlin.
      case Some(call) => Some(new BinaryTerm(kind, BasicType.BOOLEAN, call, new IntValue(0)))
      case None =>
        val ops = processComparableTerms(node, leftRaw, rightRaw)
        if (ops == null) None else Some(new BinaryTerm(kind, BasicType.BOOLEAN, ops(0), ops(1)))
    }
  }

  /**
   * `left.compareTo(right)` when the operands are not both numeric and `left` is a non-null
   * reference with exactly one `compareTo` returning int that accepts `right`; else None, and
   * the numeric path reports the operand error as before (a nullable left still gets E0070).
   */
  private def comparableCall(left: Term, right: Term): Option[Term] = {
    val bothNumeric =
      numeric(Boxing.tryUnboxToNumeric(bodyContext.table, left, numericTypes.contains).`type`) &&
        numeric(Boxing.tryUnboxToNumeric(bodyContext.table, right, numericTypes.contains).`type`)
    left.`type` match {
      case target: ObjectType if !bothNumeric && !right.isBasicType && !right.isNullType =>
        MethodResolution.findMethods(target, "compareTo", Array(right), bodyContext.table) match {
          case Array(method) if method.returnType == BasicType.INT && !Modifier.isStatic(method.modifier) =>
            Some(new Call(left, method, Array(right)))
          case _ => None
        }
      case _ => None
    }
  }

  def typeUnaryNumeric(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    if (onion != null) Option(onion.typeUnaryNumeric(node, symbol, kind, context)) else standInTypeUnaryNumeric(node, symbol, kind, context)

  private def standInTypeUnaryNumeric(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    typed(node.term, context).flatMap { termRaw =>
      val term = Boxing.tryUnboxToNumeric(bodyContext.table, termRaw, numericTypes.contains)
      if (!hasNumericType(term)) {
        if (!reportNullableUnaryOperandIfPresent(node, term))
          bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, symbol, Array[Type](term.`type`))
        None
      } else if (term.isInstanceOf[ByteValue] && kind == UnaryTerm.Kind.MINUS) {
        Some(new ByteValue(term.location, (-term.asInstanceOf[ByteValue].value).toByte))
      } else if (term.isInstanceOf[ShortValue] && kind == UnaryTerm.Kind.MINUS) {
        Some(new ShortValue(term.location, (-term.asInstanceOf[ShortValue].value).toShort))
      } else if (term.`type` == BasicType.CHAR || term.`type` == BasicType.BYTE || term.`type` == BasicType.SHORT)
        // `-x` / `+x` on a Char, Byte or Short is an Int, as in Java and like `~x` and binary operators:
        // typed Char it held -97 and crashed in boxing (#2318); `-b` and `0 - b` now agree (#2317).
        // A literal such as `-128B` is folded back to its own type by constant narrowing.
        Some(new UnaryTerm(kind, BasicType.INT, new AsInstanceOf(term, BasicType.INT)))
      else Some(new UnaryTerm(kind, term.`type`, term))
    }

  /** ~x — integral operands only; byte/short/char promote to int like Java. */
  def typeUnaryIntegral(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    if (onion != null) Option(onion.typeUnaryIntegral(node, symbol, kind, context)) else standInTypeUnaryIntegral(node, symbol, kind, context)

  private def standInTypeUnaryIntegral(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    typed(node.term, context).flatMap { termRaw =>
      val term = Boxing.tryUnboxToNumeric(bodyContext.table, termRaw, numericTypes.contains)
      term.`type` match {
        case BasicType.INT | BasicType.LONG =>
          Some(new UnaryTerm(kind, term.`type`, term))
        case BasicType.BYTE | BasicType.SHORT | BasicType.CHAR =>
          Some(new UnaryTerm(kind, BasicType.INT, new AsInstanceOf(term, BasicType.INT)))
        case other =>
          if (!reportNullableUnaryOperandIfPresent(node, term))
            bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, symbol, Array[Type](other))
          None
      }
    }

  def typeUnaryBoolean(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    if (onion != null) Option(onion.typeUnaryBoolean(node, symbol, kind, context)) else standInTypeUnaryBoolean(node, symbol, kind, context)

  private def standInTypeUnaryBoolean(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    typed(node.term, context).flatMap { termRaw =>
      val term = Boxing.tryUnboxToBoolean(bodyContext.table, termRaw)
      if (term.`type` != BasicType.BOOLEAN) {
        if (!reportNullableUnaryOperandIfPresent(node, term))
          bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, symbol, Array[Type](term.`type`))
        None
      } else Some(new UnaryTerm(kind, BasicType.BOOLEAN, term))
    }

  /**
   * A nullable operand (e.g. `n: Int?`) in a unary operator (`-x`, `+x`,
   * `~x`, `!x`) unboxes/dereferences it exactly like the equivalent binary
   * operators do (see `reportNullableOperandIfPresent` above), so it gets
   * the same null-safety diagnostic (E0070) those already report, instead
   * of the generic "operator X is not applicable" (E0001) a genuinely
   * incompatible type gets. Returns true when it reported, so the caller
   * can skip its own generic report.
   */
  private[typing] def reportNullableUnaryOperandIfPresent(node: AST.UnaryExpression, term: Term): Boolean =
    if (onion != null) onion.reportNullableUnaryOperandIfPresent(node, term) else standInReportNullableUnaryOperandIfPresent(node, term)

  private def standInReportNullableUnaryOperandIfPresent(node: AST.UnaryExpression, term: Term): Boolean =
    term.`type` match {
      case nullable: NullableType =>
        bodyContext.report(NULLABLE_MEMBER_ACCESS, node.term, nullable.displayName, "operator")
        true
      case _ => false
    }

  /** The literal `1` in the operand's own type, so `x++` on a Long/Double/Float
    * lvalue adds a matching-typed one instead of an `int` 1 (which produced
    * mismatched bytecode and an I0000 crash). Int/short/byte/char stay `int`. */
  private def incrementOne(t: Type): Term = t match {
    case BasicType.LONG => new LongValue(1L)
    case BasicType.FLOAT => new FloatValue(1.0f)
    case BasicType.DOUBLE => new DoubleValue(1.0)
    case _ => new IntValue(1)
  }

  /** `xs[i]++` / `xs[i]--` on a `List` or `Map` element (#2587): the same lowering as
    * `xs[i] += 1`, with the receiver and index evaluated once, and the old value as the result. */
  private def typePostUpdateIndexed(node: AST.Expression, indexing: AST.Indexing, binaryKind: BinaryKind, context: LocalContext): Option[Term] = {
    val target = typed(indexing.lhs, context).getOrElse(null)
    if (target == null) return None
    val index = typed(indexing.rhs, context).getOrElse(null)
    if (index == null) return None
    val loc = node.location
    val arrName = context.newName
    val arrVar = context.add(arrName, target.`type`)
    val idxName = context.newName
    val idxVar = context.add(idxName, index.`type`)
    val oldName = context.newName
    val slot = AST.Indexing(indexing.location, AST.Id(loc, arrName), AST.Id(loc, idxName))
    val read = typed(slot, context).getOrElse(null)
    if (read == null) return None
    val oldVar = context.add(oldName, read.`type`)
    val one = AST.IntegerLiteral(loc, 1)
    val oldId = AST.Id(loc, oldName)
    val updated = if (binaryKind == ADD) AST.Addition(loc, oldId, one) else AST.Subtraction(loc, oldId, one)
    val write = typed(AST.Assignment(loc, slot, updated), context).getOrElse(null)
    if (write == null) return None
    Some(new Begin(Array[Term](
      new SetLocal(0, arrVar, target.`type`, target),
      new SetLocal(0, idxVar, index.`type`, index),
      new SetLocal(0, oldVar, read.`type`, read),
      write,
      new RefLocal(0, oldVar, read.`type`)
    )))
  }

  def typePostUpdate(node: AST.Expression, termNode: AST.Expression, symbol: String, binaryKind: BinaryKind, context: LocalContext): Option[Term] =
    if (onion != null) Option(onion.typePostUpdate(node, termNode, symbol, binaryKind, context))
    else standInTypePostUpdate(node, termNode, symbol, binaryKind, context)

  private def standInTypePostUpdate(node: AST.Expression, termNode: AST.Expression, symbol: String, binaryKind: BinaryKind, context: LocalContext): Option[Term] = {
    val operand = typed(termNode, context).getOrElse(null)
    if (operand == null) return None
    termNode match {
      case _: AST.SafeMemberSelection =>
        // `obj?.field++`/`obj?.field--`: safe navigation short-circuits to
        // null at runtime, which has no sensible meaning as an update
        // target -- same reasoning as `obj?.field = value` in
        // AssignmentTyping, which already gets this hint. Without this
        // check, the nullable-wrapped read type (e.g. `Int?`) falls into the
        // generic numeric-operand check below and reports a confusing
        // "operator ++ is not applicable for type Int?" instead.
        bodyContext.report(LVALUE_REQUIRED, node, java.lang.Boolean.TRUE)
        return None
      case _: AST.SafeIndexing =>
        // `obj?[index]++`/`obj?[index]--`: same reasoning as above, worded
        // for the indexing form (mirrors `obj?[index] = value`).
        bodyContext.report(LVALUE_REQUIRED, node, "indexing")
        return None
      case _ =>
    }
    termNode match {
      case indexing: AST.Indexing if !operand.isInstanceOf[RefArray] && hasNumericType(tryUnboxAny(operand)) =>
        return typePostUpdateIndexed(node, indexing, binaryKind, context)
      case _ =>
    }
    if ((!operand.isBasicType) || !hasNumericType(operand)) {
      node match {
        case unary: AST.UnaryExpression if reportNullableUnaryOperandIfPresent(unary, operand) =>
        case _ =>
          bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, symbol, Array[Type](operand.`type`))
      }
      return None
    }
    Option(operand match {
      case ref: RefLocal =>
        termNode match {
          case id: AST.Id =>
            val bind = context.lookup(id.name)
            if (bind != null && !bind.isMutable) {
              bodyContext.report(CANNOT_ASSIGN_TO_VAL, id, id.name)
              return None
            }
          case _ =>
        }
        val varIndex = context.add(context.newName, operand.`type`)
        new Begin(
          new SetLocal(0, varIndex, operand.`type`, operand),
          new SetLocal(ref.frame, ref.index, ref.`type`, new BinaryTerm(binaryKind, operand.`type`, new RefLocal(0, varIndex, operand.`type`), incrementOne(operand.`type`))),
          new RefLocal(0, varIndex, operand.`type`)
        )
      case ref: RefField =>
        if (AssignmentTyping.isReadOnly(ref.field)) {
          bodyContext.report(CANNOT_ASSIGN_TO_VAL, termNode, ref.field.name)
          return None
        }
        // Only diagnostics read it (#2599): the receiver as written, or the bare name.
        val receiverLocation = termNode match {
          case s: AST.MemberSelection if s.target != null && s.target.location != null => s.target.location
          case n => n.location
        }
        // Read the old value into a temp, write old+1 and yield the old value, as the
        // local, static and array cases do.
        val oldVar = context.add(context.newName, operand.`type`)
        def old = new RefLocal(0, oldVar, operand.`type`)
        def bumped = new BinaryTerm(binaryKind, operand.`type`, old, incrementOne(operand.`type`))
        ref.target match {
          // `t++`, `this.t++`, `self.t++`: `this` has no side effect, so the write goes through it
          // directly and stays visibly a write through `this`, also once a lambda body is split
          // into statements (#2599).
          case _: This | _: OuterThis =>
            return Some(new Begin(Array[Term](
              new SetLocal(0, oldVar, operand.`type`, new RefField(ref.target, ref.field)),
              new SetField(receiverLocation, ref.target, ref.field, bumped),
              old
            )))
          case _ =>
        }
        // Bind the receiver once.
        val tgtVar = context.add(context.newName, ref.target.`type`)
        def tgt = new RefLocal(0, tgtVar, ref.target.`type`)
        new Begin(Array[Term](
          new SetLocal(0, tgtVar, ref.target.`type`, ref.target),
          new SetLocal(0, oldVar, operand.`type`, new RefField(tgt, ref.field)),
          new SetField(receiverLocation, tgt, ref.field, bumped),
          old
        ))
      case ref: RefStaticField =>
        // Post-increment/decrement on a static field (`C::count++`, and a top-level
        // `var` which is promoted to a static field). A static field has no receiver,
        // so bind the old value to a temp, write old+1, and yield the old value.
        if (AssignmentTyping.isReadOnly(ref.field)) {
          bodyContext.report(CANNOT_ASSIGN_TO_VAL, termNode, ref.field.name)
          return None
        }
        val varIndex = context.add(context.newName, operand.`type`)
        new Begin(
          new SetLocal(0, varIndex, operand.`type`, operand),
          new SetStaticField(
            ref.target,
            ref.field,
            new BinaryTerm(binaryKind, operand.`type`, new RefLocal(0, varIndex, operand.`type`), incrementOne(operand.`type`))
          ),
          new RefLocal(0, varIndex, operand.`type`)
        )
      case ref: RefArray =>
        // Post-increment/decrement on an array element (`a[i]++`). Bind the array
        // and index to temps so each is evaluated once (a side-effecting index like
        // `a[next()]++` must run `next()` a single time), read the old value, write
        // the updated value, and yield the old value.
        val arrVar = context.add(context.newName, ref.target.`type`)
        val idxVar = context.add(context.newName, ref.index.`type`)
        val oldVar = context.add(context.newName, operand.`type`)
        new Begin(Array[Term](
          new SetLocal(0, arrVar, ref.target.`type`, ref.target),
          new SetLocal(0, idxVar, ref.index.`type`, ref.index),
          new SetLocal(0, oldVar, operand.`type`,
            new RefArray(new RefLocal(0, arrVar, ref.target.`type`), new RefLocal(0, idxVar, ref.index.`type`))),
          new SetArray(new RefLocal(0, arrVar, ref.target.`type`), new RefLocal(0, idxVar, ref.index.`type`),
            new BinaryTerm(binaryKind, operand.`type`, new RefLocal(0, oldVar, operand.`type`), incrementOne(operand.`type`))),
          new RefLocal(0, oldVar, operand.`type`)
        ))
      case _ =>
        bodyContext.report(LVALUE_REQUIRED, termNode)
        null
    })
  }

  def processNumericExpression(kind: BinaryKind, node: AST.BinaryExpression, lt: Term, rt: Term): Term =
    if (onion != null) onion.processNumericExpression(kind, node, lt, rt) else standInProcessNumericExpression(kind, node, lt, rt)

  private def standInProcessNumericExpression(kind: BinaryKind, node: AST.BinaryExpression, lt: Term, rt: Term): Term = {
    if ((!hasNumericType(lt)) || (!hasNumericType(rt))) {
      if (!reportNullableOperandIfPresent(node, lt, rt))
        bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](lt.`type`, rt.`type`))
      return null
    }
    val resultType = promote(lt.`type`, rt.`type`)
    val left = if (lt.`type` != resultType) new AsInstanceOf(lt, resultType) else lt
    val right = if (rt.`type` != resultType) new AsInstanceOf(rt, resultType) else rt
    new BinaryTerm(kind, resultType, left, right)
  }

  private def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)

  private def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Either[Boolean, Method] =
    body.tryFindMethod(node, target, name, params)

  private def types(terms: Array[Term]): Array[Type] =
    body.types(terms)

  /** Try to unbox to a numeric or boolean primitive; returns the term unchanged if not a wrapper. */
  private def tryUnboxAny(term: Term): Term = {
    val numeric = Boxing.tryUnboxToNumeric(bodyContext.table, term, numericTypes.contains)
    if (numeric ne term) numeric
    else Boxing.tryUnboxToBoolean(bodyContext.table, term)
  }

  private def hasNumericType(term: Term): Boolean = numeric(term.`type`)


  private def numeric(symbol: Type): Boolean =
    symbol.isBasicType && numericTypes.contains(symbol.asInstanceOf[BasicType])

  private def promote(left: Type, right: Type): Type =
    if (!numeric(left) || !numeric(right)) null
    else if ((left eq BasicType.DOUBLE) || (right eq BasicType.DOUBLE)) BasicType.DOUBLE
    else if ((left eq BasicType.FLOAT) || (right eq BasicType.FLOAT)) BasicType.FLOAT
    else if ((left eq BasicType.LONG) || (right eq BasicType.LONG)) BasicType.LONG
    else BasicType.INT

  private def promoteInteger(typeRef: Type): Type = typeRef match {
    case BasicType.BYTE | BasicType.SHORT | BasicType.CHAR | BasicType.INT => BasicType.INT
    case BasicType.LONG => BasicType.LONG
    case _ => null
  }
}

object OperatorTyping {
  // Constant tables, built once: they sat in the class body and were rebuilt per instance.
  private val operatorMethodNames: Map[String, String] =
    Map("+" -> "plus", "-" -> "minus", "*" -> "times", "/" -> "div", "%" -> "rem")

  private val numericTypes: Set[BasicType] = Set(
    BasicType.BYTE, BasicType.SHORT, BasicType.CHAR, BasicType.INT,
    BasicType.LONG, BasicType.FLOAT, BasicType.DOUBLE
  )
}
