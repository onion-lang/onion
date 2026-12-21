package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind as BinaryKind
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.TypedAST.UnaryTerm.Kind as UnaryKind
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}


import TypeNarrowingAnalysis.NarrowingInfo

final class TypingBodyPass(private val typing: Typing, private val unitContext: TypingUnitContext) {
  /** The typing this pass belongs to, for the Onion parts' [[BodyHost]]. */
  private[typing] def owner: Typing = typing
  private val unit = unitContext.unit
  private val bodyContext = TypingBodyContext.fromTyping(typing, unitContext)
  private val methodCallTyping = new MethodCallTyping(typing, bodyContext, this)
  private val assignmentTyping = new AssignmentTyping(typing, bodyContext, this)
  private[typing] val operatorTyping = new OperatorTyping(bodyContext, this)
  private val expressionFormTyping = new ExpressionFormTyping(typing, bodyContext, this)
  private val closureTyping = new ClosureTyping(typing, bodyContext, this)
  private val blockElementLowering = new BlockElementLowering(typing, bodyContext, this)
  private[typing] val controlExpressionTyping = new ControlExpressionTyping(typing, bodyContext, this)
  private val additionTyping = new AdditionTyping(bodyContext, this)
  private val methodLookupSupport = new MethodLookupSupport(typing, bodyContext)
  private val classInitializerSupport = new ClassInitializerSupport(typing, typed(_, _, _), processAssignable(_, _, _))
  private val methodBodySupport = new MethodBodySupport(typing, unitContext, bodyContext, typed(_, _, _), typedTerms, translate, addReturnNode, processAssignable(_, _, _),
    expressionFormTyping.resolveConstructorWithNamedArgs(_, _, _, _, _))
  private val entryPointSupport = new EntryPointSupport(typing, addReturnNode)
  private val assignabilitySupport = new AssignabilitySupport(bodyContext)
  private val expressionDispatchSupport = new ExpressionDispatchSupport(this)
  private val patternMatchSupport = new PatternMatchSupport(bodyContext, (node, context) => typed(node, context), createEqualsForRef)
  private val simpleExpressionTypingSupport = new SimpleExpressionTypingSupport(
    bodyContext,
    typed(_, _, _),
    typeMemberSelection(_, _),
    typeCompoundAssignment(_, _, _, _, _),
    trySelfMethodQuiet(_, _),
    assignabilitySupport,
    CollectionLiterals.create(new BodyHost(bodyContext, this)),
    NameTyping.create(new BodyHost(bodyContext, this))
  )
  private val declarationBodySupport = new DeclarationBodySupport(
    typing,
    unitContext,
    bodyContext,
    classInitializerSupport,
    methodBodySupport,
    processMethodDeclaration,
    processConstructorDeclaration
  )
  private val topLevelTypingSupport = new TopLevelTypingSupport(
    typing,
    unitContext,
    entryPointSupport,
    translate,
    processClassDeclaration,
    processInterfaceDeclaration,
    processRecordDeclaration,
    processEnumDeclaration,
    processExtensionDeclaration,
    processFunctionDeclaration,
    processGlobalVariableDeclaration,
    processTopLevelVarDeclaration
  )
  private val typeBodiesInOnion: TypeBodies = TypeBodies.create(new TypeBodyHost(
    typing, unitContext, bodyContext, this, methodBodySupport, declarationBodySupport, assignabilitySupport))
  private def typeBodies: TypeBodies = if (typeBodiesInOnion == null || StandIns.forced) null else typeBodiesInOnion

  def run(): Unit = runUnit()

  /** This unit's defaults; [[Typing.processBody]] schedules every unit's before any [[run]] (#2653). */
  def defaultJobs(): Seq[DefaultScheduling.Job] = declarationBodySupport.unitDefaultJobs(unit)

  def createEqualsForRef(lhs: Term, rhs: Term): Term =
    operatorTyping.createEquals(EQUAL, lhs, rhs)

  /** Extract smart cast narrowing info from a condition expression. */
  def extractNarrowing(condition: AST.Expression, context: LocalContext): NarrowingInfo =
    controlExpressionTyping.extractNarrowing(condition, context)

  def processNodes(nodes: Array[AST.Expression], typeRef: Type, bind: ClosureLocalBinding, context: LocalContext): Term =
    patternMatchSupport.processNodes(nodes, typeRef, bind, context)

  def knownNonNullBoxed(actual: Term): Boolean = assignabilitySupport.knownNonNullBoxed(actual)
  private[typing] def assignability: AssignabilitySupport = assignabilitySupport
  def onionMadeCollection(term: Term): Boolean = assignabilitySupport.onionMadeCollection(term)
  def elementReadReceiver(term: Term): Option[Term] = assignabilitySupport.elementReadReceiver(term)

  def processAssignable(node: AST.Node, expected: Type, actual: Term, suppressNullWarning: Boolean = false): Term =
    assignabilitySupport.processAssignable(node, expected, actual, suppressNullWarning)
  def openClosure[A](context: LocalContext)(block: => A): A = {
    val wasInClosure = context.isClosure
    val savedMethodContext = context.saveMethodContext()
    val collecting = context.hasReturnTypeCollector
    if (collecting) context.pushReturnTypeCollectionDepth()
    try {
      context.setClosure(true)
      // A flow-sensitive var narrowing (issues #288/#289) is only valid on the
      // straight-line path that installed it; a closure may run later, after the
      // captured var has been reassigned, so suppress them inside the body.
      context.withoutFlowNarrowings(context.withoutLoopContext(block))
    }finally{
      if (collecting) context.popReturnTypeCollectionDepth()
      context.setClosure(wasInClosure)
      context.restoreMethodContext(savedMethodContext)
    }
  }
  def openFrame[A](context: LocalContext)(block: => A): A = context.openFrame(block)

  def processMethodDeclaration(node: AST.MethodDeclaration): Unit =
    if (typeBodies != null) typeBodies.processMethodDeclaration(node) else standInProcessMethodDeclaration(node)

  private def standInProcessMethodDeclaration(node: AST.MethodDeclaration): Unit =
    if (node.block != null) {
      // An explicitly `abstract` method with a body: the body is dropped at codegen (an abstract
      // method has no bytecode body), so it would be silently ignored. Reject it, matching Java/Kotlin.
      // Only an explicit `abstract` in the source triggers this; an interface default method (a body
      // with no `abstract` keyword) is unaffected.
      if (AST.hasModifier(node.modifiers, AST.M_ABSTRACT)) {
        typing.report(SemanticError.ABSTRACT_METHOD_WITH_BODY, node, node.name)
      } else {
        typing.kernelNodeOf[MethodDefinition](node).foreach { method =>
          val methodTypeParams = typing.declaredTypeParams_.getOrElse(node, Seq())
          typing.openTypeParams(unitContext.currentTypeParams ++ methodTypeParams) {
            methodBodySupport.processMethodLikeBody(method, node.args, node.block, node.requires, node.ensures)
          }
        }
      }
    } else {
      typing.kernelNodeOf[MethodDefinition](node).foreach { method =>
        val methodTypeParams = typing.declaredTypeParams_.getOrElse(node, Seq())
        typing.openTypeParams(unitContext.currentTypeParams ++ methodTypeParams) {
          methodBodySupport.processBodilessDefaults(method, node.args)
        }
      }
      processBodilessClauses(node)
    }

  private def processBodilessClauses(node: AST.MethodDeclaration): Unit =
    if (node.requires.nonEmpty || node.ensures.nonEmpty) {
      // An abstract or interface method has no body, but its clauses bind every override, so
      // they are typed against its parameters (and `result`) like a concrete method's: an
      // undefined name or an impure call is an error here too (#2577). With contracts off
      // each clause is E0105, so a clause is never silently ignored.
      typing.kernelNodeOf[MethodDefinition](node) match {
        case Some(method) =>
          val methodTypeParams = typing.declaredTypeParams_.getOrElse(node, Seq())
          typing.openTypeParams(unitContext.currentTypeParams ++ methodTypeParams) {
            methodBodySupport.processBodilessContracts(method, node.args, node.requires, node.ensures)
          }
        case None if bodyContext.contractMode == ContractMode.Off =>
          node.requires.foreach(c => typing.report(SemanticError.CONTRACTS_NOT_ENABLED, c, "requires"))
          node.ensures.foreach(c => typing.report(SemanticError.CONTRACTS_NOT_ENABLED, c, "ensures"))
        case None =>
      }
    }
  def processConstructorDeclaration(node: AST.ConstructorDeclaration): Unit =
    methodBodySupport.processConstructorDeclaration(node)
  def processClassDeclaration(node: AST.ClassDeclaration, context: LocalContext): Unit = {
    declarationBodySupport.processClassDeclaration(node)
  }
  def processRecordDeclaration(node: AST.RecordDeclaration, context: LocalContext): Unit =
    if (typeBodies != null) typeBodies.processRecordDeclaration(node) else standInProcessRecordDeclaration(node)

  private def standInProcessRecordDeclaration(node: AST.RecordDeclaration): Unit =
    // Pattern-attached records carry synthesized parse/parseAll methods (built in
    // Rewriting); type their bodies like ordinary record methods. A record body
    // (`{ access-section* }`) contributes user methods that must have their bodies
    // typed too, mirroring enum bodies. Plain records with neither have nothing to do.
    if (node.synthesizedMethods.nonEmpty || node.sections.nonEmpty || node.invariants.nonEmpty || node.histories.nonEmpty ||
        node.args.exists(_.defaultValue != null)) {
      typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
        unitContext.currentDefinition = definition
        typing.find(definition.name).foreach(unitContext.currentMapper = _)
        val recordTypeParams = typing.declaredTypeParams_.getOrElse(node, Seq())
        typing.openTypeParams(typing.emptyTypeParams ++ recordTypeParams) {
          // A component default held back by DefaultScheduling is typed here, in source order (#2829).
          declarationBodySupport.predefineRecordDefaults(node)
          methodBodySupport.processTypeContracts(definition, node.invariants, node.histories)
          // A record is built by a constructor the compiler writes, which assigns the components and
          // runs no user code, so the `invariant` is not checked when one is built. Say so.
          if (bodyContext.contractMode == ContractMode.Runtime && node.invariants.nonEmpty) {
            bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
            bodyContext.warningReporter.report(WarningCategory.ContractNotEnforced, node.location,
              onion.compiler.toolbox.Message("warning.W0026.record", node.name))
          }
          node.synthesizedMethods.foreach(processMethodDeclaration)
          // Type the bodies of user-defined members from the record body,
          // mirroring processEnumDeclaration.
          for (section <- node.sections; member <- section.members) {
            member match {
              case m: AST.MethodDeclaration => processMethodDeclaration(m)
              // A record's constructor is its component list. A `def this` here parsed
              // and was registered by the outline pass but never typed, and codegen then
              // took the record's synthetic parameter-to-field path against a
              // constructor of the wrong arity -- a crash (I0000), not a diagnostic.
              case c: AST.ConstructorDeclaration =>
                bodyContext.report(SemanticError.CONSTRUCTOR_IN_RECORD_OR_ENUM, c, "record", definition)
              case _ => // record bodies otherwise support methods only
            }
          }
        }
      }
    }
  def processInterfaceDeclaration(node: AST.InterfaceDeclaration, context: LocalContext): Unit =
    if (typeBodies != null) typeBodies.processInterfaceDeclaration(node) else standInProcessInterfaceDeclaration(node)

  private def standInProcessInterfaceDeclaration(node: AST.InterfaceDeclaration): Unit =
    // Default methods (interface methods with bodies) get typed like
    // instance methods; signature-only declarations have nothing to do,
    // unless they carry contract clauses, which are typed in the interface's scope
    if (node.methods.exists(m => m.block != null || m.requires.nonEmpty || m.ensures.nonEmpty || m.args.exists(_.defaultValue != null)) ||
        node.invariants.nonEmpty || node.histories.nonEmpty) {
      typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
        unitContext.currentDefinition = definition
        typing.find(definition.name).foreach(unitContext.currentMapper = _)
        val interfaceTypeParams = typing.declaredTypeParams_.getOrElse(node, Seq())
        typing.openTypeParams(typing.emptyTypeParams ++ interfaceTypeParams) {
          methodBodySupport.processTypeContracts(definition, node.invariants, node.histories)
          node.methods.foreach(processMethodDeclaration)
        }
      }
    }
  def processEnumDeclaration(node: AST.EnumDeclaration, context: LocalContext): Unit =
    if (typeBodies != null) typeBodies.processEnumDeclaration(node) else standInProcessEnumDeclaration(node)

  private def standInProcessEnumDeclaration(node: AST.EnumDeclaration): Unit =
    // Lower each constant into a static-initializer assignment:
    //   FIELD = new EnumType("FIELD", ordinal, args...)
    // so codegen emits the <clinit> like any other static initializer.
    typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
      unitContext.currentDefinition = definition
      typing.find(definition.name).foreach(unitContext.currentMapper = _)
      methodBodySupport.processTypeContracts(definition, node.invariants, node.histories)
      val stringType = typing.loadRequired("java.lang.String")
      definition.constructors.headOption.foreach { ctor =>
        val paramTypes = ctor.getArgs.drop(2)
        // A parameter default (`enum E(a: Int, b: Int = 7)`, #2948) becomes a default of the
        // hidden constructor, as a record's does: a constant that omits `b` passes a
        // DefaultArgument, computed by a synthesized static method that sees `a`. The two
        // leading slots are the hidden name and ordinal, which never have a default.
        val defaults: Array[Option[Term]] = ctor match {
          case generated: ConstructorDefinition if node.params.exists(_.defaultValue != null) =>
            val hidden = List(
              AST.Argument(node.location, "$enumName", null),
              AST.Argument(node.location, "$enumOrdinal", null)
            )
            methodBodySupport.predefineConstructorDefaults(generated, hidden ++ node.params)
            val declared = generated.argumentsWithDefaults
            paramTypes.indices.map(i => if (declared.length == generated.getArgs.length) declared(i + 2).defaultValue else None).toArray
          case _ => Array.fill(paramTypes.length)(None)
        }
        val enumContext = new LocalContext
        enumContext.setStatic(true)
        val statements = scala.collection.mutable.Buffer[ActionStatement]()
        // A constant's arguments bind as `new R(...)` binds a record's (#3062, #3064): positional
        // ones first, then `name = expr` by name; an unbound parameter takes its default.
        val paramNames = node.params.map(_.name)
        node.constants.zipWithIndex.foreach { case (constant, ordinal) =>
          val slots = new Array[AST.Expression](paramTypes.length)
          var sawNamed = false
          var hasError = false
          var positional = 0
          constant.args.foreach {
            case named: AST.NamedArgument =>
              sawNamed = true
              val index = paramNames.indexOf(named.name)
              if (index < 0 || index >= slots.length) {
                bodyContext.report(SemanticError.UNKNOWN_PARAMETER_NAME, named, named.name, paramNames.toArray)
                hasError = true
              } else if (slots(index) != null) {
                bodyContext.report(SemanticError.DUPLICATE_ARGUMENT, named, named.name)
                hasError = true
              } else slots(index) = named.value
            case expr =>
              if (sawNamed) {
                bodyContext.report(SemanticError.POSITIONAL_AFTER_NAMED, expr)
                hasError = true
              } else {
                if (positional < slots.length) slots(positional) = expr
                positional += 1
              }
          }
          val complete = positional <= slots.length && slots.indices.forall(i => slots(i) != null || defaults(i).isDefined)
          if (hasError) {
            // already reported
          } else if (!complete) {
            typing.report(
              SemanticError.CONSTRUCTOR_NOT_FOUND, constant, definition,
              constant.args.map(_ => bodyContext.rootClass: Type).toArray, definition.constructors
            )
          } else {
            val typedArgs = slots.indices.map { i =>
              if (slots(i) == null) defaults(i).get
              else typed(slots(i), enumContext, paramTypes(i)).map { term =>
                assignabilitySupport.processAssignable(slots(i), paramTypes(i), term)
              }.orNull
            }
            if (typedArgs.forall(_ != null)) {
              val field = definition.field(constant.name)
              val callArgs: Array[Term] =
                Array[Term](new StringValue(constant.name, stringType), new IntValue(constant.location, ordinal)) ++ typedArgs
              val init = new NewObject(ctor, callArgs)
              statements += new ExpressionActionStatement(new SetStaticField(constant.location, definition, field, init))
            }
          }
        }
        definition.setStaticInitializers(statements.toArray)

        // Type the bodies of user-defined members
        for (section <- node.sections; member <- section.members) {
          member match {
            case m: AST.MethodDeclaration => processMethodDeclaration(m)
            // Same hazard as the record case: an enum's constructor is generated from its
            // parameter list, and a user `def this` was silently left untyped.
            case c: AST.ConstructorDeclaration =>
              bodyContext.report(SemanticError.CONSTRUCTOR_IN_RECORD_OR_ENUM, c, "enum", definition)
            case _ => // enum bodies otherwise support methods only
          }
        }
      }
    }

  def processExtensionDeclaration(node: AST.ExtensionDeclaration): Unit =
    declarationBodySupport.processExtensionDeclaration(node)
  def processFunctionDeclaration(node: AST.FunctionDeclaration, context: LocalContext): Unit =
    if (typeBodies != null) typeBodies.processFunctionDeclaration(node) else standInProcessFunctionDeclaration(node)

  private def standInProcessFunctionDeclaration(node: AST.FunctionDeclaration): Unit =
    typing.kernelNodeOf[MethodDefinition](node).foreach { function =>
      if (node.block == null) {
        typing.report(SemanticError.FUNCTION_BODY_REQUIRED, node, node.name)
      } else {
        val functionTypeParams = typing.declaredTypeParams_.getOrElse(node, Seq())
        typing.openTypeParams(typing.emptyTypeParams ++ functionTypeParams) {
          methodBodySupport.processMethodLikeBody(function, node.args, node.block, node.requires, node.ensures)
        }
      }
    }
  def processGlobalVariableDeclaration(node: AST.GlobalVariableDeclaration, context: LocalContext): Option[ActionStatement] =
    if (typeBodies != null) Option(typeBodies.processGlobalVariableDeclaration(node, context))
    else standInProcessGlobalVariableDeclaration(node, context)

  private def standInProcessGlobalVariableDeclaration(node: AST.GlobalVariableDeclaration, context: LocalContext): Option[ActionStatement] = {
    if (node.init == null) return None
    typing.kernelNodeOf[FieldDefinition](node).flatMap { field =>
      typed(node.init, context, field.`type`).flatMap { value =>
        val adapted = processAssignable(node.init, field.`type`, value)
        if (adapted == null) None
        else Some(new ExpressionActionStatement(new SetStaticField(node.location, field.affiliation, field, adapted)))
      }
    }
  }
  def processLocalAssign(node: AST.Assignment, context: LocalContext): Term =
    assignmentTyping.processLocalAssign(node, context)
  // Removed: processThisFieldAssign - use this.field or self.field instead
  def processArrayAssign(node: AST.Assignment, context: LocalContext): Term =
    assignmentTyping.processArrayAssign(node, context)
  def processMemberAssign(node: AST.Assignment, context: LocalContext): Term =
    assignmentTyping.processMemberAssign(node, context)
  def processEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    operatorTyping.processEquals(kind, node, context)

  def processShiftExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    operatorTyping.processShiftExpression(kind, node, context)

  def processComparableExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term] =
    operatorTyping.processComparableExpression(node, context)

  def processBitExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    operatorTyping.processBitExpression(kind, node, context)

  def processLogicalExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term] =
    operatorTyping.processLogicalExpression(node, context)

  def processRefEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    operatorTyping.processRefEquals(kind, node, context)
  def typedTerms(nodes: Array[AST.Expression], context: LocalContext): Array[Term] = {
    var failed = false
    val result = nodes.map{node => typed(node, context).getOrElse{failed = true; null}}(using onion.compiler.TypedAST.termTag)
    if(failed) null else result
  }

  def typeMemberSelection(node: AST.MemberSelection, context: LocalContext): Option[Term] =
    methodCallTyping.typeMemberSelection(node, context)

  /**
   * A bare identifier that isn't a local/field falls back to a zero-arg
   * method of the enclosing instance (`greet` resolving like `self.greet`),
   * mirroring the parens-optional convention an explicit receiver already
   * gets (#2013). Static context has no implicit receiver to probe, but a
   * zero-arg static sibling needs none: `greet` calls it like `greet()` (#2299).
   */
  private[typing] def trySelfMethodQuiet(node: AST.Id, context: LocalContext): Option[Term] =
    if (context.isStatic) {
      val hasStaticSibling = bodyContext.definition.methods(node.name)
        .exists(m => (m.modifier & AST.M_STATIC) != 0 && m.arguments.isEmpty)
      if (hasStaticSibling)
        methodCallTyping.typeUnqualifiedMethodCall(AST.UnqualifiedMethodCall(node.location, node.name, Nil), context)
      else None
    }
    else methodCallTyping.tryMemberSelectionQuiet(
      AST.MemberSelection(node.location, AST.CurrentInstance(node.location), node.name),
      context
    )

  def typeMethodCall(node: AST.MethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    methodCallTyping.typeMethodCall(node, context, expected)

  def typeSafeMemberSelection(node: AST.SafeMemberSelection, context: LocalContext): Option[Term] =
    methodCallTyping.typeSafeMemberSelection(node, context)

  def typeSafeMethodCall(node: AST.SafeMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    methodCallTyping.typeSafeMethodCall(node, context, expected)

  def typeUnqualifiedMethodCall(node: AST.UnqualifiedMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    methodCallTyping.typeUnqualifiedMethodCall(node, context, expected)

  def typeStaticMemberSelection(node: AST.StaticMemberSelection): Option[Term] =
    methodCallTyping.typeStaticMemberSelection(node).flatMap {
      case ref: RefStaticField if !MemberAccess.isMemberAccessible(ref.field, bodyContext.definition) =>
        bodyContext.report(FIELD_NOT_ACCESSIBLE, node, ref.target, node.name, bodyContext.definition)
        None
      case term => Some(term)
    }

  def typeClassLiteral(node: AST.ClassLiteral): Option[Term] =
    methodCallTyping.typeClassLiteral(node)

  def typeStaticMethodCall(node: AST.StaticMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    methodCallTyping.typeStaticMethodCall(node, context, expected)

  def typeSuperMethodCall(node: AST.SuperMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    methodCallTyping.typeSuperMethodCall(node, context, expected)

  def typeIndexing(node: AST.Indexing, context: LocalContext): Option[Term] =
    expressionFormTyping.typeIndexing(node, context)

  def typeSafeIndexing(node: AST.SafeIndexing, context: LocalContext): Option[Term] =
    expressionFormTyping.typeSafeIndexing(node, context)

  def typeNotNullAssertion(node: AST.NotNullAssertion, context: LocalContext): Option[Term] =
    expressionFormTyping.typeNotNullAssertion(node, context)

  def typeNewArray(node: AST.NewArray, context: LocalContext): Option[Term] =
    expressionFormTyping.typeNewArray(node, context)

  def typeNewArrayWithValues(node: AST.NewArrayWithValues, context: LocalContext): Option[Term] =
    expressionFormTyping.typeNewArrayWithValues(node, context)

  def typeNewObject(node: AST.NewObject, context: LocalContext, expected: Type = null): Option[Term] =
    expressionFormTyping.typeNewObject(node, context, expected)

  def typeStringInterpolation(node: AST.StringInterpolation, context: LocalContext): Option[Term] =
    expressionFormTyping.typeStringInterpolation(node, context)

  def typeNumericBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    operatorTyping.typeNumericBinary(node, kind, context)

  def typeLogicalBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    operatorTyping.typeLogicalBinary(node, kind, context)

  def typeComparableBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    operatorTyping.typeComparableBinary(node, kind, context)

  def typeUnaryIntegral(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    operatorTyping.typeUnaryIntegral(node, symbol, kind, context)

  def typeUnaryNumeric(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    operatorTyping.typeUnaryNumeric(node, symbol, kind, context)

  def typeUnaryBoolean(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    operatorTyping.typeUnaryBoolean(node, symbol, kind, context)

  def typePostUpdate(node: AST.Expression, termNode: AST.Expression, symbol: String, binaryKind: BinaryKind, context: LocalContext): Option[Term] =
    operatorTyping.typePostUpdate(node, termNode, symbol, binaryKind, context)

  def typeAssignment(node: AST.Assignment, context: LocalContext): Option[Term] =
    assignmentTyping.typeAssignment(node, context)

  def typeCompoundAssignment(node: AST.Expression, lhs: AST.Expression, rhs: AST.Expression, binaryKind: BinaryKind, context: LocalContext): Option[Term] =
    assignmentTyping.typeCompoundAssignment(node, lhs, rhs, binaryKind, context)

  def typeElvis(node: AST.Elvis, context: LocalContext, expected: Type = null): Option[Term] =
    expressionFormTyping.typeElvis(node, context, expected)

  def typeCast(node: AST.Cast, context: LocalContext): Option[Term] =
    expressionFormTyping.typeCast(node, context)

  /** Whether `source as destination` is accepted, the relation `as` checks. */
  def isValidCast(source: Type, destination: Type): Boolean =
    expressionFormTyping.isValidCast(source, destination)

  def castTerm(term: Term, destination: Type): Term =
    expressionFormTyping.castTerm(term, destination)

  def typeIsInstance(node: AST.IsInstance, context: LocalContext): Option[Term] =
    expressionFormTyping.typeIsInstance(node, context)

  private[typing] def typeAdditionNode(node: AST.Addition, context: LocalContext): Option[Term] =
    additionTyping.typeAddition(node, context)

  def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] = {
    val mark = typing.mutedBoundErrorMark
    val result = expressionDispatchSupport.typed(node, context, expected)
    result.foreach(term => typing.put(node, term))
    // A bound error muted while this call was typed belongs to its result; once a typing
    // with reporting on keeps that term, its bound errors are reported (#2538).
    typing.claimMutedBoundErrors(mark, node, result)
    result.foreach(typing.reportBoundErrorsKeptIn)
    result
  }
  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement =
    blockElementLowering.translate(node, context)

  /**
   * Promote a top-level `val`/`var` declaration to a field of the script's
   * synthetic class so that top-level functions (and later statements) can see
   * it -- a bare local would be invisible outside the generated `start` method.
   * Returns the in-order field-initialisation statement, or None to fall back
   * to a plain local (no initializer). The field is non-final so `start` can
   * assign it; immutability of a top-level `val` is not strictly enforced.
   */
  def processTopLevelVarDeclaration(
    node: AST.LocalVariableDeclaration,
    klass: ClassDefinition,
    context: LocalContext
  ): Option[ActionStatement] =
    if (typeBodies != null) Option(typeBodies.processTopLevelVarDeclaration(node, klass, context))
    else standInProcessTopLevelVarDeclaration(node, klass, context)

  private def standInProcessTopLevelVarDeclaration(
    node: AST.LocalVariableDeclaration,
    klass: ClassDefinition,
    context: LocalContext
  ): Option[ActionStatement] = {
    if (node.init == null) return None
    if (klass.field(node.name) != null) {
      // A second bare top-level `var`/`val` with this name (issue #445). It is just as
      // global as a modifier-qualified one (both become a `public static` field of the
      // script's synthetic class), so it's the same error, reported the same way here
      // rather than falling through to `translate` — which would either silently
      // introduce an unrelated shadowing local (when the first declaration was a `var`,
      // so never bound a local itself) or misreport E0007 (when the first declaration
      // was a `val`, so did bind one).
      typing.report(DUPLICATE_GLOBAL_VARIABLE, node, node.name)
      return Some(new StatementBlock(node.location))
    }
    // A mutable top-level `var` must be single-storage: local-first promotion (below) gives a
    // `var` two backing stores — later top-level statements write the local, defs write the
    // field — which silently diverge. So for a `var` use FIELD-ONLY promotion (the pre-#165
    // behaviour): create the public static field and initialize it directly, introducing no
    // local binding, so both later top-level statements and defs resolve the name to the field.
    // A `var` is distinguished from a `val` by the absence of M_FINAL. Mutable fields are not
    // narrowed (that would be unsound), so no smart-cast is lost.
    if (!AST.hasModifier(node.modifiers, AST.M_FINAL)) {
      val explicitType = if (node.typeRef == null) None else typing.mapFrom(node.typeRef)
      val valueOpt = explicitType match {
        case Some(t) => typed(node.init, context, t)
        case None => typed(node.init, context)
      }
      return valueOpt.flatMap { value =>
        val fieldType = explicitType.getOrElse(value.`type`)
        if (fieldType == BasicType.VOID) None
        else {
          val field = new FieldDefinition(node.location, AST.M_PUBLIC | AST.M_STATIC, klass, node.name, fieldType)
          klass.add(field)
          val adapted = processAssignable(node.init, fieldType, value)
          if (adapted == null) None
          else Some(new ExpressionActionStatement(new SetStaticField(node.location, klass, field, adapted)))
        }
      }
    }
    // #165, local-first (val only): translate the declaration as an ordinary local so its binding
    // is a ClosureLocalBinding — smart-cast / null narrowing then works for it within `start`,
    // exactly like inside a function. Then mirror the value into a public field so later
    // top-level functions can still reference it (the reason #165 promoted it to a field).
    val localStmt = translate(node, context)
    val binding = context.lookup(node.name)
    if (binding == null || binding.tp == BasicType.VOID) Some(localStmt)
    else {
      val fieldType = binding.tp
      val field = new FieldDefinition(node.location, AST.M_PUBLIC | AST.M_STATIC, klass, node.name, fieldType)
      field.readOnly = true
      // A literal initializer is also the field's class-file constant (#2811).
      field.constantValue = (node.init, fieldType) match {
        case (AST.IntegerLiteral(_, v, _), BasicType.INT) => Int.box(v)
        case (AST.LongLiteral(_, v), BasicType.LONG) => Long.box(v)
        case (AST.DoubleLiteral(_, v), BasicType.DOUBLE) => Double.box(v)
        case (AST.FloatLiteral(_, v), BasicType.FLOAT) => Float.box(v)
        case (AST.BooleanLiteral(_, v), BasicType.BOOLEAN) => Int.box(if (v) 1 else 0)
        case (AST.StringLiteral(_, v), t) if t.name == "java.lang.String" => v
        case _ => null
      }
      klass.add(field)
      val readLocal = new RefLocal(node.location, binding.frameIndex, binding.index, fieldType)
      val setField = new ExpressionActionStatement(new SetStaticField(node.location, klass, field, readLocal))
      Some(new StatementBlock(node.location, localStmt, setField))
    }
  }

  def defaultValue(typeRef: Type): Term = Term.defaultValue(typeRef)
  def addReturnNode(node: ActionStatement, returnType: Type): StatementBlock = {
    new StatementBlock(node, new Return(defaultValue(returnType)))
  }

  private[typing] def findMethod(node: AST.Node, target: ObjectType, name: String): Method =
    methodLookupSupport.findMethod(node, target, name)
  private[typing] def findMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Method =
    methodLookupSupport.findMethod(node, target, name, params)
  private[typing] def types(terms: Array[Term]): Array[Type] =
    methodLookupSupport.types(terms)
  private[typing] def typeNames(types: Array[Type]): Array[String] =
    methodLookupSupport.typeNames(types)
  private[typing] def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term], receiver: Type = null): Either[typing.Continuable, Method] =
    methodLookupSupport.tryFindMethod(node, target, name, params, receiver)
  private[typing] def tryExtensionOperatorMethod(node: AST.Node, name: String, target: Term, targetType: ObjectType, param: Term, expected: Type): Option[Term] =
    methodCallTyping.tryExtensionOperatorMethod(node, name, target, targetType, param, expected)

  private[typing] def addArgument(arg: AST.Argument, context: LocalContext): Type =
    methodLookupSupport.addArgument(arg, context)
  private[typing] def typeClosureNode(node: AST.ClosureExpression, context: LocalContext, expected: Type): Option[Term] =
    closureTyping.typeClosure(node, context, expected)
  private[typing] def closureMatchesSam(node: AST.ClosureExpression, context: LocalContext, target: Type): Option[Boolean] =
    closureTyping.matchesSam(node, context, target)
  private[typing] def typeLocalVariableDeclarationNode(node: AST.LocalVariableDeclaration, context: LocalContext): Option[Term] = {
    val statement = blockElementLowering.translate(node, context)
    Some(new StatementTerm(node.location, statement, BasicType.VOID))
  }
  private[typing] def typeSimpleExpression(node: AST.Expression, context: LocalContext, expected: Type): Option[Term] =
    simpleExpressionTypingSupport.typeSimple(node, context, expected)

  private def runUnit(): Unit = {
    val prepared = topLevelTypingSupport.prepareUnit(unit)
    topLevelTypingSupport.processToplevels(unit.toplevels, prepared)
    topLevelTypingSupport.finishUnit(prepared)
  }
}
