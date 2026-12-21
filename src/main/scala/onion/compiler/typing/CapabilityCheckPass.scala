package onion.compiler.typing

import onion.compiler.{Location, SemanticError, Typing}
import onion.compiler.toolbox.Message
import onion.compiler.TypedAST._
import onion.compiler.effects.{Effect, EffectInference, EffectTable, StaticOperands}

/**
 * Pass 5 of typing (issue #357): the capability boundary.
 *
 * A `tool` declaration arrives here as an ordinary `MethodDefinition` whose annotations
 * carry the boundary — `onion.tool` plus one `requires:cap` entry per capability. The
 * pass infers the whole program's effect sets once, then checks each tool:
 *
 *   - '''E0077''' — the body performs an effect the requires clause does not declare.
 *     Reported at the call site that introduces it, naming both the effect and the
 *     callee; one report per (tool, effect), first witness wins.
 *   - '''E0078''' — a declared capability nothing in the body can perform.
 *   - '''E0079''' — a capability that is not an effect name, parameterizes an effect
 *     that takes no argument, or names a parameter the tool does not have.
 *
 * Effects are checked here and erased here: nothing below typing — optimizers, ASM
 * backend — sees any of this. A tool compiles to the same bytecode as the equivalent
 * function, which `ToolErasureSpec` pins.
 */
final class CapabilityCheckPass(typing: Typing) {
  def run(classes: Seq[ClassDefinition]): Unit =
    ContractPasses.inOnion.checkCapabilities(new EffectPassHost(typing), classes.toArray)
}
