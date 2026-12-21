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

  /** `OnionNameResolution.on`, which answers for this resolver; null when absent or forced off. */
  private lazy val inOnion: NameResolutions = NameResolutions.create(new NameResolutionHost(context, owner))
  private def useOnion: Boolean = !StandIns.forced && inOnion != null

  def resolveNode(typeNode: AST.TypeNode): Type = map(typeNode.desc)

  /**
   * Java generics erase to reference types, so a primitive used as a type
   * argument is stored as its wrapper (Int -> Integer). The surface type stays
   * `Int`; boxing/unboxing happens transparently at use sites. This unifies
   * primitive and reference types the way Scala/Kotlin do, so `Map[String, Int]`
   * behaves like `Map[String, Integer]` (e.g. extension methods match, `put`
   * returns a nullable Integer rather than NPE-unboxing).
   */
  private def boxTypeArgument(arg: Type): Type = arg match {
    case bt: BasicType if bt != BasicType.VOID =>
      val wrapper = bt match {
        case BasicType.BOOLEAN => "java.lang.Boolean"
        case BasicType.BYTE => "java.lang.Byte"
        case BasicType.SHORT => "java.lang.Short"
        case BasicType.CHAR => "java.lang.Character"
        case BasicType.INT => "java.lang.Integer"
        case BasicType.LONG => "java.lang.Long"
        case BasicType.FLOAT => "java.lang.Float"
        case BasicType.DOUBLE => "java.lang.Double"
        case _ => null
      }
      if (wrapper == null) arg
      else {
        val loaded = context.table.loadOrNull(wrapper)
        if (loaded == null) arg else loaded
      }
    case _ => arg
  }

  def getCandidateClassNames: Array[String] =
    if (useOnion) inOnion.candidateClassNames() else standInGetCandidateClassNames

  private def standInGetCandidateClassNames: Array[String] = {
    val localClasses = context.table.classes.values.map(_.name).toSeq
    val importedClasses = imports.filterNot(_.isOnDemand).map(_.simpleName)
    (localClasses ++ importedClasses ++ NameResolver.PrimitiveTypeNames ++ NameResolver.CommonDefaultImportNames).distinct.toArray
  }

  def map(descriptor: AST.TypeDescriptor): Type =
    if (useOnion) inOnion.map(descriptor) else standInMap(descriptor)

  private def standInMap(descriptor: AST.TypeDescriptor): Type = descriptor match {
    case AST.PrimitiveType(AST.KChar)       => BasicType.CHAR
    case AST.PrimitiveType(AST.KByte)       => BasicType.BYTE
    case AST.PrimitiveType(AST.KShort)      => BasicType.SHORT
    case AST.PrimitiveType(AST.KInt)        => BasicType.INT
    case AST.PrimitiveType(AST.KLong)       => BasicType.LONG
    case AST.PrimitiveType(AST.KFloat)      => BasicType.FLOAT
    case AST.PrimitiveType(AST.KDouble)     => BasicType.DOUBLE
    case AST.PrimitiveType(AST.KBoolean)    => BasicType.BOOLEAN
    case AST.PrimitiveType(AST.KVoid)       => BasicType.VOID
    case AST.ReferenceType(name, qualified) =>
      aliasFor(name, qualified) match {
        case Some(entry) if entry.typeParameters.isEmpty =>
          resolveTypeAlias(entry, Nil)
        case _ =>
          forName(name, qualified)
      }
    case AST.ParameterizedType(base, params) =>
      val mappedArgs = params.map(standInMap).map(boxTypeArgument)
      if (mappedArgs.exists(_ == null)) return null

      base match {
        case AST.ReferenceType(name, qualified) =>
          aliasFor(name, qualified) match {
            case Some(aliasEntry) =>
              return resolveTypeAlias(aliasEntry, mappedArgs)
            case None =>
          }
        case _ =>
      }

      val raw = standInMap(base)
      if (raw == null) return null
      raw match {
        case clazz: ClassType =>
          TypedAST.AppliedClassType(clazz, mappedArgs)
        case _ =>
          raw
      }
    case AST.FunctionType(params, result) =>
      val mappedParams = params.map(standInMap)
      var mappedResult = standInMap(result)
      if (mappedParams.exists(_ == null) || mappedResult == null) return null
      // A side-effect-only function type (() -> void / () -> Unit) cannot use
      // the JVM void type as a type argument, so we erase it to Object at the
      // FunctionN interface level. This matches how closure bodies with no
      // meaningful return are already compiled.
      if (mappedResult eq BasicType.VOID) mappedResult = context.rootClass
      val arity = mappedParams.length
      val functionType = context.table.loadOrNull(s"onion.Function$arity")
      if (functionType == null) return null
      // FunctionN's type parameters are reference types; box a primitive param/
      // result the same way AST.ParameterizedType's generic arguments already
      // are, so `Int -> Int` is really `Function1[Int, Int]` as CLAUDE.md
      // documents, not a distinct (unboxed) type that happens to print the same.
      TypedAST.AppliedClassType(functionType, (mappedParams.map(boxTypeArgument) :+ boxTypeArgument(mappedResult)).toList)
    case AST.ArrayType(component) =>
      val (base, dimension) = context.splitDescriptor(descriptor)
      val mappedBase = standInMap(base)
      // The component class may be unresolvable (already reported); don't
      // construct an ArrayType around null (fuzz: 'val xs: L[]')
      if (mappedBase == null) null
      else context.table.loadArray(mappedBase, dimension)
    case AST.WildcardType(upperBound, lowerBound) =>
      val mappedUpper = upperBound.map(standInMap).getOrElse(context.rootClass)
      val mappedLower = lowerBound.map(standInMap)
      new TypedAST.WildcardType(mappedUpper, mappedLower)
    case AST.NullableType(inner) =>
      val mappedInner = standInMap(inner)
      if (mappedInner == null) null else TypedAST.NullableType.of(mappedInner)
    case _ =>
      null
  }

  /**
   * The `type` alias a type name refers to, if any. A type parameter in scope (the
   * class's, record's or method's own `[T]`) shadows a same-named alias, as a local
   * type parameter shadows an outer name in Java and Scala (#2510); `forName` then
   * resolves it to the parameter.
   */
  private def aliasFor(name: String, qualified: Boolean): Option[TypeAliasEntry] = {
    if (!qualified && context.currentTypeParams.get(name).isDefined) return None
    val aliasFqcn =
      if (qualified) name
      else {
        val module = context.currentUnit.module
        val moduleName = if (module != null) module.name else null
        context.createFQCN(moduleName, name)
      }
    context.typeAliases.get(aliasFqcn).orElse {
      if (!qualified && context.typeAliases.nonEmpty) {
        imports.iterator.flatMap(_.matches(name)).flatMap(fqcn => context.typeAliases.get(fqcn)).nextOption()
      } else None
    }
  }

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
    if (useOnion) Option(inOnion.inaccessibleNested(tp)) else standInInaccessibleNested(tp)

  private def standInInaccessibleNested(tp: Type): Option[ClassType] = tp match {
    case n: NullableType => standInInaccessibleNested(n.innerType)
    case a: ArrayType => standInInaccessibleNested(a.component)
    case a: AppliedClassType => standInInaccessibleNested(a.raw).orElse(a.typeArguments.iterator.flatMap(standInInaccessibleNested).nextOption())
    case d: ClassDefinition if (d.modifier & Modifier.NESTED_PRIVATE) != 0 && outermost(d.name) != outermost(owner) => Some(d)
    // An `internal` type is named in its own module only
    case c: ClassType if Modifier.isInternal(c.modifier) && packageOf(c.name) != ownerPackage => Some(c)
    case _ => None
  }

  private def packageOf(name: String): String = {
    val end = name.lastIndexOf('.')
    if (end < 0) "" else name.substring(0, end)
  }

  /** The module of the code this resolver resolves names for. */
  private def ownerPackage: String =
    if (owner != null) packageOf(owner)
    else {
      val module = context.currentUnit.module
      if (module == null) "" else module.name
    }

  private def outermost(name: String): String =
    if (name == null) null
    else {
      val end = name.indexOf('$', name.lastIndexOf('.') + 1)
      if (end < 0) name else name.substring(0, end)
    }

  /**
   * When the owner is a nested type and `name` is a type parameter of a class enclosing
   * it, that host's simple name (`Box` for `class Box[T] { record Holder(x: T) }`):
   * a nested type is static and never sees its host's type parameters (#3635).
   */
  def hostTypeParameterOwner(name: String): Option[String] =
    if (useOnion) Option(inOnion.hostTypeParameterOwner(name)) else standInHostTypeParameterOwner(name)

  private def standInHostTypeParameterOwner(name: String): Option[String] = {
    val self = ownerClass
    if (self == null || !Modifier.isNested(self.modifier)) return None
    var host = owner
    while (true) {
      val end = host.lastIndexOf('$')
      if (end <= host.lastIndexOf('.')) return None
      host = host.substring(0, end)
      val hc = context.table.classes.getOrNull(host)
      if (hc != null && hc.typeParameters.exists(_.name == name))
        return Some(host.substring(host.lastIndexOf('.') + 1).replace('$', '.'))
    }
    None
  }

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
    if (useOnion) inOnion.candidateClassNames(desc) else standInGetCandidateClassNames(desc)

  private def standInGetCandidateClassNames(desc: AST.TypeDescriptor): Array[String] = {
    val dotted = desc match {
      case AST.ReferenceType(name, _) => name
      case AST.ParameterizedType(AST.ReferenceType(name, _), _) => name
      case AST.NullableType(AST.ReferenceType(name, _)) => name
      case _ => ""
    }
    val nested = if (dotted.contains(".")) nestedCandidates(dotted) else Nil
    if (nested.nonEmpty) nested.toArray else standInGetCandidateClassNames
  }

  private def nestedCandidates(name: String): Seq[String] = {
    val parts = name.split('.')
    var i = parts.length - 1
    while (i >= 1) {
      val prefix = parts.take(i).mkString(".")
      forName(prefix, qualified = prefix.contains(".")) match {
        case _: TypeVariableType =>
        case null =>
        case outer => return context.table.memberClassCandidates(outer, prefix)
      }
      i -= 1
    }
    Nil
  }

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

  private def resolveTypeAlias(entry: TypeAliasEntry, typeArgs: List[Type]): Type = {
    if (context.typeAliasResolutionStack.contains(entry.fqcn)) {
      context.report(CYCLIC_TYPE_ALIAS, entry.node, Seq(entry.fqcn))
      return null
    }

    val params = entry.typeParameters
    if (params.nonEmpty && typeArgs.length != params.length) {
      context.report(
        TYPE_ARGUMENT_ARITY_MISMATCH,
        entry.node,
        Seq(
          entry.fqcn,
          Integer.valueOf(params.length),
          Integer.valueOf(typeArgs.length)
        )
      )
      return null
    }

    context.typeAliasResolutionStack += entry.fqcn
    try {
      val aliasMapper = new NameResolver(context.copy(imports = entry.imports))
      // The target means what it means where the alias is declared: only the alias's own
      // parameters are in scope, never the [T] of the class or method using it (#2510).
      // Those parameters are then replaced by the arguments, so no alias parameter name
      // reaches the use site, where a same-named class or method [A] would capture it.
      val savedTypeParams = context.currentTypeParams
      context.updateTypeParams(TypeParamScope(Map.empty) ++ params)
      val target =
        try aliasMapper.map(entry.targetDescriptor)
        finally context.updateTypeParams(savedTypeParams)
      if (target == null || params.isEmpty) target
      else TypeSubstitution.substituteType(target, params.map(_.name).zip(typeArgs).toMap, scala.collection.immutable.Map.empty, defaultToBound = false)
    } finally {
      context.typeAliasResolutionStack -= entry.fqcn
    }
  }
}

final class NameMapper(typing: Typing, imports: Seq[ImportItem])
  extends NameResolver(NameResolutionContext.fromTyping(typing, imports))
