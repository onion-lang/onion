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

/** The class books and the scheduler, written in Onion. */
trait ClassBooks {
  def book(host: ClassDefinition): ClassBook
  def scheduler: ClassScheduler
}

object ClassBooks {
  private lazy val chosen: ClassBooks =
    try Class.forName("onion.compiler.backend.asm.OnionClassGeneration").getConstructor().newInstance().asInstanceOf[ClassBooks]
    catch { case e: ClassNotFoundException => throw BackendLoader.missing(e) }

  /** Written in Onion. */
  def inOnion: ClassBooks = chosen

  def book(host: ClassDefinition): ClassBook = chosen.book(host)

  /**
   * The scheduler written in Onion. A worker thread does this thread's work, so it uses the
   * Scala stand-ins of the parts that still have one when this thread is asked to
   * (`StandIns.run`, a per-thread switch).
   */
  def scheduler: ClassScheduler = {
    val inner = chosen.scheduler
    if (!onion.compiler.StandIns.forced) inner
    else new ClassScheduler {
      def generateAll(classes: Array[ClassDefinition], parallel: Boolean,
                      generate: java.util.function.Function[ClassDefinition, Array[CompiledClass]]): Array[CompiledClass] =
        inner.generateAll(classes, parallel, cd => onion.compiler.StandIns.run(generate.apply(cd)))
    }
  }
}

