package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}

/**
 * Default arguments as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionParameterDefaults.on`). [[MethodBodySupport]]
 * delegates here and keeps its Scala bodies as the stand-in (`-Donion.parameterdefaults=scala`).
 */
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

object ParameterDefaults {
  private val chosen: Class[?] =
    if (System.getProperty("onion.parameterdefaults", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionParameterDefaults")
      catch { case _: ClassNotFoundException => null }
  def create(host: MethodBodyHost): ParameterDefaults =
    if (chosen == null) null
    else chosen.getConstructor(classOf[MethodBodyHost]).newInstance(host).asInstanceOf[ParameterDefaults]
}

/** What the Onion method-body typing reaches of the typing in progress. */
final class MethodBodyHost(
  typing: Typing,
  unitContext: TypingUnitContext,
  bodyContext: TypingBodyContext,
  support: MethodBodySupport,
  typedFn: (AST.Expression, LocalContext, Type) => Option[Term],
  processAssignableFn: (AST.Node, Type, Term) => Term
) {
  def definition: ClassDefinition = bodyContext.definition
  def argumentsOf(node: AST.MethodDeclaration): Array[AST.Argument] = node.args.toArray
  def hasDefault(arg: AST.Argument): Boolean = arg.defaultValue != null
  def methodArgument(name: String, tp: Type, default: Term): MethodArgument = MethodArgument(name, tp, Option(default))

  // The defaults typed ahead of the bodies, kept so a body's context reuses them.
  def hasPredefined(method: MethodDefinition): Boolean = support.predefinedDefaults.contains(method)
  def rememberPredefined(method: MethodDefinition, withDefaults: Array[MethodArgument], used: java.util.Set[String]): Unit = {
    import scala.jdk.CollectionConverters.*
    support.predefinedDefaults(method) = (withDefaults, used.asScala.toSet)
  }
  def hasPredefinedConstructor(c: ConstructorDefinition): Boolean = support.predefinedConstructorDefaults.contains(c)
  def rememberPredefinedConstructor(c: ConstructorDefinition, withDefaults: Array[MethodArgument], used: java.util.Set[String]): Unit = {
    import scala.jdk.CollectionConverters.*
    support.predefinedConstructorDefaults(c) = (withDefaults, used.asScala.toSet)
  }

  /** The extension method declared by `node`; null when there is none. */
  def extensionMethodOf(node: AST.MethodDeclaration): ExtensionMethodDefinition =
    typing.kernelNodeOf[ExtensionMethodDefinition](node).orNull
  /** `body` run with `node`'s own type parameters open beside the unit's. */
  def withMethodTypeParams(node: AST.MethodDeclaration, body: Runnable): Unit = {
    val methodTypeParams = typing.declaredTypeParams_.getOrElse(node, Seq())
    typing.openTypeParams(unitContext.currentTypeParams ++ methodTypeParams) { body.run() }
  }
  def methodsNamed(definition: ClassDefinition, name: String): Array[Method] = definition.methods(name).toArray
  /** The `this` parameter an extension method's static method takes first. */
  def receiverArgument(node: AST.MethodDeclaration, receiverType: Type): AST.Argument =
    AST.Argument(node.location, "this", AST.TypeNode(node.location, AST.ReferenceType(receiverType.name, true), false))
  /** The JVM descriptors of `types` after erasure, joined. */
  def erasedDescriptors(types: Array[Type]): String =
    types.map(t => onion.compiler.generics.Erasure.asmType(t).getDescriptor).mkString

  /**
   * The context a default's synthesized method is typed in: the parameters before it, unboxed,
   * and the later ones named so a read of them is reported.
   */
  def defaultContext(method: MethodDefinition, isStatic: Boolean, expr: AST.Expression, args: Array[AST.Argument], i: Int, prefixTypes: Array[Type]): LocalContext = {
    val context = new LocalContext
    if isStatic then context.setStatic(true)
    context.setMethod(method)
    context.setReassignedNames(bodyContext.assignedNames(expr))
    context.addClosureAssignedNames(CapturedVariableScanner.assignedInClosures(expr, bodyContext.assignedNames))
    context.markAsBoxed(CapturedVariableScanner.scanElements(List(expr)))
    args.take(i).zip(prefixTypes).foreach { (a, t) => context.addUnboxed(a.name, t, isMutable = false) }
    context.laterParameterNames = args.drop(i).map(_.name).toSet
    context
  }
  /** `expr` typed against `tp` and checked as an assignment; null when it fails. */
  def typedAssignable(expr: AST.Expression, context: LocalContext, tp: Type): Term =
    typedFn(expr, context, tp).map(term => processAssignableFn(expr, tp, term)).filter(_ != null).orNull
  def recordUsedNames(context: LocalContext, recordUsage: java.util.function.Consumer[String]): Unit =
    context.usedNames.foreach(n => recordUsage.accept(n))
  def tryCount: Int = bodyContext.tryCount
  def problemCount: Int = bodyContext.problemCount
  def setMayContainTry(method: MethodDefinition, value: Boolean): Unit = method.mayContainTry = value
  def returnBlock(location: Location, term: Term): StatementBlock = new StatementBlock(location, new Return(location, term))
  def isStatic(modifier: Int): Boolean = (modifier & AST.M_STATIC) != 0
  def accessOf(modifier: Int): Int = modifier & (AST.M_PUBLIC | AST.M_PROTECTED | AST.M_PRIVATE)
  def staticModifier: Int = AST.M_STATIC
  def syntheticModifier: Int = Modifier.SYNTHETIC
  def newMethod(location: Location, modifier: Int, definition: ClassDefinition, name: String, args: Array[Type], returnType: Type,
                typeParameters: Array[TypeParameter]): MethodDefinition =
    new MethodDefinition(location, modifier, definition, name, args, returnType, null, typeParameters)
}
