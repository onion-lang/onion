package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

private[compiler] final class MethodCallReportingSupport(
  bodyContext: TypingBodyContext
) {
  private val inOnion: CallReportingOps = CallSupports.reporting(new CallReportingHost(bodyContext))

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
    inOnion.reportMethodNotFound(node, targetType, name, argTypes, isUnqualifiedCall, extensionReceiverHint, calledStatically, argDisplay)

  /** The argument list E0005 prints for a call whose arguments were not all typed (a lambda or
   *  named argument): a lambda shows as `<lambda>`, a named one as `name = ...`, a typed one by
   *  its type and anything else as `?`, so `xs.sortBy { x -> x }` no longer reads as
   *  `sortBy()` (#3538). */
  private[typing] def untypedArgumentDisplay(
    args: List[AST.Expression],
    pretyped: java.util.IdentityHashMap[AST.Expression, Term]
  ): String =
    inOnion.untypedArgumentDisplay(scala.jdk.javaapi.CollectionConverters.asJava(args), pretyped)

  /** The `bind`/`map` the rewriter makes from `x <- e` (or the final `map` before `yield`) of a `do[M]` block. */
  private[typing] def isDoBindStep(node: AST.Node, name: String): Boolean =
    inOnion.isDoBindStep(node, name)

  /** The `bind` the rewriter makes from a bare statement of a `do[M]` block: its closure
   *  parameter is the reserved `AST.DoStatementParameter`. */
  private[typing] def isDoStatementBind(node: AST.Node, name: String): Boolean =
    inOnion.isDoStatementBind(node, name)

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
    inOnion.reportAmbiguousMethod(node, first0, second0, name, argTypes)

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
    inOnion.reportAmbiguousSignature(node, firstAffiliation, firstName, firstArguments, secondAffiliation, secondName, secondArguments, hint)

  def reportIllegalMethodCall(
    node: AST.Node,
    method: Method,
    name: String
  ): Unit =
    inOnion.reportIllegalMethodCall(node, method, name)
}
