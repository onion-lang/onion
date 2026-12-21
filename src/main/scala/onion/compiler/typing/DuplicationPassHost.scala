package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Classes
import onion.compiler.typing.session.TypingUnitContext

/**
 * The duplication pass as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionDuplicationPass.on`).
 * [[TypingDuplicationPass]] delegates here and keeps its Scala bodies as the stand-in
 * (`-Donion.duplicationpass=scala`).
 */
trait DuplicationPass {
  def run(host: DuplicationPassHost): Unit
}

object DuplicationPass {
  private val chosen: DuplicationPass =
    if (System.getProperty("onion.duplicationpass", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionDuplicationPass").getConstructor().newInstance().asInstanceOf[DuplicationPass]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.duplicationpass=scala` and inside [[StandIns.run]]. */
  def inOnion: DuplicationPass = if (chosen == null || StandIns.forced) null else chosen
}

/** What the duplication pass written in Onion asks of the typing in progress. */
final class DuplicationPassHost(typing: Typing, unitContext: TypingUnitContext) {
  def toplevels: Array[AST.Toplevel] = unitContext.unit.toplevels.toArray
  def useTopClassMapper(): Unit = typing.findTopClassMapper.foreach(unitContext.currentMapper = _)
  /** Makes `clazz` the class being checked, with its own name resolver. */
  def enter(clazz: ClassDefinition): Unit = {
    unitContext.currentDefinition = clazz
    typing.find(clazz.name).foreach(unitContext.currentMapper = _)
  }
  def currentDefinition: ClassDefinition = unitContext.currentDefinition
  /** The typed node of a declaration; null when it has none. */
  def kernelOf(node: AST.Node): Node = typing.lookupKernelNode(node).orNull
  def load(name: String): ClassType = typing.load(name).orNull
  def methodsOf(tp: ClassType): Array[Method] = tp.methods.toArray
  def interfacesOf(tp: ClassType): Array[ClassType] = tp.interfaces.toArray
  def displayName(tp: Type): String = tp.displayName
  def interfaceMethods(tp: ClassType): Array[Method] = Classes.getInterfaceMethods(tp).toArray(Array.empty[Method])
  def typeArgumentName(tp: Type): String = TraitInstanceKeys.typeArgumentName(tp)
  def hasTraitInstance(traitName: String, typeKey: String): Boolean = typing.traitInstances.contains((traitName, typeKey))
  def putTraitInstance(traitName: String, typeKey: String, className: String): Unit = typing.traitInstances((traitName, typeKey)) = className
  def checkExtensionShadowing(node: AST.Node, method: ExtensionMethodDefinition): Unit = ExtensionShadowCheck.check(typing, node, method)

  def erasedConstructorDescriptor(ctor: ConstructorRef): String = DuplicationChecks.erasedConstructorDescriptor(ctor)
  /** A method's name and erased descriptor, the key two JVM methods collide on. */
  def erasedSignatureKey(method: Method): Array[String] = {
    val (name, desc) = DuplicationChecks.erasedSignatureKey(method)
    Array(name, desc)
  }

  /** The parameter types of a method forwarded to a `forward val` field, then its return type, at the field's type arguments. */
  def forwardedSignature(fieldType: Type, method: Method): Array[Type] = {
    val classSubst = TypeSubstitution.hierarchySubstitution(fieldType, method.affiliation)
    def sub(t: Type): Type =
      TypeSubstitution.substituteType(t, classSubst, scala.collection.immutable.Map.empty, defaultToBound = true)
    method.arguments.map(sub) :+ sub(method.returnType)
  }
  def mutableBinding(index: Int, tp: Type): ClosureLocalBinding = new ClosureLocalBinding(0, index, tp, isMutable = true)
  def newMethod(modifiers: Int, owner: ClassType, name: String, args: Array[Type], ret: Type, block: StatementBlock): MethodDefinition =
    new MethodDefinition(null, modifiers, owner, name, args, ret, block)
  def block(statements: Array[ActionStatement]): StatementBlock = new StatementBlock(statements*)

  def checkClass(clazz: ClassDefinition, location: Location): Unit = {
    DuplicationChecks.checkOverrideContracts(typing, clazz, location)
    DuplicationChecks.checkOverrideTargets(typing, clazz, location)
    DuplicationChecks.checkAbstractMethodImplementation(typing, clazz, location)
    DuplicationChecks.checkConflictingInterfaceDefaults(typing, clazz, location)
    DuplicationChecks.checkErasureSignatureCollisions(typing, clazz, location)
  }
  def checkRecord(clazz: ClassDefinition, node: AST.RecordDeclaration): Unit = {
    DuplicationChecks.checkOverrideContracts(
      typing, clazz, node.location, skipObject = true, memberLocations = node.args.map(a => a.name -> a.location).toMap)
    DuplicationChecks.checkRecordFinalObjectOverrides(typing, clazz, node.args.map(_.name).toSet, node.location)
    DuplicationChecks.checkAbstractMethodImplementation(typing, clazz, node.location)
    DuplicationChecks.checkConflictingInterfaceDefaults(typing, clazz, node.location)
  }
  def checkInterface(clazz: ClassDefinition, location: Location): Unit = {
    DuplicationChecks.checkInterfaceFinalObjectOverrides(typing, clazz, location)
    DuplicationChecks.checkErasureSignatureCollisions(typing, clazz, location)
  }
  def checkEnum(clazz: ClassDefinition, location: Location): Unit = {
    DuplicationChecks.checkOverrideContracts(typing, clazz, location)
    DuplicationChecks.checkErasureSignatureCollisions(typing, clazz, location)
  }

  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = typing.report(error, node, items*)
  def accessorRedefined(componentType: Type): AnyRef = SemanticErrorReporter.RecordAccessorRedefined(componentType)
  def objectMethodClash(isStatic: Boolean): AnyRef = SemanticErrorReporter.RecordObjectMethodClash(isStatic)
  def componentClash(componentType: Type, overridesFinal: Boolean, otherReturnType: Boolean): AnyRef =
    SemanticErrorReporter.RecordComponentClash(componentType, overridesFinal, otherReturnType)

  def DUPLICATE_FIELD: SemanticError = SemanticError.DUPLICATE_FIELD
  def DUPLICATE_METHOD: SemanticError = SemanticError.DUPLICATE_METHOD
  def DUPLICATE_CONSTRUCTOR: SemanticError = SemanticError.DUPLICATE_CONSTRUCTOR
  def ERASURE_SIGNATURE_COLLISION: SemanticError = SemanticError.ERASURE_SIGNATURE_COLLISION
  def DUPLICATE_GLOBAL_VARIABLE: SemanticError = SemanticError.DUPLICATE_GLOBAL_VARIABLE
  def DUPLICATE_FUNCTION: SemanticError = SemanticError.DUPLICATE_FUNCTION
  def DUPLICATE_TRAIT_INSTANCE: SemanticError = SemanticError.DUPLICATE_TRAIT_INSTANCE
  def DUPLICATE_RECORD_COMPONENT: SemanticError = SemanticError.DUPLICATE_RECORD_COMPONENT
  def DUPLICATE_GENERATED_METHOD: SemanticError = SemanticError.DUPLICATE_GENERATED_METHOD
  def DUPLICATE_EXTENSION_METHOD: SemanticError = SemanticError.DUPLICATE_EXTENSION_METHOD
}
