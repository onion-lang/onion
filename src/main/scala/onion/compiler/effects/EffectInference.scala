package onion.compiler.effects

import onion.compiler.{Modifier, TypedAST}
import onion.compiler.TypedAST._

import scala.collection.mutable
import scala.jdk.CollectionConverters._

/**
 * Transitive effect inference over the typed AST (issue #356).
 *
 * For every method and constructor defined in the compiled sources, computes the set of
 * [[Effect]]s its body can perform: the union of the effect table's verdicts for every
 * external call it makes, joined transitively through the user-defined methods it calls.
 * Recursion and mutual recursion are handled by a fixed point.
 *
 * Two deliberate over-approximations, both sound for boundary checking (#357):
 *
 *   - A closure body's effects are charged to the method that *creates* the closure,
 *     not the one that eventually invokes it (invoking a function value is `pure` in
 *     the table). Creation is the only site the checker can always see.
 *   - A call that neither the table nor the compiled sources can account for
 *     contributes [[Effect.Unknown]] — "not known pure", never silently dropped.
 */
object EffectInference {

  /** Inference units are the bodies the compiled sources actually contain. */
  type Unit0 = AnyRef // MethodDefinition | ConstructorDefinition | ClassInit

  /**
   * A class's static initializer, as an inference unit of its own. It runs the first time
   * the class is used from outside, so a call, a field read or a `new` that reaches the class
   * from another class carries its effects (#2601). It is not a row of `--effects`.
   */
  final case class ClassInit(cls: ClassDefinition)

  /**
   * A program method that library code calls back on a value it was handed (`toString` from
   * string concatenation, `hashCode` from a map literal, ...). It carries the method's
   * effects except `mutate`: what such a method changes is its own business, and only the
   * outside world is what a caller must hear about (#2601).
   */
  final case class Callback(method: MethodDefinition)

  final case class MethodEffects(
    className: String,
    methodName: String,
    argumentTypes: Seq[String],
    effects: Set[Effect]
  ) {
    def render: String =
      s"$className#$methodName(${argumentTypes.mkString(", ")}): ${Effect.render(effects)}"
  }

  /** One direct call in a body: where it is, what it calls, and the callee's full
   *  effect set. `location` may be null for synthesized nodes — callers fall back. */
  /** `initializerOf` names the class when the site is the first use of a program class that runs its static initializer. */
  /** `written` is true for the site of a call the expression itself makes, in the order the
   *  calls finish (operands first); false for what such a call can reach beyond its callee. */
  final case class CallSite(location: onion.compiler.Location, callee: String, effects: Set[Effect],
                            initializerOf: Option[String] = None, written: Boolean = false)

  /** Per-method rendering for `--effects`. */
  def infer(classes: Seq[ClassDefinition],
            table: EffectTable.Table = EffectTable.builtin): Seq[MethodEffects] = {
    val (units, sets) = inferUnits(classes, table)
    // A synthetic accessor (`super.f()` in a lambda) still carries its effects into the method
    // that calls it, but it is not a method the program wrote, so it is not listed.
    units.iterator.filterNot {
      case (md: MethodDefinition, _) => Modifier.isSynthetic(md.modifier)
      case _ => false
    }.map { case (u, (cls, name, args)) =>
      MethodEffects(cls, name, args, sets(u))
    }.toSeq
  }

  /**
   * The full result: unit descriptors in declaration order, and each unit's inferred
   * effect set. Exposed for [[onion.compiler.typing.CapabilityCheckPass]], which needs
   * to resolve callees by definition object.
   */
  def inferUnits(classes: Seq[ClassDefinition], table: EffectTable.Table = EffectTable.builtin,
                 callbacks: Boolean = false)
      : (mutable.LinkedHashMap[Unit0, (String, String, Seq[String])], Map[Unit0, Set[Effect]]) = {
    val units = listUnits(classes)

    // Direct dependencies: external effects + edges into other units.
    val base = mutable.LinkedHashMap[Unit0, Set[Effect]]()
    val edges = mutable.LinkedHashMap[Unit0, Set[Unit0]]()
    for ((u, _) <- units) {
      val collector = walk(u, units.keySet, classes, table, callbacks)
      base(u) = collector.effects.toSet
      edges(u) = collector.internalCallees.toSet
    }
    for (cd <- classes if cd.staticInitializers.nonEmpty) {
      val init = ClassInit(cd)
      val collector = walk(init, units.keySet, classes, table, callbacks)
      base(init) = collector.effects.toSet
      edges(init) = collector.internalCallees.toSet
    }

    val result = new java.util.LinkedHashMap[AnyRef, Set[Effect]]()
    for ((u, e) <- base) result.put(u, e)
    val links = new java.util.LinkedHashMap[AnyRef, java.util.List[AnyRef]]()
    for ((u, deps) <- edges) links.put(u, java.util.List.of(deps.toSeq*))
    EffectFixpoint.instance.solve(result, links)
    val solved = result.asScala.toMap
    (units, solved)
  }

  /** The bodies the compiled sources define, with their class, name and argument types. */
  private def listUnits(classes: Seq[ClassDefinition]): mutable.LinkedHashMap[Unit0, (String, String, Seq[String])] = {
    val units = mutable.LinkedHashMap[Unit0, (String, String, Seq[String])]()
    EffectFixpoint.instance.units(classes.asJava, new EffectUnitSink {
      def unit(u: AnyRef, cls: String, name: String, args: Array[String]): scala.Unit = units(u) = (cls, name, args.toSeq)
    })
    units
  }

  private val callbackCache =
    new java.util.WeakHashMap[Seq[ClassDefinition], Map[String, Seq[MethodDefinition]]]()

  /**
   * Per program class, its instance methods that override a method of a library type
   * (`toString`, `hashCode`, `equals`, `compareTo`, `iterator`, `run`, ...): the methods
   * library code can call back on a program value it was handed (#2601).
   */
  private[effects] def libraryCallbacks(classes: Seq[ClassDefinition]): Map[String, Seq[MethodDefinition]] =
    callbackCache.synchronized {
      val cached = callbackCache.get(classes)
      if (cached != null) cached
      else {
        val result = EffectFixpoint.instance.libraryCallbacks(classes.asJava).asScala
          .map { case (k, v) => k -> v.asScala.toSeq }.toMap
        callbackCache.put(classes, result)
        result
      }
    }

  /**
   * A record's generated `toString`, `hashCode` or `equals`. It has no body to walk, but it
   * calls the same method on each reference component, so it runs whatever those overrides
   * run; or, when an interface the record conforms to has a default for it, it forwards to
   * that default (#2601).
   */
  private def isRecordObjectMethod(md: MethodDefinition): Boolean = EffectFixpoint.instance.isRecordObjectMethod(md)

  /** The class a unit's body belongs to; a reference to that class needs no initializer run. */
  private def ownerOf(unit: Unit0): ClassDefinition = unit match {
    case md: MethodDefinition    => md.affiliation match { case cd: ClassDefinition => cd; case _ => null }
    case cd: ConstructorDefinition => cd.affiliation match { case c: ClassDefinition => c; case _ => null }
    case ClassInit(cls)          => cls
    case _                       => null
  }

  /** A collector that has walked `unit`'s body. */
  private def walk(unit: Unit0, units: collection.Set[Unit0], classes: Seq[ClassDefinition],
                   table: EffectTable.Table, callbacks: Boolean = false): EffectWalkState = {
    collect(units, classes, table, unit.isInstanceOf[ConstructorDefinition], ownerOf(unit),
            unit.isInstanceOf[ClassInit], callbacks) { collector =>
      unit match {
        case md: MethodDefinition =>
          if (md.getBlock != null) collector.statement(md.getBlock)
          else if (isRecordObjectMethod(md)) collector.recordObjectMethod(md)
        case ctor: ConstructorDefinition =>
          if (ctor.block != null) collector.statement(ctor.block)
          collector.superInit(ctor)
        case ClassInit(cls) =>
          cls.staticInitializers.foreach(collector.statement)
        case _ =>
      }
    }
  }

  /** What the walk over one unit finds; for the parity spec. */
  private[effects] def walked(unit: Unit0, units: collection.Set[Unit0], classes: Seq[ClassDefinition],
                              table: EffectTable.Table, callbacks: Boolean): EffectWalkState =
    walk(unit, units, classes, table, callbacks)

  /** Runs `drive` over a fresh walk (written in Onion) and returns what it found. */
  private def collect(units: collection.Set[Unit0], classes: Seq[ClassDefinition], table: EffectTable.Table,
                      inConstructor: Boolean, owner: ClassDefinition, inClassInit: Boolean,
                      callbacks: Boolean)(drive: EffectWalk => scala.Unit): EffectWalkState = {
    val state = new EffectWalkState
    drive(EffectWalks.instance.create(state, units, classes, table, inConstructor, owner, inClassInit, callbacks))
    state
  }

  /**
   * Every direct call in `body`, with the callee's complete effect set — the table's
   * verdict for external callees, `unitEffects` for program-defined ones. Calls inside
   * closures the body creates are included (creation-site charging), which makes this
   * exactly the evidence set for a per-call-site capability diagnostic.
   */
  def callSites(body: ActionStatement, classes: Seq[ClassDefinition],
                unitEffects: Map[Unit0, Set[Effect]],
                table: EffectTable.Table = EffectTable.builtin,
                owner: ClassDefinition = null, callbacks: Boolean = false): Seq[CallSite] = {
    val collector = collect(unitEffects.keySet, classes, table, false, owner, false, callbacks)(_.statement(body))
    collector.rawSites.toSeq.map { raw =>
      CallSite(raw.location, raw.callee,
        raw.resolved.getOrElse(unitEffects.getOrElse(raw.internal, Set(Effect.Unknown))),
        raw.internal match { case ClassInit(cd) => Some(cd.name); case _ => None })
    }
  }

  /**
   * The effects of one expression, and the calls it makes. A contract clause is a single
   * `Term` rather than a method body (RFC #2557); `unitEffects` is the whole program's
   * inference, so a call to a program-defined method carries that method's effects.
   * Each call site is returned with the callee's full effect set, to name the culprit.
   */
  def termEffects(term: Term, classes: Seq[ClassDefinition],
                  unitEffects: Map[Unit0, Set[Effect]],
                  table: EffectTable.Table = EffectTable.builtin,
                  owner: ClassDefinition = null, callbacks: Boolean = false): (Set[Effect], Seq[CallSite]) = {
    val collector = collect(unitEffects.keySet, classes, table, false, owner, false, callbacks)(_.term(term))
    val sites = collector.rawSites.toSeq.map { raw =>
      CallSite(raw.location, raw.callee,
        raw.resolved.getOrElse(unitEffects.getOrElse(raw.internal, Set(Effect.Unknown))),
        written = raw.written)
    }
    // A write inside the term has no call site; the collector's own set has it.
    (collector.effects.toSet ++ sites.flatMap(_.effects), sites)
  }

  /**
   * Every `Term`/`ActionStatement` node the effect walk (`OnionEffectWalk.on`) handles, by
   * simple name. `EffectWalkerCompletenessSpec` scans `TypedAST.scala` and fails when a node
   * exists that is not in this set, and checks the walk has an arm for each — the drift
   * guard for the no-silently-dropped-effect property.
   */
  val handledNodes: Set[String] = Set(
    // statements
    "StatementBlock", "ExpressionActionStatement", "IfStatement", "ConditionalLoop",
    "Return", "Throw", "Synchronized", "Try", "Break", "Continue", "NOP",
    // terms with children
    "Call", "SafeCall", "SafeStaticExtensionCall", "CallStatic", "CallSuper", "NewObject", "NewClosure",
    "Begin", "BinaryTerm", "UnaryTerm", "ArrayLength", "RefArray", "SafeRefArray",
    "SetArray", "NonNullAssert", "AsInstanceOf", "InstanceOf", "StatementTerm",
    "SynchronizedTerm", "RefField", "SafeFieldAccess", "SetField", "SetStaticField",
    "SetLocal", "ListLiteral", "MapLiteral", "NewArray", "NewArrayWithValues",
    // leaves
    "RefLocal", "RefStaticField", "This", "OuterThis", "DefaultArgument",
    "BoolValue", "ByteValue", "ShortValue", "IntValue", "LongValue",
    "FloatValue", "DoubleValue", "CharacterValue", "StringValue", "NullValue", "ClassLiteral"
  )

  private def typeName(t: TypedAST.Type): String = EffectText.instance.typeName(t)

  /**
   * One external (table-classified) call in a body, with what [[StaticOperands]] needs
   * to read its operand: the receiver, the argument terms, and the closure depth.
   * `method` is null for a constructor call (`methodName` is then `<init>`).
   * `tableOperands` are the fixed operands the effect table attaches to the callee
   * (`Class#m=net:api.example.com`), shown by `--plan` like a literal argument.
   */
  final case class ExternalSite(className: String, methodName: String, method: TypedAST.Method,
                                target: Term, args: Seq[Term], depth: Int, effects: Set[Effect],
                                tableOperands: Seq[(Effect, String)] = Nil)

  /**
   * Syntactic facts about one body, for [[StaticOperands]]:
   *
   *   - `sites`          — every external call, in walk order
   *   - `localWrites`    — every assignment to a local of the body's OWN frame, as
   *                        (index, value, closure depth the assignment sits at)
   *   - `unsitedEffects` — external effects the body has that no recorded site carries
   *                        (a super-constructor call, a node the walker does not know)
   *   - `callees`        — program-defined methods/constructors it calls, in order
   */
  final case class BodyFacts(sites: Seq[ExternalSite], localWrites: Seq[(Int, Term, Int)],
                             unsitedEffects: Set[Effect], callees: Seq[Unit0])

  /** [[BodyFacts]] for one inference unit; `units` is the set of program-defined bodies. */
  def bodyFacts(unit: Unit0, units: collection.Set[Unit0], classes: Seq[ClassDefinition],
                table: EffectTable.Table = EffectTable.builtin): BodyFacts = {
    val collector = walk(unit, units, classes, table)
    val sites = collector.rawSites.iterator.collect {
      case r if r.resolved.isDefined =>
        val methodName = if (r.member == null) "<init>" else r.member.name
        ExternalSite(r.className, methodName, r.member, r.target, r.args, r.depth, r.resolved.get,
          r.tableOperands)
    }.toSeq
    BodyFacts(sites, collector.localWrites.toSeq, collector.unsitedEffects.toSet,
      collector.internalCallees.toSeq.map { case Callback(md) => md; case other => other }.distinct)
  }
}
