package onion.compiler.effects

import onion.compiler.TypedAST
import onion.compiler.TypedAST._

import scala.collection.mutable
import scala.jdk.CollectionConverters._

/**
 * Statically known operands for `--plan` (FRICTION F11).
 *
 * A capability tied to a tool parameter (`write(out)`) already tells `--plan` what the
 * effect is about. A bare one (`net`, `exec`, `env`) used to print
 * `(operand not statically known)` even when the operand sat in the source as a
 * literal. This object reads those literals off the typed AST: for every external call
 * reachable from a tool (the tool's body, closures it creates, and program-defined
 * methods it calls, transitively), a small table says which argument is the operand of
 * which effect, and a light resolver decides whether that argument is known.
 *
 * The resolver knows exactly these forms, and nothing else:
 *
 *   - a string literal
 *   - a concatenation or interpolation whose leading part is a literal (a PREFIX:
 *     `"https://api.example.com/q=" + x`); only a URL's host is read off a prefix
 *   - a local `val` of the same body, assigned exactly once, whose initializer is one
 *     of these forms
 *   - `System::getenv("NAME")`, rendered `$NAME` where it is used as an operand
 *
 * Soundness: the result is a LOWER BOUND. Every known operand is one the program can
 * really reach, but not every operand is known. Each effect carries `unresolved`, set
 * when at least one contributing call site's operand could not be determined (or the
 * effect came from somewhere with no call site to read, such as a super-constructor
 * call), so the plan can say so instead of implying the list is complete. Operands
 * passed INTO a program-defined helper are not followed (no interprocedural binding):
 * a helper that forwards its parameter to `Http::get` is unresolved even when every
 * caller passes a literal.
 *
 * For `exec`, the operand is the command NAME (the first element of `Proc`'s varargs),
 * but each call site's whole argument vector is kept as well, element by element, with
 * `None` where an argument is not a literal: `Proc::capture("gh", "pr", "list", q)` is
 * `gh pr list` and one unknown. `--plan` shows the literals with `…` for the unknowns.
 *
 * An effect-table entry may also attach FIXED operands to a method
 * (`Class#m=net:api.example.com,env:API_KEY`, see [[EffectTable]]); a library uses this
 * to say which host its client talks to. They join `known` for every call of that
 * method, and such a call counts as resolved for that effect even when no argument is
 * read: the operand does not depend on the arguments.
 */
object StaticOperands {

  /**
   * What is known about one effect's operands in one tool. `commands` is filled for
   * `exec` only: one argument vector per distinct call site whose command name is
   * known, `None` standing for an argument that is not a literal.
   */
  final case class Operands(known: Seq[String], unresolved: Boolean,
                            commands: Seq[Seq[Option[String]]] = Nil)

  /**
   * The statically known operands of `tool`, per effect, in [[Effect.all]] order. Only
   * effects with at least one known operand appear; for the rest the plan keeps its
   * previous rendering. The walk is written in Onion ([[ToolOperands]], [[OperandReader]]).
   */
  def forTool(tool: MethodDefinition, units: collection.Set[EffectInference.Unit0],
              classes: Seq[ClassDefinition],
              table: EffectTable.Table = EffectTable.builtin): Seq[(Effect, Operands)] = {
    val knownOps = mutable.LinkedHashMap[Effect, mutable.LinkedHashSet[String]]()
    val open = mutable.Set[Effect]()
    val argvs = mutable.LinkedHashSet[Seq[Option[String]]]()
    ToolOperands.inOnion.collect(tool, units, classes, table, new ToolOperandSink {
      def known(effect: String, operand: String): Unit =
        knownOps.getOrElseUpdate(Effect.parse(effect).get, mutable.LinkedHashSet[String]()) += operand
      def unresolved(effect: String): Unit = open += Effect.parse(effect).get
      def command(argv: java.util.List[String]): Unit = argvs += argv.asScala.toSeq.map(Option(_))
    })
    Effect.all.flatMap { e =>
      knownOps.get(e).filter(_.nonEmpty).map(ops => e -> Operands(ops.toSeq, open.contains(e),
        if (e == Effect.Exec) argvs.toSeq else Nil))
    }
  }

  /**
   * The contract fragment for `operands` — `"staticOperands":{"net":{"known":[...],
   * "unresolved":false},...}` — or None when nothing is known (the contract then stays
   * byte-for-byte what it was). An `exec` entry also carries
   * `"commands":[["gh","pr","list",null,...],...]`, each call site's argument vector
   * with `null` for an argument that is not a literal; `known` stays the command names.
   */
  def contractFragment(operands: Seq[(Effect, Operands)]): Option[String] =
    if (operands.isEmpty) None
    else {
      val text = EffectText.inOnion
      val entries = operands.map { case (e, ops) =>
        val commands =
          if (ops.commands.isEmpty) null
          else ops.commands.map(argv => java.util.Arrays.asList(argv.map(_.orNull)*)).asJava
        text.operandsEntry(e.name, ops.known.toArray, ops.unresolved, commands)
      }
      Some(text.operandsFragment(entries.toArray))
    }

  /**
   * Inserts `fragment` as the last key of `tool`'s entry in the contract JSON built by
   * Rewriting (`{"tool":"name","params":...,"capabilities":[...]}`). Returns the
   * contract unchanged if the entry cannot be found — a plan without literal operands
   * is the old plan, never a broken one.
   */
  def insertIntoContract(contract: String, toolName: String, fragment: String): String =
    EffectText.inOnion.insertIntoContract(contract, toolName, fragment)

  def jsonEscape(s: String): String = EffectText.inOnion.jsonEscape(s)
}

/**
 * What `--plan` reads off one external call, as the version written in Onion
 * (`src/main/onion-late/onion/compiler/effects/OnionStaticOperands.on`, a late source
 * loaded by name) answers it.
 */
trait OperandReader {
  /** The operand of the effect named `effect` at one call, or null when it is not known. */
  def operand(className: String, methodName: String, method: TypedAST.Method, target: Term,
              args: Array[Term], depth: Int, effect: String, locals: java.util.Map[Integer, Term]): String
  /** A `Proc` call's argument vector (null for an argument that is not a literal), or null. */
  def argv(className: String, methodName: String, args: Array[Term], depth: Int,
           locals: java.util.Map[Integer, Term]): java.util.List[String]
}

object OperandReader {
  /** The reader written in Onion. */
  val inOnion: OperandReader = EffectParts.load("onion.compiler.effects.OnionStaticOperands")
}
