package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind as BinaryKind
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

/** List and map literals: the class written in Onion (`OnionCollectionLiterals.on`)
  * implements this. A null answer is "no term" (the error, if any, is reported). */
trait CollectionLiterals {
  def typeListLiteral(node: AST.ListLiteral, context: LocalContext, expected: Type): Term
  def typeMapLiteral(node: AST.MapLiteral, context: LocalContext, expected: Type): Term
}

object CollectionLiterals {
  private val chosen: Class[?] =
    Class.forName("onion.compiler.typing.OnionCollectionLiterals")
  def create(host: BodyHost): CollectionLiterals =
    chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[CollectionLiterals]
}

/** Names, `this` and string literals: the class written in Onion (`OnionNames.on`)
  * implements this. A null answer is "no term" (the error, if any, is reported). */
trait NameTyping {
  def typeIdentifier(node: AST.Id, context: LocalContext): Term
  def typeCurrentInstance(node: AST.CurrentInstance, context: LocalContext): Term
  def typeUnqualifiedFieldReference(node: AST.UnqualifiedFieldReference, context: LocalContext): Term
  def typeStringLiteral(node: AST.StringLiteral): Term
}

object NameTyping {
  private val chosen: Class[?] =
    Class.forName("onion.compiler.typing.OnionNames")
  def create(host: BodyHost): NameTyping =
    chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[NameTyping]
}

private[compiler] final class SimpleExpressionTypingSupport(
  bodyContext: TypingBodyContext,
  typed: (AST.Expression, LocalContext, Type) => Option[Term],
  typeMemberSelection: (AST.MemberSelection, LocalContext) => Option[Term],
  typeBinaryAssignment: (AST.Expression, AST.Expression, AST.Expression, BinaryKind, LocalContext) => Option[Term],
  trySelfMethodQuiet: (AST.Id, LocalContext) => Option[Term],
  assignability: AssignabilitySupport,
  collectionLiterals: CollectionLiterals,
  namesInOnion: NameTyping
) {
  private def names: NameTyping = namesInOnion
  private def literals: CollectionLiterals = collectionLiterals

  def typeSimple(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    node match {
      case node@AST.AdditionAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, ADD, context)
      case node@AST.SubtractionAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, SUBTRACT, context)
      case node@AST.MultiplicationAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, MULTIPLY, context)
      case node@AST.DivisionAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, DIVIDE, context)
      case node@AST.ModuloAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, MOD, context)
      case node@AST.BitAndAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, BIT_AND, context)
      case node@AST.BitOrAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, BIT_OR, context)
      case node@AST.XorAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, XOR, context)
      case node@AST.LeftShiftAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, BIT_SHIFT_L2, context)
      case node@AST.MathRightShiftAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, BIT_SHIFT_R2, context)
      case node@AST.LogicalRightShiftAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, BIT_SHIFT_R3, context)
      case node@AST.CharacterLiteral(loc, v) =>
        Some(new CharacterValue(loc, v))
      case node@AST.ByteLiteral(loc, v) =>
        Some(new ByteValue(loc, v))
      case node@AST.ShortLiteral(loc, v) =>
        Some(new ShortValue(loc, v))
      case node@AST.IntegerLiteral(loc, v, hexEndsInB) =>
        Some(new IntValue(loc, v, hexEndsInB))
      case node@AST.LongLiteral(loc, v) =>
        Some(new LongValue(loc, v))
      case node@AST.FloatLiteral(loc, v) =>
        Some(new FloatValue(loc, v))
      case node@AST.DoubleLiteral(loc, v) =>
        Some(new DoubleValue(loc, v))
      case node@AST.BooleanLiteral(loc, v) =>
        Some(new BoolValue(loc, v))
      case node: AST.ListLiteral =>
        Option(literals.typeListLiteral(node, context, expected))
      case node: AST.MapLiteral =>
        Option(literals.typeMapLiteral(node, context, expected))
      case node@AST.NullLiteral(loc) =>
        Some(new NullValue(loc))
      case node@AST.CurrentInstance(_) =>
        Option(names.typeCurrentInstance(node, context))
      case node@AST.Id(_, name) =>
        Option(names.typeIdentifier(node, context))
      case node: AST.UnqualifiedFieldReference =>
        Option(names.typeUnqualifiedFieldReference(node, context))
      case node@AST.StringLiteral(loc, value) =>
        Option(names.typeStringLiteral(node))
      case node: AST.NamedArgument =>
        typed(node.value, context, expected)
      case _ =>
        None
    }

  /** The element type of an expected `List[E]`, or null if `expected` is not one. */
  private val ListLiteralTargets = Set("java.util.List", "java.util.Collection", "java.util.SequencedCollection", "java.lang.Iterable")

  private def expectedListElement(expected: Type): Type = expected match {
    // A list literal is a `List`, so a `Collection[String]` or `Iterable[String]` target
    // gives its element type too: `extends ArrayList[String]([])` (#3171).
    case app: AppliedClassType if ListLiteralTargets.contains(app.raw.name) && app.typeArguments.length == 1 &&
        !app.typeArguments(0).isInstanceOf[WildcardType] =>
      app.typeArguments(0)
    // `List[Int?]?`: the literal is never null, so the outer `?` only widens the target (#3001).
    case n: NullableType => expectedListElement(n.innerType)
    case _ => null
  }

  /** The (key, value) types of an expected `Map[K, V]`, or (null, null). */
  private def expectedMapKeyValue(expected: Type): (Type, Type) = expected match {
    case app: AppliedClassType if app.raw.name == "java.util.Map" && app.typeArguments.length == 2 =>
      (app.typeArguments(0), app.typeArguments(1))
    case n: NullableType => expectedMapKeyValue(n.innerType)
    case _ => (null, null)
  }

  private def mergeListElementType(left: Type, right: Type): Type =
    if (left == null || right == null) null
    else if (left.isBottomType) right
    else if (right.isBottomType) left
    else if (left eq right) left
    else if (left.isNullType) right
    else if (right.isNullType) left
    else if (TypeCheckingHelpers.joinsStrictly(bodyContext.table, left, right)) left
    else if (TypeCheckingHelpers.joinsStrictly(bodyContext.table, right, left)) right
    else {
      // Neither joins into the other: retry through a type variable's bound, as the
      // `if`/`else` join does, so `[x, 1]` with `T extends Number` is a
      // `List[Number]`, not a `List[Object]` (#2589 review).
      val leftBound = TypeCheckingHelpers.boundOf(left)
      val rightBound = if (leftBound == null) TypeCheckingHelpers.boundOf(right) else null
      if (leftBound != null) mergeListElementType(leftBound, right)
      else if (rightBound != null) mergeListElementType(left, rightBound)
      else if (!left.isBasicType && !right.isBasicType) bodyContext.rootClass
      else null
    }
}
