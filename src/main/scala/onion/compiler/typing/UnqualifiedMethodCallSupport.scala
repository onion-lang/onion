package onion.compiler.typing

import ArgumentHelpers.{untypedClosureIndicesOf}

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import java.util.{TreeSet => JTreeSet}

import scala.jdk.CollectionConverters.*

/** The Onion implementation of unqualified calls (`OnionUnqualifiedCalls.on`); `null` answers "no term". */
trait UnqualifiedCalls {
  def typeUnqualifiedMethodCall(node: AST.UnqualifiedMethodCall, context: LocalContext, expected: Type): Term
}

object UnqualifiedCalls {
  private val chosen: Class[?] =
    Class.forName("onion.compiler.typing.OnionUnqualifiedCalls")
  def create(host: UnqualifiedHost): UnqualifiedCalls =
    chosen.getConstructor(classOf[UnqualifiedHost]).newInstance(host).asInstanceOf[UnqualifiedCalls]
}

private[compiler] final class UnqualifiedMethodCallSupport(
  bodyContext: TypingBodyContext,
  calls: MethodCallTyping,
  fallback: MethodCallFallbackSupport,
  staticCalls: StaticMethodCallSupport
) {
  private val unqualifiedInOnion: UnqualifiedCalls =
    UnqualifiedCalls.create(new UnqualifiedHost(bodyContext, calls, fallback, staticCalls))
  private def inOnion: UnqualifiedCalls = unqualifiedInOnion
  private val overloadSupport = new CallOverloadSupport(calls.typing, calls)
  private val callableValueCallSupport = new CallableValueCallSupport(bodyContext, calls)
  private val staticImportMethodCallSupport = new StaticImportMethodCallSupport(bodyContext, calls)

  def typeUnqualifiedMethodCall(
    node: AST.UnqualifiedMethodCall,
    context: LocalContext,
    expected: Type = null
  ): Option[Term] =
    Option(inOnion.typeUnqualifiedMethodCall(node, context, expected))

  private def reportErrorsMutedInKeptArguments(
    args: List[AST.Expression],
    expectedArgs: Array[Type],
    context: LocalContext
  ): Unit =
    ArgumentHelpers.reportErrorsMutedInKeptArguments(calls.typing, args, expectedArgs) { (arg, formal) =>
      calls.typed(arg, context, formal)
    }

  /** The method a statically imported call (`println(..)`) resolved to, under any cast. */
  private def staticImportCallee(term: Term): Option[Method] = term match {
    case c: CallStatic => Some(c.method)
    case c: AsInstanceOf => staticImportCallee(c.target)
    case _ => None
  }

}
