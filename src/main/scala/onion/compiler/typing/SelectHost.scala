package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import scala.jdk.javaapi.CollectionConverters

/**
 * What the `select` typing written in Onion (`OnionSelectExpressions.on`) reaches beyond
 * [[BodyHost]]: the select's own AST shapes, the type relations and substitutions it needs,
 * guard narrowing, and the typed nodes whose Scala constructors take varargs or enum kinds.
 */
final class SelectHost(
  typing: Typing,
  bodyContext: TypingBodyContext,
  body: TypingBodyPass,
  control: ControlExpressionTyping
) {
  // ---- AST shapes ----
  def caseCount(node: AST.SelectExpression): Int = node.cases.length
  def casePatterns(node: AST.SelectExpression, i: Int): java.util.List[AST.Pattern] =
    CollectionConverters.asJava(node.cases(i)._1)
  def caseBody(node: AST.SelectExpression, i: Int): AST.BlockExpression = node.cases(i)._2
  def fieldPatterns(dp: AST.DestructuringPattern): java.util.List[AST.Pattern] = CollectionConverters.asJava(dp.bindings)
  def regexNames(rp: AST.RegexPattern): java.util.List[String] = CollectionConverters.asJava(rp.bindings)
  /** `case CONST:` over an enum, written as `EnumType::CONST`. */
  def enumConstantPattern(location: Location, enumName: String, name: String): AST.Pattern =
    AST.ExpressionPattern(new AST.StaticMemberSelection(location,
      new AST.TypeNode(location, new AST.ReferenceType(enumName, true), false), name))
  /** The record type a constructor pattern names, written as a type. */
  def recordTypeNode(location: Location, name: String): AST.TypeNode =
    AST.TypeNode(location, AST.ReferenceType(name, false), false)
  def patternClassName(p: AST.Pattern): String = p.getClass.getSimpleName

  // ---- Types ----
  def isSuperType(a: Type, b: Type): Boolean = TypeRules.isSuperType(a, b)
  def isAssignable(a: Type, b: Type): Boolean = TypeRules.isAssignable(a, b)
  def specializeFromScrutinee(matched: Type, scrutinee: Type): Type = TypeSubst.specializeFromScrutinee(matched, scrutinee, typing)
  /** The same, without the session's view of the type (a nested record's fields). */
  def specializeFromScrutineeBare(matched: Type, scrutinee: Type): Type = TypeSubst.specializeFromScrutinee(matched, scrutinee)
  def withClassOnly(tp: Type, target: Type): Type = TypeSubst.withClassOnly(tp, target)
  def withCast(term: Term, target: Type): Term = TypeSubst.withCast(term, target)
  /** A type written in the source; null when it does not resolve (its error reported). */
  def mapFrom(node: AST.TypeNode): Type = typing.mapFrom(node).orNull
  /** A class by name; null when there is none. */
  def loadOrNone(name: String): ClassType = typing.load(name).orNull
  def loadOrNull(name: String): ClassType = bodyContext.table.loadOrNull(name)
  def typingRootClass: ClassType = typing.rootClass
  def tableRootClass: ClassType = bodyContext.table.rootClass
  /** Reports through the typing facade, as record patterns always have. */
  def reportTyping(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = typing.report(error, node, items*)
  def permittedNames(ct: ClassType): java.util.List[String] = CollectionConverters.asJava(ct.javaPermittedSubclassNames)
  def isRecordClass(ct: ClassType): Boolean = ct.superClass != null && ct.superClass.name == "java.lang.Record"
  def listGet: Method =
    bodyContext.load("java.util.List").methods("get").find(_.arguments.length == 1)
      .getOrElse(throw new RuntimeException("java.util.List.get(int) not found"))
  /** `onion.Regex.matchGroups(String, String)`; null when the class has none. */
  def matchGroups(regex: ClassType): Method =
    regex.methods("matchGroups").find(m => m.arguments.length == 2 && Modifier.isStatic(m.modifier)).orNull

  /** The value of an `Int` literal, negated or not; null for anything else. */
  def intConstant(term: Term): java.lang.Integer = term match {
    case v: IntValue => Int.box(v.value)
    case u: UnaryTerm if u.kind == UnaryTerm.Kind.MINUS =>
      val inner = intConstant(u.operand)
      if (inner == null) null else Int.box(-inner.intValue)
    case _ => null
  }

  // ---- Typing helpers ----
  def createEqualsForRef(lhs: Term, rhs: Term): Term = body.createEqualsForRef(lhs, rhs)
  def defaultValue(tp: Type): Term = body.defaultValue(tp)
  def ensureBoolean(node: AST.Node, term: Term): Term = control.ensureBoolean(node, term)
  /** The join of `types`, or null without reporting anything. */
  def foldLubSilent(types: Array[Type]): Type = {
    var acc: Type = null
    var failed = false
    types.foreach { t =>
      if (!failed) {
        if (acc == null) acc = t
        else {
          val result = TypeCheckingHelpers.leastUpperBound(bodyContext.table, null, acc, t, bodyContext.rootClass, (_, _, _) => ())
          if (result == null) failed = true else acc = result
        }
      }
    }
    if (failed) null else acc
  }
  def checkErasedJoinAgainst(expected: Type, join: Type, types: Array[Type]): Type =
    control.checkErasedJoinAgainst(expected, join, types.toSeq)
  /** The join of `types`, its error reported; null when there is none. */
  def foldLub(node: AST.Node, types: Array[Type]): Type = control.foldLub(node, types.toSeq).orNull
  /**
   * Narrows by the positive facts of a case's guard (#304): a `val` outright, a `var` flow
   * sensitively unless the guard assigns it. Returns what to restore once the body is typed.
   */
  def narrowByGuard(guard: AST.Expression, context: LocalContext): AnyRef = {
    val saved = context.saveNarrowings()
    val narrowing = body.extractNarrowing(guard, context)
    val reassigned = bodyContext.assignedNames(guard)
    narrowing.positive.foreach { case (name, tp) => context.addNarrowing(name, tp) }
    narrowing.mutablePositive
      .filter { case (name, _) => !reassigned.contains(name) }
      .foreach { case (name, tp) => context.addFlowNarrowing(name, tp) }
    saved
  }
  def restoreNarrowings(context: LocalContext, saved: AnyRef): Unit =
    context.restoreNarrowings(saved.asInstanceOf[context.NarrowingSnapshot])

  // ---- Typed nodes ----
  def both(a: Term, b: Term): Term = new BinaryTerm(BinaryTerm.Kind.LOGICAL_AND, BasicType.BOOLEAN, a, b)
  def either(a: Term, b: Term): Term = new BinaryTerm(BinaryTerm.Kind.LOGICAL_OR, BasicType.BOOLEAN, a, b)
  def equal(a: Term, b: Term): Term = new BinaryTerm(BinaryTerm.Kind.EQUAL, BasicType.BOOLEAN, a, b)
  def notEqual(a: Term, b: Term): Term = new BinaryTerm(BinaryTerm.Kind.NOT_EQUAL, BasicType.BOOLEAN, a, b)
  def negate(a: Term): Term = new UnaryTerm(UnaryTerm.Kind.NOT, BasicType.BOOLEAN, a)
  def block(location: Location, statements: Array[ActionStatement]): ActionStatement = new StatementBlock(location, statements*)
  def guardedBody(location: Location, statements: Array[ActionStatement]): ActionStatement = new GuardedBody(location, statements*)
  def guardedCaseBlock(location: Location, statements: Array[ActionStatement]): ActionStatement =
    new GuardedCaseBlock(location, statements*)
  def booleanType: BasicType = BasicType.BOOLEAN
  def intType: BasicType = BasicType.INT
  def byteType: BasicType = BasicType.BYTE
  def shortType: BasicType = BasicType.SHORT
  def charType: BasicType = BasicType.CHAR
  def isBoolean(tp: Type): Boolean = tp eq BasicType.BOOLEAN

  def NOT_A_RECORD_TYPE: SemanticError = SemanticError.NOT_A_RECORD_TYPE
  def WRONG_BINDING_COUNT: SemanticError = SemanticError.WRONG_BINDING_COUNT
  def NON_EXHAUSTIVE_PATTERN_MATCH: SemanticError = SemanticError.NON_EXHAUSTIVE_PATTERN_MATCH
  def MULTIPLE_BINDING_PATTERNS_IN_CASE: SemanticError = SemanticError.MULTIPLE_BINDING_PATTERNS_IN_CASE
  def REGEX_PATTERN_INVALID: SemanticError = SemanticError.REGEX_PATTERN_INVALID
  def REGEX_GROUP_MISMATCH: SemanticError = SemanticError.REGEX_GROUP_MISMATCH
}
