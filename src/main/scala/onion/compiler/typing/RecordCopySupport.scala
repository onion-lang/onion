package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

import scala.util.boundary
import scala.util.boundary.break

/**
 * Record `copy` sugar (`p.copy()` full clone, `p.copy(y = 9)` partial copy
 * with named arguments) shared between the plain member-call path
 * (`InstanceMethodCallSupport`) and the safe-navigation path
 * (`SafeNavigationTypingSupport`), which differ only in how the resolved
 * `copy` method is wrapped into a call term (`Call` vs `SafeCall`).
 *
 * The result is `None` when the call is not record-copy sugar (the caller
 * takes its regular path), `Some(None)` when it is and an error was reported,
 * and `Some(Some(term))` when it typed.
 */
private[compiler] final class RecordCopySupport(calls: MethodCallTyping) {
  private val inOnion: RecordCopyOps = CallSupports.recordCopy(new CallHost(calls.typing, calls, null, null))

  def tryRecordCopy(
    node: AST.Node,
    name: String,
    args: List[AST.Expression],
    typeArgs: List[AST.TypeNode],
    context: LocalContext,
    target: Term,
    targetType: ObjectType
  )(buildCallOn: (Term, Method, Array[Term]) => Term): Option[Option[Term]] =
    {
      val builder = new CopyCallBuilder {
        def build(receiver: Term, method: Method, params: Array[Term]): Term = buildCallOn(receiver, method, params)
      }
      inOnion.tryRecordCopy(node, name, scala.jdk.javaapi.CollectionConverters.asJava(args), typeArgs, context, target, targetType, builder) match {
        case null => None
        case outcome => Some(Option(outcome.term))
      }
    }

}
