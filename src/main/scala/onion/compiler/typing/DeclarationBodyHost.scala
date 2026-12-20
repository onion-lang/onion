package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}

import scala.jdk.CollectionConverters.*

/**
 * The bodies of declarations as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionDeclarationBodies.on`).
 * [[DeclarationBodySupport]] delegates here and keeps its Scala bodies as the stand-in
 * (`-Donion.declarationbodies=scala`); each method is documented there.
 */
trait DeclarationBodies {
  def processClassDeclaration(host: DeclarationBodyHost, node: AST.ClassDeclaration): Unit
  def unitDefaultJobs(host: DeclarationBodyHost, unit: AST.CompilationUnit): java.util.List[DefaultScheduling.Job]
  def recordConstructor(host: DeclarationBodyHost, node: AST.RecordDeclaration): ConstructorDefinition
  def predefineRecordDefaults(host: DeclarationBodyHost, node: AST.RecordDeclaration): Unit
  def processExtensionDeclaration(host: DeclarationBodyHost, node: AST.ExtensionDeclaration): Unit
}

object DeclarationBodies {
  private val chosen: DeclarationBodies =
    if (System.getProperty("onion.declarationbodies", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionDeclarationBodies").getConstructor().newInstance().asInstanceOf[DeclarationBodies]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.declarationbodies=scala` and inside [[StandIns.run]]. */
  def inOnion: DeclarationBodies = if (chosen == null || StandIns.forced) null else chosen
}

/** What a held-back default tells its declaration: the top-level names that hold it, and the functions in between. */
trait DefaultHold {
  def hold(roots: Seq[String], via: Seq[String]): Unit
}

/** What the declaration-body code written in Onion asks of the typing in progress, and the body pass's steps it hands members to. */
final class DeclarationBodyHost(
  typing: Typing,
  unitContext: TypingUnitContext,
  bodyContext: TypingBodyContext,
  classInitializerSupport: ClassInitializerSupport,
  methodBodySupport: MethodBodySupport,
  processMethodDeclaration: AST.MethodDeclaration => Unit,
  processConstructorDeclaration: AST.ConstructorDeclaration => Unit
) {
  /** The typed node of a declaration; null when it has none. */
  def kernelOf(node: AST.Node): Node = typing.lookupKernelNode(node).orNull
  /** Makes `definition` the class being typed, with its own name resolver. */
  def enter(definition: ClassDefinition): Unit = {
    unitContext.currentDefinition = definition
    typing.find(definition.name).foreach(unitContext.currentMapper = _)
  }
  def leave(): Unit = {
    unitContext.currentDefinition = null
    unitContext.currentMapper = null
  }
  def enterTopClass(): Unit = {
    typing.loadTopClass.collect { case cd: ClassDefinition => cd }.foreach(unitContext.currentDefinition = _)
    typing.findTopClassMapper.foreach(unitContext.currentMapper = _)
  }
  /** Runs `body` with the type parameters `node` declares in scope, over none (`fresh`) or over those in scope now. */
  def withTypeParams(node: AST.Node, fresh: Boolean, body: Runnable): Unit = {
    val declared = typing.declaredTypeParams_.getOrElse(node, Seq())
    typing.openTypeParams((if (fresh) typing.emptyTypeParams else unitContext.currentTypeParams) ++ declared)(body.run())
  }
  /** Runs `body` with no type parameters in scope. */
  def withNoTypeParams(body: Runnable): Unit = typing.openTypeParams(typing.emptyTypeParams)(body.run())
  def receiverType(node: AST.ExtensionDeclaration): Type = typing.mapFromExtensionReceiver(node.receiverType).orNull

  def processTypeContracts(definition: ClassDefinition, node: AST.ClassDeclaration): Unit =
    methodBodySupport.processTypeContracts(definition, node.invariants, node.histories)
  def collectFieldInitializer(node: AST.FieldDeclaration, definition: ClassDefinition,
    instance: java.util.List[ActionStatement], statics: java.util.List[ActionStatement]): Unit =
    classInitializerSupport.collectFieldInitializer(node, definition, instance.asScala, statics.asScala)
  def collectDelegatedFieldInitializer(node: AST.DelegatedFieldDeclaration, definition: ClassDefinition,
    instance: java.util.List[ActionStatement], statics: java.util.List[ActionStatement]): Unit =
    classInitializerSupport.collectDelegatedFieldInitializer(node, definition, instance.asScala, statics.asScala)
  def injectInstanceInitializers(definition: ClassDefinition, initializers: java.util.List[ActionStatement]): Unit =
    classInitializerSupport.injectInstanceInitializers(definition, initializers.asScala.toSeq)
  def setStaticInitializers(definition: ClassDefinition, initializers: java.util.List[ActionStatement]): Unit =
    definition.setStaticInitializers(initializers.asScala.toArray)
  def processMethod(node: AST.MethodDeclaration): Unit = processMethodDeclaration(node)
  def processConstructor(node: AST.ConstructorDeclaration): Unit = processConstructorDeclaration(node)
  def processExtensionMethod(node: AST.MethodDeclaration, receiverType: Type, definition: ClassDefinition): Unit =
    methodBodySupport.processExtensionMethodDeclaration(node, receiverType, definition)

  def predefineDefaults(method: MethodDefinition, args: List[AST.Argument]): Unit = methodBodySupport.predefineDefaults(method, args)
  def predefineConstructorDefaults(ctor: ConstructorDefinition, args: List[AST.Argument]): Unit =
    methodBodySupport.predefineConstructorDefaults(ctor, args)
  def predefineExtensionDefaults(node: AST.MethodDeclaration, receiverType: Type, definition: ClassDefinition): Unit =
    methodBodySupport.predefineExtensionDefaults(node, receiverType, definition)
  def predefineExtensionParameterNames(node: AST.MethodDeclaration): Unit = methodBodySupport.predefineExtensionParameterNames(node)

  def setPrimaryParameterNames(definition: ClassDefinition, names: java.util.List[String]): Unit =
    definition.primaryParameterNames = names.asScala.toSet
  def constructorsOf(tp: ClassType): Array[ConstructorRef] = tp.constructors.toArray
  def isAccessible(ctor: ConstructorRef, from: ClassDefinition): Boolean = MemberAccess.isMemberAccessible(ctor, from)
  /** E0021 for the implicit `super()`, with the parent's constructors as the message lists them. */
  def reportNoSuperConstructor(node: AST.Node, parent: ClassType): Unit =
    bodyContext.report(SemanticError.CONSTRUCTOR_NOT_FOUND, node, parent, Array.empty[Type], parent.constructors)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)

  /** A call above the declaration may name its parameters before its defaults are typed (#3110, #3261). */
  def nameParameters(method: MethodDefinition, args: List[AST.Argument]): Unit =
    method.setArgumentsWithDefaults(
      args.zipWithIndex.map { case (arg, i) => TypedAST.MethodArgument(arg.name, method.arguments(i), None) }.toArray)
  def hasTypedDefaults(method: MethodDefinition): Boolean = method.argumentsWithDefaults.exists(_.defaultValue.isDefined)
  def holdBack(method: MethodDefinition, roots: Seq[String], via: Seq[String], omittableFrom: Int): Unit = {
    method.defaultsHeldBackBy = roots; method.defaultsHeldBackVia = via; method.defaultsOmittableFrom = omittableFrom
  }
  def holdBack(ctor: ConstructorDefinition, roots: Seq[String], via: Seq[String], omittableFrom: Int): Unit = {
    ctor.defaultsHeldBackBy = roots; ctor.defaultsHeldBackVia = via; ctor.defaultsOmittableFrom = omittableFrom
  }
  def job(name: String, mentions: java.util.Set[String], topLevelReads: java.util.Set[String], hold: DefaultHold, body: Runnable): DefaultScheduling.Job =
    DefaultScheduling.Job(name, mentions.asScala.toSet, topLevelReads.asScala.toSet, (roots, via) => hold.hold(roots, via), () => body.run())

  /** Every type alias, as `[name0, name1, ...]`, beside [[typeAliasTargets]]. */
  def typeAliasNames: Array[String] = typing.typeAliases_.values.map(_.node.name).toArray
  def typeAliasTargets: Array[AST.TypeNode] = typing.typeAliases_.values.map(_.node.targetType).toArray
  /** The unit's imports as `[name0, written0, name1, written1, ...]`; empty when it has none. */
  def importPairs(unit: AST.CompilationUnit): Array[String] =
    if (unit.imports == null) Array.empty else unit.imports.mapping.flatMap((k, v) => List(k, v)).toArray

  def CONSTRUCTOR_DELEGATION_CYCLE: SemanticError = SemanticError.CONSTRUCTOR_DELEGATION_CYCLE
  def METHOD_NOT_ACCESSIBLE: SemanticError = SemanticError.METHOD_NOT_ACCESSIBLE
  def SECONDARY_CONSTRUCTOR_MUST_DELEGATE: SemanticError = SemanticError.SECONDARY_CONSTRUCTOR_MUST_DELEGATE
}
