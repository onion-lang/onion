package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import scala.util.boundary, boundary.break

/**
 * Types `try` expressions (including try-with-resources and finally blocks)
 * and `synchronized` expressions.
 */
/** `try` and `synchronized` typed. `OnionTryExpressions.on` implements it; [[TryExpressionTyping]] is its stand-in. */
trait TryExpressions {
  /** The typed expression; null when it fails (its error reported). */
  def typeTry(node: AST.TryExpression, context: LocalContext, expected: Type): Term
  def typeSynchronized(node: AST.SynchronizedExpression, context: LocalContext): Term
}

object TryExpressions {
  private val chosen: Class[?] =
    if (System.getProperty("onion.tryexpressions", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionTryExpressions")
      catch { case _: ClassNotFoundException => null }
  def create(host: BodyHost): TryExpressions =
    if (chosen == null) null
    else chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[TryExpressions]
}

final class TryExpressionTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass,
  private val control: ControlExpressionTyping
) {
  private val inOnion: TryExpressions = TryExpressions.create(new BodyHost(bodyContext, body))

  def typeTryExpression(node: AST.TryExpression, context: LocalContext, expected: Type = null): Option[Term] =
    if (inOnion != null && !StandIns.forced) Option(inOnion.typeTry(node, context, expected))
    else standInTypeTryExpression(node, context, expected)

  private def standInTypeTryExpression(node: AST.TryExpression, context: LocalContext, expected: Type): Option[Term] = boundary {
    // Thread the expected result type into the try body and each catch body so an
    // under-determined empty collection literal there (`try { [] } catch e { [1] }`)
    // target-types its element type from the expected type, mirroring if/else,
    // select, and argument/block-trailing positions (issue #301). The finally block
    // does NOT participate in the value (its result is discarded), so it is typed
    // without an expected type. A null expected leaves branch typing unchanged.
    val branchExpected: Type =
      if (expected != null && !expected.isBottomType && expected != BasicType.VOID) expected else null
    // リソースを処理（try-with-resources）
    val resourceBindings = scala.collection.mutable.ArrayBuffer[(ClosureLocalBinding, Term)]()
    val autoCloseable = bodyContext.load("java.lang.AutoCloseable")
    var resourceFailed = false

    context.openScope {
      for (resource <- node.resources) {
        val initOpt = typed(resource.init, context)
        initOpt match {
          case None =>
            resourceFailed = true
          case Some(init) =>
            val resourceTypeOpt =
              if (resource.typeRef != null) typing.mapFrom(resource.typeRef)
              else Some(init.`type`)

            resourceTypeOpt match {
              case Some(resourceType) =>
                // Always add the variable to scope so it can be referenced in try block
                val index = context.add(resource.name, resourceType, isMutable = false)
                val binding = new ClosureLocalBinding(0, index, resourceType, isMutable = false)

                // AutoCloseableを実装しているか確認
                resourceType match {
                  case nullable: NullableType =>
                    bodyContext.report(NULLABLE_MEMBER_ACCESS, resource, nullable.displayName, "resource")
                    resourceFailed = true
                  case _ if !TypeRules.isSuperType(autoCloseable, resourceType) =>
                    bodyContext.report(INCOMPATIBLE_TYPE, resource, autoCloseable, resourceType)
                    resourceFailed = true
                  case _ =>
                    resourceBindings += ((binding, init))
                }
              case None =>
                resourceFailed = true
            }
        }
      }

      if (resourceFailed) break(None)

      val tryTermOpt = typeBlockExpression(node.tryBlock, context, branchExpected)
      val tryTerm = tryTermOpt.getOrElse(null)
      if (tryTerm == null) break(None)

      val binds = new Array[ClosureLocalBinding](node.recClauses.length)
      val catchTerms = new Array[Term](node.recClauses.length)
      val catchTypes = new Array[Type](node.recClauses.length)
      val catchTypesValid = new Array[Boolean](node.recClauses.length)
      var failed = false
      for (i <- 0 until node.recClauses.length) {
        val (argument, catchBody) = node.recClauses(i)
        context.openScope {
          val argType = body.addArgument(argument, context)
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
          DuplicationChecks.checkUnreachableCatchClause(bodyContext, node.recClauses, catchTypes, catchTypesValid, i, argument, argType, catchBody)
          binds(i) = context.lookupOnlyCurrentScope(argument.name)
          typeBlockExpression(catchBody, context, branchExpected) match {
            case Some(term) => catchTerms(i) = term
            case None => failed = true
          }
        }
      }
      if (failed) break(None)

      val resultType =
        if (catchTerms.isEmpty) tryTerm.`type`
        else {
          val types = tryTerm.`type` +: catchTerms.map(_.`type`).toSeq
          control.foldLub(node, types).map(control.checkErasedJoinAgainst(branchExpected, _, types)).orNull
        }
      if (resultType == null) break(None)

      val resultVar =
        if (resultType.isBottomType || resultType == BasicType.VOID) null
        else new ClosureLocalBinding(0, context.add(context.newName, resultType, isMutable = true), resultType, isMutable = true)

      val tryStmt =
        if (resultVar == null) control.termToStatement(node.tryBlock, tryTerm)
        else control.assignBranch(node.tryBlock, tryTerm, resultVar, resultType)

      val catchStatements = new Array[ActionStatement](catchTerms.length)
      for (i <- catchTerms.indices) {
        val term = catchTerms(i)
        val stmt =
          if (resultVar == null) control.termToStatement(node.recClauses(i)._2, term)
          else control.assignBranch(node.recClauses(i)._2, term, resultVar, resultType)
        catchStatements(i) = stmt
      }

      // Type check finally block if present
      val finallyStmt: ActionStatement =
        if (node.finBlock != null) {
          typeBlockExpression(node.finBlock, context) match {
            case Some(finallyTerm) =>
              control.termToStatement(node.finBlock, finallyTerm)
            case None =>
              null
          }
        } else {
          null
        }

      bodyContext.tryCount += 1
      val statement = new Try(node.location, resourceBindings.toArray, tryStmt, binds, catchStatements, finallyStmt)
      if (resultVar == null) {
        Some(control.statementTerm(statement, resultType, node.location))
      } else {
        Some(new Begin(node.location, Array[Term](control.statementTerm(statement, BasicType.VOID, node.location), new ResultRefLocal(resultVar))))
      }
    }
  }

  def typeSynchronizedExpression(node: AST.SynchronizedExpression, context: LocalContext): Option[Term] =
    if (inOnion != null && !StandIns.forced) Option(inOnion.typeSynchronized(node, context))
    else standInTypeSynchronizedExpression(node, context)

  private def standInTypeSynchronizedExpression(node: AST.SynchronizedExpression, context: LocalContext): Option[Term] = boundary {
    context.openScope {
      // Type the lock expression
      val lock = typed(node.condition, context).getOrElse(break(None))

      // A nullable lock (never null-checked) gets the same null-safety
      // diagnostic (E0070) every other dereference-like use of a nullable
      // value already reports, instead of silently compiling into a
      // `synchronized(null)` that only fails with an NPE at run time.
      lock.`type` match {
        case nullable: NullableType =>
          bodyContext.report(NULLABLE_MEMBER_ACCESS, node.condition, nullable.displayName, "synchronized")
          break(None)
        case _ =>
      }

      // Lock must be object type, not primitive
      if (lock.isBasicType) {
        bodyContext.report(INCOMPATIBLE_TYPE, node.condition, bodyContext.load("java.lang.Object"), lock.`type`)
        break(None)
      }

      // Type the body as an expression (returns value)
      val bodyTerm = typeBlockExpression(node.block, context).getOrElse(break(None))

      // Create SynchronizedTerm that returns the body's value
      Some(new SynchronizedTerm(node.location, lock, bodyTerm))
    }
  }

  private def typed(node: AST.Expression, context: LocalContext): Option[Term] =
    body.typed(node, context)

  private def typeBlockExpression(node: AST.BlockExpression, context: LocalContext, expected: Type = null): Option[Term] =
    control.typeBlockExpression(node, context, expected)
}
