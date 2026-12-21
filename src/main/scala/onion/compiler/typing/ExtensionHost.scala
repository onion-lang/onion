package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

/**
 * Which `extension` methods a call can mean: `OnionExtensionCandidates.on` implements it;
 * [[ExtensionMethodFallbackSupport]] keeps its Scala bodies as the stand-in. A selection
 * answers with no method (no match), one (chosen) or two (ambiguous); null stands for None.
 */
trait ExtensionCandidates {
  /** The extensions of `name` declared on the receiver's type and its supertypes, nearest first. */
  def collectUncached(targetType: ObjectType, name: String): Array[ExtensionMethodDefinition]
  /** For a primitive receiver whose supertypes have no extension of `name`: the nearest wider type's. */
  def widened(targetType: ObjectType, name: String): Array[ExtensionMethodDefinition]
  def choose(targetType: ObjectType, name: String, params: Array[Term], widen: Boolean): Array[ExtensionMethodDefinition]
  def isMoreSpecificReceiver(a: Type, b: Type): Boolean
  def backingStaticMethod(extMethod: ExtensionMethodDefinition): Method
  def isApplicable(extMethod: ExtensionMethodDefinition, params: Array[Term]): Boolean
  def findStaticMethods(extMethod: ExtensionMethodDefinition, name: String, staticArgs: Array[Term]): Array[Method]
  def isLambdaSlot(param: Type): Boolean
  def takesLambdaDirectly(param: Type): Boolean
  def closestByArity(overloads: Array[ExtensionMethodDefinition], args: Array[AST.Expression]): ExtensionMethodDefinition
  def receiverKindMatches(firstParam: Type, receiver: Type): Boolean
  def preludeBySpecificity(candidates: Array[ExtensionMethodDefinition]): Array[ExtensionMethodDefinition]
  def isBoxedPrimitive(target: Term): Boolean
  def isBuiltinExtension(m: ExtensionMethodDefinition): Boolean
  def dictionaryCount(m: Method): Int
}

object ExtensionCandidates {
  private val chosen: Class[?] =
    if (System.getProperty("onion.extensioncandidates", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionExtensionCandidates")
      catch { case _: ClassNotFoundException => null }
  def create(host: ExtensionHost): ExtensionCandidates =
    if (chosen == null) null
    else chosen.getConstructor(classOf[ExtensionHost]).newInstance(host).asInstanceOf[ExtensionCandidates]
}

/** What `OnionExtensionCandidates.on` reaches of the typing in progress: the registered
 *  extensions, type rules, and the overload ranking class methods use. */
final class ExtensionHost(typing: Typing, calls: MethodCallTyping, collect: (ObjectType, String, Boolean) => Seq[ExtensionMethodDefinition]) {
  private lazy val overloadSupport = new CallOverloadSupport(typing, calls)

  /** The extensions of `name` on the receiver, through the compilation's memo. */
  def collect(targetType: ObjectType, name: String, widen: Boolean): Array[ExtensionMethodDefinition] = collect.apply(targetType, name, widen).toArray
  def lookupExtensionMethods(receiverFqcn: String): Array[ExtensionMethodDefinition] = typing.lookupExtensionMethods(receiverFqcn).toArray
  def arrayExtensionReceiver: String = Typing.ArrayExtensionReceiver
  def wideningReceivers(name: String): Array[String] = ExtensionMethodFallbackSupport.WideningReceivers.getOrElse(name, Nil).toArray
  def isBuiltinContainer(name: String): Boolean = ExtensionMethodFallbackSupport.BuiltinExtensionContainers.contains(name)
  def isPreludeContainer(name: String): Boolean = ExtensionMethodFallbackSupport.PreludeExtensionContainers.contains(name)

  def isSuperType(left: Type, right: Type): Boolean = TypeRules.isSuperType(left, right)
  def isAssignable(left: Type, right: Type): Boolean = TypeRules.isAssignable(left, right)
  def isAssignableWithBoxing(left: Type, right: Type): Boolean = calls.isAssignableWithBoxing(left, right)
  def typeArguments(tp: AppliedClassType): Array[Type] = tp.typeArguments
  def isStatic(m: Method): Boolean = Modifier.isStatic(m.modifier)
  def isAbstract(m: Method): Boolean = Modifier.isAbstract(m.modifier)
  def constraintCount(p: TypeParameter): Int = p.constraints.length
  def interfacesOf(tp: ObjectType): Array[ClassType] = tp.interfaces.toArray
  def allMethods(ct: ClassType): Array[Method] = ct.methods.toArray
  def closureArity(c: AST.ClosureExpression): Int = c.args.length

  /** The most specific of `chosen`, the receiver ranked as the first parameter, as class
   *  methods rank: no method, the winner, or two equally good ones. */
  def mostSpecific(chosen: Array[ExtensionMethodDefinition], targetType: ObjectType, params: Array[Term]): Array[ExtensionMethodDefinition] = {
    val candidates = chosen.toList.map(m => ApplicableMethod(m, m.receiverType +: m.arguments, Map.empty))
    val argTypes = (targetType: Type) +: calls.types(params)
    overloadSupport.selectMostSpecificApplicable(candidates, argTypes = argTypes) match {
      case CandidateSelection.NoMatch => Array()
      case CandidateSelection.Ambiguous(first, second) =>
        Array(first.method.asInstanceOf[ExtensionMethodDefinition], second.method.asInstanceOf[ExtensionMethodDefinition])
      case CandidateSelection.Selected(am) => Array(am.method.asInstanceOf[ExtensionMethodDefinition])
    }
  }
}
