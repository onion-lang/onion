package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Message
import onion.compiler.typing.session.{NameResolutionContext, TypingUnitContext}

import scala.jdk.CollectionConverters.*

/**
 * The header pass as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionHeaderPass.on`). [[TypingHeaderPass]]
 * delegates here and keeps its Scala bodies as the stand-in; each method is documented there.
 */
trait HeaderPass {
  def run(host: HeaderPassHost): Unit
  def checkImports(host: HeaderPassHost): Unit
  def collectStaticImports(host: HeaderPassHost): StaticImportList
}

object HeaderPass {
  private val chosen: HeaderPass =
    if (System.getProperty("onion.headerpass", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionHeaderPass").getConstructor().newInstance().asInstanceOf[HeaderPass]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.headerpass=scala` and inside [[StandIns.run]]. */
  def inOnion: HeaderPass = if (chosen == null || StandIns.forced) null else chosen
}

/** What the header pass written in Onion asks of the typing in progress: its tables, its registries, its reports. */
final class HeaderPassHost(typing: Typing, unitContext: TypingUnitContext) {
  def unit: AST.CompilationUnit = unitContext.unit
  def table: ClassTable = typing.table_
  def rootClass: ClassType = typing.table_.rootClass
  def topClass: String = typing.topClass
  private def moduleName: String = if (unit.module != null) unit.module.name else null
  /** A name declared in this unit, qualified by its module. */
  def fqcn(name: String): String = typing.createFQCN(moduleName, name)
  /** The on-demand import of the unit's own package: `p.*`, or `*` for the default package. */
  def moduleWildcard: String = if (moduleName != null) moduleName + ".*" else "*"
  def setStaticImports(list: StaticImportList): Unit = unitContext.staticImports = list

  def toplevels: Array[AST.Toplevel] = unit.toplevels.toArray
  /** The unit's imports as `[name0, written0, name1, written1, ...]`; empty when it has none. */
  def importPairs: Array[String] =
    if (unit.imports == null) Array.empty else unit.imports.mapping.flatMap((k, v) => List(k, v)).toArray
  /** The unit's static imports, likewise. */
  def staticImportPairs: Array[String] =
    if (unit.imports == null) Array.empty else unit.imports.staticImports.flatMap((k, v) => List(k, v)).toArray
  def defaultStaticImports: Array[String] = DefaultStaticImports.classes.toArray

  def importItem(name: String, dotted: String): ImportItem = ImportItem(name, dotted.split("\\.").toIndexedSeq)
  def importItem(name: String, segments: Array[String]): ImportItem = ImportItem(name, segments.toIndexedSeq)
  def importSeq(items: java.util.List[ImportItem]): Seq[ImportItem] = items.asScala.toSeq

  def memberClassCandidates(outer: ClassType, prefix: String): Array[String] =
    typing.table_.memberClassCandidates(outer, prefix).toArray
  /** Some class registered so far is declared in package `pkg`. */
  def declaresPackage(pkg: String): Boolean = typing.table_.classes.values.exists(c => c.name.startsWith(pkg + "."))
  def warnUnknownImportPackage(location: Location, pkg: String): Unit = {
    typing.warningReporter_.setSourceFile(unit.sourceFile)
    typing.warningReporter_.report(WarningCategory.UnknownImportPackage, location, Message("warning.W0031", pkg))
  }

  def newClass(location: Location, modifiers: Int, name: String, superClass: ClassType, interfaces: Array[ClassType]): ClassDefinition =
    ClassDefinition.newClass(location, modifiers, name, superClass, interfaces)
  def newInterface(location: Location, modifiers: Int, name: String): ClassDefinition =
    ClassDefinition.newInterface(location, modifiers, name, null)
  def setExtensionReceiver(node: ClassDefinition, written: String): Unit = node.extensionReceiverName = Some(written)
  def writtenForm(desc: AST.TypeDescriptor): String = TypeCheckingHelpers.writtenForm(desc)
  def markTopLevelContainer(node: ClassDefinition): Unit = node.isTopLevelContainer = true

  /** Adds a declared type to the class table, binds it to its declaration and gives it its name resolver. */
  def register(declaration: AST.Node, node: ClassDefinition, imports: Seq[ImportItem]): Unit = {
    typing.table_.classes.add(node)
    typing.put(declaration, node)
    typing.add(node.name, new NameResolver(NameResolutionContext.fromTyping(typing, imports), node.name))
  }
  /** The script's container: registered like a declared type, with a default constructor, bound to the unit. */
  def registerContainer(node: ClassDefinition, imports: Seq[ImportItem]): Unit = {
    typing.table_.classes.add(node)
    node.addDefaultConstructor
    typing.put(unit, node)
    typing.add(node.name, new NameResolver(NameResolutionContext.fromTyping(typing, imports), node.name))
  }
  def registerExtension(declaration: AST.ExtensionDeclaration, node: ClassDefinition): Unit =
    typing.registerExtensionDeclaration(declaration, node)
  def recordDeclaringFile(name: String): Unit = typing.classDeclaringFiles(name) = unit.sourceFile

  def isLoweredInstanceName(name: String): Boolean = typing.loweredInstanceNames.contains(name)
  def addLoweredInstanceName(name: String): Unit = typing.loweredInstanceNames += name
  /** The unit whose script container is named `name`; null when none is. */
  def containerOwner(name: String): AST.CompilationUnit = typing.topLevelContainerOwners.get(name).orNull
  def setContainerOwner(name: String): Unit = typing.topLevelContainerOwners(name) = unit
  /** The file that declared class `name`: as recorded, else the class's own, else "another file". */
  def declaringFile(name: String, existing: ClassType): String =
    typing.classDeclaringFiles.getOrElse(name,
      existing match { case cd: ClassDefinition => cd.getSourceFile; case _ => "another file" })
  def addScriptOverClass(name: String): Unit = typing.scriptOverClassNames.add(name)
  def addDuplicateScriptUnit(): Unit = typing.duplicateScriptUnits.add(unit)

  def hasTypeAlias(fqcn: String): Boolean = typing.typeAliases_.contains(fqcn)
  /** Records an alias with no type parameters yet: the outline pass fills them in. */
  def registerTypeAlias(fqcn: String, declaration: AST.TypeAliasDeclaration, imports: Seq[ImportItem]): Unit =
    typing.typeAliases_(fqcn) = TypeAliasEntry(fqcn, Seq.empty, declaration.targetType.desc, declaration, imports)

  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = typing.report(error, node, items*)
  def report(error: SemanticError, location: Location, items: Array[AnyRef]): Unit = typing.report(error, location, items*)
  def message(key: String, a: String, b: String): String = Message(key, a, b)

  def CLASS_NOT_FOUND: SemanticError = SemanticError.CLASS_NOT_FOUND
  def DUPLICATE_CLASS: SemanticError = SemanticError.DUPLICATE_CLASS
  def DUPLICATE_TRAIT_INSTANCE: SemanticError = SemanticError.DUPLICATE_TRAIT_INSTANCE
  def DUPLICATE_TYPE_ALIAS: SemanticError = SemanticError.DUPLICATE_TYPE_ALIAS
}
