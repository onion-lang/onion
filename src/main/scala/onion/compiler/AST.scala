package onion.compiler

object AST {
  val NIL: Any = Nil
  val M_INTERNAL = 1
  val M_SYNCHRONIZED = 2
  val M_FINAL = 4
  val M_ABSTRACT = 8
  val M_VOLATILE = 16
  val M_STATIC = 32
  val M_OVERRIDE = 64
  val M_PUBLIC = 128
  val M_PROTECTED = 256
  val M_PRIVATE = 512
  val M_FORWARDED = 1024
  val M_SEALED = 2048
  val M_SYNTHETIC_RECORD = 8192  // Auto-generated record methods (equals, hashCode, toString, copy)
  /** The closure parameter of the `bind` made from a bare statement of a do block. */
  val DoStatementParameter = "_unused"
  val M_DO_BINDING = 65536  // A local `val` the rewriter makes from a do-block bind; it warns as the bind's parameter would
  val M_LOCAL_DEF = 131072  // A local `val` the parser makes from a `def` in a block; its name is in scope in its own body

  /**
   * `def name(args): T { body }` written in a block: a local `val` of the function type, holding
   * the closure. Both parsers build it here, so they agree.
   */
  def localFunction(location: Location, name: String, args: List[Argument], returns: TypeNode/*nullable*/, body: BlockExpression): LocalVariableDeclaration = {
    val result = if (returns == null) PrimitiveType(K_VOID) else returns.desc
    val functionType = TypeNode(location, FunctionType(args.map(_.typeRef.desc), result), false)
    val closureType = TypeNode(location, ReferenceType("onion.Function" + args.size, true), true)
    LocalVariableDeclaration(location, M_FINAL | M_LOCAL_DEF, name, functionType,
      ClosureExpression(location, closureType, "call", args, null, body))
  }

  /** A local `def` takes plain parameters: no default value, no varargs. */
  def plainParameters(args: List[Argument]): Boolean =
    args.forall(a => a.typeRef != null && a.defaultValue == null && !a.isVararg)
  /**
   * A type declared in a class, record or enum body, as the parser hoists it to the top level:
   * named `Host$Name`, with the access of the section it was written in kept in its modifiers
   * (`Modifier.nestedIn`).
   */
  def nestedType(declaration: TypeDeclaration, host: String, access: Int): TypeDeclaration =
    renamed(declaration, host + "$" + declaration.name, declaration.modifiers | Modifier.nestedIn(access))

  /** The same declaration under another name. */
  def renamed(declaration: TypeDeclaration, name: String): TypeDeclaration =
    renamed(declaration, name, declaration.modifiers)

  private def renamed(declaration: TypeDeclaration, name: String, modifiers: Int): TypeDeclaration =
    declaration match {
      case d: ClassDeclaration => d.copy(name = name, modifiers = modifiers)
      case d: RecordDeclaration => d.copy(name = name, modifiers = modifiers)
      case d: InterfaceDeclaration => d.copy(name = name, modifiers = modifiers)
      case d: EnumDeclaration => d.copy(name = name, modifiers = modifiers)
    }
  def hasModifier(bitFlags: Int, modifier: Int): Boolean = (bitFlags & modifier) != 0
  def append[A](buffer: scala.collection.mutable.Buffer[A], element: A): Unit = {
    buffer += element
  }

  /** Append an element to an immutable list (returns new list) - used for trailing lambda */
  // For the handwritten parser, which is written in Onion and collects into java.util lists.
  def listOf[A](elements: java.util.List[A]): List[A] = {
    if (elements.isEmpty) Nil
    else {
      var result: List[A] = Nil
      var i = elements.size - 1
      while (i >= 0) { result = elements.get(i) :: result; i -= 1 }
      result
    }
  }
  def emptyList[A]: List[A] = Nil
  def optionOf[A](value: A): Option[A] = Option(value)
  def noOption[A]: Option[A] = None
  def pair[A, B](first: A, second: B): (A, B) = (first, second)

  /** For the parser: a Java set of names as an immutable Scala set. */
  def toScalaSet(names: java.util.Set[String]): Set[String] = {
    if (names.isEmpty) Set.empty // the common case: most blocks assign and capture nothing
    else {
      import scala.jdk.CollectionConverters.*
      names.asScala.toSet
    }
  }

  def appendToList[A](list: List[A], element: A): List[A] = {
    if (element == null) list else list :+ element
  }

  /** Prepend an element to an immutable list (returns new list) - used by the |> pipeline desugar */
  def prependToList[A](list: List[A], element: A): List[A] = element +: list

  /**
   * Java-callable factory for a record declaration with an optional `from re"..."` clause.
   * `fromRaw` is the raw regex body (no `re"`/`"` delimiters) or null when the clause is absent.
   */
  def recordDeclaration(
    location: Location, modifiers: Int, name: String,
    typeParameters: List[TypeParameter], args: List[Argument],
    superInterfaces: List[TypeNode], fromRaw: String, derives: List[String],
    sections: List[AccessSection], shapes: List[ShapeClause]
  ): RecordDeclaration =
    RecordDeclaration(location, modifiers, name, typeParameters, args, superInterfaces, Option(fromRaw), derives, Nil, sections, shapes)

  /** The same as [[recordDeclaration]], with the `invariant` and `history` clauses of the body (RFC #2557). */
  def recordDeclarationWithContracts(
    location: Location, modifiers: Int, name: String,
    typeParameters: List[TypeParameter], args: List[Argument],
    superInterfaces: List[TypeNode], fromRaw: String, derives: List[String],
    sections: List[AccessSection], shapes: List[ShapeClause],
    invariants: List[Expression], histories: List[Expression]
  ): RecordDeclaration =
    RecordDeclaration(location, modifiers, name, typeParameters, args, superInterfaces, Option(fromRaw), derives, Nil, sections, shapes, Nil, invariants, histories)

  abstract sealed class TypeDescriptor
  case class PrimitiveType(kind: PrimitiveTypeKind) extends TypeDescriptor {
    override def toString: String = kind.toString
  }
  case class ReferenceType(name: String, qualified: Boolean) extends TypeDescriptor {
    override def toString: String = name
  }
  case class ParameterizedType(component: TypeDescriptor, params: List[TypeDescriptor]) extends TypeDescriptor {
    override def toString: String = component.toString + params.map(_.toString).mkString("[", ",", "]")
  }
  case class FunctionType(params: List[TypeDescriptor], result: TypeDescriptor) extends TypeDescriptor {
    override def toString: String = params.map(_.toString).mkString("(", ", ", ")") + " -> " + result.toString
  }
  case class ArrayType(component: TypeDescriptor) extends TypeDescriptor {
    override def toString: String = s"${component.toString}[]"
  }
  /** Wildcard type: ?, ? extends T, or ? super T */
  case class WildcardType(upperBound: Option[TypeDescriptor], lowerBound: Option[TypeDescriptor]) extends TypeDescriptor {
    override def toString: String = (upperBound, lowerBound) match {
      case (None, None) => "?"
      case (Some(ub), None) => s"? extends $ub"
      case (None, Some(lb)) => s"? super $lb"
      case (Some(ub), Some(lb)) => s"? extends $ub super $lb" // unusual but representable
    }
  }
  /** Nullable type: T? */
  case class NullableType(inner: TypeDescriptor) extends TypeDescriptor {
    override def toString: String = s"${inner.toString}?"
  }
  abstract sealed class PrimitiveTypeKind(val name: String) {
    override def toString: String = name
  }
  case object KByte extends PrimitiveTypeKind("byte")
  case object KShort extends PrimitiveTypeKind("short")
  case object KInt extends PrimitiveTypeKind("int")
  case object KLong extends PrimitiveTypeKind("long")
  case object KChar extends PrimitiveTypeKind("char")
  case object KFloat extends PrimitiveTypeKind("float")
  case object KDouble extends PrimitiveTypeKind("double")
  case object KBoolean extends PrimitiveTypeKind("boolean")
  case object KVoid extends PrimitiveTypeKind("void")
  //workaround to be used from Java
  val K_BYTE = KByte
  val K_SHORT = KShort
  val K_INT = KInt
  val K_LONG = KLong
  val K_CHAR = KChar
  val K_FLOAT = KFloat
  val K_DOUBLE = KDouble
  val K_BOOLEAN = KBoolean
  val K_VOID = KVoid
  case class TypeNode(location: Location, desc: TypeDescriptor, isRelaxed: Boolean) extends Node
  abstract sealed class Node{ def location: Location }
  case class Argument(location: Location, name: String, typeRef: TypeNode, defaultValue: Expression = null, isVararg: Boolean = false) extends Node
  case class CompilationUnit(
    location: Location, sourceFile: String/*nullable*/, module: ModuleDeclaration/*nullable*/,
    imports: ImportClause, toplevels: List[Toplevel],
    /**
     * Whether any body of this unit contains a construct the Rewriting phase transforms
     * (do-notation, a trait method call). The parser records it; when false, Rewriting
     * leaves method bodies as they are instead of copying every node. Defaults to true
     * so a unit built anywhere else is still rewritten.
     */
    needsBodyRewrite: Boolean = true,
    /** Names assigned by the top-level block elements (nested blocks and lambdas included), as
     *  recorded by the parser; `null` when unknown. Decides which top-level `var`s are effectively vals. */
    topLevelAssignedNames: Set[String] = null) extends Node
  case class ModuleDeclaration(location: Location, name: String) extends Node
  case class ImportClause(
    location: Location,
    mapping: List[(String, String)],
    staticImports: List[(String, String)] = Nil
  ) extends Node
  abstract sealed class Toplevel extends Node
  abstract sealed class BlockElement extends Toplevel
  abstract sealed class Expression extends BlockElement
  abstract sealed class BinaryExpression(val symbol: String) extends Expression {
    def lhs: Expression
    def rhs: Expression
  }
  abstract sealed class UnaryExpression(val symbol: String) extends Expression {
    def term: Expression
  }
  case class Addition(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("+")
  case class AdditionAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("+=")
  case class Assignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("=")
  case class BitAnd(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("&")
  case class BitAndAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("&=")
  case class BitOr(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("|")
  case class BitOrAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("|=")
  case class BooleanLiteral(location: Location, value: Boolean) extends Expression
  case class ByteLiteral(location: Location, value: Byte) extends Expression
  /** `src as to`. `synthetic`: the compiler wrote this cast while desugaring (a tool's argument,
   *  a shape's build lambda), so no cast warning (W0011) is reported for it at the user's code. */
  case class Cast(location: Location, src: Expression, to: TypeNode, synthetic: Boolean = false) extends Expression {
    def this(location: Location, src: Expression, to: TypeNode) = this(location, src, to, false)
  }
  case class CharacterLiteral(location: Location, value: Char) extends Expression
  case class ClosureExpression(location: Location, typeRef: TypeNode, mname: String, args: List[Argument], returns: TypeNode/*nullable*/, body: BlockExpression) extends Expression {
    private var doBind_ = false
    /** True for the `bind` lambda the rewriter builds from `x <- e` in a `do[M]` block; not a
      * case-class field, so patterns and equality ignore it. */
    def isDoBind: Boolean = doBind_
    def asDoBind(): ClosureExpression = { doBind_ = true; this }
    private var doStep_ = false
    /** True for the lambda of a `bind`/`map` the rewriter builds from `x <- e` (or its final
      * `map`) in a `do[M]` block, so a `void` receiver is reported as the do block's (#3124). */
    def isDoStep: Boolean = doStep_
    def asDoStep(): ClosureExpression = { doStep_ = true; this }
    private var doMonad_ : TypeNode = null
    /** The `M` of the `do[M]` block whose step this lambda continues, or null outside one; the
      * step's receiver must be a value of `M` (#3415). */
    def doMonad: TypeNode = doMonad_
    def inDoMonad(monad: TypeNode): ClosureExpression = { doMonad_ = monad; this }
  }
  /** `this`. `spelledSelf` marks the retired spelling `self` (RFC #2788), which the type checker
    * reports as E0117; it is not a case-class field, so patterns and equality ignore it. */
  case class CurrentInstance(location: Location) extends Expression {
    private var self_ = false
    def spelledSelf: Boolean = self_
    /** Marks this node as written `self`; returns it. */
    def writtenAsSelf(): CurrentInstance = { self_ = true; this }
  }
  case class Division(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("/")
  case class DivisionAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("/=")
  case class DoubleLiteral(location: Location, value: Double) extends Expression
  case class Elvis(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("?:")
  case class Equal(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("==")
  case class FloatLiteral(location: Location, value: Float) extends Expression
  case class GreaterOrEqual(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression(">=")
  case class GreaterThan(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression(">")
  case class Id(location: Location, name: String) extends Expression
  case class Indexing(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("[]")
  case class SafeIndexing(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("?[]")
  // `hexEndsInB`: spelled in hex with a trailing `B` (`0xFFB`), which was a Byte before #2324;
  // only diagnostics read it, to explain why such a literal no longer fits a Byte.
  case class IntegerLiteral(location: Location, value: Int, hexEndsInB: Boolean = false) extends Expression
  case class IsInstance(location: Location, target: Expression, typeRef: TypeNode) extends Expression
  case class LessOrEqual(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("<=")
  case class LeftShiftAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("<<=")
  case class LessThan(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("<")
  case class ListLiteral(location: Location, elements: List[Expression]) extends Expression
  case class MapLiteral(location: Location, entries: List[(Expression, Expression)]) extends Expression
  case class LogicalAnd(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("&&")
  case class LogicalOr(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("||")
  case class LogicalRightShift(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression(">>>")
  case class LogicalRightShiftAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression(">>>=")
  case class LongLiteral(location: Location, value: Long) extends Expression
  case class ShortLiteral(location: Location, value: Short) extends Expression
  case class MathLeftShift(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("<<")
  case class MathRightShift(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression(">>")
  case class MathRightShiftAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression(">>=")
  case class MemberSelection(location: Location, target: Expression/*nullable*/, name: String) extends Expression
  case class MethodCall(location: Location, target: Expression/*nullable*/, name: String, args: List[Expression], typeArgs: List[TypeNode] = Nil) extends Expression {
    def this(location: Location, target: Expression, name: String, args: List[Expression]) =
      this(location, target, name, args, Nil)
  }
  /** Safe member selection: expr?.name (returns null if expr is null) */
  case class SafeMemberSelection(location: Location, target: Expression, name: String) extends Expression
  /** Safe method call: expr?.name(args) (returns null if expr is null) */
  case class SafeMethodCall(location: Location, target: Expression, name: String, args: List[Expression], typeArgs: List[TypeNode] = Nil) extends Expression {
    def this(location: Location, target: Expression, name: String, args: List[Expression]) =
      this(location, target, name, args, Nil)
  }
  case class Modulo(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("%")
  case class ModuloAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("%=")
  case class Multiplication(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("*")
  case class MultiplicationAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("*=")
  case class Negate(location: Location, term: Expression) extends UnaryExpression("-")
  case class NewArray(location: Location, typeRef: TypeNode, args: List[Expression]) extends Expression
  case class NewArrayWithValues(location: Location, typeRef: TypeNode, values: List[Expression]) extends Expression
  case class NewObject(location: Location, typeRef: TypeNode, args: List[Expression]) extends Expression
  case class Not(location: Location, term: Expression) extends UnaryExpression("!")
  case class NotEqual(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("!=")
  case class NullLiteral(location: Location) extends Expression
  case class Posit(location: Location, term: Expression) extends UnaryExpression("+")
  case class PostDecrement(location: Location, term: Expression) extends UnaryExpression("--")
  case class PostIncrement(location: Location, term: Expression) extends UnaryExpression("++")
  case class NotNullAssertion(location: Location, term: Expression) extends UnaryExpression("!!")
  case class BitNot(location: Location, term: Expression) extends UnaryExpression("~")
  case class ReferenceEqual(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("===")
  case class ReferenceNotEqual(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("!==")
  case class UnqualifiedFieldReference(location: Location, name: String) extends Expression
  case class UnqualifiedMethodCall(location: Location, name: String, args: List[Expression], typeArgs: List[TypeNode] = Nil) extends Expression {
    def this(location: Location, name: String, args: List[Expression]) =
      this(location, name, args, Nil)
  }
  case class NamedArgument(location: Location, name: String, value: Expression) extends Expression
  case class StaticMemberSelection(location: Location, typeRef: TypeNode, name: String) extends Expression
  /** `Type::class`: the `java.lang.Class` object of a class type. */
  case class ClassLiteral(location: Location, typeRef: TypeNode) extends Expression
  case class StaticMethodCall(location: Location, typeRef: TypeNode, name: String, args: List[Expression], typeArgs: List[TypeNode] = Nil) extends Expression {
    def this(location: Location, typeRef: TypeNode, name: String, args: List[Expression]) =
      this(location, typeRef, name, args, Nil)
  }
  /** Type-class dictionary access `Trait[TypeArgs]::method(args)`. Lowered in
    * Rewriting to a call on the instance for the (ground) type arguments; the
    * dictionary-passing form for abstract type parameters is a later stage. */
  case class TraitMethodCall(location: Location, traitType: TypeNode, typeArgs: List[TypeNode], name: String, args: List[Expression]) extends Expression
  case class StringLiteral(location: Location, value: String) extends Expression
  case class StringInterpolation(location: Location, parts: List[String], expressions: List[Expression]) extends Expression
  case class Subtraction(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("-")
  case class SubtractionAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("-=")
  case class SuperMethodCall(location: Location, name: String, args: List[Expression], typeArgs: List[TypeNode] = Nil) extends Expression {
    def this(location: Location, name: String, args: List[Expression]) =
      this(location, name, args, Nil)
  }
  case class XOR(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("^")
  case class XorAssignment(location: Location, lhs: Expression, rhs: Expression) extends BinaryExpression("^=")

  // Do notation for monadic operations: do[M] { x <- e1; y <- e2; yield e3 }
  /** Binding statement in do notation: x <- expr */
  case class DoBinding(location: Location, name: String, expr: Expression) extends Node
  /** The final value of a do block: yield expr */
  case class YieldStatement(location: Location, expr: Expression) extends Expression
  /** Do expression: do[M] { statements }
   *  statements is a List of DoBinding or Expression (including YieldStatement) */
  case class DoExpression(location: Location, monadType: TypeNode, statements: List[Any]) extends Expression

  // Patterns for select/case
  abstract sealed class Pattern extends Node
  case class ExpressionPattern(expr: Expression) extends Pattern { def location: Location = expr.location }
  case class TypePattern(location: Location, name: String, typeRef: TypeNode) extends Pattern
  case class WildcardPattern(location: Location) extends Pattern
  case class DestructuringPattern(location: Location, constructor: String, bindings: List[Pattern]) extends Pattern
  // BindingPattern is a simple variable binding (used inside destructuring)
  case class BindingPattern(location: Location, name: String) extends Pattern
  /** re"..." (g1, g2, ...) — matches a String against a regex literal and binds its capture groups. */
  case class RegexPattern(location: Location, pattern: String, bindings: List[String]) extends Pattern
  case class GuardedPattern(location: Location, pattern: Pattern, guard: Expression) extends Pattern

  abstract sealed class ForInitializer extends Node
  case class ForInitDeclaration(declaration: LocalVariableDeclaration) extends ForInitializer {
    def location: Location = declaration.location
  }
  case class ForInitExpression(expression: Expression) extends ForInitializer {
    def location: Location = expression.location
  }
  case class ForInitEmpty(location: Location) extends ForInitializer

  /**
   * `assignedNames`: every local name that is the target of an assignment, compound
   * assignment or `++`/`--` anywhere inside the block (nested blocks and lambdas
   * included), as recorded by the parser; `null` when the block was built elsewhere and
   * the scanner has to compute it. Typing uses it to decide which parameters and locals
   * behave like vals for smart casts.
   */
  case class BlockExpression(location: Location, elements: List[BlockElement], assignedNames: Set[String] = null) extends Expression
  case class BreakExpression(location: Location, label: String = null) extends Expression
  case class ContinueExpression(location: Location, label: String = null) extends Expression
  /** label: while/for/foreach/do — target for labeled break/continue */
  case class LabeledLoop(location: Location, name: String, loop: Expression) extends Expression
  /** The entry variable both parsers give `foreach (k, v) in m`, which they rewrite to a walk
   *  over `m.entrySet()`; typing recognizes the pair form by it (#2301). */
  val ForeachEntryName: String = "__foreach_entry"

  case class ForeachExpression(location: Location, arg: Argument, collection: Expression, statement: BlockExpression) extends Expression
  case class ForExpression(location: Location, init: ForInitializer, condition: Expression /*nullable*/ , update: Expression /*nullable*/ , block: BlockExpression) extends Expression
  case class IfExpression(location: Location, condition: Expression, thenBlock: BlockExpression, elseBlock: BlockExpression /*nullable*/) extends Expression
  case class LocalVariableDeclaration(location: Location, modifiers: Int, name: String, typeRef: TypeNode/*nullable*/, init: Expression/*nullable*/) extends BlockElement
  /** val (a, b) = expr — positional destructuring of records / Map.Entry */
  case class DestructuringDeclaration(location: Location, modifiers: Int, names: List[String], init: Expression) extends BlockElement
  case class ReturnExpression(location: Location, result: Expression /*nullable*/) extends Expression
  case class SelectExpression(location: Location, condition: Expression, cases: List[(List[Pattern], BlockExpression)], elseBlock: BlockExpression /*nullable*/) extends Expression
  case class SynchronizedExpression(location: Location, condition: Expression, block: BlockExpression) extends Expression
  case class ThrowExpression(location: Location, target: Expression) extends Expression
  case class TryExpression(location: Location, resources: List[LocalVariableDeclaration], tryBlock: BlockExpression, recClauses: List[(Argument, BlockExpression)], finBlock: BlockExpression /*nullable*/) extends Expression
  case class DoWhileExpression(location: Location, block: BlockExpression, condition: Expression) extends Expression
  case class WhileExpression(location: Location, condition: Expression, block: BlockExpression) extends Expression

  case class FunctionDeclaration(location: Location, modifiers: Int, name: String, args: List[Argument], returnType: TypeNode, block: BlockExpression, typeParameters: List[TypeParameter] = Nil, throwsTypes: List[TypeNode] = Nil, annotations: List[Annotation] = Nil,
    /** `requires e` and `ensures e` clauses of a top-level function, in source order (RFC #2557). */
    requires: List[Expression] = Nil, ensures: List[Expression] = Nil) extends Toplevel {
    def this(location: Location, modifiers: Int, name: String, args: List[Argument], returnType: TypeNode, block: BlockExpression, throwsTypes: List[TypeNode]) =
      this(location, modifiers, name, args, returnType, block, Nil, throwsTypes, Nil, Nil, Nil)
    /** The shape the grammar's `tool` declaration builds: no clauses. Java cannot see the defaults. */
    def this(location: Location, modifiers: Int, name: String, args: List[Argument], returnType: TypeNode, block: BlockExpression, typeParameters: List[TypeParameter], throwsTypes: List[TypeNode], annotations: List[Annotation]) =
      this(location, modifiers, name, args, returnType, block, typeParameters, throwsTypes, annotations, Nil, Nil)
  }
  case class GlobalVariableDeclaration(location: Location, modifiers: Int, name: String, typeRef: TypeNode, init: Expression/*nullable*/) extends Toplevel

  /**
   * Type alias declaration: type Name[A, B] = TargetType
   */
  case class TypeAliasDeclaration(location: Location, modifiers: Int, name: String, typeParameters: List[TypeParameter], targetType: TypeNode) extends Toplevel

  /**
   * Extension declaration for adding methods to existing types.
   *
   * {{{
   * extension String {
   *   def reversed(): String { ... }
   * }
   * }}}
   *
   * @param location Source location
   * @param receiverType The type being extended
   * @param methods Methods to add to the type
   */
  case class ExtensionDeclaration(location: Location, receiverType: TypeNode, methods: List[MethodDeclaration],
    /** The block's own type parameters (`extension[K, V] Map[K, V]`), in scope for the receiver type and every method. */
    typeParameters: List[TypeParameter] = Nil) extends Toplevel
  /** `instance Trait[Type] { ... }`. Lowered in Rewriting to a class implementing
    * the trait interface; the type-class registry/singleton machinery is layered
    * on in later stages. */
  case class InstanceDeclaration(location: Location, modifiers: Int, traitType: TypeNode, methods: List[MethodDeclaration]) extends Toplevel

  abstract sealed class MemberDeclaration extends Node { def modifiers: Int; def name: String }
  case class TypeParameter(location: Location, name: String, upperBound: Option[TypeNode] = None, constraints: List[TypeNode] = Nil) extends Node
  case class Annotation(location: Location, name: String) extends Node

  case class MethodDeclaration(location: Location, modifiers: Int, name: String, args: List[Argument], returnType: TypeNode, block: BlockExpression, typeParameters: List[TypeParameter] = Nil, throwsTypes: List[TypeNode] = Nil, annotations: List[Annotation] = Nil,
    /** `requires e` clauses, in source order (RFC #2557). Always empty unless `--contracts` is on. */
    requires: List[Expression] = Nil,
    /** `ensures e` clauses, in source order. `result` and `old(e)` may appear in them. */
    ensures: List[Expression] = Nil) extends MemberDeclaration {
    def this(location: Location, modifiers: Int, name: String, args: List[Argument], returnType: TypeNode, block: BlockExpression) =
      this(location, modifiers, name, args, returnType, block, Nil, Nil, Nil)
    def this(location: Location, modifiers: Int, name: String, args: List[Argument], returnType: TypeNode, block: BlockExpression, typeParameters: List[TypeParameter]) =
      this(location, modifiers, name, args, returnType, block, typeParameters, Nil, Nil)
    def this(location: Location, modifiers: Int, name: String, args: List[Argument], returnType: TypeNode, block: BlockExpression, typeParameters: List[TypeParameter], throwsTypes: List[TypeNode]) =
      this(location, modifiers, name, args, returnType, block, typeParameters, throwsTypes, Nil)
  }
  case class FieldDeclaration(location: Location, modifiers: Int, name: String, typeRef: TypeNode, init: Expression/*nullable*/) extends MemberDeclaration
  case class DelegatedFieldDeclaration(location: Location, modifiers: Int, name: String, typeRef: TypeNode, init: Expression) extends MemberDeclaration
  /**
   * A constructor, in one of three shapes the parser produces:
   *
   *   - the '''primary''' constructor, synthesized from `class C(params) extends B(args)`:
   *     `primary = true`, `superInits = args`, and `block` holds exactly
   *     `primaryAssignments` field assignments (`this.x = x` for each `val`/`var` param)
   *     and nothing else — the typer relies on that count to place declared field
   *     initializers ''after'' those assignments;
   *   - a '''secondary''' constructor delegating to a sibling, `def this(..) : this(args) { .. }`:
   *     `selfDelegation = true`, `superInits = args`;
   *   - a secondary constructor with no delegation clause, `def this(..) { .. }`: neither flag,
   *     `superInits` empty, and it calls the superclass's no-arg constructor.
   *
   * There is no shape for a secondary constructor that passes arguments to the superclass:
   * arguments to a super constructor are written once, on the `extends` clause, and belong
   * to the primary. A `def this` in a class that ''has'' a primary must delegate to it.
   */
  case class ConstructorDeclaration(location: Location, modifiers: Int, args: List[Argument], superInits: List[Expression], block: BlockExpression, selfDelegation: Boolean = false, primary: Boolean = false, primaryAssignments: Int = 0) extends MemberDeclaration {val name = "new" }

  case class AccessSection(location: Location, modifiers: Int, members: List[MemberDeclaration]) extends Node
  abstract sealed class TypeDeclaration extends Toplevel { def modifiers: Int; def name: String }
  /**
   * @param fromPattern        Raw regex from a `record ... from re"..."` clause, used to
   *                           synthesize the static `parse`/`parseAll` methods (None when absent).
   * @param synthesizedMethods Methods derived from `fromPattern` (filled in during Rewriting).
   */
  case class RecordDeclaration(location: Location, modifiers: Int, name: String, typeParameters: List[TypeParameter], args: List[Argument], superInterfaces: List[TypeNode] = Nil, fromPattern: Option[String] = None, derives: List[String] = Nil, synthesizedMethods: List[MethodDeclaration] = Nil, sections: List[AccessSection] = Nil, shapes: List[ShapeClause] = Nil, synthesisArgTypes: List[TypeNode] = Nil, invariants: List[Expression] = Nil, histories: List[Expression] = Nil) extends TypeDeclaration
  /**
   * A `shape name = re"..."` clause on a record — a named, first-class boundary.
   *
   * Unlike `from re"..."`, which allows one pattern per record and bolts fixed-name
   * statics onto it, a record may carry as many shape clauses as it needs: a v1 and a v2
   * log format can coexist, each reached by its own name.
   */
  case class ShapeClause(location: Location, name: String, source: ShapeSource) extends Node
  /** What a shape clause reads: an inline regex, or a named document format. */
  sealed trait ShapeSource
  case class RegexSource(pattern: String) extends ShapeSource
  /** `json` / `yaml` — a structured document whose keys are the component names. */
  case class FormatSource(format: String) extends ShapeSource
  /** Java-callable factories for the two shape sources. */
  def regexShapeClause(location: Location, name: String, pattern: String): ShapeClause =
    ShapeClause(location, name, RegexSource(pattern))
  def formatShapeClause(location: Location, name: String, format: String): ShapeClause =
    ShapeClause(location, name, FormatSource(format))
  /**
   * @param hasPrimary whether the class declared a primary constructor — a parameter list
   *                   after the name, or arguments on the `extends` clause, or both. When it
   *                   did, every `def this` in the body must delegate to it with `: this(..)`.
   *                   A class with neither has no primary; its `def this` constructors call
   *                   the superclass's no-arg constructor directly, as they always have.
   */
  case class ClassDeclaration(location: Location, modifiers: Int, name: String, superClass: TypeNode, superInterfaces: List[TypeNode], defaultSection: Option[AccessSection], sections: List[AccessSection], typeParameters: List[TypeParameter] = Nil, hasPrimary: Boolean = false,
    /** `invariant e` and `history e` clauses of the body, in source order (RFC #2557). */
    invariants: List[Expression] = Nil, histories: List[Expression] = Nil,
    /** Set when Rewriting lowered an `instance Trait[T]` to this class: the trait application as written. */
    loweredInstance: Option[TypeNode] = None) extends TypeDeclaration {
    def this(location: Location, modifiers: Int, name: String, superClass: TypeNode, superInterfaces: List[TypeNode], defaultSection: Option[AccessSection], sections: List[AccessSection]) =
      this(location, modifiers, name, superClass, superInterfaces, defaultSection, sections, Nil, false)
    /** For the JavaCC parser, which cannot use the default for `loweredInstance`. */
    def this(location: Location, modifiers: Int, name: String, superClass: TypeNode, superInterfaces: List[TypeNode], defaultSection: Option[AccessSection], sections: List[AccessSection], typeParameters: List[TypeParameter], hasPrimary: Boolean, invariants: List[Expression], histories: List[Expression]) =
      this(location, modifiers, name, superClass, superInterfaces, defaultSection, sections, typeParameters, hasPrimary, invariants, histories, None)
  }
  case class InterfaceDeclaration(location: Location, modifiers: Int, name: String, superInterfaces: List[TypeNode], methods: List[MethodDeclaration], typeParameters: List[TypeParameter] = Nil,
    invariants: List[Expression] = Nil, histories: List[Expression] = Nil) extends TypeDeclaration {
    def this(location: Location, modifiers: Int, name: String, superInterfaces: List[TypeNode], methods: List[MethodDeclaration]) =
      this(location, modifiers, name, superInterfaces, methods, Nil)
  }

  /**
   * An enum constant in an enum declaration.
   *
   * `args` are the value-expression arguments of a homogeneous shared-param
   * enum constant (`EARTH(5.97)`); empty for a bare constant (`RED`).
   *
   * `caseFields` distinguishes a Scala-3-style ADT `case` from a homogeneous
   * constant: `None` = bare/homogeneous constant, `Some(fields)` = ADT case
   * carrying its OWN typed fields (record-style `name: Type`). An empty
   * `Some(Nil)` is a singleton ADT case (`case Origin`).
   */
  case class EnumConstant(location: Location, name: String, args: List[Expression], caseFields: Option[List[Argument]] = None) extends Node {
    /** True iff this constant was introduced with the `case` keyword (ADT case). */
    def isCase: Boolean = caseFields.isDefined
  }

  /** Java-callable factory for a bare/homogeneous enum constant. */
  def enumConstant(location: Location, name: String, args: List[Expression]): EnumConstant =
    EnumConstant(location, name, args, None)

  /** Java-callable factory for an ADT `case` enum constant (product or singleton). */
  def enumCaseConstant(location: Location, name: String, fields: List[Argument]): EnumConstant =
    EnumConstant(location, name, Nil, Some(fields))

  /** An enum type declaration */
  case class EnumDeclaration(location: Location, modifiers: Int, name: String, params: List[Argument], constants: List[EnumConstant], sections: List[AccessSection] = Nil, typeParameters: List[TypeParameter] = Nil,
    /** The `invariant` and `history` clauses of the body (RFC #2557), as on a class. */
    invariants: List[Expression] = Nil, histories: List[Expression] = Nil) extends TypeDeclaration
}
