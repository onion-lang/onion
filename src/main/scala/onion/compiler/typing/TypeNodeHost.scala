package onion.compiler.typing

import java.util.function.Supplier
import java.util.{List => JList, Map => JMap}

import scala.jdk.CollectionConverters.*

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*

/**
 * Reading a written type (`List[String]`, `T?`, `(Int) -> Int`) and declaring type parameters,
 * as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionTypeNodes.on`). [[TypingTypeSupport]]
 * delegates here and keeps its Scala bodies as the stand-in (`-Donion.typenodes=scala`).
 * A type of null means the node did not resolve (its error reported).
 */
trait TypeNodeResolution {
  def mapFrom(typeNode: AST.TypeNode, mapper: NameResolver, banRaw: Boolean): Type
  def mapFromExtensionReceiver(typeNode: AST.TypeNode, mapper: NameResolver): Type
  /** Each argument's declared type (a vararg's as an array); null when any does not resolve. */
  def typesOf(arguments: JList[AST.Argument]): Array[Type]
  /** The type parameters declared by `nodes`, in order, each a [[TypeParam]]. */
  def createTypeParams(nodes: JList[AST.TypeParameter]): JList[TypeParam]
  def checkInferredTypeArgumentBounds(typeNode: AST.TypeNode, applied: AppliedClassType): Unit
}

object TypeNodeResolution {
  private val chosen: Class[?] =
    if (System.getProperty("onion.typenodes", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionTypeNodes")
      catch { case _: ClassNotFoundException => null }
  def create(host: TypeNodeHost): TypeNodeResolution =
    if (chosen == null) null
    else chosen.getConstructor(classOf[TypeNodeHost]).newInstance(host).asInstanceOf[TypeNodeResolution]
}

/** What the Onion type-node reading reaches of the typing in progress. */
final class TypeNodeHost(typing: Typing) {
  def mapper: NameResolver = typing.mapper_
  def rootClass: ClassType = typing.rootClass
  def arrayOf(component: Type): Type = typing.table_.loadArray(component, 1)

  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = typing.report(error, node, items*)
  def CLASS_NOT_FOUND: SemanticError = SemanticError.CLASS_NOT_FOUND
  def CLASS_NOT_ACCESSIBLE: SemanticError = SemanticError.CLASS_NOT_ACCESSIBLE
  def RAW_TYPE_NOT_ALLOWED: SemanticError = SemanticError.RAW_TYPE_NOT_ALLOWED
  def DUPLICATE_TYPE_PARAMETER: SemanticError = SemanticError.DUPLICATE_TYPE_PARAMETER
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def TYPE_NOT_GENERIC: SemanticError = SemanticError.TYPE_NOT_GENERIC
  def TYPE_ARGUMENT_ARITY_MISMATCH: SemanticError = SemanticError.TYPE_ARGUMENT_ARITY_MISMATCH
  def TYPE_ARGUMENT_MUST_BE_REFERENCE: SemanticError = SemanticError.TYPE_ARGUMENT_MUST_BE_REFERENCE

  /** W0033: `Function1[A, B]` written where `A -> B` says the same (#3319). */
  def warnFunctionTypeSpelling(location: Location, written: String, arrow: String): Unit =
    typing.warningReporter_.report(WarningCategory.FunctionTypeSpelling, location,
      onion.compiler.toolbox.Message("warning.W0033", written, arrow))

  /** The nested class `tp` names that the owner may not see; null when it may see them all. */
  def inaccessibleNested(mapper: NameResolver, tp: Type): ClassType = mapper.inaccessibleNested(tp).orNull
  /** The host whose type parameter `name` is (#3635); null when it is none. */
  def hostTypeParameterOwner(mapper: NameResolver, name: String): String = mapper.hostTypeParameterOwner(name).orNull

  /** The type parameters in scope, opaque. */
  def typeParams: AnyRef = typing.typeParams_
  def setTypeParams(scope: AnyRef): Unit = typing.setTypeParams(scope.asInstanceOf[TypeParamScope])
  /** `scope` with `params` added. */
  def extended(scope: AnyRef, params: JList[TypeParam]): AnyRef = scope.asInstanceOf[TypeParamScope] ++ params.asScala.toSeq

  def withDeferredBoundChecks(block: Supplier[AnyRef]): AnyRef = typing.withDeferredBoundChecks(block.get())
  def boundChecksDeferred: Boolean = typing.boundChecksDeferred
  def deferBoundCheck(check: Runnable): Unit = typing.deferBoundCheck(() => check.run())
  def boxedTypeArgument(arg: Type): Type = typing.boxedTypeArgument(arg)

  def newTypeParam(name: String, variable: TypeVariableType, upper: ClassType, constraints: JList[ClassType]): TypeParam =
    TypeParam(name, variable, upper, constraints.asScala.toList)
  def variableOf(param: TypeParam): TypeVariableType = param.variableType
  /** A type variable bounded by `upper`: nullable (bare `[T]`, `[T extends B?]`), non-null (`[T extends B]`) or platform. */
  def newTypeVariable(name: String, upper: ClassType, nullability: String): TypeVariableType =
    new TypeVariableType(name, upper, Nullability.valueOf(nullability))
  /** Links the placeholder that stood in for a parameter to the parameter it became (#2308). */
  def link(placeholder: TypeVariableType, resolved: TypeVariableType): Unit = placeholder.resolvedParameter = resolved
  def isNonNull(param: TypeParameter): Boolean = param.nullability == Nullability.NonNull
  def declaredUpper(param: TypeParameter): Type = param.upperBound.getOrElse(typing.rootClass)

  def substituteType(tp: Type, subst: JMap[String, Type]): Type =
    TypeSubstitution.substituteType(tp, subst.asScala.toMap, Map.empty, defaultToBound = false)
  def isAssignable(target: Type, source: Type): Boolean = TypeRules.isAssignable(target, source)
  def isSuperTypeByIdentity(variable: Type, arg: Type): Boolean = TypeRules.isSuperTypeByIdentity(variable, arg)
  def appliedViewMismatch(upper: AppliedClassType, arg: AppliedClassType): Boolean =
    TypeRelations.appliedViewMismatch(typing.table_, upper, arg)
  def ownViewRejects(upper: Type, arg: Type): Boolean = TypeRelations.ownViewRejects(typing.table_, upper, arg)
  def containsTypeVariable(tp: Type): Boolean = TypeCheckingHelpers.containsTypeVariable(tp)
  def isVoid(tp: Type): Boolean = tp eq BasicType.VOID
}
