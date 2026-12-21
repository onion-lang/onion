package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.NameResolutionContext

/**
 * Type names resolved: `OnionNameResolution.on` implements it, one per [[NameResolver]];
 * the resolver delegates to it, and it reads the names in scope itself. Null where the answer is None.
 */
trait NameResolutions {
  def map(descriptor: AST.TypeDescriptor): Type
  def inaccessibleNested(tp: Type): ClassType
  def hostTypeParameterOwner(name: String): String
  def candidateClassNames(): Array[String]
  def candidateClassNames(desc: AST.TypeDescriptor): Array[String]
}

object NameResolutions {
  private lazy val constructor: java.lang.reflect.Constructor[?] =
    try Class.forName("onion.compiler.typing.OnionNameResolution").getConstructor(classOf[NameResolutionContext], classOf[NameResolver], classOf[String])
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: the name resolution written in Onion is not on the classpath", e) }
  def create(context: NameResolutionContext, resolver: NameResolver, owner: String): NameResolutions =
    constructor.newInstance(context, resolver, owner).asInstanceOf[NameResolutions]
}
