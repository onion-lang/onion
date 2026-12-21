package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

/**
 * What the expression typing written in Onion reaches of the typing in progress: typing a
 * subexpression, loading a class, reporting an error.
 */
final class BodyHost(bodyContext: TypingBodyContext, body: TypingBody) {
  /** `node` typed against `expected` (null for none); null when it fails, its error reported. */
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term = body.typed(node, context, expected).orNull
  def load(name: String): ClassType = bodyContext.load(name)
  def rootClass: ClassType = bodyContext.rootClass
  def definition: ClassDefinition = bodyContext.definition
  def isMemberAccessible(member: MemberRef, context: ClassType): Boolean = MemberAccess.isMemberAccessible(member, context)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)

  def table: ClassTable = bodyContext.table
  /** The method a call means, its error reported when there is none. */
  def findMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Method =
    body.findMethod(node, target, name, params)
  /** A user-defined operator method for `symbol`; null when there is none. */
  def tryOperatorMethod(node: AST.Node, symbol: String, left: Term, right: Term): Term =
    body.operators.tryOperatorMethod(node, symbol, left, right)
  def reportNullableOperandIfPresent(node: AST.BinaryExpression, left: Term, right: Term): Boolean =
    body.operators.reportNullableOperandIfPresent(node, left, right)
  def numericAddition(node: AST.BinaryExpression, left: Term, right: Term): Term =
    body.operators.processNumericExpression(BinaryTerm.Kind.ADD, node, left, right)
  def boxing(term: Term): Term = onion.compiler.toolbox.Boxing.boxing(bodyContext.table, term)
  def unboxing(term: Term, target: BasicType): Term = onion.compiler.toolbox.Boxing.unboxing(bodyContext.table, term, target)
  /** The primitive a box stands for; null for any other type. */
  def unboxedType(tp: Type): BasicType = onion.compiler.toolbox.Boxing.unboxedType(bodyContext.table, tp).orNull
  def isVoid(tp: Type): Boolean = tp eq BasicType.VOID
  def isNumeric(bt: BasicType): Boolean =
    (bt eq BasicType.BYTE) || (bt eq BasicType.SHORT) || (bt eq BasicType.CHAR) || (bt eq BasicType.INT) ||
      (bt eq BasicType.LONG) || (bt eq BasicType.FLOAT) || (bt eq BasicType.DOUBLE)

  /** A type written in the source; null when it does not resolve (its error reported). */
  def mapFrom(node: AST.TypeNode): Type = body.owner.mapFrom(node).orNull
  def addArgument(arg: AST.Argument, context: LocalContext): Type = body.addArgument(arg, context)
  /** `body` run in a new scope of `context`. */
  def inScope(context: LocalContext, body: java.util.function.Supplier[Term]): Term = context.openScope(body.get())
  def typeBlockExpression(node: AST.BlockExpression, context: LocalContext, expected: Type): Term =
    body.controlExpressionTyping.typeBlockExpression(node, context, expected)
  def termToStatement(node: AST.Node, term: Term): ActionStatement = body.controlExpressionTyping.termToStatement(node, term)
  def assignBranch(node: AST.Node, term: Term, resultVar: ClosureLocalBinding, resultType: Type): ActionStatement =
    body.controlExpressionTyping.assignBranch(node, term, resultVar, resultType)
  def statementTerm(statement: ActionStatement, termType: Type, location: Location): Term =
    new StatementTerm(location, statement, termType)
  /** The join of branch types, checked against the expected type; null when there is none (reported). */
  def foldLubAgainst(node: AST.Node, expected: Type, types: Array[Type]): Type = {
    val control = body.controlExpressionTyping
    Option(control.foldLub(node, types)).map(control.checkErasedJoinAgainst(expected, _, types)).orNull
  }
  def bottomType: Type = BottomType.BOTTOM
  def voidType: Type = BasicType.VOID
  def catchCount(node: AST.TryExpression): Int = node.recClausesList.size()
  def catchArgument(node: AST.TryExpression, i: Int): AST.Argument = node.recClausesList.get(i).first
  def catchBody(node: AST.TryExpression, i: Int): AST.BlockExpression = node.recClausesList.get(i).second
  def checkUnreachableCatchClause(node: AST.TryExpression, catchTypes: Array[Type], valid: Array[Boolean], i: Int,
                                  argument: AST.Argument, argType: Type, catchBody: AST.BlockExpression): Unit =
    DuplicationChecks.checkUnreachableCatchClause(bodyContext, node.recClausesList, catchTypes, valid, i, argument, argType, catchBody)
  def countTry(): Unit = bodyContext.tryCount += 1
  def tryStatement(location: Location, bindings: Array[ClosureLocalBinding], inits: Array[Term], tryStatement: ActionStatement,
                   catchBindings: Array[ClosureLocalBinding], catchStatements: Array[ActionStatement], finallyStatement: ActionStatement): ActionStatement =
    new Try(location, bindings.zip(inits), tryStatement, catchBindings, catchStatements, finallyStatement)

  def NULLABLE_MEMBER_ACCESS: SemanticError = SemanticError.NULLABLE_MEMBER_ACCESS
  def boxedType(bt: BasicType): ClassType = onion.compiler.toolbox.Boxing.boxedType(bodyContext.table, bt)
  def isChar(bt: BasicType): Boolean = bt eq BasicType.CHAR
  /** The numeric primitives codegen unboxes through `java.lang.Number`, in conversion order. */
  def numericCastTypes: Array[BasicType] =
    Array(BasicType.INT, BasicType.LONG, BasicType.SHORT, BasicType.BYTE, BasicType.FLOAT, BasicType.DOUBLE)
  def boxSupertypeAccepts(ct: ClassType, boxed: ClassType): Boolean = TypeRelations.boxSupertypeAccepts(bodyContext.table, ct, boxed)
  def ownViewRejects(expected: Type, actual: Type): Boolean = TypeRelations.ownViewRejects(bodyContext.table, expected, actual)
  /** A type written in the source, read with this body's names; null when it does not resolve. */
  def mapFromBody(node: AST.TypeNode): Type = body.owner.mapFrom(node, bodyContext.mapper).orNull
  /** The item an E0000 for a cast carries: the variable cast, and whether its `?` was dropped. */
  def castSource(name: String, nullable: Boolean): AnyRef = SemanticErrorReporter.CastSource(name, nullable)
  def warnUncheckedCast(location: Location, source: String, destination: String): Unit = {
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.uncheckedCast(location, source, destination)
  }
  def asReference(term: Term): Term = onion.compiler.toolbox.Boxing.asReference(bodyContext.table, term)

  def boxForSlot(term: Term, slot: Type): Term = onion.compiler.toolbox.Boxing.boxForSlot(bodyContext.table, term, slot)
  def elvisTerm(resultType: Type, left: Term, right: Term): Term = new BinaryTerm(BinaryTerm.Kind.ELVIS, resultType, left, right)

  // Operators.
  private val numericTypes: Set[BasicType] = Set(
    BasicType.BYTE, BasicType.SHORT, BasicType.CHAR, BasicType.INT, BasicType.LONG, BasicType.FLOAT, BasicType.DOUBLE
  )
  def tryUnboxToNumeric(term: Term): Term = onion.compiler.toolbox.Boxing.tryUnboxToNumeric(bodyContext.table, term, numericTypes.contains)
  def tryUnboxToBoolean(term: Term): Term = onion.compiler.toolbox.Boxing.tryUnboxToBoolean(bodyContext.table, term)
  def tryUnboxToInteger(term: Term): Term = onion.compiler.toolbox.Boxing.tryUnboxToInteger(bodyContext.table, term)
  /** The method a call means; null when there is none (nothing reported). */
  def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Method =
    body.tryFindMethod(node, target, name, params).toOption.orNull
  def findMethods(target: ObjectType, name: String, params: Array[Term]): Array[Method] =
    MethodResolution.findMethods(target, name, params, bodyContext.table)
  def types(terms: Array[Term]): Array[Type] = body.types(terms)
  /** `left.m(right)` typed at the receiver's type arguments. */
  def operatorCall(left: Term, method: Method, params: Array[Term], targetType: ObjectType): Term = {
    val classSubst = TypeSubstitution.classSubstitution(targetType)
    val resultType = TypeSubstitution.substituteType(method.returnType, classSubst, scala.collection.immutable.Map.empty, defaultToBound = true)
    TypeSubst.withCast(new Call(left, method, params), resultType)
  }
  /** An operator defined in an `extension` block; null when there is none. */
  def tryExtensionOperatorMethod(node: AST.Node, name: String, target: Term, targetType: ObjectType, param: Term): Term =
    body.tryExtensionOperatorMethod(node, name, target, targetType, param, null).orNull
  def saveNarrowings(context: LocalContext): AnyRef = context.saveNarrowings()
  def restoreNarrowings(context: LocalContext, saved: AnyRef): Unit =
    context.restoreNarrowings(saved)
  /** The facts `condition` gives the right operand of `&&` (when true) or `||` (when false). */
  def narrowForRightOperand(condition: AST.Expression, context: LocalContext, whenTrue: Boolean): Unit = {
    val narrowing = body.extractNarrowing(condition, context)
    if (whenTrue) {
      narrowing.positive.foreach { case (name, tp) => context.addNarrowing(name, tp) }
      narrowing.mutablePositive.foreach { case (name, tp) => context.addFlowNarrowing(name, tp) }
    } else {
      narrowing.negative.foreach { case (name, tp) => context.addNarrowing(name, tp) }
      narrowing.mutableNegative.foreach { case (name, tp) => context.addFlowNarrowing(name, tp) }
    }
  }
  def binaryTerm(kind: AnyRef, tp: Type, left: Term, right: Term): Term = new BinaryTerm(kind.asInstanceOf[BinaryTerm.Kind], tp, left, right)
  def unaryTerm(kind: AnyRef, tp: Type, operand: Term): Term = new UnaryTerm(kind.asInstanceOf[UnaryTerm.Kind], tp, operand)
  def notTerm(operand: Term): Term = new UnaryTerm(UnaryTerm.Kind.NOT, BasicType.BOOLEAN, operand)
  def isNotEqual(kind: AnyRef): Boolean = kind == BinaryTerm.Kind.NOT_EQUAL
  def isUnaryMinus(kind: AnyRef): Boolean = kind == UnaryTerm.Kind.MINUS
  def isBoolean(tp: Type): Boolean = tp eq BasicType.BOOLEAN
  def isInt(tp: Type): Boolean = tp eq BasicType.INT
  def booleanType: Type = BasicType.BOOLEAN
  def intType: Type = BasicType.INT
  def longType: Type = BasicType.LONG
  def floatType: Type = BasicType.FLOAT
  def doubleType: Type = BasicType.DOUBLE
  /** `old + 1` or `old - 1` as written source, for `xs[i]++` / `xs[i]--`. */
  def updatedNode(kind: AnyRef, loc: Location, old: AST.Expression, one: AST.Expression): AST.Expression =
    if (kind == BinaryTerm.Kind.ADD) AST.Addition(loc, old, one) else AST.Subtraction(loc, old, one)
  def isReadOnly(field: FieldRef): Boolean = AssignmentTyping.isReadOnly(field)
  def setStaticField(ref: RefStaticField, value: Term): Term = new SetStaticField(ref.target, ref.field, value)

  // Assignments (OnionAssignments.on)
  def processAssignable(node: AST.Node, expected: Type, term: Term): Term = body.processAssignable(node, expected, term)
  /** No W0012 for a `null` value: the indexed form never had one. */
  def processAssignableQuietly(node: AST.Node, expected: Type, term: Term): Term =
    body.processAssignable(node, expected, term, suppressNullWarning = true)
  def iterableWidening(target: Type, actual: Type): Type =
    AssignmentTyping.iterableWideningOf(bodyContext.table, target, actual).orNull
  def widenToIterableHint(name: String, wider: Type): AnyRef = SemanticErrorReporter.WidenToIterableHint(name, wider)
  def isGenericMethod(method: Method): Boolean = method.typeParameters.nonEmpty
  /** The parameter types of `method` as `target` instantiates them (#2332). */
  def indexedSlots(target: Term, method: Method): Array[Type] = {
    val subst = TypeSubstitution.hierarchySubstitution(target.`type`, method.affiliation, TypeSubstitution.isSelfReceiver(target))
    TypeSubst.paramArgs(method, subst, scala.collection.immutable.Map.empty)
  }
  def isTypeVariable(tp: Type): Boolean = tp.isInstanceOf[TypeVariableType]
  def primitiveOfNonNullBox(tp: Type): Type = ArgumentHelpers.primitiveOfNonNullBox(tp).orNull
  def primitiveTypeArgumentNullHint: AnyRef = SemanticErrorReporter.PrimitiveTypeArgumentNullHint
  def isStaticMember(modifier: Int): Boolean = (modifier & AST.M_STATIC) != 0
  def isFinalMember(modifier: Int): Boolean = Modifier.isFinal(modifier)
  def setStaticFieldOf(owner: AnyRef, field: FieldRef, value: Term): Term =
    new SetStaticField(owner.asInstanceOf[ClassType], field, value)
  def fieldOf(owner: AnyRef, name: String): FieldRef = owner.asInstanceOf[ClassType].field(name)
  def topLevelClass: AnyRef = bodyContext.topLevelClass.orNull
  def isPrimaryParameter(name: String): Boolean = bodyContext.definition.primaryParameterNames.contains(name)
  def localNames(context: LocalContext): Array[String] = context.allNames.toArray
  def arrayBase(tp: Type): Type = tp.asInstanceOf[ArrayType].base
  def isIntegerType(tp: Type): Boolean = tp.asInstanceOf[BasicType].isInteger
  def isNullableTypeVariable(tp: Type): Boolean = tp match {
    case tv: TypeVariableType => tv.nullability == Nullability.Nullable
    case _ => false
  }
  def displayName(tp: Type): String = tp.displayName
  def isClassType(tp: Type): Boolean = tp.isInstanceOf[ClassType]
  def objectType(tp: Type): ObjectType = tp.asInstanceOf[ObjectType]
  def ensureTypeAccessible(node: AST.Node, target: ObjectType): Boolean =
    MemberAccess.ensureTypeAccessible(body.owner, node, target, bodyContext.definition)
  def findField(target: ObjectType, name: String): FieldRef = MemberAccess.findField(target, name)
  def isMemberAccessibleThrough(field: FieldRef, receiver: ObjectType): Boolean =
    MemberAccess.isMemberAccessible(field, bodyContext.definition, receiver)
  /** The field's type as `target` instantiates it, which target-types the value. */
  def fieldTypeThrough(target: Term, field: FieldRef): Type = {
    val subst = TypeSubstitution.hierarchySubstitution(target.`type`, field.affiliation, TypeSubstitution.isSelfReceiver(target))
    TypeSubstitution.substituteType(field.`type`, subst, scala.collection.immutable.Map.empty, defaultToBound = false)
  }
  def tryFindMethodOn(node: AST.Node, target: ObjectType, name: String, params: Array[Term], receiver: Type): Method =
    body.tryFindMethod(node, target, name, params, receiver) match {
      case Right(method) => method
      case Left(_) => null
    }
  /** `lhs op rhs` as written source, for `lhs op= rhs`. */
  def compoundOperation(kind: AnyRef, loc: Location, lhs: AST.Expression, rhs: AST.Expression): AST.Expression = {
    import BinaryTerm.Kind.*
    kind.asInstanceOf[BinaryTerm.Kind] match {
      case ADD => new AST.Addition(loc, lhs, rhs)
      case SUBTRACT => new AST.Subtraction(loc, lhs, rhs)
      case MULTIPLY => new AST.Multiplication(loc, lhs, rhs)
      case DIVIDE => new AST.Division(loc, lhs, rhs)
      case MOD => new AST.Modulo(loc, lhs, rhs)
      case BIT_AND => new AST.BitAnd(loc, lhs, rhs)
      case BIT_OR => new AST.BitOr(loc, lhs, rhs)
      case XOR => new AST.XOR(loc, lhs, rhs)
      case BIT_SHIFT_L2 => new AST.MathLeftShift(loc, lhs, rhs)
      case BIT_SHIFT_R2 => new AST.MathRightShift(loc, lhs, rhs)
      case BIT_SHIFT_R3 => new AST.LogicalRightShift(loc, lhs, rhs)
      case other => throw new IllegalArgumentException(s"Invalid compound assignment operator: $other")
    }
  }
  /** `(T)(operation)` when the target is a Byte, Short or Char, as Java's `op=` narrows. */
  def narrowedForCompound(loc: Location, operation: AST.Expression, target: Type): AST.Expression = {
    val kind: AST.PrimitiveTypeKind = target match {
      case BasicType.BYTE => AST.K_BYTE
      case BasicType.SHORT => AST.K_SHORT
      case BasicType.CHAR => AST.K_CHAR
      case _ => null
    }
    if (kind != null) new AST.Cast(loc, operation, new AST.TypeNode(loc, new AST.PrimitiveType(kind), false), false) else operation
  }
  // List and map literals (OnionCollectionLiterals.on)
  def listElements(node: AST.ListLiteral): Array[AST.Expression] = node.elements.toArray
  def mapKeys(node: AST.MapLiteral): Array[AST.Expression] = Array.tabulate(node.entriesList.size())(i => node.entriesList.get(i).first)
  def mapValues(node: AST.MapLiteral): Array[AST.Expression] = Array.tabulate(node.entriesList.size())(i => node.entriesList.get(i).second)
  def listOf(element: Type): Type = AppliedClassType(bodyContext.load("java.util.List"), scala.collection.immutable.List(element))
  def mapOf(key: Type, value: Type): Type =
    AppliedClassType(bodyContext.load("java.util.Map"), scala.collection.immutable.List(key, value))
  def nullableOf(tp: Type): Type = NullableType.of(tp)
  def joinsStrictly(upper: Type, other: Type): Boolean = TypeCheckingHelpers.joinsStrictly(bodyContext.table, upper, other)
  def boundOf(tp: Type): Type = TypeCheckingHelpers.boundOf(tp)
  def containsTypeVariable(tp: Type): Boolean = TypeCheckingHelpers.containsTypeVariable(tp)
  def fitsWithoutConversion(expected: Type, actual: Type): Boolean = AssignabilitySupport.fitsWithoutConversion(expected, actual, table)
  def isAssignable(left: Type, right: Type): Boolean = TypeRules.isAssignable(left, right)
  def isBareNullableTypeVariable(tp: Type): Boolean = TypeRelations.isBareNullableTypeVariable(tp)
  def primitiveOfBoxName(name: String): Type = onion.compiler.toolbox.Boxing.primitiveOfBoxName(name).orNull
  def doBindErrorHint: AnyRef = SemanticErrorReporter.DoBindErrorTypeHint
  def hexDigitBHint: AnyRef = SemanticErrorReporter.HexDigitBHint
  def warnPlatformUnboxing(location: Location, from: String, to: String): Unit =
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.platformUnboxing(location, from, to)

  def warnNullToNonNullable(location: Location, typeName: String): Unit = {
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.nullToNonNullable(location, typeName)
  }
  // Names and `this` (OnionNames.on)
  def isTopLevelClass(tp: AnyRef): Boolean = bodyContext.topLevelClass.contains(tp)
  def flowNarrowing(context: LocalContext, name: String): Type = context.getFlowNarrowing(name).orNull
  def fieldNarrowing(context: LocalContext, name: String): Type = context.getFieldNarrowing(name).orNull
  def isLaterParameter(context: LocalContext, name: String): Boolean = context.laterParameterNames.contains(name)
  def localRef(bind: ClosureLocalBinding, knownNonNull: Boolean, elementsNonNull: Boolean): Term = {
    val ref = new RefLocal(bind)
    ref.knownNonNull = knownNonNull
    ref.elementsNonNull = elementsNonNull
    ref
  }
  def staticFieldRef(location: Location, owner: AnyRef, field: FieldRef): Term =
    new RefStaticField(location, owner.asInstanceOf[ClassType], field)
  def trySelfMethodQuiet(node: AST.Id, context: LocalContext): Term = body.trySelfMethodQuiet(node, context).orNull
  def typeMemberSelection(node: AST.MemberSelection, context: LocalContext): Term = body.typeMemberSelection(node, context).orNull
  def hasMember(tp: Type, name: String): Boolean = tp match {
    case receiver: ObjectType => receiver.field(name) != null || receiver.findMethod(name, Array.empty).nonEmpty
    case _ => false
  }
  def unitCount: Int = bodyContext.unitCount
  def isDefinition(tp: AnyRef): Boolean = bodyContext.definition eq tp
  def hasConstantValue(field: FieldRef): Boolean = field match {
    case d: FieldDefinition => d.constantValue != null
    case _ => false
  }
  def warnTopLevelValOtherEntry(location: Location, name: String): Unit = {
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.report(WarningCategory.TopLevelValOtherEntry, location,
      onion.compiler.toolbox.Message("warning.W0032", name))
  }
  def warnSuspiciousInterpolation(location: AnyRef, snippet: String): Unit = {
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.suspiciousInterpolation(location.asInstanceOf[Location], snippet)
  }
  /** A bare capitalised name that resolves to a class (not a type parameter): only a probe,
    * so a miss stays silent. */
  def namesResolvableClass(name: String): Boolean =
    name.nonEmpty && name.head.isUpper && (bodyContext.mapper.map(AST.ReferenceType(name, false)) match {
      case _: TypeVariableType => false
      case _: ClassType => true
      case _ => false
    })
  def reportRetiredSelf(node: AST.Node): Unit = bodyContext.reportRetiredSelf(node)
  def outerThis: Term = new OuterThis(bodyContext.definition.selfType)
  def thisAt(location: Location): Term = new This(location, bodyContext.definition.selfType)
  def CLASS_USED_AS_VALUE: SemanticError = SemanticError.CLASS_USED_AS_VALUE
  def CURRENT_INSTANCE_NOT_AVAILABLE: SemanticError = SemanticError.CURRENT_INSTANCE_NOT_AVAILABLE
  def VARIABLE_NOT_FOUND: SemanticError = SemanticError.VARIABLE_NOT_FOUND
  def TYPE_PARAMETER_MAY_BE_NULL: SemanticError = SemanticError.TYPE_PARAMETER_MAY_BE_NULL
  def INVALID_METHOD_CALL_TARGET: SemanticError = SemanticError.INVALID_METHOD_CALL_TARGET
  def FIELD_NOT_ACCESSIBLE: SemanticError = SemanticError.FIELD_NOT_ACCESSIBLE
  def FIELD_NOT_FOUND: SemanticError = SemanticError.FIELD_NOT_FOUND
  def byteType: Type = BasicType.BYTE
  def shortType: Type = BasicType.SHORT
  def charType: Type = BasicType.CHAR

  def INCOMPATIBLE_OPERAND_TYPE: SemanticError = SemanticError.INCOMPATIBLE_OPERAND_TYPE
  def IS_NOT_BOXABLE_TYPE: SemanticError = SemanticError.IS_NOT_BOXABLE_TYPE
  def LVALUE_REQUIRED: SemanticError = SemanticError.LVALUE_REQUIRED
  def CANNOT_ASSIGN_TO_VAL: SemanticError = SemanticError.CANNOT_ASSIGN_TO_VAL
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def CONSTRUCTOR_NOT_FOUND: SemanticError = SemanticError.CONSTRUCTOR_NOT_FOUND
  def METHOD_NOT_FOUND: SemanticError = SemanticError.METHOD_NOT_FOUND
}
