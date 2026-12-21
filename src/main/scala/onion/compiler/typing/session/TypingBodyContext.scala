package onion.compiler.typing.session

import onion.compiler.*
import onion.compiler.TypedAST.{ClassDefinition, ClassType}
import onion.compiler.typing.NameResolver

/** One unit's body-typing state and access to the active typing pass. */
trait BodyContextState:
  def table: ClassTable
  def definition: ClassDefinition
  def mapper: NameResolver
  def staticImportedList: StaticImportList
  def rootClass: ClassType
  def sourceFile: String
  def load(name: String): ClassType
  def loadOption(name: String): Option[ClassType]
  def topLevelClass: Option[ClassType]
  def unitCount: Int
  def otherTopLevelClasses: List[ClassType]
  def warningReporter: WarningReporter
  def contractMode: ContractMode
  def reportLoopJumpOutsideLoop(error: SemanticError, node: AST.Node): Unit
  def acceptLoopJump(node: AST.Node): Unit
  def reportRetiredSelf(node: AST.Node): Unit
  def report(error: SemanticError, node: AST.Node, items: AnyRef*): Unit
  def problemCount: Int
  def dropProblemsSince(start: Int): Unit
  def deferredAssignedNames: java.util.Set[String]
  def assignedNames(node: AST.Node): java.util.Set[String]
  def tryCount: Int
  def tryCount_=(value: Int): Unit

// The seed still has a concrete TypingBodyContext, so the Onion implementation
// conforms to a distinct interface while this Scala entry point keeps its name.
final class TypingBodyContext private (private val state: BodyContextState):
  export state.*

object TypingBodyContext:
  private lazy val implementation = SessionLoader.load("onion.compiler.typing.session.OnionBodyContext")
    .getConstructor(classOf[Typing], classOf[TypingUnitContext])

  def fromTyping(typing: Typing, unitContext: TypingUnitContext): TypingBodyContext =
    new TypingBodyContext(implementation.newInstance(typing, unitContext).asInstanceOf[BodyContextState])
