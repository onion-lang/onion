package onion.compiler.typing

import onion.compiler.TypedAST._
import onion.compiler._
import onion.compiler.SemanticError._
import onion.compiler.typing.session.NameResolutionContext

import scala.collection.mutable.Map

/** A resolved type parameter. `constraints` are the type-class traits from a
  * `[T: Numeric]` context bound (resolved to their interface types); the eventual
  * dictionary-passing derives one dictionary parameter per constraint. */
final case class TypeParam(name: String, variableType: TypedAST.TypeVariableType, upperBound: ClassType, constraints: List[ClassType] = Nil)

final case class TypeParamScope(params: Map[String, TypeParam]) {
  def get(name: String): Option[TypeParam] = params.get(name)
  def ++(ps: Seq[TypeParam]): TypeParamScope = if (ps.isEmpty) this else copy(params ++ ps.map(p => p.name -> p))
}

final case class TypeAliasEntry(
  fqcn: String,
  typeParameters: Seq[TypeParam],
  targetDescriptor: AST.TypeDescriptor,
  node: AST.TypeAliasDeclaration,
  imports: Seq[ImportItem]
)

object NameResolver {
  /** Class-not-found suggestion candidates so a Java/Scala-style lowercase spelling
    * (`int`, `boolean`, ...), which parses as an ordinary unresolved reference type,
    * gets "did you mean `Int`?" instead of a bare "check spelling or add import".
    * Delegates to the shared `onion.compiler.PrimitiveTypeNames` -- see its doc
    * comment for the other call site this must stay in sync with. */
  private[compiler] val PrimitiveTypeNames: Seq[String] = onion.compiler.PrimitiveTypeNames.all

  /** `String` resolves only through the default on-demand `java.lang.*` import
    * (`TypingHeaderPass.buildImports`), so unlike a local class or an explicitly
    * imported one, it never lands in `getCandidateClassNames`'s candidate pool.
    * A typo of it then gets no suggestion at all, or, worse, an unrelated
    * primitive name that happens to be closer in edit distance to the eight
    * entries in `PrimitiveTypeNames` than to the correct answer. */
  private[compiler] val CommonDefaultImportNames: Seq[String] = Seq("String")

}

/**
 * @param owner the class this resolver resolves names for, by its JVM name (`pkg.Outer$Inner`),
 *              or null for a resolver tied to no class. A simple name is looked up among the
 *              types nested in the owner and in each class enclosing it before anywhere else.
 */
class NameResolver(private val context: NameResolutionContext, private val owner: String = null) {
  private def imports: Seq[ImportItem] = context.imports

  /** `OnionNameResolution.on`, which answers for this resolver. */
  private lazy val inOnion: NameResolutions = NameResolutions.create(new NameResolutionHost(context, owner))

  def resolveNode(typeNode: AST.TypeNode): Type = map(typeNode.desc)

  def getCandidateClassNames: Array[String] =
    inOnion.candidateClassNames()

  def map(descriptor: AST.TypeDescriptor): Type =
    inOnion.map(descriptor)

  private lazy val scanMemo = context.table.importScanMemo(imports)

  /**
   * The type a simple name denotes inside the owner: one nested in the owner itself, or in a
   * class that encloses it, innermost first. Nested types of this compilation only.
   */
  /** The class this resolver resolves names for, or null. */
  def ownerClass: ClassType = if (owner == null) null else context.table.classes.getOrNull(owner)

  /**
   * A nested type written in a `private:` section (or before the first section) of its host
   * that `tp` names and the owner may not: such a type is named only inside the top-level
   * type that encloses it, as in Java. None when `tp` names no such type.
   */
  def inaccessibleNested(tp: Type): Option[ClassType] =
    Option(inOnion.inaccessibleNested(tp))

  /**
   * When the owner is a nested type and `name` is a type parameter of a class enclosing
   * it, that host's simple name (`Box` for `class Box[T] { record Holder(x: T) }`):
   * a nested type is static and never sees its host's type parameters (#3635).
   */
  def hostTypeParameterOwner(name: String): Option[String] =
    Option(inOnion.hostTypeParameterOwner(name))

  private def nestedInOwner(name: String): ClassType = {
    var host = owner
    while (host != null) {
      // Only a type declared in a body: a compiler-made class (`Extension$String`, an
      // instance's `Show$Int`) has such a name too and is no nested type.
      val found = context.table.classes.getOrNull(host + "$" + name)
      if (found != null && Modifier.isNested(found.modifier)) return found
      val end = host.lastIndexOf('$')
      host = if (end > host.lastIndexOf('.')) host.substring(0, end) else null
    }
    null
  }

  private def forName(name: String, qualified: Boolean): ClassType = {
    if (qualified) {
      val direct = context.table.loadOrNull(name)
      if (direct != null) direct else forNestedName(name)
    } else {
      context.currentTypeParams.get(name).map(_.variableType).getOrElse {
        val module = context.currentUnit.module
        val moduleName = if (module != null) module.name else null
        val aliasFqcn = context.createFQCN(moduleName, name)
        val nested = nestedInOwner(name)
        val local = if (nested != null) nested else context.table.lookup(aliasFqcn)
        if (local != null) {
          local
        } else {
          // The import scan is the expensive path: every on-demand import yields a candidate
          // FQCN, each candidate is looked up and, on a miss, retried as a nested-class name.
          // The same simple name is resolved many times per unit, so the outcome is memoized
          // per resolver. A negative outcome is only trusted while no class has been added
          // to the table since it was recorded -- a class registered later could turn it
          // positive -- which the local class count tracks.
          val generation = context.table.classes.size
          scanMemo.get(name) match {
            case Some((found, gen)) if found != null || gen == generation => found
            case _ =>
              // An explicit import (named, with or without `as`) must shadow a
              // same-named class a default on-demand import (java.lang.*,
              // java.util.*, javax.swing.*, ...) would otherwise resolve the name
              // to -- the same priority Java itself gives a single-type import
              // over an on-demand one. Without this, `import { java.util.List as
              // JList; }` silently resolved `JList` to the unrelated
              // `javax.swing.JList` instead of the user's own alias (#2025).
              val (explicitImports, onDemandImports) = imports.partition(!_.isOnDemand)
              val found = (explicitImports.iterator ++ onDemandImports.iterator)
                .flatMap(_.matches(name))
                .map(fqcn => {
                  // A candidate the imports produced is already qualified: it is a class,
                  // or a nested class under a class the same prefix names (`java.util.Map.*`
                  // yielding `java.util.Map.Entry`). Feeding it back through the import
                  // scan, as `forName(_, qualified = true)` did, generated further
                  // candidates such as `java.lang.onion$Object` for each one.
                  val direct = context.table.loadOrNull(fqcn)
                  if (direct != null) direct else forDollarNested(fqcn)
                })
                .find(_ != null)
                .orNull
              scanMemo(name) = (found, generation)
              found
          }
        }
      }
    }
  }

  /**
   * Resolve dotted names that denote nested classes: Map.Entry becomes
   * java.util.Map$Entry (resolving the head through imports, see forNestedName), and
   * a.b.C.D tries a.b.C$D, then a.b$C$D -- the longest package prefix first, as Java does,
   * and only under an outer class that exists (ClassTable.loadDottedOrNull). The
   * unconditional form turned every miss into a fan of misses: `onion.Object` (absent)
   * became `onion$Object`, which went back through the import scan as an unqualified
   * name and produced eight more classpath probes, for every name in every unit.
   */
  private def forDollarNested(name: String): ClassType =
    if (!name.contains(".")) null else context.table.loadDottedOrNull(name)

  /**
   * "Did you mean" candidates for a type that did not resolve. For a dotted name whose
   * outer part is a class (`Result.Okk`, `onion.Result.Okk`) these are that class's member
   * classes in the same spelling (`Result.Ok`, `Result.Err`), so a misspelt nested name gets
   * a suggestion; otherwise the simple class names in scope.
   */
  def getCandidateClassNames(desc: AST.TypeDescriptor): Array[String] =
    inOnion.candidateClassNames(desc)

  private def forNestedName(name: String): ClassType = {
    if (!name.contains(".")) return null
    val nested = forDollarNested(name)
    if (nested != null) return nested
    val parts = name.split('.')
    // Head resolved through imports: Map.Entry with java.util.Map imported
    val rest = parts.tail.mkString("$")
    imports.iterator
      .flatMap(_.matches(parts.head))
      .filter(fqcn => context.table.loadOrNull(fqcn) != null)
      .map(fqcn => context.table.loadOrNull(fqcn + "$" + rest))
      .find(_ != null)
      .orNull
  }

}

final class NameMapper(typing: Typing, imports: Seq[ImportItem])
  extends NameResolver(NameResolutionContext.fromTyping(typing, imports))
