package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

import scala.jdk.javaapi.CollectionConverters

/**
 * Building a resolved call, written in Onion (`OnionInvocationBuilder.on`): the method's type
 * arguments, the dictionaries a `[T: Trait]` method takes, and the cast of the result.
 * `MethodInvocationBuilderSupport` keeps its signatures and its original bodies as the
 * stand-in; `-Donion.invocationbuilder=scala` forces it.
 */
trait InvocationBuilder {
  /** The method's type arguments for the call; null when they cannot be inferred (reported). */
  def methodTypeArguments(node: AST.Node, method: Method, params: Array[Term], typeArgs: AnyRef,
                          classSubst: scala.collection.immutable.Map[String, Type], expected: Type): scala.collection.immutable.Map[String, Type]
  def buildResolvedCall(node: AST.Node, method: Method, params: Array[Term], typeArgs: AnyRef,
                        classSubst: scala.collection.immutable.Map[String, Type], expected: Type, context: LocalContext,
                        prepareParams: java.util.function.Function[Array[Type], Array[Term]],
                        buildRawCall: java.util.function.Function[Array[Term], Term]): Term
  def injectDictionaries(node: AST.Node, method: Method, finalParams: Array[Term],
                         classSubst: scala.collection.immutable.Map[String, Type],
                         methodSubst: scala.collection.immutable.Map[String, Type], context: LocalContext): Array[Term]
  def castCall(call: Term, method: Method, classSubst: scala.collection.immutable.Map[String, Type],
               methodSubst: scala.collection.immutable.Map[String, Type]): Term
}

object InvocationBuilders {
  private val chosen: Class[?] =
    if (System.getProperty("onion.invocationbuilder", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionInvocationBuilder")
      catch { case _: ClassNotFoundException => null }

  def create(host: InvocationBuilderHost): InvocationBuilder =
    if (chosen == null) null
    else chosen.getConstructor(classOf[InvocationBuilderHost]).newInstance(host).asInstanceOf[InvocationBuilder]
}

/** What the Onion invocation builder reaches: the typing session and the rest of call typing. */
final class InvocationBuilderHost(typing: Typing, calls: MethodCallTyping) {
  def resolveMethodTypeArgs(node: AST.Node, method: Method, params: Array[Term], typeArgs: AnyRef,
                            classSubst: scala.collection.immutable.Map[String, Type], expected: Type): scala.collection.immutable.Map[String, Type] =
    calls.resolveMethodTypeArgs(node, method, params, typeArgs.asInstanceOf[List[AST.TypeNode]], classSubst, expected).orNull
  def paramArgs(method: Method, classSubst: scala.collection.immutable.Map[String, Type],
                methodSubst: scala.collection.immutable.Map[String, Type]): Array[Type] =
    TypeSubst.paramArgs(method, classSubst, methodSubst)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = typing.report(error, node, items*)
  def CLASS_NOT_FOUND: SemanticError = SemanticError.CLASS_NOT_FOUND
  def MISSING_NUMERIC_INSTANCE: SemanticError = SemanticError.MISSING_NUMERIC_INSTANCE

  /** The name of the module being compiled; "" in the default one. */
  def moduleName: String = {
    val module = typing.unit_.module
    if (module == null || module.name == null) "" else module.name
  }
  /** `package` "" for the default package. */
  def loadOrNull(pkg: String, simpleName: String): ClassType =
    typing.load(typing.createFQCN(if (pkg.isEmpty) null else pkg, simpleName)).orNull
  def interfacesOf(c: ClassType): java.util.List[ClassType] = CollectionConverters.asJava(c.interfaces)
  def isSuperType(a: Type, b: Type): Boolean = TypeRules.isSuperType(a, b)
  def typeArgumentName(t: Type): String = TraitInstanceKeys.typeArgumentName(t)
  def sourceForm(t: Type): String = onion.compiler.toolbox.TypeFormatting.sourceForm(t)
  def constraintsOf(tp: TypeParameter): java.util.List[ClassType] = CollectionConverters.asJava(tp.constraints)
  def lookupLocal(context: LocalContext, name: String): ClosureLocalBinding = context.lookupOpt(name).orNull
  def substGet(subst: scala.collection.immutable.Map[String, Type], name: String): Type = subst.getOrElse(name, null)
  def substEntries(subst: scala.collection.immutable.Map[String, Type]): java.util.List[AnyRef] = {
    val out = new java.util.ArrayList[AnyRef]()
    subst.foreach { (k, v) => out.add(k); out.add(v) }
    out
  }
  def substOf(keys: Array[String], values: Array[Type]): scala.collection.immutable.Map[String, Type] = {
    val b = scala.collection.immutable.Map.newBuilder[String, Type]
    var i = 0
    while (i < keys.length) { b += keys(i) -> values(i); i += 1 }
    b.result()
  }
  def resultType(t: Type, classSubst: scala.collection.immutable.Map[String, Type],
                 methodSubst: scala.collection.immutable.Map[String, Type]): Type = TypeSubst.result(t, classSubst, methodSubst)
  def withCast(term: Term, t: Type): Term = TypeSubst.withCast(term, t)
  def nullableOf(t: Type): Type = NullableType.of(t)
}
