/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

import java.util._
import java.util
import scala.jdk.CollectionConverters._

/**
 * Typed Abstract Syntax Tree (Typed AST)
 *
 * This object contains all the typed AST node definitions used by the Onion compiler
 * after the type checking phase. Unlike the untyped AST ([[AST]]), every node in the
 * typed AST carries complete type information.
 *
 * == Node Hierarchy ==
 *
 * {{{
 * Node (sealed trait)
 * ├── Type              - Type representations (BasicType, ClassType, ArrayType, etc.)
 * ├── Term              - Typed expressions with type() method
 * │   ├── Values        - Literals (IntValue, StringValue, etc.)
 * │   ├── References    - Variable/field references (RefLocal, RefField, etc.)
 * │   ├── Operations    - Operators (BinaryTerm, UnaryTerm)
 * │   └── Calls         - Method/constructor calls (Call, NewObject, etc.)
 * ├── Statement         - Control flow (Return, Throw, etc.)
 * └── Declaration       - Class/method definitions (ClassDefinition, MethodDefinition)
 * }}}
 *
 * == Type System ==
 *
 * The type hierarchy includes:
 *   - '''BasicType''': Primitive types (int, long, double, boolean, etc.)
 *   - '''ClassType''': Reference types (classes, interfaces)
 *   - '''ArrayType''': Array types with component type and dimension
 *   - '''AppliedClassType''': Parameterized types (e.g., `List[String]`)
 *   - '''WildcardType''': Bounded wildcards (e.g., `? extends Number`)
 *   - '''TypeVariableType''': Type parameters
 *   - '''NullType''': Type of null literal
 *   - '''BottomType''': Bottom type (subtype of all types)
 *
 * == Term Categories ==
 *
 * Terms are typed expressions that can appear in expression positions:
 *   - '''Value terms''': IntValue, LongValue, StringValue, BoolValue, etc.
 *   - '''Reference terms''': RefLocal (local variable), RefField (field access)
 *   - '''Binary terms''': Arithmetic, comparison, logical operators
 *   - '''Unary terms''': Negation, not, increment/decrement
 *   - '''Call terms''': Method invocation, constructor call, super call
 *   - '''Array terms''': RefArray (index), NewArray, NewArrayWithValues
 *
 * == Usage in Compiler Pipeline ==
 *
 * {{{
 * Parsing → Rewriting → Typing → '''Code Generation'''
 *                         ↓
 *                   TypedAST nodes
 * }}}
 *
 * The typed AST is produced by the Typing phase and consumed by the
 * code generation phase (AsmCodeGeneration) to produce JVM bytecode.
 *
 * @see [[onion.compiler.AST]] for the untyped AST
 * @see [[onion.compiler.Typing]] for the phase that creates typed AST
 * @see `backend/asm/OnionCodeGeneration.on` for bytecode generation
 *
 * @author Kota Mizushima
 */
object TypedAST {

  // Precomputed ClassTags for the arrays built on hot paths, passed explicitly with `using`.
  // Left to the compiler, `toArray`/array `map` synthesize `ClassTag(classOf[X])` per call,
  // and that goes through a ClassValue lookup every time (a top leaf in the profile). They are
  // plain vals, not givens: a given ClassTag in scope also steers element-type inference.
  import scala.reflect.ClassTag
  val termTag: ClassTag[TypedAST.Term] = ClassTag(classOf[TypedAST.Term])
  val actionStatementTag: ClassTag[TypedAST.ActionStatement] = ClassTag(classOf[TypedAST.ActionStatement])
  val typeTag: ClassTag[TypedAST.Type] = ClassTag(classOf[TypedAST.Type])
  val methodTag: ClassTag[TypedAST.Method] = ClassTag(classOf[TypedAST.Method])
  val stringTag: ClassTag[String] = ClassTag(classOf[String])

  /**
   * Base trait for all typed AST nodes.
   *
   * This is a sealed trait, meaning all implementations are defined
   * within this file.
   */
  sealed trait Node

  /**
   * @author Kota Mizushima
   */
  class ArrayLength(location: Location, val target: TypedAST.Term) extends Term(location) {
    def this(target: TypedAST.Term) = {
      this(null, target)
    }

    def `type`: TypedAST.Type = BasicType.INT
  }

  /**
   * @author Kota Mizushima
   */
  class RefArray(location: Location, val target: TypedAST.Term, val index: TypedAST.Term) extends Term(location) {
    def this(target: TypedAST.Term, index: TypedAST.Term) = {
      this(null, target, index)
    }

    def `type`: TypedAST.Type = (target.`type`.asInstanceOf[TypedAST.ArrayType]).base
  }

  /**
   * Non-null assertion: target!! — throws NullPointerException when target
   * is null, otherwise yields the value with nullability stripped.
   */
  class NonNullAssert(location: Location, val target: TypedAST.Term, resultType: TypedAST.Type) extends Term(location) {
    def this(target: TypedAST.Term, resultType: TypedAST.Type) = {
      this(null, target, resultType)
    }

    def `type`: TypedAST.Type = resultType
  }

  /**
   * Safe array indexing: target?[index] — yields null when target is null,
   * the (boxed) element otherwise.
   */
  class SafeRefArray(location: Location, val target: TypedAST.Term, val index: TypedAST.Term, val arrayType: TypedAST.ArrayType) extends Term(location) {
    def this(target: TypedAST.Term, index: TypedAST.Term, arrayType: TypedAST.ArrayType) = {
      this(null, target, index, arrayType)
    }

    def `type`: TypedAST.Type = NullableType.of(arrayType.base)
  }

  /**
   * @author Kota Mizushima
   */
  class SetArray(location: Location, val target: TypedAST.Term, val index: TypedAST.Term, val value: TypedAST.Term) extends Term(location) {
    def this(target: TypedAST.Term, index: TypedAST.Term, value: TypedAST.Term) = {
      this(null, target, index, value)
    }

    def `type`: TypedAST.Type = value.`type`

    def `object`: TypedAST.Term = target
  }

  /**
   * @author Kota Mizushima
   */
  class Begin(location: Location, val terms: Array[TypedAST.Term]) extends Term(location) {
    def this(terms: Array[TypedAST.Term]) = {
      this(null, terms)
    }

    def this(expressions: List[?]) = {
      this(expressions.toArray(new Array[TypedAST.Term](0)).asInstanceOf[Array[TypedAST.Term]])
    }

    def this(term: TypedAST.Term) = {
      this(Array[TypedAST.Term](term))
    }

    def this(expression1: TypedAST.Term, expression2: TypedAST.Term) = {
      this(Array[TypedAST.Term](expression1, expression2))
    }

    def this(expression1: TypedAST.Term, expression2: TypedAST.Term, expression3: TypedAST.Term) = {
      this(Array[TypedAST.Term](expression1, expression2, expression3))
    }

    def `type`: TypedAST.Type = terms(terms.length - 1).`type`
  }

  /**
   * @author Kota Mizushima
   */
  object BinaryTerm {

    /** Binary operator kinds */
    enum Kind:
      case ADD, SUBTRACT, MULTIPLY, DIVIDE, MOD
      case LOGICAL_AND, LOGICAL_OR
      case BIT_AND, BIT_OR, XOR
      case BIT_SHIFT_L2, BIT_SHIFT_R2, BIT_SHIFT_R3
      case LESS_THAN, GREATER_THAN, LESS_OR_EQUAL, GREATER_OR_EQUAL
      case EQUAL, NOT_EQUAL
      case ELVIS

  }

  class BinaryTerm(location: Location, val kind: BinaryTerm.Kind, val `type`: TypedAST.Type, val lhs: TypedAST.Term, val rhs: TypedAST.Term) extends Term(location) {
    def this(kind: BinaryTerm.Kind, `type`: TypedAST.Type, lhs: TypedAST.Term, rhs: TypedAST.Term) = {
      this(null, kind, `type`, lhs, rhs)
    }
  }

  /**
   * @author Kota Mizushima
   */
  class StatementBlock(location: Location, newStatements : TypedAST.ActionStatement*) extends ActionStatement(location) {
    def this(newStatements: TypedAST.ActionStatement*) = {
      this(null: Location, newStatements : _*)
    }

    def this(newStatements: util.List[TypedAST.ActionStatement]) = {
      this(newStatements.asScala.toIndexedSeq: _*)
    }

    // Accessed on every visit of the block by typing, optimization and codegen; the
    // varargs Seq was copied into a new array each time.
    val statements: Array[TypedAST.ActionStatement] = newStatements.toArray(using actionStatementTag)
  }

  /**
   * One field's initializer. It is typed in a `LocalContext` of its own, so its locals
   * number from 0 in `frame`, apart from the constructor (or static initializer) it is
   * emitted into. Codegen gives it a slot map of its own; sharing the constructor's
   * mapped its first local onto the constructor's first parameter (#2800).
   */
  final class FieldInitializerBlock(val frame: LocalFrame, newStatements: TypedAST.ActionStatement*)
    extends StatementBlock(null: Location, newStatements*)

  /**
   * A `select` case with a `when` guard: `taken = false; <pattern, guard, body>; if (!taken) <rest>`.
   * `statements(1)` is the case itself and ends in the case's value; the rest runs only when
   * that did not happen, so a return may be sunk into both (tail-call optimization).
   */
  class GuardedCaseBlock(location: Location, newStatements: TypedAST.ActionStatement*) extends StatementBlock(location, newStatements*)

  /** The body of a guarded case once its guard held: `taken = true; <body>`; the body is the value. */
  class GuardedBody(location: Location, newStatements: TypedAST.ActionStatement*) extends StatementBlock(location, newStatements*)

  /**
   * @author Kota Mizushima
   */
  class BoolValue(location: Location, val value: Boolean) extends Term(location) {
    def this(value: Boolean) = {
      this(null, value)
    }

    def `type`: TypedAST.Type = BasicType.BOOLEAN
  }

  /**
   * @author Kota Mizushima
   */
  class Break(location: Location, val label: String = null) extends ActionStatement(location) {
    def this() = {
      this(null)
    }
  }

  /**
   * @author Kota Mizushima
   */
  class ByteValue(location: Location, val value: Byte) extends Term(location) {
    def this(value: Byte) = {
      this(null, value)
    }

    def `type`: TypedAST.Type = BasicType.BYTE
  }

  /**
   * @author Kota Mizushima
   */
  /**
   * Completes a call's arguments with the defaults it omits (#2803). Every call
   * form that is not spelled `m(...)` -- `v.total`, `a + b`, `v[i]`, `v[i] = x`,
   * `a < b`, `a += b` -- resolves a method that may take more arguments than were
   * written; filling them here, where each call node is built, means no call can
   * reach code generation short of its method's arity. A call that already has
   * every argument, or omits one with no default, is left as it is.
   */
  private def withOmittedDefaults(method: TypedAST.Method, parameters: Array[TypedAST.Term]): Array[TypedAST.Term] =
    if (parameters == null || method == null || method.isVararg || parameters.length >= method.argumentCount) parameters
    else {
      val declared = method.argumentsWithDefaults
      if (declared.length != method.argumentCount || declared.drop(parameters.length).exists(_.defaultValue.isEmpty)) parameters
      else parameters ++ declared.drop(parameters.length).map(_.defaultValue.get)
    }

  class Call(location: Location, val target: TypedAST.Term, val method: TypedAST.Method, written: Array[TypedAST.Term]) extends Term(location) {
    def this(target: TypedAST.Term, method: TypedAST.Method, parameters: Array[TypedAST.Term]) = {
      this(null, target, method, parameters)
    }

    val parameters: Array[TypedAST.Term] = withOmittedDefaults(method, written)

    def `type`: TypedAST.Type = method.returnType
  }

  /**
   * Safe method call: target?.method(params)
   * Returns null if target is null, otherwise calls the method
   */
  class SafeCall(location: Location, val target: TypedAST.Term, val method: TypedAST.Method, written: Array[TypedAST.Term]) extends Term(location) {
    def this(target: TypedAST.Term, method: TypedAST.Method, parameters: Array[TypedAST.Term]) = {
      this(null, target, method, parameters)
    }

    val parameters: Array[TypedAST.Term] = withOmittedDefaults(method, written)

    /** Result type is nullable because it can be null when target is null */
    def `type`: TypedAST.Type = NullableType.of(method.returnType)
  }

  /**
   * Safe extension-method call: target?.extMethod(params)
   * target is the nullable (boxed) receiver; if null, the call returns null.
   * The backing static method lives on containerClass with the receiver as its first argument.
   * When receiverBasicType is Some(bt) the receiver is unboxed (bt) before the static call.
   */
  class SafeStaticExtensionCall(
    location: Location,
    val target: TypedAST.Term,
    val containerClass: TypedAST.ObjectType,
    val method: TypedAST.Method,
    val receiverBasicType: Option[BasicType],
    val parameters: Array[TypedAST.Term]
  ) extends Term(location) {
    def this(
      target: TypedAST.Term,
      containerClass: TypedAST.ObjectType,
      method: TypedAST.Method,
      receiverBasicType: Option[BasicType],
      parameters: Array[TypedAST.Term]
    ) = this(null, target, containerClass, method, receiverBasicType, parameters)

    def `type`: TypedAST.Type = NullableType.of(method.returnType)
  }

  /**
   * @author Kota Mizushima
   */
  class CallStatic(location: Location, val target: TypedAST.ObjectType, val method: TypedAST.Method, written: Array[TypedAST.Term]) extends Term(location) {
    def this(target: TypedAST.ObjectType, method: TypedAST.Method, parameters: Array[TypedAST.Term]) = {
      this(null, target, method, parameters)
    }

    val parameters: Array[TypedAST.Term] = withOmittedDefaults(method, written)
    def `type`: TypedAST.Type = method.returnType
  }

  /**
   * @author Kota Mizushima
   */
  /**
   * `super.m(..)`. `interfaceOwner` is set when the call reaches a default
   * method of one of the class's own interfaces (Java's `I.super.m()`): the
   * JVM then needs that direct superinterface as the owner (#2675).
   */
  class CallSuper(location: Location, val target: TypedAST.Term, val method: TypedAST.Method, val params: Array[TypedAST.Term], val interfaceOwner: TypedAST.ClassType = null) extends Term(location) {
    def this(target: TypedAST.Term, method: TypedAST.Method, params: Array[TypedAST.Term]) = {
      this(null, target, method, params)
    }

    def `type`: TypedAST.Type = method.returnType
  }

  /**
   * @author Kota Mizushima
   */
  class AsInstanceOf(location: Location, val target: TypedAST.Term, val destination: TypedAST.Type) extends Term(location) {
    def this(target: TypedAST.Term, destination: TypedAST.Type) = {
      this(null, target, destination)
    }

    def `type`: TypedAST.Type = destination
  }

  /**
   * @author Kota Mizushima
   */
  class CharacterValue(location: Location, val value: Char) extends Term(location) {
    def this(value: Char) = {
      this(null, value)
    }

    def `type`: TypedAST.Type = BasicType.CHAR
  }

  /**
   * This class represents class or interface definitions of internal language.
   * @author Kota Mizushima
   */
  object ClassDefinition {
    /**
     * This method creates interface definition.
     * @param modifier
     * @param name
     * @param interfaces
     * @return
     */
    def newInterface(location: Location, modifier: Int, name: String, interfaces: Array[TypedAST.ClassType]): TypedAST.ClassDefinition = {
      new TypedAST.ClassDefinition(location, true, modifier, name, null, if(interfaces != null) interfaces.toIndexedSeq else Seq())
    }

    /**
     * This method creates class definition.
     * @param modifier
     * @param name
     * @param superClass
     * @param interfaces
     * @return
     */
    def newClass(location: Location, modifier: Int, name: String, superClass: TypedAST.ClassType, interfaces: Array[TypedAST.ClassType]): TypedAST.ClassDefinition = {
      new TypedAST.ClassDefinition(location, false, modifier, name, superClass, if(interfaces != null) interfaces.toIndexedSeq else Seq())
    }

    /**
     * This method creates class definition.
     * @param modifier
     * @param name
     * @return
     */
    def newClass(modifier: Int, name: String): TypedAST.ClassDefinition =  new TypedAST.ClassDefinition(null, false, modifier, name, null, null)
  }

  class ClassDefinition(
    val location: Location,
    val isInterface: Boolean,
    val modifier: Int,
    val name: String,
    var superClass: TypedAST.ClassType,
    var interfaces: Seq[TypedAST.ClassType],
    typeParameters0: Array[TypedAST.TypeParameter] = Array()
  )
    extends TypedAST.AbstractClassType() with Node with Named {

    private var typeParameters_ = typeParameters0

    /** Names of the primary constructor's parameters (set by the body pass), for the E0002 hint. */
    var primaryParameterNames: scala.collection.immutable.Set[String] = scala.collection.immutable.Set.empty
    /** Generated no-argument methods left out because they clash with a component's accessor
     *  (`shape x = ...` next to component `x`, #2531). E0026 is reported at the clause, so a
     *  call `R::x()` reports nothing more. Set by the outline pass. */
    var clashedGeneratedMethodNames: scala.collection.immutable.Set[String] = scala.collection.immutable.Set.empty
    /**
     * The typed `invariant` and `history` clauses of the body (RFC #2557), in source order.
     * Empty unless `--contracts` is on. In a `history`, `old(e)` is typed as `e` itself:
     * the terms are for checking, not yet for code generation.
     */
    var invariants: Seq[Term] = Nil
    var histories: Seq[Term] = Nil
    /** The clauses as written, so a guard can type them again over its own frame (RFC #2557). */
    /**
     * The `history` guards `--contracts runtime` put in each guarded method, by (method name, clause
     * text). A guard the solver proved is not needed at run time, and is taken out again (RFC #2557).
     */
    val historyGuards: scala.collection.mutable.Map[(String, String), IfStatement] = scala.collection.mutable.Map.empty
    /** The `ensures` guards of a guarded method, keyed by its name and source location (an overload has its own). */
    val ensuresGuards: scala.collection.mutable.Map[(String, Location), Seq[IfStatement]] = scala.collection.mutable.Map.empty
    var invariantSources: scala.collection.immutable.List[AST.Expression] = scala.collection.immutable.Nil
    var historySources: scala.collection.immutable.List[AST.Expression] = scala.collection.immutable.Nil
    private var staticInitializers_ = Array[TypedAST.ActionStatement]()

    /**
     * Record components: (name, type) pairs for each record field.
     * Present only for record types. Used by codegen to generate
     * equals(), hashCode(), toString(), and copy() methods.
     */
    private var recordComponents_ : Option[Array[(String, TypedAST.Type)]] = None

    /** Get record components if this is a record type */
    def recordComponents: Option[Array[(String, TypedAST.Type)]] = recordComponents_

    /** Set record components (marks this as a record type) */
    def setRecordComponents(components: Array[(String, TypedAST.Type)]): Unit =
      recordComponents_ = Some(components)

    /** Check if this is a record type */
    def isRecord: Boolean = recordComponents_.isDefined

    /**
     * True for the synthetic `<file>Main` class that holds a source file's top-level
     * functions and statements. Diagnostics name a top-level function by its own name
     * (`answerText`), never through this compiler-chosen owner (`mainMain::answerText`).
     */
    var isTopLevelContainer: Boolean = false

    /** For an `extension` block's synthetic container: the receiver as the block wrote it
     *  (`List[Int]`, `Big_Box`), so a diagnostic names `List[Int].shout`, not the mangled
     *  class name (#3009). */
    var extensionReceiverName: Option[String] = None

    override def typeParameters: Array[TypedAST.TypeParameter] = typeParameters_

    def setTypeParameters(typeParameters: Array[TypedAST.TypeParameter]): Unit =
      typeParameters_ = typeParameters

    /**
     * The variables this class's own type parameters denote in its body, in
     * declaration order; empty for a non-generic class.
     */
    private[compiler] var ownTypeVariables: Array[TypedAST.TypeVariableType] = Array()

    /**
     * The type of `this` in this class's body: the class applied to its own
     * type variables (`Mid[U]`), or the class itself when it is not generic.
     * Read raw, an inherited `get(): T` on `id(this)` returned `Object`.
     */
    def selfType: TypedAST.ClassType =
      if (ownTypeVariables.isEmpty || ownTypeVariables.length != typeParameters_.length) this
      else TypedAST.AppliedClassType(this, ownTypeVariables.toList)

    def staticInitializers: Array[TypedAST.ActionStatement] = staticInitializers_

    def setStaticInitializers(initializers: Array[TypedAST.ActionStatement]): Unit =
      staticInitializers_ = initializers

    def constructors: Array[TypedAST.ConstructorRef] = constructors_.toArray
    def methods: Seq[TypedAST.Method] = methods_.values.asScala.toSeq
    def fields: Array[TypedAST.FieldRef] = fields_.values.asScala.toArray

    val fields_ : OrderedTable[TypedAST.FieldRef]     = new OrderedTable[TypedAST.FieldRef]
    val methods_ : MultiTable[TypedAST.Method]        = new MultiTable[TypedAST.Method]
    val constructors_ : scala.collection.mutable.ArrayBuffer[TypedAST.ConstructorRef] = scala.collection.mutable.ArrayBuffer.empty
    var isResolutionComplete: Boolean            = false
    private var sourceFile: String = null
    private val sealedSubtypes_ : scala.collection.mutable.ArrayBuffer[TypedAST.ClassType] = scala.collection.mutable.ArrayBuffer.empty

    /** Returns all direct subtypes of this sealed type */
    def sealedSubtypes: Array[TypedAST.ClassType] = sealedSubtypes_.toArray

    /** Register a subtype of this sealed type */
    def addSealedSubtype(subtype: TypedAST.ClassType): Unit = sealedSubtypes_ += subtype

    /** Check if this is a sealed type */
    def isSealed: Boolean = Modifier.isSealed(modifier)

    def this() = {
      this(null: Location, false, 0, null: String, null: TypedAST.ClassType, null)
    }

    def setSuperClass(superClass: TypedAST.ClassType):Unit = {
      this.superClass = superClass
    }

    def setInterfaces(interfaces: Array[TypedAST.ClassType]):Unit = {
      this.interfaces = interfaces.toIndexedSeq
    }

    def setResolutionComplete(isInResolution: Boolean):Unit = {
      this.isResolutionComplete = isInResolution
    }

    // Per-name method arrays, as AsmClassType keeps: overload resolution asks for the same
    // names over and over, and the table-to-array copy per call showed in the profile.
    private var methodArrays: java.util.HashMap[String, Array[TypedAST.Method]] = null

    def add(method: TypedAST.Method): Unit = {
      methodArrays = null
      methods_.add(method)
    }

    def add(field: TypedAST.FieldRef):Unit = {
      fields_.add(field)
    }

    def add(constructor: TypedAST.ConstructorRef): Unit =
      constructors_ += constructor

    def addDefaultConstructor: Unit =
      constructors_ += ConstructorDefinition.newDefaultConstructor(this)

    def methods(name: String): Array[TypedAST.Method] = {
      if (methodArrays == null) methodArrays = new java.util.HashMap[String, Array[TypedAST.Method]]()
      val cached = methodArrays.get(name)
      if (cached != null) cached
      else {
        val fresh = methods_.get(name).asScala.toArray(using methodTag)
        methodArrays.put(name, fresh)
        fresh
      }
    }

    def field(name: String): TypedAST.FieldRef = fields_.getOrNull(name)

    def setSourceFile(sourceFile: String): Unit = this.sourceFile = sourceFile

    def getSourceFile: String = sourceFile
  }

  /**
   * @author Kota Mizushima
   */
  object ConstructorDefinition {
    def newDefaultConstructor(`type`: TypedAST.ClassType): TypedAST.ConstructorDefinition = {
      val block: TypedAST.StatementBlock = new TypedAST.StatementBlock(new TypedAST.Return(null))
      val init: TypedAST.Super = new TypedAST.Super(`type`.superClass, new Array[TypedAST.Type](0), new Array[TypedAST.Term](0))
      val node: TypedAST.ConstructorDefinition = new TypedAST.ConstructorDefinition(Modifier.PUBLIC, `type`, new Array[TypedAST.Type](0), block, init)
      node.frame = LocalContext.factory.frame()
      node
    }
  }

  class ConstructorDefinition(val location: Location, val modifier: Int, val classType: TypedAST.ClassType, val arguments: Array[TypedAST.Type], var block: TypedAST.StatementBlock, var superInitializer: TypedAST.Super, override val typeParameters: Array[TypedAST.TypeParameter] = Array()) extends
  Node with TypedAST.ConstructorRef {
    def this(modifier: Int, classType: TypedAST.ClassType, arguments: Array[TypedAST.Type], block: TypedAST.StatementBlock, superInitializer: TypedAST.Super) = {
      this(null, modifier, classType, arguments, block, superInitializer)
    }

    def name: String =  "new"

    def getArgs: Array[TypedAST.Type] = arguments

    def affiliation: TypedAST.ClassType = classType

    /** The last parameter is `xs: T...`; set by the outline pass (#2839). */
    var vararg: Boolean = false

    override def isVararg: Boolean = vararg

    var frame: LocalFrame = _

    /**
     * How many statements at the head of `block` are the primary constructor's own
     * `this.x = x` field assignments — zero for anything but the primary. The class
     * initializer pass splices declared field initializers in *after* them, so an
     * initializer like `var total: Int = x * 2` reads the value the constructor was given
     * rather than the field's default. Nothing else in the body is counted, and the
     * parser guarantees the synthesized block holds only those assignments.
     */
    var primaryAssignments: Int = 0

    // Named arguments and default values support
    private var argsWithDefaults_ : Array[MethodArgument] = null

    def setArgumentsWithDefaults(args: Array[MethodArgument]): Unit =
      argsWithDefaults_ = args

    /** The top-level `val`/`var`s that keep this constructor's defaults in source order (#2653), or null. */
    var defaultsHeldBackBy: Seq[String] = null

    /** The held-back functions between this constructor and [[defaultsHeldBackBy]], in declaration order to follow. */
    var defaultsHeldBackVia: Seq[String] = Seq()

    /** The first parameter from which every later one has a default in the source; set with [[defaultsHeldBackBy]]. */
    var defaultsOmittableFrom: Int = Int.MaxValue

    /** Its defaults are held back and not typed yet, so a call above it cannot omit them. */
    def defaultsPending: Boolean = defaultsHeldBackBy != null && argumentsWithDefaults.forall(_.defaultValue.isEmpty)

    def argumentsWithDefaults: Array[MethodArgument] =
      if (argsWithDefaults_ != null) argsWithDefaults_
      else arguments.zipWithIndex.map { case (tp, i) => MethodArgument(s"arg$i", tp, None) }

    /** Minimum required arguments (those without default values) */
    def minArguments: Int = {
      val args = argumentsWithDefaults
      args.count(_.defaultValue.isEmpty)
    }
  }

  /**
   * @author Kota Mizushima
   */
  class Continue(location: Location, val label: String = null) extends TypedAST.ActionStatement(location) {
    def this() = {
      this(null)
    }
  }

  /**
   * @author Kota Mizushima
   */
  class DoubleValue(location: Location, val value: Double) extends Term(location) {
    def this(value: Double) = {
      this(null, value)
    }

    def `type`: TypedAST.Type = BasicType.DOUBLE
  }

  /**
   * @author Kota Mizushima
   */
  object Term {
    def defaultValue(`type`: TypedAST.Type): TypedAST.Term = {
      if (`type` eq BasicType.CHAR) return new TypedAST.CharacterValue(0.asInstanceOf[Char])
      if (`type` eq BasicType.BYTE) return new TypedAST.ByteValue(0.asInstanceOf[Byte])
      if (`type` eq BasicType.SHORT) return new TypedAST.ShortValue(0.asInstanceOf[Short])
      if (`type` eq BasicType.INT) return new TypedAST.IntValue(0)
      if (`type` eq BasicType.LONG) return new TypedAST.LongValue(0)
      if (`type` eq BasicType.FLOAT) return new TypedAST.FloatValue(0.0f)
      if (`type` eq BasicType.DOUBLE) return new TypedAST.DoubleValue(0.0)
      if (`type` eq BasicType.BOOLEAN) return new TypedAST.BoolValue(false)
      if (`type`.isObjectType) return new TypedAST.NullValue
      null
    }
  }

  abstract class Term(val location: Location) extends Node {
    def `type`: TypedAST.Type

    def isBasicType: Boolean = `type`.isBasicType

    def isArrayType: Boolean = `type`.isArrayType

    def isClassType: Boolean = `type`.isClassType

    def isNullType: Boolean = `type`.isNullType

    def isReferenceType: Boolean = `type`.isObjectType
  }

  class ExpressionActionStatement(location: Location, val term: TypedAST.Term) extends ActionStatement(location) {
    def this(term: TypedAST.Term) = {
      this(null, term)
    }
  }

  /**
   * `result = <default>` that a `select` emits only for the JVM verifier: every path that
   * reaches the result assigns it again (#3539), so W0015 does not count it as a null.
   */
  class VerifierResultInit(term: TypedAST.Term) extends ExpressionActionStatement(null, term)

  class StatementTerm(location: Location, val statement: TypedAST.ActionStatement, val termType: TypedAST.Type) extends Term(location) {
    def this(statement: TypedAST.ActionStatement, termType: TypedAST.Type) = {
      this(null, statement, termType)
    }

    def `type`: TypedAST.Type = termType
  }

  /**
   * SynchronizedTerm - synchronized block that returns a value
   */
  class SynchronizedTerm(location: Location, val lock: TypedAST.Term, val body: TypedAST.Term) extends Term(location) {
    def `type`: TypedAST.Type = body.`type`
  }

  /**
   * @author Kota Mizushima
   */
  class FieldDefinition(val location: Location, val modifier: Int, val affiliation: TypedAST.ClassType, val name: String, val `type`: TypedAST.Type)
    extends Node with FieldRef {
    /** A top-level `val`: its field is not JVM-final (it is written once from `start`), yet the
      * language still forbids reassigning it (E0036). */
    var readOnly: Boolean = false
    /** A top-level `val` whose initializer is a literal: the class file records it as the field's
      * constant, so a read before the script's own code ran (another file is the entry point)
      * still gives the value, not 0 (#2811). An `Integer`, `Long`, `Double`, `Float` or `String`. */
    var constantValue: AnyRef = null
  }

  /**
   * @author Kota Mizushima
   */
  class RefField(location: Location, val target: TypedAST.Term, val field: TypedAST.FieldRef)  extends Term(location) {
    def this(target: TypedAST.Term, field: TypedAST.FieldRef) = {
      this(null, target, field)
    }

    def `type`: TypedAST.Type = field.`type`
  }

  /**
   * Safe field access: target?.field
   * Returns null if target is null, otherwise accesses the field
   */
  class SafeFieldAccess(location: Location, val target: TypedAST.Term, val field: TypedAST.FieldRef) extends Term(location) {
    def this(target: TypedAST.Term, field: TypedAST.FieldRef) = {
      this(null, target, field)
    }

    /** Result type is nullable because it can be null when target is null */
    def `type`: TypedAST.Type = NullableType.of(field.`type`)
  }

  class SetField(location: Location, val target: TypedAST.Term, val field: TypedAST.FieldRef, val value: TypedAST.Term) extends Term(location) {
    def this(target: TypedAST.Term, field: TypedAST.FieldRef, value: TypedAST.Term) = {
      this(null, target, field, value)
    }

    def `type`: TypedAST.Type = field.`type`
  }

  class FloatValue (location: Location, val value: Float)  extends Term(location) {
    def this(value: Float) = {
      this(null, value)
    }

    def `type`: TypedAST.Type = BasicType.FLOAT
  }

  class IfStatement(location: Location, val condition: TypedAST.Term, val thenStatement: TypedAST.ActionStatement, val elseStatement: TypedAST.ActionStatement)
    extends ActionStatement(location) {

    def this(condition: TypedAST.Term, thenStatement: TypedAST.ActionStatement, elseStatement: TypedAST.ActionStatement) = {
      this(null, condition, thenStatement, elseStatement)
    }

    def getCondition: TypedAST.Term = condition

    def getThenStatement: TypedAST.ActionStatement = thenStatement

    def getElseStatement: TypedAST.ActionStatement = elseStatement
  }

  class InstanceOf(location: Location, val target: TypedAST.Term, val checked: TypedAST.Type)  extends Term(location) {
    def this(target: TypedAST.Term, checked: TypedAST.Type) = {
      this(null, target, checked)
    }

    def `type`: TypedAST.Type = BasicType.BOOLEAN
  }

  class IntValue(location: Location, val value: Int, val hexEndsInB: Boolean = false)  extends Term(location) {
    def this(value: Int) = {
      this(null, value)
    }

    def `type`: TypedAST.Type =  BasicType.INT
  }

  class ListLiteral(location: Location, val elements: Array[TypedAST.Term], val `type`: TypedAST.Type)  extends Term(location) {
    def this(elements: Array[TypedAST.Term], `type`: TypedAST.Type) = {
      this(null, elements, `type`)
    }

    def getElements: Array[TypedAST.Term] = elements
  }

  class MapLiteral(location: Location, val keys: Array[TypedAST.Term], val values: Array[TypedAST.Term], val `type`: TypedAST.Type) extends Term(location) {
    def this(keys: Array[TypedAST.Term], values: Array[TypedAST.Term], `type`: TypedAST.Type) = {
      this(null, keys, values, `type`)
    }
  }

  class RefLocal(location: Location, val frame: Int, index0: Int, val `type`: TypedAST.Type)  extends Term(location) {
    private var slot: Int = index0
    def index: Int = slot
    /** Moves this read to another local slot; see `MutualRecursionOptimization` (#2800). */
    private[compiler] def relocate(newIndex: Int): Unit = slot = newIndex
    /** The local is immutable and its boxed value is never null (#3610); read by W0015. */
    var knownNonNull: Boolean = false
    /** The local holds a collection Onion made, so its element type can be trusted (RFC #3612). */
    var elementsNonNull: Boolean = false

    def this(bind: ClosureLocalBinding) = {
      this(null, bind.frameIndex, bind.index, bind.tp)
    }

    def this(frame: Int, index: Int, `type`: TypedAST.Type) = {
      this(null, frame, index, `type`)
    }
  }

  /** The compiler temporary an if/select/try expression yields; never a user variable. */
  class ResultRefLocal(bind: ClosureLocalBinding) extends RefLocal(bind)

  class SetLocal(location: Location, val frame: Int, index0: Int, val `type`: TypedAST.Type, val value: TypedAST.Term) extends Term(location) {
    private var slot: Int = index0
    def index: Int = slot
    /** Moves this store to another local slot; see `MutualRecursionOptimization` (#2800). */
    private[compiler] def relocate(newIndex: Int): Unit = slot = newIndex

    def this(bind: ClosureLocalBinding, value: TypedAST.Term) = {
      this(null, bind.frameIndex, bind.index, bind.tp, value)
    }

    def this(frame: Int, index: Int, `type`: TypedAST.Type, value: TypedAST.Term) = {
      this(null, frame, index, `type`, value)
    }
  }

  /**
   * @author Kota Mizushima
   */
  class NewClosure(location: Location, val `type`: TypedAST.ClassType, val method: TypedAST.Method, val block: TypedAST.ActionStatement) extends Term(location) {
    var frame: LocalFrame = _
    /** As MethodDefinition.mayContainTry, for the closure's own body. */
    var mayContainTry: Boolean = true
    /** The body's only value is `null`, so its result type was widened to Object (#3018). */
    var producesOnlyNull: Boolean = false

    def this(`type`: TypedAST.ClassType, method: TypedAST.Method, block: TypedAST.ActionStatement) = {
      this(null, `type`, method, block)
    }

    def modifier: Int = method.modifier

    def classType: TypedAST.ClassType = `type`

    def name: String = method.name

    def arguments: Array[TypedAST.Type] = method.arguments

    def returnType: TypedAST.Type =  method.returnType
  }

  /**
   * @author Kota Mizushima
   */
  class LongValue (location: Location, val value: Long) extends Term(location) {
    def this(value: Long) = {
      this(null, value)
    }

    def `type`: TypedAST.Type = BasicType.LONG
  }

  /**
   * @author Kota Mizushima
   */
  class ConditionalLoop(location: Location, val condition: TypedAST.Term, val stmt: TypedAST.ActionStatement, val isPostTest: Boolean = false, val label: String = null, val update: TypedAST.ActionStatement = null) extends ActionStatement(location) {
    def this(condition: TypedAST.Term, stmt: TypedAST.ActionStatement) = {
      this(null, condition, stmt)
    }
  }

  /**
   * @author Kota Mizushima
   */
  class Member(modifier: Int, classType: TypedAST.Type) extends Node {
    def getClassType: TypedAST.Type = classType

    def getModifier: Int = modifier
  }

  /**
   * @author Kota Mizushima
   */
  class MethodDefinition(
    val location: Location,
    val modifier: Int,
    val classType: TypedAST.ClassType,
    val name: String,
    val arguments: Array[TypedAST.Type],
    val returnType: TypedAST.Type,
    var block: TypedAST.StatementBlock,
    override val typeParameters: Array[TypedAST.TypeParameter] = Array(),
    val throwsTypes: Array[TypedAST.ClassType] = Array(),
    private val vararg: Boolean = false,
    val annotations: scala.collection.immutable.Set[String] = scala.collection.immutable.Set.empty
  ) extends Node with Method {
    /**
     * Whether the body may contain a `try` (a closure body inside it does not count: it is
     * compiled as its own method). Left `true` when unknown; the type checker clears it for
     * bodies it typed without creating one, and codegen then skips its per-operand `try`
     * detection (see backend/asm/MethodScans.on).
     */
    var mayContainTry: Boolean = true
    /**
     * The typed `requires` and `ensures` clauses (RFC #2557), in source order. Empty unless
     * `--contracts` is on. In an `ensures`, `old(e)` is typed as `e` itself and `result` is a
     * local: these terms are for checking, not yet for code generation.
     */
    var preconditions: Seq[Term] = Nil
    var postconditions: Seq[Term] = Nil
    /** Whether an `ensures` clause is exactly `result`: the method asserts it returns true (a closed predicate). */
    var assertsResult: Boolean = false
    /** The clauses as text, for the `.class` file (RFC #2557): only the ones that read back as the same clause. */
    var contractRequiresText: Seq[String] = Nil
    var contractEnsuresText: Seq[String] = Nil
    private var closure: Boolean = false
    private var frame: LocalFrame = _
    private var argsWithDefaults_ : Array[MethodArgument] = null

    // TCO: Tail Call Optimization metadata
    private var tcoLoopVars: Option[Seq[(Int, Type)]] = None  // (loopVarIndex, paramType)

    def affiliation: TypedAST.ClassType = classType

    override def isVararg: Boolean = vararg

    def getBlock: TypedAST.StatementBlock = block

    def setBlock(block: TypedAST.StatementBlock): Unit =  this.block = block

    def setClosure(closure: Boolean): Unit =  this.closure = closure

    def hasClosure: Boolean = closure

    def setFrame(frame: LocalFrame): Unit =  this.frame = frame

    def getFrame: LocalFrame = frame

    /** Set the arguments with default values */
    def setArgumentsWithDefaults(args: Array[MethodArgument]): Unit = argsWithDefaults_ = args

    /** The top-level `val`/`var`s that keep this method's defaults in source order (#2653), or null. */
    var defaultsHeldBackBy: Seq[String] = null

    /** The held-back functions between this method and [[defaultsHeldBackBy]], in declaration order to follow. */
    var defaultsHeldBackVia: Seq[String] = Seq()

    /** The first parameter from which every later one has a default in the source; set with [[defaultsHeldBackBy]]. */
    var defaultsOmittableFrom: Int = Int.MaxValue

    /** Its defaults are held back and not typed yet, so a call above it cannot omit them. */
    def defaultsPending: Boolean = defaultsHeldBackBy != null && argumentsWithDefaults.forall(_.defaultValue.isEmpty)

    /** Get arguments with names and optional default values */
    override def argumentsWithDefaults: Array[MethodArgument] =
      if (argsWithDefaults_ != null) argsWithDefaults_
      else super.argumentsWithDefaults

    // TCO: Tail Call Optimization metadata accessors
    def setTcoLoopVars(loopVars: Seq[(Int, Type)]): Unit =
      tcoLoopVars = Some(loopVars)

    def getTcoLoopVars: Option[Seq[(Int, Type)]] = tcoLoopVars

    def hasTcoLoopVars: Boolean = tcoLoopVars.isDefined

  }

  /**
   * An extension method definition.
   *
   * Extension methods are methods added to existing types without modifying them.
   * They are compiled as static methods with the receiver as the first parameter.
   *
   * {{{
   * extension String {
   *   def reversed(): String { ... }
   * }
   * // Compiled as: ExtensionString.reversed(String receiver): String
   * }}}
   *
   * @param location Source location
   * @param modifier Access modifiers
   * @param receiverType The type being extended
   * @param name Method name
   * @param arguments Method parameters (excluding implicit receiver)
   * @param returnType Return type
   * @param block Method body
   */
  class ExtensionMethodDefinition(
    val location: Location,
    val modifier: Int,
    val receiverType: TypedAST.Type,
    val containerClass: TypedAST.ClassType,
    val name: String,
    val arguments: Array[TypedAST.Type],
    val returnType: TypedAST.Type,
    var block: TypedAST.StatementBlock,
    override val typeParameters: Array[TypedAST.TypeParameter] = Array()
  ) extends Node with Method {
    private var frame: LocalFrame = _

    /** The extension method is registered under a generated container class */
    def affiliation: TypedAST.ClassType = containerClass

    def getBlock: TypedAST.StatementBlock = block

    def setBlock(block: TypedAST.StatementBlock): Unit = this.block = block

    def setFrame(frame: LocalFrame): Unit = this.frame = frame

    def getFrame: LocalFrame = frame

    /** Extension methods are always static at the bytecode level */
    def isStatic: Boolean = true
  }

  /**
   * @author Kota Mizushima
   */
  class NewObject(location: Location, val constructor: TypedAST.ConstructorRef, val parameters: Array[TypedAST.Term]) extends Term(location) {
    def this(constructor: TypedAST.ConstructorRef, parameters: Array[TypedAST.Term]) = {
      this(null, constructor, parameters)
    }

    def `type`: TypedAST.Type = constructor.affiliation
  }

  class NewArray(location: Location, val arrayType: TypedAST.ArrayType, val parameters: Array[TypedAST.Term]) extends Term(location) {
    def this(arrayType: TypedAST.ArrayType, parameters: Array[TypedAST.Term]) = {
      this(null, arrayType, parameters)
    }

    def `type`: TypedAST.Type = arrayType
  }

  class NewArrayWithValues(location: Location, val arrayType: TypedAST.ArrayType, val values: Array[TypedAST.Term]) extends Term(location) {
    def this(arrayType: TypedAST.ArrayType, values: Array[TypedAST.Term]) = {
      this(null, arrayType, values)
    }

    def `type`: TypedAST.Type = arrayType
  }

  class NOP(location: Location) extends ActionStatement(location) {
    def this() = {
      this(null)
    }
  }

  /**
   * @author Kota Mizushima
   */
  class NullValue(location: Location) extends Term(location) {
    def this() = {
      this(null)
    }

    def `type`: TypedAST.Type = NullType.NULL
  }

  /**
   * @author Kota Mizushima
   */
  class Return(location: Location, val term: TypedAST.Term) extends ActionStatement(location) {
    def this(term: TypedAST.Term) = {
      this(null, term)
    }
  }

  /**
   * @author Kota Mizushima
   */
  class ShortValue(location: Location, val value: Short) extends Term(location) {
    def this(value: Short) = {
      this(null, value)
    }

    def `type`: TypedAST.Type = BasicType.SHORT
  }

  abstract class ActionStatement(val location: Location)

  /** `Type::class`: loads the class object of `target` (one LDC); its type is `Class[target]`. */
  class ClassLiteral(location: Location, val target: TypedAST.ClassType, val `type`: TypedAST.Type) extends Term(location)

  class RefStaticField(location: Location, val target: TypedAST.ClassType, val field: TypedAST.FieldRef)  extends Term(location) {

    def this(target: TypedAST.ClassType, field: TypedAST.FieldRef) = {
      this(null, target, field)
    }

    def `type`: TypedAST.Type = field.`type`
  }

  /**
   * @author Kota Mizushima
   */
  class SetStaticField(location: Location, val target: TypedAST.ObjectType, val field: TypedAST.FieldRef, val value: TypedAST.Term) extends Term(location) {
    def this(target: TypedAST.ObjectType, field: TypedAST.FieldRef, value: TypedAST.Term) = {
      this(null, target, field, value)
    }

    def `type`: TypedAST.Type = field.`type`
  }

  /**
   * @author Kota Mizushima
   */
  class StringValue(location: Location, val value: String, val `type`: TypedAST.Type) extends Term(location) {
    def this(value: String, `type`: TypedAST.Type) = {
      this(null, value, `type`)
    }
  }

  class Super(val classType: TypedAST.ClassType, val arguments: Array[TypedAST.Type], val terms: Array[TypedAST.Term], val selfDelegation: Boolean = false) extends Node

  class Synchronized(location: Location, val term: TypedAST.Term, val statement: TypedAST.ActionStatement)  extends ActionStatement(location) {
    def this(term: TypedAST.Term, statement: TypedAST.ActionStatement) = {
      this(null, term, statement)
    }
  }

  class OuterThis(location: Location, val `type`: TypedAST.ClassType)  extends Term(location) {
    def this(classType: TypedAST.ClassType) = {
      this(null, classType)
    }
  }

  class This(location: Location, val `type`: TypedAST.ClassType) extends Term(location) {
    def this(classType: TypedAST.ClassType) = {
      this(null, classType)
    }
  }

  /**
   * An omitted argument whose parameter declares a default. The default is not spliced
   * into the call: it runs in `method`, a synthesized method of the callee's class that
   * takes the parameters before it, so it sees the callee's `this`, its private members
   * and those earlier parameters (#2358, #2375). Code generation turns it into a call of
   * `method` with the receiver and the values already computed for the earlier slots;
   * it only ever appears as an element of a call's or constructor's argument array.
   */
  class DefaultArgument(location: Location, val `type`: TypedAST.Type, val method: TypedAST.Method, val index: Int)
    extends Term(location) {
    /** The call computing this default, given the receiver (null for a static default method) and the earlier arguments. */
    def invocation(receiver: TypedAST.Term, earlier: Array[TypedAST.Term]): TypedAST.Term =
      if (receiver == null) new CallStatic(location, method.affiliation, method, earlier)
      else new Call(location, receiver, method, earlier)
  }

  class Throw(location: Location, val term: TypedAST.Term)  extends ActionStatement(location) {
    def this(term: TypedAST.Term) = {
      this(null, term)
    }
  }

  class Try(
    location: Location,
    var resources: Array[(ClosureLocalBinding, Term)],
    var tryStatement: TypedAST.ActionStatement,
    var catchTypes: Array[ClosureLocalBinding],
    var catchStatements: Array[TypedAST.ActionStatement],
    var finallyStatement: TypedAST.ActionStatement = null
  ) extends ActionStatement(location) {
    def this(tryStatement: TypedAST.ActionStatement, catchTypes: Array[ClosureLocalBinding], catchStatements: Array[TypedAST.ActionStatement]) = {
      this(null, Array(), tryStatement, catchTypes, catchStatements, null)
    }

    def this(tryStatement: TypedAST.ActionStatement, catchTypes: Array[ClosureLocalBinding], catchStatements: Array[TypedAST.ActionStatement], finallyStatement: TypedAST.ActionStatement) = {
      this(null, Array(), tryStatement, catchTypes, catchStatements, finallyStatement)
    }

    def this(resources: Array[(ClosureLocalBinding, Term)], tryStatement: TypedAST.ActionStatement, catchTypes: Array[ClosureLocalBinding], catchStatements: Array[TypedAST.ActionStatement], finallyStatement: TypedAST.ActionStatement) = {
      this(null, resources, tryStatement, catchTypes, catchStatements, finallyStatement)
    }
  }

  object UnaryTerm {

    /** Unary operator kinds */
    enum Kind:
      case PLUS, MINUS, NOT, BIT_NOT

  }

  class UnaryTerm(location: Location, val kind: UnaryTerm.Kind, val `type`: TypedAST.Type, val operand: TypedAST.Term)  extends Term(location) {
    def this(kind: UnaryTerm.Kind, `type`: TypedAST.Type, operand: TypedAST.Term) = {
      this(null, kind, `type`, operand)
    }
  }

  /**
   * Nullability of a type parameter / type variable.
   * - NonNull: declared with an explicit non-null bound ([T extends B]);
   *   nullable type arguments are rejected and T values can be dereferenced
   * - Nullable: bare [T] (or [T extends B?]); accepts nullable type
   *   arguments, so T values may be null and must be checked before deref
   * - Platform: from Java class files / reflection; nullability unknown,
   *   treated permissively in both directions (Kotlin's platform types)
   */
  enum Nullability {
    case NonNull, Nullable, Platform
  }

  case class TypeParameter(name: String, upperBound: Option[TypedAST.Type], nullability: Nullability = Nullability.Platform, constraints: scala.collection.immutable.List[ClassType] = scala.collection.immutable.Nil)

  object AppliedClassType {
    // Process-wide, and reached from concurrent compilations (the language server, test
    // suites), so it has to be a concurrent map. It only pays off when the raw class types
    // are the same instances across compilations, which ClassTable.shared now guarantees
    // for platform and runtime classes.
    // Two levels: the raw class by identity, then the argument list. A single map keyed by
    // a (raw, list) tuple hashed the raw type's name and allocated the tuple on every
    // lookup, and this is asked for every written type annotation.
    private val cache = new java.util.concurrent.ConcurrentHashMap[TypedAST.ClassType, java.util.concurrent.ConcurrentHashMap[scala.collection.immutable.List[TypedAST.Type], AppliedClassType]]()
    // Most applied types have one argument (List[String], Function1[...]'s aside); those are
    // keyed by that argument's identity, which hashes in O(1), instead of by the list, whose
    // hash walks its elements on every lookup.
    private val cache1 = new java.util.concurrent.ConcurrentHashMap[TypedAST.ClassType, java.util.concurrent.ConcurrentHashMap[TypedAST.Type, AppliedClassType]]()

    def apply(raw: TypedAST.ClassType, typeArguments: scala.collection.immutable.List[TypedAST.Type]): AppliedClassType =
      if typeArguments.nonEmpty && typeArguments.tail.isEmpty then
        var perRaw1 = cache1.get(raw)
        if perRaw1 == null then
          perRaw1 = new java.util.concurrent.ConcurrentHashMap[TypedAST.Type, AppliedClassType]()
          val winner = cache1.putIfAbsent(raw, perRaw1)
          if winner != null then perRaw1 = winner
        val arg = typeArguments.head
        val cached1 = perRaw1.get(arg)
        if cached1 != null then return cached1
        val fresh1 = new AppliedClassType(raw, Array[TypedAST.Type](arg))
        val winner1 = perRaw1.putIfAbsent(arg, fresh1)
        return if winner1 == null then fresh1 else winner1
      var perRaw = cache.get(raw)
      if perRaw == null then
        perRaw = new java.util.concurrent.ConcurrentHashMap[scala.collection.immutable.List[TypedAST.Type], AppliedClassType]()
        val winner = cache.putIfAbsent(raw, perRaw)
        if winner != null then perRaw = winner
      val cached = perRaw.get(typeArguments)
      if cached != null then cached
      else
        val fresh = new AppliedClassType(raw, typeArguments.toArray(using typeTag))
        val winner = perRaw.putIfAbsent(typeArguments, fresh)
        if winner == null then fresh else winner
  }

  final class AppliedClassType private(val raw: TypedAST.ClassType, val typeArguments: Array[TypedAST.Type])
    extends AbstractClassType {
    def name: String = raw.name
    override def displayName: String =
      if (typeArguments.isEmpty) raw.name
      else s"${raw.name}[${typeArguments.map(_.displayName).mkString(", ")}]"
    def isInterface: Boolean = raw.isInterface
    def modifier: Int = raw.modifier

    private lazy val subst: scala.collection.immutable.Map[String, TypedAST.Type] =
      raw.typeParameters.map(_.name).zip(typeArguments).toMap

    private def substitute(tp: TypedAST.Type): TypedAST.Type = tp match
      case tv: TypedAST.TypeVariableType =>
        subst.getOrElse(tv.name, tv)
      case ap: TypedAST.AppliedClassType =>
        val newArgs = ap.typeArguments.map(substitute)
        if newArgs.sameElements(ap.typeArguments) then ap
        else TypedAST.AppliedClassType(ap.raw, newArgs.toList)
      case at: TypedAST.ArrayType =>
        val newComponent = substitute(at.component)
        if newComponent eq at.component then at
        else at.table.loadArray(newComponent, at.dimension)
      case w: TypedAST.WildcardType =>
        val newUpper = substitute(w.upperBound)
        val newLower = w.lowerBound.map(substitute)
        if ((newUpper eq w.upperBound) && newLower == w.lowerBound) then w
        else new TypedAST.WildcardType(newUpper, newLower)
      case n: TypedAST.NullableType =>
        val newInner = substitute(n.innerType)
        if newInner eq n.innerType then n
        else TypedAST.NullableType.of(newInner)
      case other =>
        other

    private def specializeClass(tp: TypedAST.ClassType): TypedAST.ClassType =
      substitute(tp).asInstanceOf[TypedAST.ClassType]

    private lazy val superClass0: TypedAST.ClassType =
      if raw.superClass == null then null else specializeClass(raw.superClass)

    private lazy val interfaces0: Seq[TypedAST.ClassType] =
      raw.interfaces.map(specializeClass)

    def superClass: TypedAST.ClassType = superClass0
    def interfaces: Seq[TypedAST.ClassType] = interfaces0
    def methods: Seq[TypedAST.Method] = raw.methods
    def methods(name: String): Array[TypedAST.Method] = raw.methods(name)
    def fields: Array[TypedAST.FieldRef] = raw.fields
    def field(name: String): TypedAST.FieldRef = raw.field(name)
    def constructors: Array[TypedAST.ConstructorRef] = raw.constructors
    override def typeParameters: Array[TypedAST.TypeParameter] = Array()
  }

  final class TypeVariableType private (
    val name: String,
    val upperBound: TypedAST.ClassType,
    val nullability: Nullability,
    widenTarget: TypeVariableType
  ) extends AbstractClassType {
    def this(name: String, upperBound: TypedAST.ClassType, nullability: Nullability = Nullability.Platform) =
      this(name, upperBound, nullability, null)

    /** True when a nullable type argument may instantiate this variable. */
    def acceptsNullable: Boolean = nullability != Nullability.NonNull

    /**
     * The non-null view of this type variable, used by smart casts: after
     * `if t != null`, a Nullable/Platform T narrows to its non-null view.
     * Identity is canonical (one instance per declaration).
     */
    lazy val nonNullView: TypeVariableType =
      if (nullability == Nullability.NonNull) this
      else new TypeVariableType(name, upperBound, Nullability.NonNull, this)

    /** Inverse of [[nonNullView]]: the declared variable this view narrows. */
    def widen: TypeVariableType = if (widenTarget == null) this else widenTarget

    /**
     * For the placeholder that stands in for a parameter while its own bound is
     * resolved (the `A` inside `[A extends Animal[A]]`), the parameter it became.
     * Set once, right after that bound is resolved; null for any other variable.
     */
    private[compiler] var resolvedParameter: TypeVariableType = null

    /** The declared parameter this variable denotes: itself, or what its placeholder became. */
    def declared: TypeVariableType = {
      val w = widen
      if (w.resolvedParameter == null) w else w.resolvedParameter.widen
    }

    /**
     * This variable with a placeholder replaced by the parameter it became,
     * keeping a non-null view non-null. A member reached through the bound of
     * `[A extends Animal[A]]` returns the placeholder; read as is, its bound is
     * the root class, so a third `me()` in `me().me().me()` was not found.
     */
    def resolvedView: TypeVariableType = {
      val w = widen
      if (w.resolvedParameter == null) this
      else if (this eq w) w.resolvedParameter
      else w.resolvedParameter.widen.nonNullView
    }

    def isInterface: Boolean = upperBound.isInterface
    def modifier: Int = upperBound.modifier
    def superClass: TypedAST.ClassType = upperBound.superClass
    def interfaces: Seq[TypedAST.ClassType] = upperBound.interfaces
    def methods: Seq[TypedAST.Method] = upperBound.methods
    def methods(name: String): Array[TypedAST.Method] = upperBound.methods(name)
    def fields: Array[TypedAST.FieldRef] = upperBound.fields
    def field(name: String): TypedAST.FieldRef = upperBound.field(name)
    def constructors: Array[TypedAST.ConstructorRef] = upperBound.constructors
    override def typeParameters: Array[TypedAST.TypeParameter] = Array()
  }

  final class WildcardType(val upperBound: TypedAST.Type, val lowerBound: Option[TypedAST.Type]) extends Type {
    def name: String =
      lowerBound match
        case Some(lb) => s"? super ${lb.name}"
        case None =>
          upperBound match
            case ct: TypedAST.ClassType if ct.name == "java.lang.Object" => "?"
            case _ => s"? extends ${upperBound.name}"

    def isArrayType: Boolean = false
    def isBasicType: Boolean = false
    def isClassType: Boolean = false
    def isNullType: Boolean = false
    def isObjectType: Boolean = false
  }

  abstract class AbstractClassType extends AbstractObjectType with ClassType {
    def findConstructor(params: Array[TypedAST.Term]): Array[TypedAST.ConstructorRef] = members.findConstructor(this, params, null)

    def findConstructor(
      params: Array[TypedAST.Term],
      prefer: TypedAST.ConstructorRef => Boolean
    ): Array[TypedAST.ConstructorRef] = members.findConstructor(this, params, prefer)

    def isClassType: Boolean = true

    def isArrayType: Boolean = false
  }

  /**
   * @author Kota Mizushima
   */
  abstract class AbstractObjectType extends ObjectType {
    def findField(name: String): TypedAST.FieldRef = members.findField(this, name)

    def findMethod(name: String, params: Array[TypedAST.Term]): Array[TypedAST.Method] = {
      members.findMethod(this, name, params)
    }

    def isBasicType: Boolean =  false

    def isNullType: Boolean =  false

    def isObjectType: Boolean =  true
  }

  /**
   * @author Kota Mizushima
   */
  class ArrayType(val component: TypedAST.Type, val dimension: Int, val table: ClassTable) extends AbstractObjectType {
    val superClass: TypedAST.ClassType        = table.loadRequired("java.lang.Object")
    val interfaces: Seq[TypedAST.ClassType] = Seq(table.loadRequired("java.io.Serializable"), table.loadRequired("java.lang.Cloneable"))
    var name: String                     = "[" * dimension + component.name

    def base: TypedAST.Type =  if (dimension == 1) component else table.loadArray(component, dimension - 1)

    def isInterface: Boolean = false

    def modifier: Int = 0

    def methods: Seq[TypedAST.Method] = superClass.methods

    def methods(name: String): Array[TypedAST.Method] =  superClass.methods(name)

    def fields: Array[TypedAST.FieldRef] = superClass.fields

    def field(name: String): TypedAST.FieldRef = superClass.field(name)

    def isArrayType: Boolean =  true

    def isClassType: Boolean =  false
  }

  object BasicType {
    final val BYTE: TypedAST.BasicType    = new TypedAST.BasicType("byte")
    final val SHORT: TypedAST.BasicType   = new TypedAST.BasicType("short")
    final val CHAR: TypedAST.BasicType    = new TypedAST.BasicType("char")
    final val INT: TypedAST.BasicType     = new TypedAST.BasicType("int")
    final val LONG: TypedAST.BasicType    = new TypedAST.BasicType("long")
    final val FLOAT: TypedAST.BasicType   = new TypedAST.BasicType("float")
    final val DOUBLE: TypedAST.BasicType  = new TypedAST.BasicType("double")
    final val BOOLEAN: TypedAST.BasicType = new TypedAST.BasicType("boolean")
    final val VOID: TypedAST.BasicType    = new TypedAST.BasicType("void")
  }

  class BasicType private(name_ : String) extends Type {
    import BasicType._
    def name: String = name_

    // `name` is the JVM primitive name (used for descriptors/codegen); the
    // display name is the capitalized Onion source form (`Int`, `Long`, ...),
    // so diagnostics and the REPL show what the user actually writes. `void`
    // stays lowercase because that is the Onion keyword.
    override def displayName: String = name_ match {
      case "byte"    => "Byte"
      case "short"   => "Short"
      case "char"    => "Char"
      case "int"     => "Int"
      case "long"    => "Long"
      case "float"   => "Float"
      case "double"  => "Double"
      case "boolean" => "Boolean"
      case other     => other
    }

    def isNumeric: Boolean = isInteger && isReal

    def isInteger: Boolean = (this eq BYTE) || (this eq SHORT) || (this eq INT) || (this eq LONG)

    def isReal: Boolean = (this eq FLOAT) || (this eq DOUBLE)

    def isBoolean: Boolean = this eq BOOLEAN

    def isArrayType: Boolean = false

    def isBasicType: Boolean = true

    def isClassType: Boolean = false

    def isNullType: Boolean =  false

    def isObjectType: Boolean = false
  }

  final val BASIC_TYPE_BYTE = BasicType.BYTE
  final val BASIC_TYPE_SHORT = BasicType.SHORT
  final val BASIC_TYPE_CHAR = BasicType.CHAR
  final val BASIC_TYPE_INT = BasicType.INT
  final val BASIC_TYPE_LONG = BasicType.LONG
  final val BASIC_TYPE_FLOAT = BasicType.FLOAT
  final val BASIC_TYPE_DOUBLE = BasicType.DOUBLE
  final val BASIC_TYPE_BOOLEAN = BasicType.BOOLEAN
  final val BASIC_TYPE_VOID = BasicType.VOID

  abstract sealed trait ClassType extends ObjectType {
    def constructors: Array[TypedAST.ConstructorRef]

    def findConstructor(params: Array[TypedAST.Term]): Array[TypedAST.ConstructorRef]

    /** As [[findConstructor]], but when two or more constructors match, keeps only those
      * `prefer` accepts before picking the most specific one; when it accepts none, all
      * matches are kept. */
    def findConstructor(
      params: Array[TypedAST.Term],
      prefer: TypedAST.ConstructorRef => Boolean
    ): Array[TypedAST.ConstructorRef]

    def typeParameters: Array[TypedAST.TypeParameter] = Array()

    /** Binary names (`onion.Result$Ok`) of the classes a Java `sealed` class or interface
      * `permits` -- its PermittedSubclasses attribute. Empty for a class that is not a
      * sealed Java class; an Onion `sealed` hierarchy is ClassDefinition.sealedSubtypes. */
    def javaPermittedSubclassNames: Seq[String] = Nil

    /** Binary names of the member classes this (Java) class declares, e.g. `onion.Result$Ok`
      * for `onion.Result`. Only used to suggest a spelling for an unknown nested name. */
    def memberClassNames: Seq[String] = Nil
  }

  trait ConstructorRef extends MemberRef {
    def affiliation: TypedAST.ClassType

    def getArgs: Array[TypedAST.Type]

    def typeParameters: Array[TypedAST.TypeParameter] = Array()

    /** Declared `xs: T...` (Onion) or `T...` (Java): trailing arguments may be spread (#2839). */
    def isVararg: Boolean = false
  }

  /**
   * @author Kota Mizushima
   */
  trait FieldRef extends MemberRef {
    def modifier: Int

    def affiliation: TypedAST.ClassType

    def `type`: TypedAST.Type
  }

  trait MemberRef extends Named {
    def modifier: Int

    def affiliation: TypedAST.ClassType

    def name: String
  }

  /**
   * @author Kota Mizushima
   */
  /**
   * Represents a method argument with optional default value.
   */
  case class MethodArgument(name: String, argType: Type, defaultValue: Option[Term] = None)

  trait Method extends MemberRef {
    def affiliation: TypedAST.ClassType

    /** Whether this method is declared in a Java class (loaded from a class file or via
     *  reflection), as opposed to an Onion-declared method. A Java method's parameter
     *  nullness is unknown (the "platform type" dilemma, #132), so callers that rely on
     *  this to decide whether a diagnostic applies should treat it the same way as a
     *  Java type variable's `Nullability.Platform`. */
    def isJavaOrigin: Boolean = false

    def arguments: Array[TypedAST.Type]

    /** Parameter count without requiring callers to request a defensive array copy. */
    def argumentCount: Int = arguments.length

    /** Read one parameter type without exposing an implementation's stored array. */
    def argumentTypeAt(index: Int): TypedAST.Type = arguments(index)

    def returnType: TypedAST.Type

    /**
     * Effects per the out-of-band effect table (issue #356); `None` when the table has
     * no entry — an Onion-defined method whose effects are inferred from its body, or a
     * Java method the table cannot vouch for. This is the BUILT-IN table only; a
     * compilation's library tables (`META-INF/onion/effect-table.txt` in classpath jars)
     * are consulted by [[onion.compiler.effects.EffectInference]] through the
     * compilation's own `EffectTable.Table`.
     */
    def tableEffects: Option[scala.collection.immutable.Set[onion.compiler.effects.Effect]] =
      onion.compiler.effects.EffectTable.lookup(affiliation.name, name)

    /**
     * The conservative per-method verdict: the table's effects, else not-known-pure.
     * Body-based inference for Onion-defined methods lives in
     * [[onion.compiler.effects.EffectInference]], not here.
     */
    def effects: scala.collection.immutable.Set[onion.compiler.effects.Effect] =
      tableEffects.getOrElse(scala.collection.immutable.Set(onion.compiler.effects.Effect.Unknown))

    def typeParameters: Array[TypedAST.TypeParameter] = Array()

    /** Whether this method accepts variable-length arguments (last parameter is vararg) */
    def isVararg: Boolean = false

    private lazy val defaultArgumentsWithDefaults: Array[MethodArgument] = {
      val args = arguments
      val result = new Array[MethodArgument](args.length)
      var i = 0
      while (i < args.length) {
        result(i) = MethodArgument(s"arg$i", args(i), None)
        i += 1
      }
      result
    }

    /** Arguments with names and optional default values. Override in subclasses that support defaults. */
    def argumentsWithDefaults: Array[MethodArgument] = defaultArgumentsWithDefaults

    /** Minimum number of required arguments (without defaults) */
    def minArguments: Int = {
      val args = argumentsWithDefaults
      var count = 0
      var i = 0
      while (i < args.length) {
        if (args(i).defaultValue.isEmpty) count += 1
        i += 1
      }
      count
    }
  }

  private lazy val members =
    Class.forName("onion.compiler.typed.MemberLookup").getConstructor().newInstance().asInstanceOf[MemberLookup]

  class MethodComparator extends Comparator[TypedAST.Method] {
    def compare(m1: TypedAST.Method, m2: TypedAST.Method): Int = members.compareMethods(m1, m2)
  }

  object NullType {
    val NULL: TypedAST.NullType = new TypedAST.NullType("null")
  }

  class NullType (val name: String) extends Type {
    def isArrayType: Boolean = false

    def isBasicType: Boolean = false

    def isClassType: Boolean = false

    def isNullType: Boolean = true

    def isObjectType: Boolean = false
  }

  object BottomType {
    val BOTTOM: TypedAST.BottomType = new TypedAST.BottomType("Nothing")
  }

  class BottomType(val name: String) extends Type {
    def isArrayType: Boolean = false

    def isBasicType: Boolean = false

    def isClassType: Boolean = false

    def isNullType: Boolean = false

    override def isBottomType: Boolean = true

    def isObjectType: Boolean = false
  }

  /**
   * Nullable type: T? - allows null values
   *
   * Instances are interned via [[NullableType.of]] so that the eq-based caches
   * and comparisons used elsewhere (AppliedClassType cache, type-argument
   * comparison, unification) treat equal nullable types as identical.
   */
  object NullableType {
    private val cache = new java.util.concurrent.ConcurrentHashMap[TypedAST.Type, NullableType]()

    /**
     * Canonical constructor for nullable types.
     * - Collapses nesting: of(T?) == T?
     * - NullType and void cannot be meaningfully wrapped; returned as-is
     */
    def of(inner: TypedAST.Type): TypedAST.Type = inner match {
      case null => null
      case n: NullableType => n
      case t if t.isNullType => t
      case t if t eq BasicType.VOID => t
      case t => cache.computeIfAbsent(t, k => new NullableType(k))
    }
  }

  class NullableType private (val innerType: TypedAST.Type) extends Type {
    def name: String = s"${innerType.name}?"

    override def displayName: String = s"${innerType.displayName}?"

    def isArrayType: Boolean = false

    def isBasicType: Boolean = false

    def isClassType: Boolean = false

    def isNullType: Boolean = false

    def isObjectType: Boolean = true

    /** NullableType is always nullable */
    override def isNullable: Boolean = true

    /** Unwrap to get the inner type */
    def unwrap: TypedAST.Type = innerType
  }

  /**
   * @author Kota Mizushima
   */
  sealed trait ObjectType extends Type {
    /**
     * The backend's ASM `Type` for this type, once computed (typed `AnyRef` so the AST does not
     * depend on ASM). A benign race: every writer stores an equal value.
     */
    @volatile var asmTypeCache: AnyRef = null

    def isInterface: Boolean

    def modifier: Int

    def superClass: TypedAST.ClassType

    def interfaces: Seq[TypedAST.ClassType]

    def methods: Seq[TypedAST.Method]

    def methods(name: String): Array[TypedAST.Method]

    def fields: Array[TypedAST.FieldRef]

    def field(name: String): TypedAST.FieldRef

    def findMethod(name: String, params: Array[TypedAST.Term]): Array[TypedAST.Method]
  }

  /**
   * @author Kota Mizushima
   */
  abstract sealed class Type {
    def name: String

    /** Display name for error messages (may include type arguments) */
    def displayName: String = name

    def isBasicType: Boolean

    def isClassType: Boolean

    def isNullType: Boolean

    def isArrayType: Boolean

    def isBottomType: Boolean = false

    def isObjectType: Boolean

    /** Whether this type is nullable (T?) */
    def isNullable: Boolean = false
  }

  /** Scala callers and older Onion call sites enter through this bridge. */
  object TypeRules {
    private val checks =
      Class.forName("onion.compiler.typed.TypeRules").getConstructor().newInstance().asInstanceOf[TypeChecks]
    def emptyCollectionLiteralAccepts(expected: TypedAST.Type, arg: TypedAST.Term): Boolean =
      checks.emptyCollectionLiteralAccepts(expected, arg)
    def isSuperType(left: TypedAST.Type, right: TypedAST.Type): Boolean =
      checks.isSuperType(left, right)
    def isAssignable(left: TypedAST.Type, right: TypedAST.Type): Boolean =
      checks.isAssignable(left, right)
    def superWildcardAccepts(actualArg: TypedAST.Type, lower: TypedAST.Type): Boolean =
      checks.superWildcardAccepts(actualArg, lower)
    def isSuperTypeByIdentity(left: TypedAST.Type, right: TypedAST.Type): Boolean =
      checks.isSuperTypeByIdentity(left, right)
    def isSuperTypeForSpecificity(left: TypedAST.Type, right: TypedAST.Type): Boolean =
      checks.isSuperTypeForSpecificity(left, right)
    def isAllSuperType(arg1: Array[TypedAST.Type], arg2: Array[TypedAST.Type]): Boolean =
      checks.isAllSuperType(arg1, arg2)
  }
  class TypeRules
}

trait TypeChecks {
  def emptyCollectionLiteralAccepts(expected: TypedAST.Type, arg: TypedAST.Term): Boolean
  def isSuperType(left: TypedAST.Type, right: TypedAST.Type): Boolean
  def isAssignable(left: TypedAST.Type, right: TypedAST.Type): Boolean
  def superWildcardAccepts(actualArg: TypedAST.Type, lower: TypedAST.Type): Boolean
  def isSuperTypeByIdentity(left: TypedAST.Type, right: TypedAST.Type): Boolean
  def isSuperTypeForSpecificity(left: TypedAST.Type, right: TypedAST.Type): Boolean
  def isAllSuperType(arg1: Array[TypedAST.Type], arg2: Array[TypedAST.Type]): Boolean
}

trait MemberLookup {
  def compareMethods(left: TypedAST.Method, right: TypedAST.Method): Int
  def findField(target: TypedAST.ObjectType, name: String): TypedAST.FieldRef
  def findConstructor(target: TypedAST.ClassType, params: Array[TypedAST.Term], prefer: TypedAST.ConstructorRef => Boolean): Array[TypedAST.ConstructorRef]
  def findMethod(target: TypedAST.ObjectType, name: String, params: Array[TypedAST.Term]): Array[TypedAST.Method]
}
