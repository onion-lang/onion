/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

/** The API used by the Scala type checker. OnionClassTable owns all lookup and caching. */
trait ClassLookup {
  def classes: OrderedTable[TypedAST.ClassDefinition]
  def packageExistsOnClasspath(pkg: String): Boolean
  def importScanMemo(imports: AnyRef): scala.collection.mutable.HashMap[String, (TypedAST.ClassType, Int)]
  def erasedParamsOf(method: TypedAST.Method)(compute: => String): String
  def methodCandidatesOf(target: TypedAST.ObjectType, name: String)(compute: => Array[TypedAST.Method]): Array[TypedAST.Method]
  def specializedArgsOf(views: AnyRef, method: TypedAST.Method)(compute: => Array[TypedAST.Type]): Array[TypedAST.Type]
  def specializedArgsIfKnown(views: AnyRef, method: TypedAST.Method): Array[TypedAST.Type]
  def rememberSpecializedArgs(views: AnyRef, method: TypedAST.Method, args: Array[TypedAST.Type]): Unit
  def typeParamNamesOf(method: TypedAST.Method): Set[String]
  def extensionCandidatesOf(target: TypedAST.ObjectType, name: String)(compute: => Seq[onion.compiler.TypedAST.ExtensionMethodDefinition]): Seq[onion.compiler.TypedAST.ExtensionMethodDefinition]
  def specializedViewsRequired(target: TypedAST.ClassType)(compute: => Boolean): Boolean
  def appliedViewsOf(target: TypedAST.ClassType)(compute: => scala.collection.immutable.Map[TypedAST.ClassType, TypedAST.AppliedClassType]): scala.collection.immutable.Map[TypedAST.ClassType, TypedAST.AppliedClassType]
  def loadArray(component: TypedAST.Type, dimension: Int): TypedAST.ArrayType
  def loadOrNull(className: String): TypedAST.ClassType
  def load(className: String): Option[TypedAST.ClassType]
  def loadDottedOrNull(name: String): TypedAST.ClassType
  def memberClassCandidates(outer: TypedAST.ClassType, prefixAsWritten: String): Seq[String]
  def loadRequired(className: String): TypedAST.ClassType
  def rootClass: TypedAST.ClassType
  def lookup(className: String): TypedAST.ClassType
  def clashingClass(className: String): TypedAST.ClassType
  def lookupOpt(className: String): Option[TypedAST.ClassType]
}

/**
 * Keep the constructor and by-name API available while TypedAST and the checker
 * compile before the late sources. No class information is stored here.
 */
class ClassTable(classPath: String, parent: Option[ClassTable] = None) extends TypedAST.ArrayLoader {
  private[compiler] val implementation: ClassLookup =
    ClassTable.create(this, classPath, parent.map(_.implementation).orNull)
  export implementation.{erasedParamsOf as _, specializedArgsOf as _, specializedArgsIfKnown as _, *}

  // These hooks are overridden by callers that count expensive resolutions.
  def erasedParamsOf(method: TypedAST.Method)(compute: => String): String =
    implementation.erasedParamsOf(method)(compute)
  def specializedArgsOf(views: AnyRef, method: TypedAST.Method)(compute: => Array[TypedAST.Type]): Array[TypedAST.Type] =
    implementation.specializedArgsOf(views, method)(compute)
  def specializedArgsIfKnown(views: AnyRef, method: TypedAST.Method): Array[TypedAST.Type] =
    implementation.specializedArgsIfKnown(views, method)
}

object ClassTable {
  private lazy val constructor = Class.forName("onion.compiler.OnionClassTable")
    .getConstructor(classOf[ClassTable], classOf[String], classOf[ClassLookup])

  private def create(table: ClassTable, path: String, parent: ClassLookup): ClassLookup =
    try constructor.newInstance(table, path, parent).asInstanceOf[ClassLookup]
    catch { case e: java.lang.reflect.InvocationTargetException => throw e.getCause }

  /** Platform types must have the same identity across compilations. */
  lazy val shared: ClassTable = new ClassTable("", None)

  def classpathFirst: Boolean = java.lang.Boolean.getBoolean("onion.bootstrap.classpathFirst")
}
