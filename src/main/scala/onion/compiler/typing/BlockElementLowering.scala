package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.typing.session.TypingBodyContext

import scala.collection.mutable.Buffer

final class BlockElementLowering(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {

  /** Ensures the term is boolean, unboxing if needed. Returns the term (possibly unboxed) or null on error. */
  private def ensureBooleanCondition(node: AST.Node, termOpt: Option[Term]): Term =
    termOpt match {
      case None => null
      case Some(term) =>
        TypeCheckingHelpers.ensureBoolean(bodyContext.table, node, term,
          (n, actual) => reportNonBooleanCondition(n, actual))
    }

  /**
   * A nullable condition (e.g. `while b { }` where `b: Boolean?`) unboxes it
   * exactly like a nullable operand in a unary/binary operator does, so it
   * gets the same null-safety diagnostic (E0070) those already report,
   * instead of the generic "type Boolean is expected" (E0000) a genuinely
   * incompatible, non-nullable type gets.
   */
  private def reportNonBooleanCondition(node: AST.Node, actual: Type): Unit = actual match {
    case nullable: NullableType =>
      bodyContext.report(NULLABLE_MEMBER_ACCESS, node, nullable.displayName, "condition")
    case _ =>
      bodyContext.report(INCOMPATIBLE_TYPE, node, BasicType.BOOLEAN, actual)
  }

  /**
   * Checks if a statement is "terminating" (never falls through to the next statement).
   */
  private def isTerminating(stmt: ActionStatement): Boolean = stmt match {
    case _: Return | _: Throw | _: Break | _: Continue => true
    case block: StatementBlock =>
      block.statements.nonEmpty && isTerminating(block.statements.last)
    case ifStmt: IfStatement =>
      // If statement only terminates if both branches exist and both terminate
      ifStmt.elseStatement != null &&
        isTerminating(ifStmt.thenStatement) &&
        isTerminating(ifStmt.elseStatement)
    case _ => false
  }

  /** The Onion lowering (`OnionBlockElements.on`); `-Donion.lowering=scala` forces the stand-in below. */
  private val inOnion: BlockElements = BlockElements.create(new LoweringHost(typing, bodyContext, body))
  private def onion: BlockElements = if (inOnion == null || StandIns.forced) null else inOnion

  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement =
    if (onion != null) onion.translate(node, context) else standInTranslate(node, context)

  private def standInTranslate(node: AST.BlockElement, context: LocalContext): ActionStatement = node match {
    case AST.BlockExpression(_, elements, _) =>
      context.openScope {
        // Guard-clause narrowings (see IfExpression) leak forward to later
        // statements in this block; bound them so they don't escape it.
        val savedNarrowings = context.saveNarrowings()
        try {
          val statements = Buffer[ActionStatement]()
          var foundTerminating = false
          for (elem <- elements) {
            if (foundTerminating) {
              // Report unreachable code
              bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
              bodyContext.warningReporter.unreachableCode(elem.location)
            }
            val stmt = FlowNarrowingGuard.typeElement(elem, context, bodyContext.assignedNames)(translate(elem, context))
            statements += stmt
            if (!foundTerminating && isTerminating(stmt)) {
              foundTerminating = true
            }
          }
          new StatementBlock(statements.toIndexedSeq*)
        } finally {
          context.restoreNarrowings(savedNarrowings)
        }
      }
    case node: AST.BreakExpression =>
      if (!context.inLoop) {
        bodyContext.reportLoopJumpOutsideLoop(BREAK_OUTSIDE_LOOP, node)
        new NOP(node.location)
      } else if (node.label != null && !context.hasLabel(node.label)) {
        bodyContext.report(LABEL_NOT_FOUND, node, node.label, context.labels)
        new NOP(node.location)
      } else {
        bodyContext.acceptLoopJump(node)
        new Break(node.location, node.label)
      }
    case node: AST.ContinueExpression =>
      if (!context.inLoop) {
        bodyContext.reportLoopJumpOutsideLoop(CONTINUE_OUTSIDE_LOOP, node)
        new NOP(node.location)
      } else if (node.label != null && !context.hasLabel(node.label)) {
        bodyContext.report(LABEL_NOT_FOUND, node, node.label, context.labels)
        new NOP(node.location)
      } else {
        bodyContext.acceptLoopJump(node)
        new Continue(node.location, node.label)
      }
    case node: AST.LabeledLoop =>
      context.openLabeledLoop(node.name) {
        attachLoopLabel(translate(node.loop, context), node.name)
      }
    case node: AST.ForeachExpression =>
      context.openScope {
        val (collection, prelude) = pairForeachCollection(node, context) match {
          case Some(pair) => pair
          case None => (typed(node.collection, context).getOrElse(null), null)
        }
        if (prelude eq PairForeachRejected) new NOP(node.location)
        else {
          val loop: ActionStatement = {
            val arg = node.arg
            // A loop variable never reassigned in the body is effectively final, so
            // (like an unassigned parameter) it may be smart-cast by a null/is check;
            // otherwise it stays mutable and is not narrowed.
            val loopVarReassigned = bodyContext.assignedNames(node.statement).contains(arg.name)
            addForeachElement(arg, collection, context, isMutable = loopVarReassigned)
            var block = context.openLoop {
              translate(node.statement, context)
            }
            if (collection == null) {
              new NOP(node.location)
            } else if (collection.isBasicType || collection.isNullType) {
              bodyContext.report(INCOMPATIBLE_TYPE, node.collection, bodyContext.load("java.util.Collection"), collection.`type`)
              new NOP(node.location)
            } else if (collection.`type`.isInstanceOf[NullableType]) {
              // `foreach x in b` where `b: List[Int]?`: iterating dereferences the
              // receiver just like `b.field`/`b[i]` do, so it gets the same
              // null-safety error (E0070) instead of falling through to the
              // generic array/map/iterator dispatch below, where the iterator
              // branch's `collection.`type`.asInstanceOf[ObjectType]` crashes with
              // a ClassCastException on a NullableType -- mirrors the indexing
              // read path (ConstructionTyping.typeIndexing).
              val nullable = collection.`type`.asInstanceOf[NullableType]
              bodyContext.report(NULLABLE_MEMBER_ACCESS, node.collection, nullable.displayName)
              new NOP(node.location)
            } else {
              val elementVar = context.lookupOnlyCurrentScope(arg.name)
              if (elementVar == null) {
                // The element type failed to resolve (already reported)
                new NOP(node.location)
              } else if (annotationUnrelatedToElements(arg, elementVar.tp, collection.`type`)) {
                // `foreach a: Int in strings` would otherwise compile and then fail
                // in the verifier or with a cast error at the wrong line (#2946).
                bodyContext.report(INCOMPATIBLE_TYPE, arg, elementVar.tp, actualElementType(collection.`type`))
                new NOP(node.location)
              } else {
                val collectionVar = new ClosureLocalBinding(0, context.add(context.newName, collection.`type`), collection.`type`, isMutable = true)

                if (collection.isArrayType) {
                  val counterVariable = new ClosureLocalBinding(0, context.add(context.newName, BasicType.INT), BasicType.INT, isMutable = true)
                  val init =
                    new StatementBlock(
                      new ExpressionActionStatement(new SetLocal(collectionVar, collection)),
                      new ExpressionActionStatement(new SetLocal(counterVariable, new IntValue(0)))
                    )

                  // The index increment is the loop's update, not the body's last
                  // statement: `continue` jumps to the update, so a continue in the
                  // body still advances to the next element (#2940).
                  block =
                    new ConditionalLoop(
                      null,
                      new BinaryTerm(LESS_THAN, BasicType.BOOLEAN, ref(counterVariable), new ArrayLength(ref(collectionVar))),
                      new StatementBlock(
                        assign(elementVar, arrayElementAs(indexref(collectionVar, ref(counterVariable)), elementVar.tp)),
                        block
                      ),
                      update = assign(counterVariable, new BinaryTerm(ADD, BasicType.INT, ref(counterVariable), new IntValue(1)))
                    )
                  new StatementBlock(init, block)
                } else if (isMapType(collection.`type`)) {
                  // `foreach x: T in aMap` otherwise failed with "method
                  // Map[K, V].iterator() is not found", which leaks the desugaring and
                  // names a method the user never wrote. The `(k, v)` form is
                  // desugared to an entrySet() walk by the parser, so only the bare
                  // form reaches here -- exactly the case worth guiding.
                  bodyContext.report(MAP_NOT_DIRECTLY_ITERABLE, node.collection, collection.`type`)
                  new NOP(node.location)
                } else {
                  val iteratorType = bodyContext.load("java.util.Iterator")
                  val iteratorVar = new ClosureLocalBinding(0, context.add(context.newName, iteratorType), iteratorType, isMutable = true)
                  val mIterator = findMethod(node.collection, collection.`type`.asInstanceOf[ObjectType], "iterator")
                  val mNext = findMethod(node.collection, iteratorType, "next")
                  val mHasNext = findMethod(node.collection, iteratorType, "hasNext")
                  val init =
                    new StatementBlock(
                      new ExpressionActionStatement(new SetLocal(collectionVar, collection)),
                      assign(iteratorVar, new Call(ref(collectionVar), mIterator, new Array[Term](0)))
                    )
                  var next: Term = new Call(ref(iteratorVar), mNext, new Array[Term](0))
                  if (elementVar.tp != bodyContext.rootClass) {
                    next = new AsInstanceOf(next, elementVar.tp)
                  }
                  block = new ConditionalLoop(new Call(ref(iteratorVar), mHasNext, new Array[Term](0)), new StatementBlock(assign(elementVar, next), block))
                  new StatementBlock(init, block)
                }
              }
            }
          }
          if (prelude == null) loop else new StatementBlock(prelude, loop)
        }
      }
    case node: AST.ForExpression =>
      context.openScope {
        val init = node.init match {
          case AST.ForInitDeclaration(declaration) => translate(declaration, context)
          case AST.ForInitExpression(expression) =>
            typed(expression, context).map(termToStatement(expression, _)).getOrElse(new NOP(node.location))
          case _: AST.ForInitEmpty => new NOP(node.location)
        }
        // A closure created in the body that reads the loop's own induction
        // variable (e.g. `fns.add(() -> i)` inside `for var i = 0; i < n; i++`)
        // must see THAT iteration's value, not a cell shared across the whole
        // loop (issue #1971). `i` is reassigned by the loop's own `i++` update,
        // so it is boxed for closure capture; but the box is only freshly
        // allocated where codegen first sees a `SetLocal` for that slot -- the
        // for-init, which runs once -- and every later `i++` just mutates that
        // one box in place. `foreach` does not have this problem because its
        // element variable is assigned exactly once, lexically inside the loop
        // body, so a fresh box is allocated every iteration automatically.
        // Mirroring that: when the induction variable is boxed and never itself
        // reassigned in the body (the common case this bug actually hits), copy
        // it into a body-scoped shadow of the same name at the top of each
        // iteration. The shadow's own `SetLocal` lives lexically inside the
        // loop, so it gets a fresh box every iteration, and ordinary name
        // shadowing makes every reference inside the body -- closures included
        // -- resolve to it instead of the shared induction-variable cell. A
        // variable the body itself reassigns is left exactly as before: its
        // mutation needs to reach the next iteration's `i++`, which a copy
        // taken only at body entry would not reliably preserve across
        // `break`/`continue`.
        val loopVarShadow: Option[(String, ClosureLocalBinding)] = node.init match {
          case AST.ForInitDeclaration(declaration) =>
            val binding = context.lookupOnlyCurrentScope(declaration.name)
            if (binding != null && binding.isBoxed && !bodyContext.assignedNames(node.block).contains(declaration.name))
              Some((declaration.name, binding))
            else None
          case _ => None
        }
        val condition = Option(node.condition).map { c =>
          val cond = ensureBooleanCondition(c, typed(c, context))
          if (cond != null) cond else new BoolValue(node.location, true)
        }.getOrElse(new BoolValue(node.location, true))
        val update = Option(node.update).flatMap(update => typed(update, context)).getOrElse(null)
        val loop = context.openLoop {
          val savedNarrowings = context.saveNarrowings()

          // #304: the for-body runs only when the condition is true, so narrow it
          // in the body exactly like the while-body (#303) and the if-then branch.
          // A `val`/parameter narrows outright (addNarrowing); a `var` narrows
          // flow-sensitively (addFlowNarrowing) — a reassignment in the body clears
          // it from that point on (AssignmentTyping calls clearFlowNarrowing). We
          // exclude a var reassigned in the CONDITION or the UPDATE: both re-run
          // each iteration and are not reliably non-null at body entry (the update
          // is the continue target and runs before the re-test). The narrowing is
          // bounded to the body by the save/restore, so it never leaks into the
          // update expression (typed above) or past the loop.
          if (node.condition != null) {
            val narrowing = body.extractNarrowing(node.condition, context)
            val condReassigned = bodyContext.assignedNames(node.condition)
            val updateReassigned =
              if (node.update != null) bodyContext.assignedNames(node.update) else Set.empty[String]
            narrowing.positive.foreach { case (name, tp) =>
              context.addNarrowing(name, tp)
            }
            narrowing.mutablePositive
              .filter { case (name, _) => !condReassigned.contains(name) && !updateReassigned.contains(name) }
              .foreach { case (name, tp) => context.addFlowNarrowing(name, tp) }
          }

          val result = context.openScope {
            loopVarShadow match {
              case Some((name, outerBinding)) =>
                context.add(name, outerBinding.tp, isMutable = false)
                val shadowBinding = context.lookupOnlyCurrentScope(name)
                new StatementBlock(assign(shadowBinding, ref(outerBinding)), translate(node.block, context))
              case None =>
                translate(node.block, context)
            }
          }
          context.restoreNarrowings(savedNarrowings)
          result
        }
        // The update is the continue target, not part of the body: continue
        // must run it before re-testing the condition (otherwise a for-loop
        // continue skips the increment and loops forever)
        val updateStmt = if (update != null) new ExpressionActionStatement(update) else null
        new StatementBlock(init.location, init, new ConditionalLoop(node.location, condition, loop, isPostTest = false, label = null, update = updateStmt))
      }
    case node: AST.IfExpression =>
      context.openScope {
        val condition = ensureBooleanCondition(node.condition, typed(node.condition, context))

        // Smart cast: extract narrowing info and apply it to branches
        val narrowing = body.extractNarrowing(node.condition, context)
        val savedNarrowings = context.saveNarrowings()

        // Flow-sensitive narrowing for a reassignable `var` (issues #288/#289):
        // apply it at the start of a branch when the condition does not reassign
        // the var. Inside the branch it lasts until the var is reassigned
        // (FlowNarrowingGuard, applied per block element).
        val condReassigned = bodyContext.assignedNames(node.condition)
        def safeMutableNarrowings(m: Map[String, Type], branch: AST.BlockExpression): Map[String, Type] =
          if (m.isEmpty) Map.empty
          else m.filter { case (name, _) => !condReassigned.contains(name) }

        // Apply positive narrowings for then-block
        narrowing.positive.foreach { case (name, tp) =>
          context.addNarrowing(name, tp)
        }
        safeMutableNarrowings(narrowing.mutablePositive, node.thenBlock).foreach { case (name, tp) =>
          context.addFlowNarrowing(name, tp)
        }
        val thenBlock = translate(node.thenBlock, context)
        context.restoreNarrowings(savedNarrowings)

        // Apply negative narrowings for else-block
        val elseBlock = if (node.elseBlock == null) null else {
          narrowing.negative.foreach { case (name, tp) =>
            context.addNarrowing(name, tp)
          }
          safeMutableNarrowings(narrowing.mutableNegative, node.elseBlock).foreach { case (name, tp) =>
            context.addFlowNarrowing(name, tp)
          }
          val result = translate(node.elseBlock, context)
          context.restoreNarrowings(savedNarrowings)
          result
        }

        // Guard-clause smart cast: when a branch always exits (return/throw/
        // break/continue), the opposite condition holds for the rest of the
        // enclosing block, so keep that narrowing in effect. The enclosing
        // block bounds it (it saves/restores narrowings around its elements).
        //   if x == null { return } ; x.foo()   // x narrowed to non-null
        //   if x != null { } else { return } ; x.foo()
        if (node.elseBlock == null) {
          if (isTerminating(thenBlock)) {
            narrowing.negative.foreach { case (name, tp) => context.addNarrowing(name, tp) }
          }
        } else if (isTerminating(elseBlock) && !isTerminating(thenBlock)) {
          narrowing.positive.foreach { case (name, tp) => context.addNarrowing(name, tp) }
        }

        if (condition != null) new IfStatement(condition, thenBlock, elseBlock) else new NOP(node.location)
      }
    case node: AST.LocalVariableDeclaration =>
      val binding = context.lookupOnlyCurrentScope(node.name)
      if (binding != null) {
        bodyContext.report(DUPLICATE_LOCAL_VARIABLE, node, node.name)
        return new NOP(node.location)
      }
      if (node.typeRef == null) {
        val inferred = typed(node.init, context).getOrElse(null)
        if (inferred == null) {
          // The initializer failed to type (already reported) and there is no
          // declared type to fall back on, so the name cannot be bound. Remember
          // it so later references stay silent instead of repeating a misleading
          // "variable is not found" once per use (issue #333).
          context.recordFailedDeclaration(node.name)
          return new NOP(node.location)
        }
        // `x <- Result::ok(null)` gives the bind's lambda parameter the type `Object` (a Java
        // type variable with an uninformative argument), so the `val` the rewriter makes from it
        // is an `Object` too, not the null type, which would warn W0012 where it flows (#2537).
        val inferredType =
          if (inferred.`type`.isNullType && AST.hasModifier(node.modifiers, AST.M_DO_BINDING)) bodyContext.rootClass
          else inferred.`type`
        if (inferredType == BasicType.VOID) {
          bodyContext.report(INCOMPATIBLE_TYPE, node.init, bodyContext.rootClass, inferredType, SemanticErrorReporter.VoidInitializerHint(node.name, BlockElementLowering.isCallExpression(node.init)))
          context.recordFailedDeclaration(node.name)
          return new NOP(node.location)
        }
        // A do-block bind's lambda parameter may reuse an outer name without W0005, so the
        // `val` the rewriter makes from `x <- Result::ok(e)` may too (#2537).
        if (!AST.hasModifier(node.modifiers, AST.M_DO_BINDING))
          typing.checkAndReportShadowing(node.name, node.location, context)
        // A `var` never reassigned in its enclosing body is effectively final,
        // so it can be smart-cast like a `val` (issue #273). `val` (final) is
        // always immutable regardless.
        val mutable = !Modifier.isFinal(node.modifiers) && context.isReassigned(node.name)
        val index = context.add(node.name, inferredType, isMutable = mutable)
        // `val n = xs[0]` of a `List[Int]`: a later `f(n)` unboxes a value that is never null (#3610).
        // A Java list can hold null whatever its type says (`Arrays::asList(new Integer[2])`),
        // so an element read counts only from a collection Onion made (RFC #3612).
        if (!mutable && isBoxType(inferredType) && body.knownNonNullBoxed(inferred) &&
            body.elementReadReceiver(inferred).forall(body.onionMadeCollection))
          context.markKnownNonNull(node.name)
        if (!mutable && body.onionMadeCollection(inferred)) context.markElementsNonNull(node.name)
        // Likewise no W0001: the bind's lambda parameter was never checked for being unused.
        if (!AST.hasModifier(node.modifiers, AST.M_DO_BINDING))
          context.recordDeclaration(node.name, node.location)
        new ExpressionActionStatement(new SetLocal(node.location, 0, index, inferredType, inferred))
      } else {
        val lhsTypeOpt = mapFrom(node.typeRef)
        if (lhsTypeOpt.isEmpty) {
          // The declared type failed to resolve (E0003 already reported).
          // Register the binding anyway — at the initializer's type when it can
          // be typed, otherwise Object — so later references to this variable
          // resolve instead of cascading a spurious E0002 through the rest of
          // the block (error recovery, cf. issue #257).
          val recoveryType =
            (if (node.init != null) typed(node.init, context).map(_.`type`) else None)
              .filter(t => t != null && t != BasicType.VOID && !t.isBottomType)
              .getOrElse(bodyContext.rootClass)
          typing.checkAndReportShadowing(node.name, node.location, context)
          val mutable = !Modifier.isFinal(node.modifiers) && context.isReassigned(node.name)
          context.add(node.name, recoveryType, isMutable = mutable)
          context.recordDeclaration(node.name, node.location)
          return new NOP(node.location)
        }
        val lhsType = lhsTypeOpt.get
        // A local `def`: its name is bound before the closure is typed, so the body may call
        // itself. The slot is declared first and filled second; when the body does capture
        // the name, the first store makes the box the closure then shares.
        if (AST.hasModifier(node.modifiers, AST.M_LOCAL_DEF)) {
          typing.checkAndReportShadowing(node.name, node.location, context)
          val index = context.add(node.name, lhsType, isMutable = false)
          context.recordDeclaration(node.name, node.location)
          val declare = new ExpressionActionStatement(new SetLocal(node.location, 0, index, lhsType, defaultValue(lhsType)))
          return typed(node.init, context, lhsType).map(v => processAssignable(node.init, lhsType, v)) match {
            case Some(value) if value != null =>
              new StatementBlock(node.location, declare, new ExpressionActionStatement(new SetLocal(node.location, 0, index, lhsType, value)))
            case _ => new NOP(node.location)
          }
        }
        // A local `val` without an initializer can never be usefully assigned
        // (reassignment of a val is E0036), so reading it would silently yield
        // the JVM default (null/0) or an NPE. Reject it up front (issue #280).
        // Top-level `val` declarations become static fields and set
        // `allowUninitializedLocal`, so they keep their field-init behavior.
        if (node.init == null && Modifier.isFinal(node.modifiers) && !context.allowUninitializedLocal) {
          bodyContext.report(VAL_REQUIRES_INITIALIZER, node, node.name)
          typing.checkAndReportShadowing(node.name, node.location, context)
          context.add(node.name, lhsType, isMutable = false)
          context.recordDeclaration(node.name, node.location)
          return new NOP(node.location)
        }
        // Type the initializer BEFORE the variable is in scope, so `val x: T = x`
        // is a clean "variable not found" error rather than loading an
        // uninitialized slot (VerifyError). Matches the no-annotation branch.
        //
        // When the initializer itself is a type error (E0000) or otherwise fails
        // to type, register the binding at its DECLARED type anyway, so later
        // references to this variable resolve instead of cascading a spurious
        // E0002 through the rest of the block (issue #257). A placeholder default
        // value stands in for codegen, which never runs once an error is
        // reported.
        val (typedValue, failed): (Term, Boolean) =
          if (node.init != null) {
            typed(node.init, context, lhsType) match {
              case None => (defaultValue(lhsType), true)
              case Some(v) =>
                val value = processAssignable(node.init, lhsType, v)
                if (value == null) (defaultValue(lhsType), true) else (value, false)
            }
          } else (defaultValue(lhsType), false)
        typing.checkAndReportShadowing(node.name, node.location, context)
        // A `var` never reassigned in its enclosing body is effectively final,
        // so it can be smart-cast like a `val` (issue #273).
        val mutable = !Modifier.isFinal(node.modifiers) && context.isReassigned(node.name)
        val index = context.add(node.name, lhsType, isMutable = mutable)
        context.recordDeclaration(node.name, node.location)
        if (failed) new NOP(node.location)
        else new ExpressionActionStatement(new SetLocal(node.location, 0, index, lhsType, typedValue))
      }
    case node: AST.DestructuringDeclaration =>
      translateDestructuring(node, context)
    case node: AST.ReturnExpression =>
      val returnType = context.returnType
      if (context.collectingReturnTypes) {
        if (node.result == null) {
          context.collectReturnType(BasicType.VOID)
          new Return(node.location, null)
        } else {
          typed(node.result, context) match {
            case None =>
              new Return(node.location, null)
            case Some(returned) =>
              context.collectReturnType(returned.`type`)
              new Return(node.location, returned)
          }
        }
      } else if (node.result == null) {
        val expected = BasicType.VOID
        if (returnType != expected && context.bareReturnYieldsNull) new Return(node.location, new NullValue(node.location))
        else {
          if (returnType != expected) bodyContext.report(CANNOT_RETURN_VALUE, node, returnType)
          new Return(node.location, null)
        }
      } else {
        typed(node.result, context, returnType) match {
          case None =>
            new Return(node.location, null)
          case Some(returned) if returned.`type` == BasicType.VOID =>
            bodyContext.report(CANNOT_RETURN_VALUE, node, returnType)
            new Return(node.location, null)
          case Some(returned) =>
            val value = processAssignable(node.result, returnType, returned)
            if (value == null) new Return(node.location, null) else new Return(node.location, value)
        }
      }
    case node: AST.SelectExpression =>
      // Delegate to ControlExpressionTyping which handles all pattern types.
      // asStatement = true: the select's value is unused here, so branches need
      // not unify (mixed value/void is fine), mirroring if/else in statement
      // position (issue #297). Wrapping the whole select term (rather than
      // unwrapping to its inner statement) preserves its BOTTOM type when every
      // branch terminates, so definitelyReturns still recognizes it (E0067).
      body.controlExpressionTyping.typeSelectExpression(node, context, asStatement = true).map { e =>
        typing.put(node, e)
        new ExpressionActionStatement(node.location, e)
      }.getOrElse(new NOP(node.location))
    case node: AST.SynchronizedExpression =>
      // SynchronizedExpression is now handled as an expression (SynchronizedTerm)
      // This case converts it to a statement for contexts that need ActionStatement
      context.openScope {
        val lock = typed(node.condition, context).getOrElse(null)
        lock match {
          case null => new NOP(node.location)
          case _ =>
            lock.`type` match {
              case nullable: NullableType =>
                bodyContext.report(NULLABLE_MEMBER_ACCESS, node.condition, nullable.displayName, "synchronized")
                new NOP(node.location)
              case _ if lock.isBasicType =>
                bodyContext.report(INCOMPATIBLE_TYPE, node.condition, bodyContext.load("java.lang.Object"), lock.`type`)
                new NOP(node.location)
              case _ =>
                val block = translate(node.block, context)
                new Synchronized(node.location, lock, block)
            }
        }
      }
    case node: AST.ThrowExpression =>
      val expressionOpt = typed(node.target, context)
      for (expression <- expressionOpt) {
        val expected = bodyContext.load("java.lang.Throwable")
        val detected = expression.`type`
        detected match {
          case nullable: NullableType =>
            bodyContext.report(NULLABLE_MEMBER_ACCESS, node, nullable.displayName, "throw")
          case _ if !TypeRules.isSuperType(expected, detected) =>
            bodyContext.report(INCOMPATIBLE_TYPE, node, expected, detected)
          case _ =>
        }
      }
      new Throw(node.location, expressionOpt.getOrElse(null))
    case node: AST.TryExpression =>
      // リソースを処理（try-with-resources）
      val resourceBindings = scala.collection.mutable.ArrayBuffer[(ClosureLocalBinding, Term)]()
      val autoCloseable = bodyContext.load("java.lang.AutoCloseable")

      context.openScope {
        for (resource <- node.resources) {
          val initOpt = typed(resource.init, context)
          initOpt.foreach { init =>
            val resourceTypeOpt =
              if (resource.typeRef != null) mapFrom(resource.typeRef)
              else Some(init.`type`)

            resourceTypeOpt.foreach { resourceType =>
              // Always add the variable to scope so it can be referenced in try block
              val index = context.add(resource.name, resourceType, isMutable = false)
              val binding = new ClosureLocalBinding(0, index, resourceType, isMutable = false)

              resourceType match {
                case nullable: NullableType =>
                  bodyContext.report(NULLABLE_MEMBER_ACCESS, resource, nullable.displayName, "resource")
                case _ if TypeRules.isSuperType(autoCloseable, resourceType) =>
                  resourceBindings += ((binding, init))
                case _ =>
                  // Report error but still allow the variable to be used
                  bodyContext.report(INCOMPATIBLE_TYPE, resource, autoCloseable, resourceType)
              }
            }
          }
        }

        val tryStatement = translate(node.tryBlock, context)
        val binds = new Array[ClosureLocalBinding](node.recClauses.length)
        val catchBlocks = new Array[ActionStatement](node.recClauses.length)
        val catchTypes = new Array[Type](node.recClauses.length)
        val catchTypesValid = new Array[Boolean](node.recClauses.length)
        for (i <- 0 until node.recClauses.length) {
          val (argument, body) = node.recClauses(i)
          context.openScope {
            val argType = addArgument(argument, context)
            catchTypes(i) = argType
            val expected = bodyContext.load("java.lang.Throwable")
            argType match {
              case nullable: NullableType =>
                bodyContext.report(NULLABLE_MEMBER_ACCESS, argument, nullable.displayName, "catchType")
                catchTypesValid(i) = false
              case _ if !TypeRules.isSuperType(expected, argType) =>
                bodyContext.report(INCOMPATIBLE_TYPE, argument, expected, argType)
                catchTypesValid(i) = false
              case _ =>
                catchTypesValid(i) = true
            }
            DuplicationChecks.checkUnreachableCatchClause(bodyContext, node.recClauses, catchTypes, catchTypesValid, i, argument, argType, body)
            binds(i) = context.lookupOnlyCurrentScope(argument.name)
            catchBlocks(i) = translate(body, context)
          }
        }
        // Handle finally block
        val finallyStatement = if (node.finBlock != null) translate(node.finBlock, context) else null
        new Try(node.location, resourceBindings.toArray, tryStatement, binds, catchBlocks, finallyStatement)
      }
    case node: AST.WhileExpression =>
      context.openScope {
        val condition = ensureBooleanCondition(node.condition, typed(node.condition, context))
        val savedNarrowings = context.saveNarrowings()

        // #303: the body runs only when the condition is true, so narrow it in
        // the body exactly like the `if`-then branch does (same condition→body
        // narrowing). A `val`/parameter narrows outright (addNarrowing); a `var`
        // narrows flow-sensitively (addFlowNarrowing), which is FLOW-SENSITIVE:
        //   while cur != null { use(cur); cur = cur.next() }
        // the use before the reassignment sees the non-null narrowing and the
        // reassignment clears it from that point on (AssignmentTyping calls
        // clearFlowNarrowing), so a use AFTER the reassignment correctly fails.
        // We deliberately do NOT pre-filter on "reassigned anywhere in the body"
        // — that would wrongly drop the narrowing for the linked-list pattern,
        // whose whole point is the `cur = cur.next()` advance. The #288
        // closure-escape safety is preserved separately: typing a closure body
        // runs under withoutFlowNarrowings, so a flow-narrowed var captured by a
        // closure in the body is not narrowed inside the closure. We only exclude
        // a var reassigned in the CONDITION itself (it is not reliably non-null
        // at body entry), matching the if/&& handling of #288/#289/#294.
        val narrowing = body.extractNarrowing(node.condition, context)
        val condReassigned = bodyContext.assignedNames(node.condition)
        narrowing.positive.foreach { case (name, tp) =>
          context.addNarrowing(name, tp)
        }
        narrowing.mutablePositive
          .filter { case (name, _) => !condReassigned.contains(name) }
          .foreach { case (name, tp) => context.addFlowNarrowing(name, tp) }

        // #289: `while ((v = e) != null) { body }` assigns v then checks it is
        // non-null, so v is non-null at the top of every iteration. Narrow v
        // flow-sensitively at the start of the body (dropped if the body
        // reassigns v). Bounded by this while's scope.
        assignInConditionNonNullTarget(node.condition, context).foreach { case (name, tp) =>
          context.addFlowNarrowing(name, tp)
        }
        val thenBlock = context.openLoop {
          translate(node.block, context)
        }
        context.restoreNarrowings(savedNarrowings)
        if (condition == null) new NOP(node.location)
        else new ConditionalLoop(node.location, condition, thenBlock)
      }
    case node: AST.DoWhileExpression =>
      context.openScope {
        val body = context.openLoop {
          translate(node.block, context)
        }
        val condition = ensureBooleanCondition(node.condition, typed(node.condition, context))
        if (condition == null) new NOP(node.location)
        else new ConditionalLoop(node.location, condition, body, isPostTest = true)
      }
    case node: AST.Expression =>
      typed(node, context).map(termToStatement(node, _)).getOrElse(new NOP(node.location))
  }

  /**
   * Recognizes an assign-in-condition null test `(v = e) != null` (or the
   * mirror `null != (v = e)`) whose target `v` is a mutable nullable local, and
   * returns `(v, nonNullType)` so the loop body can narrow it (issue #289).
   * Returns None for any other shape.
   */
  private def assignInConditionNonNullTarget(
    condition: AST.Expression, context: LocalContext
  ): Option[(String, Type)] = {
    def targetOf(e: AST.Expression): Option[String] = e match {
      case AST.Assignment(_, id: AST.Id, _) => Some(id.name)
      case _ => None
    }
    val nameOpt = condition match {
      case AST.NotEqual(_, lhs, AST.NullLiteral(_)) => targetOf(lhs)
      case AST.NotEqual(_, AST.NullLiteral(_), rhs) => targetOf(rhs)
      case _ => None
    }
    nameOpt.flatMap { name =>
      val binding = context.lookup(name)
      if (binding == null || !binding.isMutable) None
      else binding.tp match {
        case n: NullableType => Some((name, n.innerType))
        case tv: TypeVariableType if tv.nullability == Nullability.Nullable => Some((name, tv.nonNullView))
        case _ => None
      }
    }
  }

  private def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)

  private def addArgument(arg: AST.Argument, context: LocalContext): Type =
    body.addArgument(arg, context)

  /**
   * Binds a foreach element variable, refining a bare-generic annotation to
   * the collection's actual element type. `foreach (k, v) in map` desugars to
   * `foreach __e: Map$Entry in map.entrySet() { val k = __e.getKey(); ... }`,
   * but the desugar can only name the raw `Map$Entry` at parse time, so its
   * getKey/getValue return the unsubstituted type variables. Recovering the
   * element type from the collection (`Set[Map.Entry[K, V]]`) restores K and V.
   */
  private def addForeachElement(arg: AST.Argument, collection: Term, context: LocalContext, isMutable: Boolean): Unit = {
    if (context.lookupOnlyCurrentScope(arg.name) != null) {
      bodyContext.report(DUPLICATE_LOCAL_VARIABLE, arg, arg.name)
    } else if (arg.typeRef == null) {
      // `foreach x in xs`: no annotation, so x takes the collection's element type.
      // The collection failed to type (already reported): the name cannot be bound,
      // so remember it and keep its uses silent instead of a spurious E0002 (#3321).
      if (collection != null) {
        context.add(arg.name, inferredElementType(collection.`type`), isMutable)
        // `foreach s in [1, 2]`: the element of a `List[Int]` (or a range) is never null (#3610).
        // Only when Onion made the collection: a Java `List<Integer>` may hold nulls (RFC #3612).
        if (!isMutable && iterableElementType(collection.`type`).exists(isBoxType) &&
            body.onionMadeCollection(collection))
          context.markKnownNonNull(arg.name)
      } else context.recordFailedDeclaration(arg.name)
    } else typing.mapFrom(arg.typeRef) match { // raw-exempt: `foreach (k,v)` desugars to a raw Map$Entry placeholder that refineElementType restores
      case Some(annotated) =>
        val elementType = if (collection == null) annotated else refineElementType(annotated, collection.`type`)
        context.add(arg.name, elementType, isMutable)
      case None => context.recordFailedDeclaration(arg.name) // E0003 already reported
    }
  }

  /**
   * Refine a raw-generic element annotation to the collection's element type
   * when they are the same class applied with arguments. Conservative: leaves
   * explicit applied annotations and differing classes untouched, so ordinary
   * `foreach x: T in coll` is unaffected.
   */
  private def refineElementType(annotated: Type, collectionType: Type): Type = annotated match {
    case rawAnno: ClassType if !rawAnno.isInstanceOf[AppliedClassType] =>
      iterableElementType(collectionType) match {
        case Some(applied: AppliedClassType) if applied.raw.name == rawAnno.name => applied
        case _ => annotated
      }
    case _ => annotated
  }

  private def actualElementType(collectionType: Type): Type = inferredElementType(collectionType)

  /** An annotated loop variable means `element as T`: it is rejected only where that
   *  cast is (#2946). So `foreach a: Int in strings` is an error, while a widening
   *  (`foreach i: Long in 1..3`), a narrowing (`String` over `List[Object]`) and an
   *  interface over a non-final class (`Runnable` over `List[Base]`) still compile. */
  private def annotationUnrelatedToElements(arg: AST.Argument, annotated: Type, collectionType: Type): Boolean =
    arg.typeRef != null && {
      val actual = actualElementType(collectionType)
      (actual ne bodyContext.rootClass) && !body.isValidCast(actual, annotated)
    }

  /** The type an unannotated foreach variable takes: an array's component type, an
   *  Iterable's element type, else Object (a raw collection, or a non-iterable one
   *  whose own error the loop reports). */
  private def inferredElementType(collectionType: Type): Type = collectionType match {
    case at: ArrayType =>
      if (at.dimension == 1) at.component else bodyContext.table.loadArray(at.component, at.dimension - 1)
    case _ =>
      iterableElementType(collectionType).map(TypeCheckingHelpers.effectiveType).getOrElse(bodyContext.rootClass)
  }

  /** The element type of a collection, via its java.lang.Iterable view. */
  private def iterableElementType(tp: Type): Option[Type] = tp match {
    // `[T extends Iterable[Int]]`: the bound carries the element type.
    case tv: TypeVariableType => iterableElementType(tv.upperBound)
    case ct: ClassType =>
      bodyContext.table.appliedViewsOf(ct)(AppliedTypeViews.collectAppliedViewsFrom(ct)).collectFirst {
        case (raw, applied) if raw.name == "java.lang.Iterable" && applied.typeArguments.nonEmpty =>
          applied.typeArguments.head
      }
    case _ => None
  }

  private val boxTypeNames: Set[String] = Set(
    "java.lang.Integer", "java.lang.Long", "java.lang.Double", "java.lang.Float",
    "java.lang.Short", "java.lang.Byte", "java.lang.Character", "java.lang.Boolean"
  )

  /** A box class itself (`Integer`), not `Integer?` or a type variable. */
  private def isBoxType(tp: Type): Boolean = tp match {
    case ct: ClassType if !ct.isInstanceOf[AppliedClassType] => boxTypeNames.contains(ct.name)
    case _ => false
  }

  private def processAssignable(node: AST.Node, expected: Type, term: Term): Term =
    body.processAssignable(node, expected, term)

  private def defaultValue(typeRef: Type): Term =
    body.defaultValue(typeRef)

  // Local declaration positions (local var / try-resource / foreach element
  // annotations) forbid raw generic types.
  private def mapFrom(typeNode: AST.TypeNode): Option[Type] =
    typing.mapFromDeclared(typeNode)

  private def findMethod(node: AST.Node, target: ObjectType, name: String): Method =
    body.findMethod(node, target, name)

  /** The `prelude` of a pair foreach whose target is not a Map: E0103 was reported. */
  private val PairForeachRejected: ActionStatement = new NOP(null: Location)

  /**
   * `foreach (a, b) in xs` is rewritten to a walk over `xs.entrySet()` before typing. Types
   * `xs` once, whatever its form (a name, a call, a literal), into a fresh local, then
   * resolves `entrySet()` on that local without reporting. A declared, inherited or
   * `extension` `entrySet()` keeps working. When none resolves and `xs` is not a Map, this
   * is one E0103 at the `foreach`, instead of "entrySet() not found" and an operator error
   * on `K, V`, names the user never wrote (#2301). A Map or a nullable target keeps the
   * ordinary error. Returns the collection term and the statement storing `xs`, or None
   * for any other foreach.
   */
  private def pairForeachCollection(node: AST.ForeachExpression, context: LocalContext): Option[(Term, ActionStatement)] =
    (node.arg.name == AST.ForeachEntryName, node.collection) match {
      case (true, call @ AST.MethodCall(_, target, "entrySet", Nil, _)) if target != null =>
        Some(typed(target, context) match {
          // The target's own error is reported; its entries' `K, V` would only add noise.
          case None => (null, PairForeachRejected)
          case Some(targetTerm) =>
            val name = context.add(targetTerm.`type`)
            val local = context.lookupOnlyCurrentScope(name)
            val store = new ExpressionActionStatement(new SetLocal(local, targetTerm))
            val entrySet = new AST.MethodCall(call.location, AST.Id(call.location, name), "entrySet", Nil)
            typing.withSuppressedReporting(typed(entrySet, context)) match {
              case Some(collection) => (collection, store)
              case None if isMapType(targetTerm.`type`) || targetTerm.`type`.isInstanceOf[NullableType] =>
                typed(entrySet, context) match {
                  case Some(collection) => (collection, store)
                  case None => (null, PairForeachRejected)
                }
              case None =>
                bodyContext.report(FOREACH_PAIR_NOT_MAP, node, targetTerm.`type`)
                (null, PairForeachRejected)
            }
        })
      case _ => None
    }

  /** True when the value is a java.util.Map (which has no iterator()). */
  private def isMapType(tp: Type): Boolean =
    TypeRules.isSuperType(bodyContext.load("java.util.Map"), tp)

  /** `foreach a: Long in ints` reads each element as the annotation says: the cast `as`
   *  would (widen, narrow, box, unbox); a loop with no conversion to make is unchanged (#2984). */
  private def arrayElementAs(element: Term, target: Type): Term =
    if (element.`type` == target) element else body.castTerm(element, target)

  private def indexref(bind: ClosureLocalBinding, value: Term): Term =
    new RefArray(new RefLocal(bind), value)

  private def assign(bind: ClosureLocalBinding, value: Term): ActionStatement =
    new ExpressionActionStatement(new SetLocal(bind, value))

  private def ref(bind: ClosureLocalBinding): Term =
    new RefLocal(bind)

  /**
   * Attaches a label to the loop produced by translating a labeled
   * statement. for/foreach lower to a block whose last statement is the
   * loop, so the search recurses into trailing positions.
   */
  private def attachLoopLabel(stmt: ActionStatement, name: String): ActionStatement = stmt match {
    case loop: ConditionalLoop =>
      new ConditionalLoop(loop.location, loop.condition, loop.stmt, loop.isPostTest, name, loop.update)
    case block: StatementBlock if block.statements.nonEmpty =>
      val relabeled = block.statements.dropRight(1) :+ attachLoopLabel(block.statements.last, name)
      new StatementBlock(relabeled.toIndexedSeq*)
    case other => other
  }

  private def termToStatement(node: AST.Node, term: Term): ActionStatement = term match {
    case stmtTerm: StatementTerm => stmtTerm.statement
    case _ =>
      DiscardedBuilderResultCheck.check(typing, bodyContext, node, term)
      new ExpressionActionStatement(node.location, term)
  }

  /** `List.get(int)` when `tp` is a `java.util.List`, for positional destructuring. */
  private def listGet(tp: Type): Option[Method] = tp match {
    case ct: ClassType =>
      bodyContext.table.load("java.util.List") match {
        case Some(listType) if TypeRules.isSuperType(listType, ct) =>
          ct.methods("get").find(m => m.arguments.length == 1 && m.arguments(0) == BasicType.INT && !Modifier.isStatic(m.modifier))
        case _ => None
      }
    case _ => None
  }

  /**
   * `val (a, b) = aList` binds the i-th name to `aList.get(i)`, typed as the List's
   * element type. The count is unknown statically: a shorter list throws
   * IndexOutOfBoundsException at `get`, and extra elements are ignored.
   */
  private def destructureList(
    node: AST.DestructuringDeclaration,
    context: LocalContext,
    initTerm: Term,
    initType: Type,
    get: Method
  ): ActionStatement = {
    val elementType = iterableElementType(initType).map(TypeCheckingHelpers.effectiveType).getOrElse(bodyContext.rootClass)
    val statements = Buffer[ActionStatement]()
    val tmpIndex = context.add(context.newName, initType, isMutable = false)
    statements += new ExpressionActionStatement(new SetLocal(node.location, 0, tmpIndex, initType, initTerm))
    var i = 0
    while (i < node.names.length) {
      val name = node.names(i)
      if (context.lookupOnlyCurrentScope(name) != null) {
        bodyContext.report(DUPLICATE_LOCAL_VARIABLE, node, name)
        return new NOP(node.location)
      }
      typing.checkAndReportShadowing(name, node.location, context)
      val index = context.add(name, elementType, isMutable = !Modifier.isFinal(node.modifiers))
      context.recordDeclaration(name, node.location)
      val call = new Call(new RefLocal(0, tmpIndex, initType), get, Array[Term](new IntValue(i)))
      statements += new ExpressionActionStatement(
        new SetLocal(node.location, 0, index, elementType, TypeSubst.withCast(call, elementType)))
      i += 1
    }
    new StatementBlock(statements.toIndexedSeq*)
  }

  /**
   * val (a, b) = expr — evaluates expr once into a synthetic local, then
   * binds each name to the corresponding positional component (record
   * components in declaration order, or getKey/getValue for Map.Entry).
   */
  private def translateDestructuring(node: AST.DestructuringDeclaration, context: LocalContext): ActionStatement = {
    val initTermOpt = typed(node.init, context)
    if (initTermOpt.isEmpty) return new NOP(node.location)
    val initTerm = initTermOpt.get
    val initType = initTerm.`type`

    def zeroArg(ct: ClassType, name: String): Option[Method] =
      ct.methods(name).find(m => m.arguments.isEmpty && !Modifier.isStatic(m.modifier))

    def accessors(tp: Type): Option[Seq[(Method, Type)]] = tp match {
      case ct: ClassType =>
        val raw = ct match {
          case a: AppliedClassType => a.raw
          case c => c
        }
        raw match {
          case d: ClassDefinition if d.recordComponents.isDefined =>
            val comps = d.recordComponents.get.toSeq
            val resolved = comps.flatMap { case (compName, _) =>
              zeroArg(ct, compName).map(m => (m, TypeSubst.withClassOnly(m.returnType, ct)))
            }
            if (resolved.length == comps.length) Some(resolved) else None
          case _ =>
            bodyContext.table.load("java.util.Map$Entry") match {
              case Some(entryType) if TypeRules.isSuperType(entryType, ct) =>
                for {
                  k <- zeroArg(ct, "getKey")
                  v <- zeroArg(ct, "getValue")
                } yield Seq((k, TypeSubst.withClassOnly(k.returnType, ct)), (v, TypeSubst.withClassOnly(v.returnType, ct)))
              case _ => None
            }
        }
      case _ => None
    }

    initType match {
      case nullable: NullableType =>
        // A nullable initializer (`Point?`, never null-checked) cannot be
        // destructured directly. Report the same null-safety error the
        // equivalent member access (`p.x`) and indexing (`b[i]`) already
        // report, mirroring MemberSelectionResolutionSupport.normalizeTarget
        // and ConstructionTyping.typeIndexing, instead of letting it fall
        // through accessors() into the misleading NOT_A_RECORD_TYPE below.
        bodyContext.report(NULLABLE_MEMBER_ACCESS, node.init, nullable.displayName)
        return new NOP(node.location)
      case _ =>
    }

    listGet(initType) match {
      case Some(get) => return destructureList(node, context, initTerm, initType, get)
      case None =>
    }

    accessors(initType) match {
      case None =>
        bodyContext.report(NOT_A_RECORD_TYPE, node.init, initType.displayName)
        new NOP(node.location)
      case Some(components) =>
        if (components.length != node.names.length) {
          bodyContext.report(WRONG_BINDING_COUNT, node, Int.box(components.length), Int.box(node.names.length), initType.displayName)
          return new NOP(node.location)
        }
        val statements = Buffer[ActionStatement]()
        val tmpIndex = context.add(context.newName, initType, isMutable = false)
        statements += new ExpressionActionStatement(new SetLocal(node.location, 0, tmpIndex, initType, initTerm))
        val namedComponents = node.names.zip(components)
        var i = 0
        while (i < namedComponents.length) {
          val (name, (method, compType)) = namedComponents(i)
          if (context.lookupOnlyCurrentScope(name) != null) {
            bodyContext.report(DUPLICATE_LOCAL_VARIABLE, node, name)
            return new NOP(node.location)
          }
          typing.checkAndReportShadowing(name, node.location, context)
          val index = context.add(name, compType, isMutable = !Modifier.isFinal(node.modifiers))
          context.recordDeclaration(name, node.location)
          val call = new Call(new RefLocal(0, tmpIndex, initType), method, Array.empty[Term])
          val value = TypeSubst.withCast(call, compType)
          statements += new ExpressionActionStatement(new SetLocal(node.location, 0, index, compType, value))
          i += 1
        }
        new StatementBlock(statements.toIndexedSeq*)
    }
  }
}

object BlockElementLowering {
  /** Whether a `val`'s initializer is a call, which decides the wording of the void hint (#3544). */
  private[typing] def isCallExpression(e: AST.Expression): Boolean = e match
    case _: AST.MethodCall | _: AST.SafeMethodCall | _: AST.UnqualifiedMethodCall | _: AST.StaticMethodCall |
         _: AST.TraitMethodCall | _: AST.SuperMethodCall => true
    case _ => false
}
