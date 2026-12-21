package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.NameResolutionContext

/**
 * Type names resolved: `OnionNameResolution.on` implements it, one per [[NameResolver]];
 * the resolver keeps its Scala bodies as the stand-in. Null where the stand-in answers None.
 */
trait NameResolutions {
  def map(descriptor: AST.TypeDescriptor): Type
  def inaccessibleNested(tp: Type): ClassType
  def hostTypeParameterOwner(name: String): String
  def candidateClassNames(): Array[String]
  def candidateClassNames(desc: AST.TypeDescriptor): Array[String]
}

object NameResolutions {
  private val constructor: java.lang.reflect.Constructor[?] =
    if (System.getProperty("onion.nameresolution", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionNameResolution").getConstructor(classOf[NameResolutionHost])
      catch { case _: ClassNotFoundException => null }
  def create(host: => NameResolutionHost): NameResolutions =
    if (constructor == null) null else constructor.newInstance(host).asInstanceOf[NameResolutions]
}

/** What `OnionNameResolution.on` reaches of the names in scope: the class table, imports,
 *  type parameters and `type` aliases of the code a [[NameResolver]] resolves names for. */
final class NameResolutionHost(context: NameResolutionContext, ownerName: String) {
  private def imports: Seq[ImportItem] = context.imports

  /** The JVM name of the class names are resolved for; null for none. */
  def owner: String = ownerName
  def rootClass: ClassType = context.rootClass

  // Descriptors.
  /** The primitive a descriptor names; null for any other descriptor. */
  def primitive(desc: AST.TypeDescriptor): Type = desc match {
    case AST.PrimitiveType(AST.KChar) => BasicType.CHAR
    case AST.PrimitiveType(AST.KByte) => BasicType.BYTE
    case AST.PrimitiveType(AST.KShort) => BasicType.SHORT
    case AST.PrimitiveType(AST.KInt) => BasicType.INT
    case AST.PrimitiveType(AST.KLong) => BasicType.LONG
    case AST.PrimitiveType(AST.KFloat) => BasicType.FLOAT
    case AST.PrimitiveType(AST.KDouble) => BasicType.DOUBLE
    case AST.PrimitiveType(AST.KBoolean) => BasicType.BOOLEAN
    case AST.PrimitiveType(AST.KVoid) => BasicType.VOID
    case _ => null
  }
  def descriptors(xs: List[AST.TypeDescriptor]): Array[AST.TypeDescriptor] = xs.toArray
  def splitBase(desc: AST.TypeDescriptor): AST.TypeDescriptor = context.splitDescriptor(desc)._1
  def splitDimension(desc: AST.TypeDescriptor): Int = context.splitDescriptor(desc)._2

  // Types.
  def isVoid(tp: Type): Boolean = tp eq BasicType.VOID
  /** The class a primitive type argument is stored as; null when `tp` is no such primitive. */
  def wrapperName(tp: Type): String = tp match {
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
  def applied(raw: ClassType, args: Array[Type]): Type = AppliedClassType(raw, args.toList)
  /** `? extends upper`, with `super lower` when `hasLower` (a lower bound that did not resolve stays as null). */
  def wildcard(upper: Type, hasLower: Boolean, lower: Type): Type = new TypedAST.WildcardType(upper, if (hasLower) Some(lower) else None)
  def nullableOf(tp: Type): Type = NullableType.of(tp)
  def typeArguments(tp: AppliedClassType): Array[Type] = tp.typeArguments
  def isNestedPrivate(tp: Type): Boolean = tp match {
    case d: ClassDefinition => (d.modifier & Modifier.NESTED_PRIVATE) != 0
    case _ => false
  }
  def isInternal(c: ClassType): Boolean = Modifier.isInternal(c.modifier)
  def isNested(c: ClassType): Boolean = Modifier.isNested(c.modifier)
  def hasTypeParameter(c: ClassType, name: String): Boolean = c.typeParameters.exists(_.name == name)

  // The class table.
  def loadOrNull(name: String): ClassType = context.table.loadOrNull(name)
  def loadDottedOrNull(name: String): ClassType = context.table.loadDottedOrNull(name)
  def lookup(name: String): ClassType = context.table.lookup(name)
  /** A class of this compilation; null when there is none. */
  def compiledClass(name: String): ClassType = context.table.classes.getOrNull(name)
  def compiledClassCount: Int = context.table.classes.size
  def compiledClassNames: Array[String] = context.table.classes.values.map(_.name).toArray
  def loadArray(component: Type, dimension: Int): Type = context.table.loadArray(component, dimension)
  def memberClassCandidates(outer: ClassType, prefix: String): Array[String] = context.table.memberClassCandidates(outer, prefix).toArray

  // Names in scope.
  def typeParameter(name: String): TypeVariableType = context.currentTypeParams.get(name).map(_.variableType).orNull
  def moduleName: String = {
    val module = context.currentUnit.module
    if (module != null) module.name else null
  }
  def createFQCN(module: String, name: String): String = context.createFQCN(module, name)
  /** The class names `name` may mean through the imports, in their order. */
  def importMatches(name: String): Array[String] = imports.iterator.flatMap(_.matches(name)).toArray
  /** Likewise, explicit imports first: a single-type import shadows an on-demand one (#2025). */
  def importMatchesExplicitFirst(name: String): Array[String] = {
    val (explicitImports, onDemandImports) = imports.partition(!_.isOnDemand)
    (explicitImports.iterator ++ onDemandImports.iterator).flatMap(_.matches(name)).toArray
  }
  def explicitImportNames: Array[String] = imports.filterNot(_.isOnDemand).map(_.simpleName).toArray
  def primitiveTypeNames: Array[String] = NameResolver.PrimitiveTypeNames.toArray
  def commonDefaultImportNames: Array[String] = NameResolver.CommonDefaultImportNames.toArray

  /** The import scan's outcome per simple name, kept while no class is added (see the Onion code). */
  private lazy val scanMemo = context.table.importScanMemo(imports)
  def isScanMemoized(name: String): Boolean = scanMemo.contains(name)
  def scanMemoClass(name: String): ClassType = scanMemo(name)._1
  def scanMemoGeneration(name: String): Int = scanMemo(name)._2
  def memoizeScan(name: String, found: ClassType, generation: Int): Unit = scanMemo(name) = (found, generation)

  // Type aliases.
  def hasAliases: Boolean = context.typeAliases.nonEmpty
  def alias(fqcn: String): TypeAliasEntry = context.typeAliases.getOrElse(fqcn, null)
  def aliasParameterCount(entry: TypeAliasEntry): Int = entry.typeParameters.length
  def isResolvingAlias(entry: TypeAliasEntry): Boolean = context.typeAliasResolutionStack.contains(entry.fqcn)
  def enterAlias(entry: TypeAliasEntry): Unit = context.typeAliasResolutionStack += entry.fqcn
  def leaveAlias(entry: TypeAliasEntry): Unit = context.typeAliasResolutionStack -= entry.fqcn
  /** The alias's target read where it is declared: its own parameters only in scope (#2510). */
  def aliasTarget(entry: TypeAliasEntry): Type = {
    val aliasMapper = new NameResolver(context.copy(imports = entry.imports))
    val savedTypeParams = context.currentTypeParams
    context.updateTypeParams(TypeParamScope(scala.collection.mutable.Map.empty) ++ entry.typeParameters)
    try aliasMapper.map(entry.targetDescriptor)
    finally context.updateTypeParams(savedTypeParams)
  }
  /** `target` with the alias's parameters replaced by `args`. */
  def substituteAliasArguments(target: Type, entry: TypeAliasEntry, args: Array[Type]): Type =
    TypeSubstitution.substituteType(target, entry.typeParameters.map(_.name).zip(args).toMap, scala.collection.immutable.Map.empty, defaultToBound = false)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = context.report(error, node, items.toSeq)

  def CYCLIC_TYPE_ALIAS: SemanticError = SemanticError.CYCLIC_TYPE_ALIAS
  def TYPE_ARGUMENT_ARITY_MISMATCH: SemanticError = SemanticError.TYPE_ARGUMENT_ARITY_MISMATCH
}
