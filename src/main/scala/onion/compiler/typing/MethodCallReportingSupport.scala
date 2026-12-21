package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

private[compiler] final class MethodCallReportingSupport(
  bodyContext: TypingBodyContext
) {
  private val inOnion: CallReportingOps = CallSupports.reporting(new CallReportingHost(bodyContext))
  private def viaOnion: CallReportingOps = if (inOnion == null || StandIns.forced) null else inOnion

  def reportMethodNotFound(
    node: AST.Node,
    targetType: AnyRef,
    name: String,
    argTypes: Array[Type],
    isUnqualifiedCall: Boolean = false,
    extensionReceiverHint: ObjectType = null,
    calledStatically: Boolean = false,
    argDisplay: String = null
  ): Unit =
    if (viaOnion != null) viaOnion.reportMethodNotFound(node, targetType, name, argTypes, isUnqualifiedCall, extensionReceiverHint, calledStatically, argDisplay)
    else standInReportMethodNotFound(node, targetType, name, argTypes, isUnqualifiedCall, extensionReceiverHint, calledStatically, argDisplay)

  private def standInReportMethodNotFound(
    node: AST.Node,
    targetType: AnyRef,
    name: String,
    argTypes: Array[Type],
    isUnqualifiedCall: Boolean,
    extensionReceiverHint: ObjectType,
    calledStatically: Boolean,
    argDisplay: String
  ): Unit = {
    // `R::x()` where the clause `shape x = ...` clashed with component `x`: E0026 at the
    // clause already says what to rename, and the call is fixed by that rename (#2531).
    targetType match {
      case cd: ClassDefinition if argTypes.isEmpty && cd.clashedGeneratedMethodNames.contains(name) => return
      case _ =>
    }
    // A same-named field that exists but isn't accessible from here (e.g. Concurrent.Lock's
    // private `lock`) is not a usable fix for "method not found" -- the paren-less-field hint
    // in SemanticErrorReporter would just steer the user into a second, equally unhelpful
    // FIELD_NOT_ACCESSIBLE. Resolve accessibility here, where MemberAccess (typing-package
    // private) and bodyContext.definition (the calling class) are both in scope.
    val inaccessibleFieldNamed: java.lang.Boolean = targetType match {
      case obj: ObjectType =>
        obj.fields.find(_.name == name) match {
          case Some(f) => java.lang.Boolean.valueOf(!MemberAccess.isMemberAccessible(f, bodyContext.definition))
          case None => java.lang.Boolean.FALSE
        }
      case _ => java.lang.Boolean.FALSE
    }
    // `Response::json(...)` on a nested class whose enclosing class has that static method
    // (`Server::json`): name the enclosing class so the hint can point there.
    val enclosingStaticOwner: String = targetType match {
      case ct: ClassType if calledStatically && ct.name.contains("$") =>
        val outerName = ct.name.substring(0, ct.name.lastIndexOf('$'))
        bodyContext.table.load(outerName) match {
          case Some(outer) if outer.methods(name).exists(m => Modifier.isStatic(m.modifier) && m.arguments.length == argTypes.length) =>
            outerName.substring(outerName.lastIndexOf('.') + 1)
          case _ => null
        }
      case _ => null
    }
    val hexDigitBHint: AnyRef =
      if (passesHexEndingInBForByte(node, targetType, name, argTypes.length)) SemanticErrorReporter.HexDigitBHint else null
    // A bare `randomInt(a, b)` is the removed `OnionMath::randomInt` that `onion migrate`
    // rewrites only through `import { onion.OnionMath::* }`; the hint may promise the edit only
    // there (#3116 block 7). A qualified call is always one migrate rewrites.
    val randomIntMigrates: java.lang.Boolean = java.lang.Boolean.valueOf(
      name == "randomInt" && (!isUnqualifiedCall || bodyContext.staticImportedList.getItems.exists { item =>
        item.getName == "onion.OnionMath" && item.importsMethod("randomInt")
      })
    )
    // Same-named methods the call site cannot access (a private helper such as Db's
    // `open(String, Properties)`): the `available:` hint must not offer them (#3564).
    val inaccessibleSameName: java.util.Set[AnyRef] = {
      val set = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap[AnyRef, java.lang.Boolean]())
      targetType match {
        case obj: ObjectType =>
          obj.methods.filter(_.name == name).foreach { m =>
            if (!MemberAccess.isMemberAccessible(m, bodyContext.definition)) set.add(m)
          }
        case _ =>
      }
      set
    }
    // `x <- 42` in a do block: the rewriter's `bind`/`map` is not found on the right side's type;
    // a bare `42` statement: the same for the rewriter's statement `bind` (#3124).
    val doBindValueHint: AnyRef =
      if (isDoBindStep(node, name)) SemanticErrorReporter.DoBindVoidHint
      else if (isDoStatementBind(node, name)) SemanticErrorReporter.DoStatementVoidHint
      else null
    // One code for a non-monad do step, whatever its type (#3411).
    if (doBindValueHint != null) bodyContext.report(DO_STEP_NOT_MONAD, node, targetType, doBindValueHint)
    else bodyContext.report(METHOD_NOT_FOUND, node, targetType, name, argTypes, java.lang.Boolean.valueOf(isUnqualifiedCall), extensionReceiverHint, inaccessibleFieldNamed, java.lang.Boolean.valueOf(calledStatically), enclosingStaticOwner, hexDigitBHint, randomIntMigrates, argDisplay, inaccessibleSameName)
  }

  /** The argument list E0005 prints for a call whose arguments were not all typed (a lambda or
   *  named argument): a lambda shows as `<lambda>`, a named one as `name = ...`, a typed one by
   *  its type and anything else as `?`, so `xs.sortBy { x -> x }` no longer reads as
   *  `sortBy()` (#3538). */
  private[typing] def untypedArgumentDisplay(
    args: List[AST.Expression],
    pretyped: java.util.IdentityHashMap[AST.Expression, Term]
  ): String =
    if (viaOnion != null) viaOnion.untypedArgumentDisplay(scala.jdk.javaapi.CollectionConverters.asJava(args), pretyped)
    else standInUntypedArgumentDisplay(args, pretyped)

  private def standInUntypedArgumentDisplay(
    args: List[AST.Expression],
    pretyped: java.util.IdentityHashMap[AST.Expression, Term]
  ): String = {
    def show(e: AST.Expression): String = e match {
      case _: AST.ClosureExpression => "<lambda>"
      case AST.NamedArgument(_, n, v) => s"$n = ${show(v)}"
      case other =>
        val t = if (pretyped == null) null else pretyped.get(other)
        if (t != null && t.`type` != null) onion.compiler.toolbox.TypeFormatting.sourceForm(t.`type`) else "?"
    }
    args.map(show).mkString(", ")
  }

  /** The `bind`/`map` the rewriter makes from `x <- e` (or the final `map` before `yield`) of a `do[M]` block. */
  private[typing] def isDoBindStep(node: AST.Node, name: String): Boolean =
    if (viaOnion != null) viaOnion.isDoBindStep(node, name) else standInIsDoBindStep(node, name)

  private def standInIsDoBindStep(node: AST.Node, name: String): Boolean =
    (name == "bind" || name == "map") && (node match {
      case AST.MethodCall(_, _, _, List(c: AST.ClosureExpression), _) => c.isDoStep
      case _ => false
    })

  /** The `bind` the rewriter makes from a bare statement of a `do[M]` block: its closure
   *  parameter is the reserved `AST.DoStatementParameter`. */
  private[typing] def isDoStatementBind(node: AST.Node, name: String): Boolean =
    if (viaOnion != null) viaOnion.isDoStatementBind(node, name) else standInIsDoStatementBind(node, name)

  private def standInIsDoStatementBind(node: AST.Node, name: String): Boolean =
    name == "bind" && (node match {
      case AST.MethodCall(_, _, _, List(AST.ClosureExpression(_, _, _, List(arg), _, _)), _) => arg.name == AST.DoStatementParameter
      case _ => false
    })

  // `f(0xFFB)` where some `f` of that arity takes a Byte in that position: before #2324 the
  // literal was that Byte; now it is an Int, and the error should say so.
  private def passesHexEndingInBForByte(node: AST.Node, targetType: AnyRef, name: String, argc: Int): Boolean = {
    def isHexEndingInB(e: AST.Expression): Boolean = e match {
      case AST.IntegerLiteral(_, _, hexEndsInB) => hexEndsInB
      case AST.Negate(_, AST.IntegerLiteral(_, _, hexEndsInB)) => hexEndsInB
      case _ => false
    }
    val args: List[AST.Expression] = node match {
      case c: AST.MethodCall => c.args
      case c: AST.UnqualifiedMethodCall => c.args
      case c: AST.StaticMethodCall => c.args
      case _ => Nil
    }
    val positions = args.indices.filter(i => isHexEndingInB(args(i)))
    positions.nonEmpty && (targetType match {
      case obj: ObjectType =>
        obj.methods.exists { m =>
          m.name == name && m.arguments.length == argc && positions.exists(i => i < argc && m.arguments(i) == BasicType.BYTE)
        }
      case _ => false
    })
  }

  def reportAmbiguousMethods(
    node: AST.Node,
    name: String,
    methods: Array[Method],
    argTypes: Array[Type] = null
  ): Unit =
    reportAmbiguousMethod(node, methods(0), methods(1), name, argTypes)

  /** `argTypes` (null for a lambda argument) lets the error name an argument to cast (#2845). */
  def reportAmbiguousMethod(
    node: AST.Node,
    first0: Method,
    second0: Method,
    name: String = null,
    argTypes: Array[Type] = null
  ): Unit =
    if (viaOnion != null) viaOnion.reportAmbiguousMethod(node, first0, second0, name, argTypes)
    else standInReportAmbiguousMethod(node, first0, second0, name, argTypes)

  private def standInReportAmbiguousMethod(
    node: AST.Node,
    first0: Method,
    second0: Method,
    name: String,
    argTypes: Array[Type]
  ): Unit = {
    // Two candidates that tie come out of a sort whose order among equals is not fixed: name
    // them in one order, so the same program always gets the same message.
    def key(m: Method): String = s"${m.affiliation.name}.${m.name}(${m.arguments.map(_.name).mkString(",")})"
    val (first, second) = if (key(second0) < key(first0)) (second0, first0) else (first0, second0)
    val methodName = if (name != null) name else first.name
    val callInfo =
      if (argTypes == null) null
      else onion.compiler.SemanticErrorReporter.AmbiguousCallArguments(argTypes, first.isVararg, second.isVararg)
    reportAmbiguousSignature(node, first.affiliation, methodName, first.arguments, second.affiliation, methodName, second.arguments, callInfo)
  }

  def reportAmbiguousSignature(
    node: AST.Node,
    firstAffiliation: AnyRef,
    firstName: String,
    firstArguments: Array[Type],
    secondAffiliation: AnyRef,
    secondName: String,
    secondArguments: Array[Type],
    hint: AnyRef = null
  ): Unit =
    if (viaOnion != null) viaOnion.reportAmbiguousSignature(node, firstAffiliation, firstName, firstArguments, secondAffiliation, secondName, secondArguments, hint)
    else standInReportAmbiguousSignature(node, firstAffiliation, firstName, firstArguments, secondAffiliation, secondName, secondArguments, hint)

  private def standInReportAmbiguousSignature(
    node: AST.Node,
    firstAffiliation: AnyRef,
    firstName: String,
    firstArguments: Array[Type],
    secondAffiliation: AnyRef,
    secondName: String,
    secondArguments: Array[Type],
    hint: AnyRef
  ): Unit = {
    val first = Array[AnyRef](firstAffiliation, firstName, firstArguments)
    val second = Array[AnyRef](secondAffiliation, secondName, secondArguments)
    if (hint == null) bodyContext.report(AMBIGUOUS_METHOD, node, first, second)
    else bodyContext.report(AMBIGUOUS_METHOD, node, first, second, hint)
  }

  def reportIllegalMethodCall(
    node: AST.Node,
    method: Method,
    name: String
  ): Unit =
    if (viaOnion != null) viaOnion.reportIllegalMethodCall(node, method, name)
    else bodyContext.report(ILLEGAL_METHOD_CALL, node, method.affiliation, name, method.arguments)
}
