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
  lazy val instance: EffectTableReader = EffectParts.load("onion.compiler.effects.OnionEffectTableReader")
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
  lazy val instance: EffectText = EffectParts.load("onion.compiler.effects.OnionEffectText")
}

/** The program-wide part of inference: library call-backs and the fixed point. */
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

/** How a compilation finds the effect tables libraries ship. */
/** What reading one library jar's effect table reports back to the Scala side. */
trait LibraryJarHost {
  /** Parses the table's lines; false when they are malformed (the problem is then recorded). */
  def parse(lines: java.util.List[String], source: String): Boolean
  def classes(): java.util.List[String]
  def firstLines(): java.util.Map[String, Integer]
  def problem(malformed: Boolean, source: String, line: Int, message: String): Unit
  /** Keeps only the entries for the classes `inJar` accepts. */
  def keepOnly(inJar: java.util.function.Predicate[String]): Unit
}

trait EffectLibraries {
  def entries(classPath: java.util.List[String], separator: String): java.util.List[String]
  def readJar(file: java.io.File, displayPath: String, host: LibraryJarHost): Unit
}

object EffectLibraries {
  lazy val instance: EffectLibraries = EffectParts.load("onion.compiler.effects.OnionEffectLibraries")
}
