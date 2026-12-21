package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

/**
 * `xs[i]`, `xs?[i]`, `new T[n]` and `new T[] { ... }` as the compiler calls the version written in
 * Onion (`src/main/onion-late/onion/compiler/typing/OnionConstructionTyping.on`).
 * [[ConstructionTyping]] delegates here and keeps its Scala bodies as the stand-in
 * (`-Donion.construction=scala`). A result of null means the expression failed (its error reported).
 */
trait Constructions {
  def typeIndexing(node: AST.Indexing, context: LocalContext): Term
  def typeSafeIndexing(node: AST.SafeIndexing, context: LocalContext): Term
  def typeNewArray(node: AST.NewArray, context: LocalContext): Term
  def typeNewArrayWithValues(node: AST.NewArrayWithValues, context: LocalContext): Term

  // The constructor-resolution helpers `new C(...)` uses.
  /** null when no varargs constructor fits; [[ConstructionHost.reported]] when an error was reported; else the term. */
  def varargConstruction(node: AST.NewObject, typeRef: ClassType, parameters: Array[Term]): AnyRef
  def constructorAccessible(node: AST.NewObject, ctor: ConstructorRef): Boolean
  def nullIntoPrimitiveTypeArgument(args: Array[AST.Node], params: Array[Term], declared: Array[Type], formals: Array[Type]): Boolean
  def warnNullArguments(ctor: ConstructorRef, args: Array[AST.Node], params: Array[Term], formals: Array[Type]): Unit
  def formalAccepts(formal: Type, actual: Term): Boolean
  def findConstructorWithBoxing(typeRef: ClassType, parameters: Array[Term]): Array[ConstructorRef]
  def primitiveIntoTypeVariable(typeRef: ClassType, formal: Type, arg: Term): Boolean
  /** null when nothing was retyped. */
  def retypeConstructorArguments(typeRef: ClassType, args: Array[AST.Expression], params: Array[Term], context: LocalContext,
                                 fits: java.util.function.BiPredicate[ConstructorRef, Array[Term]]): Array[Term]
  def isMalleableArgument(expr: AST.Expression): Boolean
}

object Constructions {
  private val chosen: Class[?] =
    if (System.getProperty("onion.construction", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionConstructionTyping")
      catch { case _: ClassNotFoundException => null }
  def create(host: ConstructionHost): Constructions =
    if (chosen == null) null
    else chosen.getConstructor(classOf[ConstructionHost]).newInstance(host).asInstanceOf[Constructions]
}

object ConstructionHost {
  /** What [[Constructions.varargConstruction]] answers when it reported an error itself. */
  val reported: AnyRef = new Object
}

/** What the Onion construction typing reaches of the typing in progress. */
final class ConstructionHost(typing: Typing, bodyContext: TypingBodyContext, body: TypingBodyPass) {
  def reported: AnyRef = ConstructionHost.reported
  def definition: ClassDefinition = bodyContext.definition
  /** `node` typed against `expected` with errors muted; null when it fails. */
  def typedQuietly(node: AST.Expression, context: LocalContext, expected: Type): Term =
    typing.withSuppressedReporting(body.typed(node, context, expected)).orNull
  def wildcardsAtBounds(formal: Type): Type = TypeCheckingHelpers.wildcardsAtBounds(formal)

  /** `c`'s parameter types with `typeRef`'s type arguments substituted (left as written where none bind). */
  def substitutedFormals(typeRef: ClassType, c: ConstructorRef): Array[Type] = {
    val classSubst = TypeSubstitution.classSubstitution(typeRef)
    c.getArgs.map(t => TypeSubstitution.substituteType(t, classSubst, scala.collection.immutable.Map.empty, defaultToBound = false))
  }
  /** Whether a constructor with defaults takes `count` positional arguments, the rest defaulted. */
  def fillsDefaults(c: ConstructorRef, count: Int): Boolean = c match {
    case cd: ConstructorDefinition =>
      cd.argumentsWithDefaults != null && count < cd.argumentsWithDefaults.length && count >= cd.minArguments
    case _ => false
  }
  def isConstructorDefinition(c: ConstructorRef): Boolean = c.isInstanceOf[ConstructorDefinition]
  def findConstructorWhere(typeRef: ClassType, params: Array[Term], fits: java.util.function.BiPredicate[ConstructorRef, Array[Term]]): Array[ConstructorRef] =
    typeRef.findConstructor(params, (c: ConstructorRef) => fits.test(c, params))
  /** `ctor` seen at `applied`'s type arguments. */
  def appliedConstructor(ctor: ConstructorRef, applied: ClassType, vararg: Boolean): ConstructorRef =
    new ConstructorRef {
      def modifier: Int = ctor.modifier
      def affiliation: ClassType = applied
      def name: String = ctor.name
      def getArgs: Array[Type] = ctor.getArgs
      override def isVararg: Boolean = vararg
    }
  def isConstructorAccessibleByNew(c: ConstructorRef): Boolean = MemberAccess.isConstructorAccessibleByNew(c, bodyContext.definition)
  def isAssignableWithBoxing(target: Type, source: Type): Boolean = TypeRelations.isAssignableWithBoxing(target, source, bodyContext.table)
  def isConstructorArgAssignable(target: Type, source: Type): Boolean = TypeRelations.isConstructorArgAssignable(target, source, bodyContext.table)
  def typeVariableSlotFits(slot: Type, arg: Term): Boolean = AssignabilitySupport.typeVariableSlotFits(slot, arg, bodyContext.table)
  def isBareNullableTypeVariable(tp: Type): Boolean = TypeRelations.isBareNullableTypeVariable(tp)
  /** The constant an Int term holds, boxed; null when it is not a constant. */
  def constantIntOf(term: Term): Integer = ConstantNarrowing.constantIntOf(term).map(Integer.valueOf).orNull
  def constantFits(bt: BasicType, value: Int): Boolean = ConstantNarrowing.fits(bt, value)
  def unboxing(term: Term, target: BasicType): Term = Boxing.unboxing(bodyContext.table, term, target)
  def adaptArgument(term: Term, formal: Type): Term = Boxing.adaptArgument(bodyContext.table, term, formal)
  def adaptArguments(terms: Array[Term], formals: Array[Type]): Array[Term] = Boxing.adaptArguments(bodyContext.table, terms, formals)
  /** The primitive a non-null box slot (`Integer` from `T := Int`) stands for; null otherwise. */
  def primitiveOfNonNullBox(slot: Type): BasicType = ArgumentHelpers.primitiveOfNonNullBox(slot).orNull
  def primitiveTypeArgumentNullHint: AnyRef = SemanticErrorReporter.PrimitiveTypeArgumentNullHint
  def warnNullToNonNullable(location: Location, typeName: String): Unit = {
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.nullToNonNullable(location, typeName)
  }

  /** `node` typed against `expected` (null for none); null when it fails, its error reported. */
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term = body.typed(node, context, expected).orNull
  /** Every node typed; null when any fails. */
  def typedTerms(nodes: Array[AST.Expression], context: LocalContext): Array[Term] = body.typedTerms(nodes, context)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def rootClass: ClassType = bodyContext.rootClass
  def types(terms: Array[Term]): Array[Type] = body.types(terms)
  /** The method a call means; null when there is none (nothing reported). */
  def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Method =
    body.tryFindMethod(node, target, name, params).toOption.orNull

  def tryUnboxToInteger(term: Term): Term = Boxing.tryUnboxToInteger(bodyContext.table, term)
  /** The primitive a box stands for; null for any other type. */
  def unboxedType(tp: Type): BasicType = Boxing.unboxedType(bodyContext.table, tp).orNull
  def isAssignable(target: Type, source: Type): Boolean = TypeRules.isAssignable(target, source)
  def isIntegerTerm(term: Term): Boolean = term.isBasicType && term.`type`.asInstanceOf[BasicType].isInteger
  def isVoidOrBoolean(tp: Type): Boolean = (tp eq BasicType.VOID) || (tp eq BasicType.BOOLEAN)
  def intType: Type = BasicType.INT
  def isNullableTypeVariable(tp: Type): Boolean = tp match {
    case tv: TypeVariableType => tv.nullability == Nullability.Nullable
    case _ => false
  }
  def withClassOnly(tp: Type, target: Type): Type = TypeSubst.withClassOnly(tp, target)
  def withCast(term: Term, target: Type): Term = TypeSubst.withCast(term, target)
  def nullableOf(tp: Type): Type = NullableType.of(tp)

  /** The declared type `node` names, read with this body's names; null when it does not resolve (reported). */
  def mapFromDeclared(node: AST.TypeNode): Type = typing.mapFromDeclared(node, bodyContext.mapper).orNull
  def loadArray(base: Type, dimension: Int): ArrayType = typing.loadArray(base, dimension)

  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def TYPE_PARAMETER_MAY_BE_NULL: SemanticError = SemanticError.TYPE_PARAMETER_MAY_BE_NULL
  def METHOD_NOT_FOUND: SemanticError = SemanticError.METHOD_NOT_FOUND
  def NULLABLE_MEMBER_ACCESS: SemanticError = SemanticError.NULLABLE_MEMBER_ACCESS
  def INVALID_METHOD_CALL_TARGET: SemanticError = SemanticError.INVALID_METHOD_CALL_TARGET
  def AMBIGUOUS_CONSTRUCTOR: SemanticError = SemanticError.AMBIGUOUS_CONSTRUCTOR
  def METHOD_NOT_ACCESSIBLE: SemanticError = SemanticError.METHOD_NOT_ACCESSIBLE
}
