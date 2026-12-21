package onion.compiler.backend.asm

import onion.compiler.{CompiledClass, Modifier, TypedAST}
import onion.compiler.TypedAST.ClassDefinition

import scala.collection.mutable

/**
 * What code generation writes down while it generates one class: the closure classes it
 * made (numbered per host class, `Host$Closure1`, ...) and the synthetic accessors its
 * closures need on the host. The one written in Onion is
 * `src/main/onion-late/onion/compiler/backend/asm/OnionClassGeneration.on`, a late source
 * loaded by name; [[ClassBooks]] makes them.
 */
trait ClassBook {
  def host: ClassDefinition
  /** The number of the next closure class of this host, from 1. */
  def nextClosureId(): Int
  def addClosure(compiled: CompiledClass): Unit
  /** The closure classes so far, in the order they were made. */
  def closures: java.util.List[CompiledClass]
  /**
   * The name of the host-class accessor a closure must call for `method` on the enclosing
   * instance (typed `targetType`), or null when a direct call is legal: the method is not
   * protected, shares the host's package, or is called on something other than the host.
   * A protected method of a foreign-package superclass is refused to the closure class,
   * which is not a subclass (#2910).
   */
  def methodAccessor(method: TypedAST.Method, targetType: TypedAST.Type): String
  /**
   * The name of the static host-class accessor a closure must call to read (`write = false`)
   * or write a protected field of a foreign-package superclass (#3218), or null when a
   * direct access is legal. `owner` is the class the access names; `target`, the type the
   * field is reached through, or null for none. An instance field qualifies only when it is
   * reached through the host instance, as for methods.
   */
  def fieldAccessor(field: TypedAST.FieldRef, owner: String, write: Boolean, target: TypedAST.Type): String
  /** Every accessor asked for so far: the field accessors, then the method accessors. */
  def accessors: java.util.List[MemberAccessor]
}

/**
 * Generates the classes of one compilation, each through `generate`, which answers the
 * class followed by its closure classes. The answer is every class in declaration order,
 * then every closure class in that order.
 */
trait ClassScheduler {
  def generateAll(classes: Array[ClassDefinition], parallel: Boolean,
                  generate: java.util.function.Function[ClassDefinition, Array[CompiledClass]]): Array[CompiledClass]
}

/** The class books and the scheduler: the ones written in Onion, or the Scala stand-ins. */
trait ClassBooks {
  def book(host: ClassDefinition): ClassBook
  def scheduler: ClassScheduler
}

object ClassBooks {
  private val chosen: ClassBooks =
    if (System.getProperty("onion.classbooks", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionClassGeneration").getConstructor().newInstance().asInstanceOf[ClassBooks]
      catch { case _: ClassNotFoundException => null }

  /** Written in Onion; null in the build step that compiles them, with `-Donion.classbooks=scala` and inside `StandIns.run`. */
  def inOnion: ClassBooks = if (chosen == null || onion.compiler.StandIns.forced) null else chosen

  def book(host: ClassDefinition): ClassBook = {
    val books = inOnion
    if (books != null) books.book(host) else new StandInClassBook(host)
  }

  def scheduler: ClassScheduler = {
    val books = inOnion
    if (books != null) books.scheduler else StandInClassScheduler
  }
}

/** The class book in Scala: what answers in a compiler built without the Onion one. */
final class StandInClassBook(val host: ClassDefinition) extends ClassBook {
  private var closureCounter = 0
  private val made = mutable.ArrayBuffer[CompiledClass]()
  private val protectedAccessors = mutable.LinkedHashMap[TypedAST.Method, String]()
  private val protectedFieldAccessors = mutable.LinkedHashMap[(TypedAST.FieldRef, String, Boolean), String]()

  private def packageOf(className: String): String =
    val i = className.lastIndexOf('.')
    if i < 0 then "" else className.substring(0, i)

  def nextClosureId(): Int = { closureCounter += 1; closureCounter }
  def addClosure(compiled: CompiledClass): Unit = made += compiled
  def closures: java.util.List[CompiledClass] = java.util.Arrays.asList(made.toSeq*)

  def methodAccessor(method: TypedAST.Method, targetType: TypedAST.Type): String =
    if !Modifier.isProtected(method.modifier) || Modifier.isStatic(method.modifier) then null
    else targetType match
      case ct: TypedAST.ClassType if ct.name == host.name && !method.affiliation.isInterface
          && packageOf(method.affiliation.name) != packageOf(host.name) =>
        protectedAccessors.getOrElseUpdate(method, "access$" + method.name + "$" + protectedAccessors.size)
      case _ => null

  def fieldAccessor(field: TypedAST.FieldRef, owner: String, write: Boolean, target: TypedAST.Type): String =
    val isStatic = Modifier.isStatic(field.modifier)
    def throughHost = target match
      case ct: TypedAST.ClassType => ct.name == host.name
      case _ => false
    if !Modifier.isProtected(field.modifier) || host.isInterface then null
    else if packageOf(field.affiliation.name) == packageOf(host.name) then null
    else if !isStatic && !throughHost then null
    else
      val key = (field, owner, write)
      protectedFieldAccessors.getOrElseUpdate(key,
        "access$" + (if write then "set$" else "get$") + field.name + "$" + protectedFieldAccessors.size)

  def accessors: java.util.List[MemberAccessor] =
    val all = new java.util.ArrayList[MemberAccessor]()
    for ((field, owner, write), name) <- protectedFieldAccessors do all.add(new MemberAccessor(name, null, field, owner, write))
    for (method, name) <- protectedAccessors do all.add(new MemberAccessor(name, method, null, null, false))
    all
}

/** The scheduler in Scala: what answers in a compiler built without the Onion one. */
object StandInClassScheduler extends ClassScheduler {
  def generateAll(classes: Array[ClassDefinition], parallel: Boolean,
                  generate: java.util.function.Function[ClassDefinition, Array[CompiledClass]]): Array[CompiledClass] =
    // Each class is generated against read-only typed structures and its own state, so
    // classes of one compilation are generated in parallel when there are enough of them
    // to pay for the hand-off; output order is the declaration order either way.
    val results: Seq[Array[CompiledClass]] =
      if classes.length >= 2 && parallel then
        // A worker thread does this thread's work, so it uses the Scala stand-ins when
        // this thread is asked to (`StandIns.run`, a per-thread switch).
        val standIns = onion.compiler.StandIns.forced
        def one(cd: ClassDefinition) =
          if standIns then onion.compiler.StandIns.run(generate.apply(cd)) else generate.apply(cd)
        try
          java.util.Arrays.stream(classes).parallel().map(cd => one(cd)).toArray.toSeq
            .asInstanceOf[Seq[Array[CompiledClass]]]
        catch
          case e: java.util.concurrent.CompletionException if e.getCause != null => throw e.getCause
      else classes.toSeq.map(generate.apply)
    (results.map(_.head) ++ results.flatMap(_.tail)).toArray
}
