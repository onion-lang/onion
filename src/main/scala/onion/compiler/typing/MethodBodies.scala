package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}

/** Default arguments used by the method and type body hosts. */
trait ParameterDefaults {
  def predefineDefaults(method: MethodDefinition, args: Array[AST.Argument]): Unit
  def predefineConstructorDefaults(constructor: ConstructorDefinition, args: Array[AST.Argument]): Unit
  def predefineExtensionDefaults(node: AST.MethodDeclaration, receiverType: Type, definition: ClassDefinition): Unit
  def predefineExtensionParameterNames(node: AST.MethodDeclaration): Unit
  /** The static method an extension method is compiled to; null when there is none. */
  def findStaticExtensionMethod(definition: ClassDefinition, node: AST.MethodDeclaration, extMethod: ExtensionMethodDefinition, receiverType: Type): MethodDefinition
  /**
   * The callee's arguments, each with its default, if any. The owner is the callee: its name,
   * modifiers, type parameters and class (null for the class being typed).
   */
  def buildArgumentsWithDefaults(args: Array[AST.Argument], types: Array[Type], recordUsage: java.util.function.Consumer[String],
                                 ownerName: String, ownerModifier: Int, ownerTypeParameters: Array[TypeParameter], ownerClass: ClassDefinition): Array[MethodArgument]
}

/**
 * A method's, a constructor's and an extension method's body as the compiler calls the version
 * written in Onion (`OnionMethodBodies.on`): the context the body is typed in (parameters,
 * captured and shared ones boxed, defaults), the missing-return check, and where the typed block
 * goes.
 */
trait MethodBodies {
  def processMethodLikeBody(method: MethodDefinition, args: Array[AST.Argument], block: AST.BlockExpression,
                            requires: Array[AST.Expression], ensures: Array[AST.Expression]): Unit
  def prepareConstructorContext(constructor: ConstructorDefinition, args: Array[AST.Argument], block: AST.Node): LocalContext
  def finishConstructorBody(constructor: ConstructorDefinition, initializer: Super, block: AST.BlockExpression,
                            context: LocalContext, primaryAssignments: Int): Unit
  def processExtensionMethodDeclaration(node: AST.MethodDeclaration, receiverType: Type, definition: ClassDefinition): Unit
  def processBodilessDefaults(method: MethodDefinition, args: Array[AST.Argument]): Unit
  /** Binds the parameters in `context`; `body` null for a method with no body. */
  def bindParameters(context: LocalContext, args: Array[AST.Argument], types: Array[Type], body: AST.Node): Unit
  def prepareMethodContext(method: MethodDefinition, args: Array[AST.Argument], block: AST.BlockExpression): LocalContext
}

/**
 * Contract clauses (RFC #2557) as the compiler calls the version written in Onion
 * (`OnionContractClauses.on`): `requires`/`ensures`/`invariant`/`history` typed as conditions, and
 * the guards `--contracts runtime` puts around a body.
 */
trait ContractClauseTyping {
  def typeContractClauses(clauses: Array[AST.Expression], context: LocalContext, scope: ContractScope): Array[Term]
  def typePostconditions(method: MethodDefinition, clauses: Array[AST.Expression], context: LocalContext): Array[Term]
  def processBodilessContracts(method: MethodDefinition, args: Array[AST.Argument], requires: Array[AST.Expression], ensures: Array[AST.Expression]): Unit
  def processTypeContracts(definition: ClassDefinition, invariants: Array[AST.Expression], histories: Array[AST.Expression]): Unit
  def withRequiresGuards(method: MethodDefinition, sources: Array[AST.Expression], body: ActionStatement, args: Array[AST.Argument],
                         context: LocalContext): ActionStatement
  def splitIntoBodyAndGuard(method: MethodDefinition, args: Array[AST.Argument], block: AST.BlockExpression, requires: Array[AST.Expression],
                            ensures: Array[AST.Expression], body: StatementBlock, context: LocalContext): Unit
  def warnNotGuarded(method: MethodDefinition, at: AST.Node, why: String): Unit
  def invariantGuard(classType: ClassType, methodName: String, clause: Term, source: AST.Expression, what: String): ActionStatement
  def inheritedHistorySources(definition: ClassDefinition): Array[AST.Expression]
}
