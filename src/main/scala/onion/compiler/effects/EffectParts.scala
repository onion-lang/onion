package onion.compiler.effects

import onion.compiler.{StandIns, TypedAST}
import onion.compiler.TypedAST._

/**
 * The rest of effect inference as the compiler calls the versions written in Onion
 * (`src/main/onion-late/onion/compiler/effects/`, late sources loaded by name): the effect
 * table's line parser, the fixed point over the program, and the text `--effects` and
 * `--contract` print. The Scala bodies they replace stay as the stand-ins.
 */
private[effects] object EffectParts {
  /** The instance of `className`, or null when it is absent (the build step that compiles it) or `-Donion.effects=scala`. */
  def load[A](className: String): A =
    if (System.getProperty("onion.effects", "onion") == "scala") null.asInstanceOf[A]
    else
      try Class.forName(className).getConstructor().newInstance().asInstanceOf[A]
      catch { case _: ClassNotFoundException => null.asInstanceOf[A] }

  /** Fails when a part written in Onion and its stand-in disagree. */
  def disagree(what: String): Nothing =
    throw new IllegalStateException(s"the parts written in Onion and their Scala stand-ins disagree: $what")
}

/** Where the table parser written in Onion puts each line it reads. */
trait EffectTableSink {
  /** One `Class#method=effects` line: effect names, and the fixed operands as (effect, operand) pairs. */
  def entry(className: String, methodName: String, effects: Array[String],
            operandEffects: Array[String], operands: Array[String], line: Int): Unit
  /** A line that does not parse: throws [[EffectTable.MalformedTableException]]. */
  def fail(line: Int, detail: String): Unit
}

/** The effect table's line parser. */
trait EffectTableReader {
  def read(lines: java.util.List[String], sink: EffectTableSink): Unit
}

object EffectTableReader {
  private val chosen: EffectTableReader = EffectParts.load("onion.compiler.effects.OnionEffectTableReader")
  def inOnion: EffectTableReader = if (chosen == null || StandIns.forced) null else chosen
}

/** The text `--effects`, diagnostics and `--contract` show. */
trait EffectText {
  /** `pure` for no effects, otherwise the names sorted and comma-joined. */
  def render(names: Array[String]): String
  /** A type as `--effects` names it: `?` for none, `T[]` for an array. */
  def typeName(t: TypedAST.Type): String
  def jsonEscape(s: String): String
  def insertIntoContract(contract: String, toolName: String, fragment: String): String
  /** One effect's entry of the `staticOperands` fragment; `commands` is null when it has none. */
  def operandsEntry(effect: String, known: Array[String], unresolved: Boolean,
                    commands: java.util.List[java.util.List[String]]): String
  /** The `staticOperands` fragment from its entries. */
  def operandsFragment(entries: Array[String]): String
}

object EffectText {
  private val chosen: EffectText = EffectParts.load("onion.compiler.effects.OnionEffectText")
  def inOnion: EffectText = if (chosen == null || StandIns.forced) null else chosen
}

/** The program-wide part of inference: library call-backs and the fixed point. */
/** Where the unit listing written in Onion puts each body: the unit, its class, its name and its argument types. */
trait EffectUnitSink {
  def unit(unit: AnyRef, className: String, methodName: String, argumentTypes: Array[String]): Unit
}

trait EffectFixpoint {
  /** The methods and constructors the compiled sources define, in declaration order. */
  def units(classes: java.util.List[ClassDefinition], sink: EffectUnitSink): Unit
  /** A record's generated `toString`, `hashCode` or `equals` (no body to walk). */
  def isRecordObjectMethod(md: MethodDefinition): Boolean
  /** Per program class, its instance methods that override a method of a library type. */
  def libraryCallbacks(classes: java.util.List[ClassDefinition]): java.util.Map[String, java.util.List[MethodDefinition]]
  /** Joins each unit's effects through its edges until nothing changes; call-back units are filled in last. */
  def solve(base: java.util.LinkedHashMap[AnyRef, Set[Effect]],
            edges: java.util.LinkedHashMap[AnyRef, java.util.List[AnyRef]]): Unit
}

object EffectFixpoint {
  private val chosen: EffectFixpoint = EffectParts.load("onion.compiler.effects.OnionEffectFixpoint")
  def inOnion: EffectFixpoint = if (chosen == null || StandIns.forced) null else chosen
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
  private val chosen: ToolOperands = EffectParts.load("onion.compiler.effects.OnionToolOperands")
  def inOnion: ToolOperands = if (chosen == null || StandIns.forced) null else chosen
}

/** How a compilation finds the effect tables libraries ship. */
trait EffectLibraries {
  /** A classpath's distinct, non-empty entries. */
  def entries(classPath: java.util.List[String], separator: String): java.util.List[String]
  /** The classes a jar's table names that the jar does not contain, by first table line, then name. */
  def foreign(zip: java.util.zip.ZipFile, classes: java.util.List[String],
              firstLine: java.util.Map[String, Integer]): java.util.List[String]
  /** W0018's text for those classes. */
  def foreignMessage(foreign: java.util.List[String]): String
}

object EffectLibraries {
  private val chosen: EffectLibraries = EffectParts.load("onion.compiler.effects.OnionEffectLibraries")
  def inOnion: EffectLibraries = if (chosen == null || StandIns.forced) null else chosen
}
