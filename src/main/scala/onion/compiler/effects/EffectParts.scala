package onion.compiler.effects

import onion.compiler.TypedAST
import onion.compiler.TypedAST._

/**
 * The rest of effect inference as the compiler calls the versions written in Onion
 * (`src/main/onion-late/onion/compiler/effects/`, late sources loaded by name): the effect
 * table's line parser, the fixed point over the program, and the text `--effects` and
 * `--contract` print.
 */
private[effects] object EffectParts {
  /** The instance of `className`; an internal error when the build did not compile it. */
  def load[A](className: String): A =
    try Class.forName(className).getConstructor().newInstance().asInstanceOf[A]
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException(s"internal error: $className, a compiler part written in Onion, is missing from this build", e)
    }
}

/** Where the unit listing written in Onion puts each body: the unit, its class, its name and its argument types. */
trait EffectUnitSink {
  def unit(unit: AnyRef, className: String, methodName: String, argumentTypes: Array[String]): Unit
}

trait EffectFixpoint {
  def units(classes: java.util.List[ClassDefinition], sink: EffectUnitSink): Unit
  def libraryCallbacks(classes: java.util.List[ClassDefinition]): java.util.Map[String, java.util.List[MethodDefinition]]
  def solve(base: java.util.LinkedHashMap[AnyRef, Set[Effect]],
            edges: java.util.LinkedHashMap[AnyRef, java.util.List[AnyRef]]): Unit
  /** Walks every unit (and each class's static initializer) and solves the fixed point. */
  def infer(units: java.util.List[AnyRef], unitSet: collection.Set[AnyRef], classes: Seq[ClassDefinition],
            table: EffectTable.Table, callbacks: Boolean): java.util.LinkedHashMap[AnyRef, Set[Effect]]
}

object EffectFixpoint {
  lazy val instance: EffectFixpoint = EffectParts.load("onion.compiler.effects.OnionEffectFixpoint")
}

/** Where the operand collection written in Onion puts what it finds for one tool. */
trait ToolOperandSink {
  def known(effect: String, operand: String): Unit
  def unresolved(effect: String): Unit
  /** A `Proc` call's argument vector, null for an argument that is not a literal. */
  def command(argv: java.util.List[String]): Unit
}

/** The statically known operands of a `tool`, over every body it reaches. */
trait ToolOperands {
  def collect(tool: MethodDefinition, units: collection.Set[AnyRef], classes: Seq[ClassDefinition],
              table: EffectTable.Table, sink: ToolOperandSink): Unit
}

object ToolOperands {
  lazy val instance: ToolOperands = EffectParts.load("onion.compiler.effects.OnionToolOperands")
}
