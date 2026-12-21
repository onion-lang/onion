package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.AssignmentTyping.isReadOnly
import onion.compiler.TypedAST.BinaryTerm.Kind.{ADD, SUBTRACT, MULTIPLY, DIVIDE, MOD, BIT_AND, BIT_OR, XOR, BIT_SHIFT_L2, BIT_SHIFT_R2, BIT_SHIFT_R3}

/** Assignments: the class written in Onion (`OnionAssignments.on`) implements this. A null
  * answer is "no term" (the error, if any, is already reported). */
trait Assignments {
  def processLocalAssign(node: AST.Assignment, context: LocalContext): Term
  def processArrayAssign(node: AST.Assignment, context: LocalContext): Term
  def processMemberAssign(node: AST.Assignment, context: LocalContext): Term
  def typeAssignment(node: AST.Assignment, context: LocalContext): Term
  def processStaticFieldAssign(node: AST.Assignment, context: LocalContext): Term
  def typeCompoundAssignment(node: AST.Expression, lhs: AST.Expression, rhs: AST.Expression, kind: AnyRef, context: LocalContext): Term
}

/** Outcome of attempting to lower `a[i] op= v` via temp-bound receiver/index. */
private[typing] sealed trait IndexingAssignOutcome
private[typing] object IndexingAssignOutcome {
  case class Success(term: Term) extends IndexingAssignOutcome
  case object Failed extends IndexingAssignOutcome
  case object NotApplicable extends IndexingAssignOutcome
}

object Assignments {
  private val chosen: Class[?] =
    Class.forName("onion.compiler.typing.OnionAssignments")
  def create(host: BodyHost): Assignments =
    chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[Assignments]
}

object AssignmentTyping {
  /** A `val` field, including a top-level one whose field is not JVM-final. */
  private[typing] def isReadOnly(field: FieldRef): Boolean = Modifier.isFinal(field.modifier) || (field match {
    case d: FieldDefinition => d.readOnly
    case _ => false
  })

  /** `Iterable[E]` when `target` is `List[E]` and `actual` is an `Iterable[E]` that is not a
   *  `List`, so it can never be assigned to `target`; otherwise None. */
  private[typing] def iterableWideningOf(table: ClassTable, target: Type, actual: Type): Option[Type] = {
    def rawOf(t: Type): Option[ClassType] = t match {
      case _: TypeVariableType => None
      case a: AppliedClassType => Some(a.raw)
      case c: ClassType => Some(c)
      case _ => None
    }
    for {
      list <- table.load("java.util.List")
      iterable <- table.load("java.lang.Iterable")
      targetRaw <- rawOf(target) if targetRaw.name == list.name
      actualRaw <- rawOf(actual)
      if !TypeRules.isSuperType(list, actualRaw) && TypeRules.isSuperType(iterable, actualRaw)
      wider = target match {
        case a: AppliedClassType if a.typeArguments.length == 1 => AppliedClassType(iterable, scala.collection.immutable.List(a.typeArguments.head))
        case _ => iterable
      }
      if TypeRelations.isAssignableWithBoxing(wider, actual, table)
    } yield wider
  }
}

final class AssignmentTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {

  private val assignments: Assignments = Assignments.create(new BodyHost(bodyContext, body))
  private def inOnion: Assignments = assignments

  def processLocalAssign(node: AST.Assignment, context: LocalContext): Term =
    inOnion.processLocalAssign(node, context)

  def processArrayAssign(node: AST.Assignment, context: LocalContext): Term =
    inOnion.processArrayAssign(node, context)

  def processMemberAssign(node: AST.Assignment, context: LocalContext): Term =
    inOnion.processMemberAssign(node, context)

  def typeAssignment(node: AST.Assignment, context: LocalContext): Option[Term] =
    Option(inOnion.typeAssignment(node, context))

  def processStaticFieldAssign(node: AST.Assignment, context: LocalContext): Term =
    inOnion.processStaticFieldAssign(node, context)

  def typeCompoundAssignment(node: AST.Expression, lhs: AST.Expression, rhs: AST.Expression, binaryKind: BinaryTerm.Kind, context: LocalContext): Option[Term] =
    Option(inOnion.typeCompoundAssignment(node, lhs, rhs, binaryKind, context))

  /**
   * A bare-name assignment may target a static field of the current class or a
   * top-level val/var (a static field on the synthetic top-level class). Emit a
   * SetStaticField so top-level functions, main, and other classes can reassign
   * top-level vars. None when no such static field exists (falls back to local).
   */
  /** The static field a bare name assigns through when it has no local binding: one of
    * the current class, else a top-level var on the script's synthetic class, else (only
    * when neither has a field of that name) a static inherited from a superclass, as a
    * bare read sees it (#3175). The top-level var keeps priority over the inherited
    * static, so a program that compiled before still writes the same field (#3202). */
  private[typing] def implicitStaticField(name: String): Option[(ClassType, FieldRef)] =
    def isStatic(f: FieldRef): Boolean = (f.modifier & AST.M_STATIC) != 0
    val own = Option(bodyContext.definition.field(name))
    val topLevel = bodyContext.topLevelClass.flatMap(tc => Option(tc.field(name)).map(f => (tc, f)))
    if (own.isDefined || topLevel.isDefined)
      own.map(f => (bodyContext.definition, f)).orElse(topLevel).filter { case (_, f) => isStatic(f) }
    else
      Option(bodyContext.definition.findField(name)).filter(isStatic).map(f => (bodyContext.definition, f))

  private def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)

  private def processAssignable(node: AST.Node, expected: Type, term: Term): Term =
    body.processAssignable(node, expected, term)

  /** `Iterable[E]` when `target` is `List[E]` and `actual` is an `Iterable[E]` that is not a
   *  `List`, so it can never be assigned to `target`; otherwise None. */
  private def iterableWideningOf(target: Type, actual: Type): Option[Type] =
    AssignmentTyping.iterableWideningOf(bodyContext.table, target, actual)

  private def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term], receiver: Type = null): Either[Boolean, Method] =
    body.tryFindMethod(node, target, name, params, receiver)

  private def types(terms: Array[Term]): Array[Type] =
    body.types(terms)

}
