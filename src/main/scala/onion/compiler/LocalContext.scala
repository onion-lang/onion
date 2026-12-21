package onion.compiler

import scala.collection.mutable

/** The types that Scala's TypedAST and the remaining typing hosts still name. The
 *  implementations, including every piece of mutable state, live in onion.compiler.locals.
 *  Scala compiles first, so only Scala callers need the late-source factory below.
 */
abstract class LocalBinding {
  def index: Int
  def tp: TypedAST.Type
  def isMutable: Boolean
  def isBoxed: Boolean
}

abstract class ClosureLocalBinding extends LocalBinding {
  def frameIndex: Int
}

abstract class LocalFrame {
  def parent: LocalFrame
  def setAllClosed(closed: Boolean): Unit
  def entries: java.util.List[LocalBinding]
  def namesArray: Array[String]
}

abstract class VariableDecl {
  def name: String
  def location: Location
  def isParameter: Boolean
}

abstract class LocalContext {
  def isClosure: Boolean
  def isStatic: Boolean
  def isGlobal: Boolean
  def method: TypedAST.Method
  def constructor: TypedAST.ConstructorDefinition
  var contractScope: Option[ContractScope]
  var oldSaves: Option[mutable.ArrayBuffer[(Int, TypedAST.Term)]]
  var allowUninitializedLocal: Boolean
  var bareReturnYieldsNull: Boolean
  var laterParameterNames: Set[String]

  def addParameterPrologue(statement: TypedAST.ActionStatement): Unit
  def parameterPrologue: List[TypedAST.ActionStatement]
  def setReassignedNames(names: Set[String]): Unit
  def isReassigned(name: String): Boolean
  def setGlobal(isGlobal: Boolean): Unit
  def setClosure(isClosure: Boolean): Unit
  def setStatic(isStatic: Boolean): Unit
  def newName: String
  def returnType: TypedAST.Type
  def setMethod(method: TypedAST.Method): Unit
  def setConstructor(constructor: TypedAST.ConstructorDefinition): Unit
  def withoutParameters: LocalContext
  def saveMethodContext(): (TypedAST.Method, Boolean)
  def restoreMethodContext(saved: (TypedAST.Method, Boolean)): Unit

  def openFrame[A](block: => A): A
  def depth: Int
  def getContextFrame: LocalFrame
  def setContextFrame(frame: LocalFrame): Unit
  def openScope[A](body: => A): A
  def openLabeledLoop[A](name: String)(body: => A): A
  def hasLabel(name: String): Boolean
  def labels: Array[String]
  def openLoop[A](body: => A): A
  def inLoop: Boolean

  def withHidden[A](names: Set[String])(body: => A): A
  def lookup(name: String): ClosureLocalBinding
  def lookupOpt(name: String): Option[ClosureLocalBinding]
  def withArgumentSlots[A](body: => A): A
  def allNames: Set[String]
  def typingView: (Map[String, TypedAST.Type], Map[String, TypedAST.Type], Map[String, TypedAST.Type])
  def typingViewFor(names: Set[String]): (Map[String, TypedAST.Type], Map[String, TypedAST.Type], Map[String, TypedAST.Type])

  def markKnownNonNull(name: String): Unit
  def isKnownNonNull(name: String): Boolean
  def markElementsNonNull(name: String): Unit
  def hasElementsNonNull(name: String): Boolean
  def lookupOnlyCurrentScope(name: String): ClosureLocalBinding
  def lookupOnlyCurrentScopeOpt(name: String): Option[ClosureLocalBinding]
  def checkShadowing(name: String): Option[Location]

  def add(name: String, `type`: TypedAST.Type): Int
  def add(name: String, `type`: TypedAST.Type, isMutable: Boolean): Int
  def addUnboxed(name: String, `type`: TypedAST.Type, isMutable: Boolean): Int
  def add(`type`: TypedAST.Type): String
  def markAsBoxed(name: String): Unit
  def markAsBoxed(names: Set[String]): Unit
  def isBoxed(name: String): Boolean

  def recordDeclaration(name: String, location: Location, isParameter: Boolean): Unit
  def recordUsage(name: String): Unit
  def usedNames: scala.collection.Set[String]
  def recordFailedDeclaration(name: String): Unit
  def isFailedDeclaration(name: String): Boolean
  def unusedLocalVariables: Seq[VariableDecl]
  def unusedParameters: Seq[VariableDecl]
  def clearUsageTracking(): Unit

  def startReturnTypeCollection(): mutable.Buffer[TypedAST.Type]
  def stopReturnTypeCollection(): Unit
  def hasReturnTypeCollector: Boolean
  def collectingReturnTypes: Boolean
  def pushReturnTypeCollectionDepth(): Unit
  def popReturnTypeCollectionDepth(): Unit
  def collectReturnType(tp: TypedAST.Type): Unit
  def collectedReturnTypes: Seq[TypedAST.Type]

  def getEffectiveType(name: String): TypedAST.Type
  def getFieldNarrowing(name: String): Option[TypedAST.Type]
  def getFlowNarrowing(name: String): Option[TypedAST.Type]
  def flowNarrowedNames: Set[String]
  def addNarrowing(name: String, tp: TypedAST.Type): Unit
  def clearNarrowing(name: String): Unit
  def addFlowNarrowing(name: String, tp: TypedAST.Type): Unit
  def addClosureAssignedNames(names: Set[String]): Unit
  def clearFlowNarrowing(name: String): Unit
  def withoutFlowNarrowings[A](block: => A): A
  def withoutLoopContext[A](block: => A): A
  def saveNarrowings(): AnyRef
  def restoreNarrowings(saved: AnyRef): Unit
}

trait LocalsFactory {
  def context(): LocalContext
  def frame(): LocalFrame
  def binding(frameIndex: Int, index: Int, tp: TypedAST.Type, isMutable: Boolean, isBoxed: Boolean): ClosureLocalBinding
}

object LocalContext {
  val factory: LocalsFactory =
    Class.forName("onion.compiler.locals.LocalsFactory").getConstructor().newInstance().asInstanceOf[LocalsFactory]
  def apply(): LocalContext = factory.context()
}
