package onion.compiler.effects

import onion.compiler.{Location, StandIns, TypedAST}
import onion.compiler.TypedAST._

import scala.collection.mutable

/**
 * The walk that gathers one body's effects, as [[EffectInference]] drives it: the one
 * written in Onion (`src/main/onion-late/onion/compiler/effects/OnionEffectWalk.on`, a late
 * source loaded by name) or the Scala `Collector` it replaces, which stays as the stand-in
 * for a compiler built without it. Both write what they find into an [[EffectWalkState]].
 */
trait EffectWalk {
  def statement(s: ActionStatement): Unit
  def term(t: Term): Unit
  /** The edges of a record's generated `toString`/`hashCode`/`equals`. */
  def recordObjectMethod(md: MethodDefinition): Unit
  /** The implicit or explicit `super(...)` call at the head of a constructor. */
  def superInit(ctor: ConstructorDefinition): Unit
}

/** Makes the walks written in Onion. */
trait EffectWalks {
  def create(state: EffectWalkState, units: collection.Set[AnyRef], classes: Seq[ClassDefinition],
             table: EffectTable.Table, inConstructor: Boolean, owner: ClassDefinition,
             inClassInit: Boolean, callbacks: Boolean): EffectWalk
}

object EffectWalks {
  private val chosen: EffectWalks =
    if (System.getProperty("onion.effects", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.effects.OnionEffectWalks").getConstructor().newInstance().asInstanceOf[EffectWalks]
      catch { case _: ClassNotFoundException => null }

  /** The walk written in Onion; null in the build step that compiles it, with `-Donion.effects=scala` and inside [[StandIns.run]]. */
  def inOnion: EffectWalks = if (chosen == null || StandIns.forced) null else chosen
}

/** A recorded call: resolved effects for external callees, the unit for internal.
 *  `className`/`member`/`target`/`args`/`depth` are kept for [[StaticOperands]]: the
 *  callee's class, the called method (null for a constructor), the receiver (null
 *  for a static call or constructor), the argument terms, and how many closures deep
 *  the call sits in its body. */
final case class RawSite(location: Location, callee: String,
                         resolved: Option[Set[Effect]], internal: AnyRef,
                         className: String = null, member: TypedAST.Method = null,
                         target: Term = null, args: Seq[Term] = Nil, depth: Int = 0,
                         tableOperands: Seq[(Effect, String)] = Nil,
                         written: Boolean = false)

/** What a walk over one body found. */
final class EffectWalkState {
  val effects: mutable.Set[Effect] = mutable.Set[Effect]()
  val internalCallees: mutable.LinkedHashSet[AnyRef] = mutable.LinkedHashSet[AnyRef]()
  val rawSites: mutable.Buffer[RawSite] = mutable.Buffer[RawSite]()
  // For StaticOperands only; neither inference nor the capability check reads these.
  val localWrites: mutable.Buffer[(Int, Term, Int)] = mutable.Buffer[(Int, Term, Int)]()
  val unsitedEffects: mutable.Set[Effect] = mutable.Set[Effect]()

  // What the walk written in Onion calls: Scala's collections and tuples stay on this side.
  def addEffects(eff: Set[Effect]): Unit = effects ++= eff
  def mutate(): Unit = effects += Effect.Mutate
  /** A node the walk does not know, or an effect no recorded site carries. */
  def unknownNode(): Unit = { effects += Effect.Unknown; unsitedEffects += Effect.Unknown }
  def unsited(eff: Set[Effect]): Unit = { effects ++= eff; unsitedEffects ++= eff }
  def callee(unit: AnyRef): Boolean = internalCallees.add(unit)
  def internalSite(location: Location, callee: String, unit: AnyRef, written: Boolean): Unit =
    rawSites += RawSite(location, callee, None, unit, written = written)
  def externalSite(location: Location, callee: String, eff: Set[Effect], className: String,
                   member: TypedAST.Method, target: Term, args: Array[Term], depth: Int,
                   operands: Seq[(Effect, String)], written: Boolean): Unit =
    rawSites += RawSite(location, callee, Some(eff), null, className, member, target, args.toSeq, depth, operands, written)
  def localWrite(index: Int, value: Term, depth: Int): Unit = localWrites += ((index, value, depth))

  /** Why two walks over the same body disagree, or null when they do not. */
  def differenceFrom(other: EffectWalkState): String =
    if (effects != other.effects) s"effects ${Effect.render(effects.toSet)} against ${Effect.render(other.effects.toSet)}"
    else if (internalCallees.toSeq != other.internalCallees.toSeq) "the program methods called"
    else if (rawSites != other.rawSites) {
      val i = rawSites.indices.find(i => i >= other.rawSites.length || rawSites(i) != other.rawSites(i)).getOrElse(other.rawSites.length)
      s"call site $i: ${rawSites.lift(i).map(_.callee).orNull} against ${other.rawSites.lift(i).map(_.callee).orNull}"
    }
    else if (localWrites != other.localWrites) "the local writes"
    else if (unsitedEffects != other.unsitedEffects) "the effects no site carries"
    else null
}

/** What the effect walk written in Onion reaches in Scala: case classes and Scala collections. */
object EffectsGlue {
  def classInit(cd: ClassDefinition): AnyRef = EffectInference.ClassInit(cd)
  def callback(md: MethodDefinition): AnyRef = EffectInference.Callback(md)

  /** Per program class, its library-callback methods that are among `units`. */
  def libraryCallbacks(classes: Seq[ClassDefinition], units: collection.Set[AnyRef]): java.util.Map[String, java.util.List[MethodDefinition]] = {
    val out = new java.util.HashMap[String, java.util.List[MethodDefinition]]()
    for ((name, ms) <- EffectInference.libraryCallbacks(classes))
      out.put(name, java.util.List.of(ms.filter(units.contains)*))
    out
  }

  def none(): Set[Effect] = Set.empty
  def union(a: Set[Effect], b: Set[Effect]): Set[Effect] = a ++ b
  def withoutMutate(a: Set[Effect]): Set[Effect] = a - Effect.Mutate
  /** The method of a call-back unit, or null for any other unit. */
  def callbackMethod(unit: AnyRef): MethodDefinition = unit match {
    case EffectInference.Callback(md) => md
    case _                            => null
  }

  /** The types of a record's components; empty for any other class. */
  def recordComponentTypes(cd: ClassDefinition): Array[TypedAST.Type] =
    cd.recordComponents.map(_.map(_._2)).getOrElse(Array.empty[TypedAST.Type])

  /** The resource initializers of a try-with-resources, in order. */
  def resources(t: Try): Array[Term] = t.resources.map(_._2)
}
