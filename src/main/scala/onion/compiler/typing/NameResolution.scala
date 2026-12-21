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
    * (`OnionHeaderPass.on`, `buildImports`), so unlike a local class or an explicitly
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
  /** `OnionNameResolution.on`, which answers for this resolver. */
  private lazy val inOnion: NameResolutions = NameResolutions.create(context, this, owner)

  def resolveNode(typeNode: AST.TypeNode): Type = map(typeNode.desc)

  def getCandidateClassNames: Array[String] =
    inOnion.candidateClassNames()

  def map(descriptor: AST.TypeDescriptor): Type =
    inOnion.map(descriptor)

  /**
   * The type a simple name denotes inside the owner: one nested in the owner itself, or in a
   * class that encloses it, innermost first. Nested types of this compilation only.
   */
  /** The class this resolver resolves names for, or null. */
  def ownerClass: ClassType = if (owner == null) null else context.typing.table_.classes.getOrNull(owner)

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

  /**
   * "Did you mean" candidates for a type that did not resolve. For a dotted name whose
   * outer part is a class (`Result.Okk`, `onion.Result.Okk`) these are that class's member
   * classes in the same spelling (`Result.Ok`, `Result.Err`), so a misspelt nested name gets
   * a suggestion; otherwise the simple class names in scope.
   */
  def getCandidateClassNames(desc: AST.TypeDescriptor): Array[String] =
    inOnion.candidateClassNames(desc)

  // What the Onion part asks of the resolver that it cannot build itself.
  def primitiveTypeNames: Array[String] = NameResolver.PrimitiveTypeNames.toArray
  def commonDefaultImportNames: Array[String] = NameResolver.CommonDefaultImportNames.toArray
  /** The alias's target read where it is declared: its own parameters only in scope (#2510). */
  def aliasTarget(entry: TypeAliasEntry): Type = {
    val aliasMapper = new NameResolver(context.copy(imports = entry.imports))
    val savedTypeParams = context.typing.typeParams_
    context.typing.setTypeParams(TypeParamScope(scala.collection.mutable.Map.empty) ++ entry.typeParameters)
    try aliasMapper.map(entry.targetDescriptor)
    finally context.typing.setTypeParams(savedTypeParams)
  }
  /** `target` with the alias's parameters replaced by `args`. */
  def substituteAliasArguments(target: Type, entry: TypeAliasEntry, args: Array[Type]): Type =
    TypeSubstitution.substituteType(target, entry.typeParameters.map(_.name).zip(args).toMap, scala.collection.immutable.Map.empty, defaultToBound = false)

}

final class NameMapper(typing: Typing, imports: Seq[ImportItem])
  extends NameResolver(NameResolutionContext.fromTyping(typing, imports))
