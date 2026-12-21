package onion.compiler.environment

import onion.compiler.{ClassTable, TypedAST}
import org.objectweb.asm.tree.{ClassNode, MethodNode}

import scala.jdk.CollectionConverters.*

/**
 * Reading classes the program uses but does not define, as the compiler calls the code written
 * in Onion (`src/main/onion-late/onion/compiler/environment/OnionClassReading.on`, a late source
 * loaded by name): finding a class file or a package on the classpath ([[ClassFileTable]]),
 * reading a generic `Signature` attribute or a reflected generic type into the checker's types
 * ([[AsmRefs]], [[ReflectionRefs]]), telling a bridge method from a real one ([[BridgeMethods]]),
 * and the facts an Onion compilation records in a class file (parameter names, `T?` and
 * dictionary marks, `@onion.Contract`). The Scala code delegates here.
 *
 * Every answer that can be absent is `null` here, never an `Option`.
 */
trait ClassReading {
  /** The class files and packages reachable from `classPath`. */
  def classFiles(classPath: String): ClassFiles

  /** [[BridgeMethods.isShadowedBridge]] for a method read from a class file. */
  def isShadowedBridge(method: MethodNode, siblings: java.util.List[MethodNode]): Boolean
  /** [[BridgeMethods.visibilityBridges]], each as `name + descriptor`. */
  def visibilityBridges(classBytes: Array[Byte], owner: String): java.util.Set[String]
  /** [[BridgeMethods.isShadowedBridge]] for a reflected method. */
  def isShadowedReflectedBridge(method: java.lang.reflect.Method, siblings: Array[java.lang.reflect.Method]): Boolean

  /** Generic signatures read against `table`, with `baseEnv` in scope; `root` is `java.lang.Object`. */
  def signatures(table: ClassTable, baseEnv: java.util.Map[String, TypedAST.TypeVariableType], root: RootClass): Signatures
  /** Reflected generic types read against `table`. */
  def reflectedTypes(table: ClassTable): ReflectedTypes

  /** Whether an Onion compilation wrote the class: its `SourceFile` names a `.on` file. */
  def onionCompiled(classBytes: Array[Byte]): Boolean
  /** The `MethodParameters` of each method, keyed by `name + descriptor`. */
  def parameterNames(classBytes: Array[Byte]): java.util.Map[String, Array[String]]
  /** The custom attributes and parameter markers understood by the compiler. */
  def attributePrototypes(): Array[org.objectweb.asm.Attribute]
  def nullableDescriptor: String
  def dictionaryDescriptor: String
  def onionSignature(attrs: java.util.List[org.objectweb.asm.Attribute]): String
  def onionMethod(text: String, desc: String, table: ClassTable, env: java.util.Map[String, TypedAST.TypeVariableType]): Array[TypedAST.Type]
  def onionField(text: String, desc: String, table: ClassTable, env: java.util.Map[String, TypedAST.TypeVariableType]): TypedAST.Type

  /** Which of `count` parameters carry the invisible annotation `descriptor`; null when the class file does not record one per parameter. */
  def markedParameters(method: MethodNode, count: Int, descriptor: String): Array[Boolean]
  /** The texts the `@onion.Contract` of `method` stores under `key` (`requires`, `ensures`, `params`). */
  def contractTexts(method: MethodNode, key: String): java.util.List[String]
  /** The member classes `node` declares, as dotted names. */
  def memberClassNames(node: ClassNode): java.util.List[String]
  /** The `permits` list of a sealed class, as dotted names. */
  def permittedSubclassNames(node: ClassNode): java.util.List[String]
  /** A class file's access flags as Onion modifiers. */
  def modifiers(access: Int): Int
  /** `java.lang.reflect.Modifier` flags as Onion modifiers. */
  def reflectedModifiers(flags: Int): Int
}

/** `java.lang.Object` as a signature reader sees it: asked for only when needed, since reading it may load it (#125). */
trait RootClass {
  def get(): TypedAST.ClassType
}

/** See [[ClassFileTable]]. */
trait ClassFiles {
  def packageExists(pkg: String): Boolean
  /** The bytes of a class file, or null. */
  def loadBytes(className: String): Array[Byte]
}

/** A class's or method's type parameters, and the type variables in scope after them. */
trait ParsedParameters {
  def typeParameters(): Array[TypedAST.TypeParameter]
  def env(): java.util.Map[String, TypedAST.TypeVariableType]
}

trait ParsedClass extends ParsedParameters {
  def superClass(): TypedAST.ClassType
  def interfaces(): java.util.List[TypedAST.ClassType]
}

trait ParsedMethod extends ParsedParameters {
  def arguments(): Array[TypedAST.Type]
  def returnType(): TypedAST.Type
}

/** Reading a `Signature` attribute. */
trait Signatures {
  def parseClass(signature: String, fallbackSuper: String, fallbackInterfaces: java.util.List[String]): ParsedClass
  def parseMethod(signature: String, descriptor: String): ParsedMethod
  def parseField(signature: String, descriptor: String): TypedAST.Type
}

/** Reading a reflected generic type. */
trait ReflectedTypes {
  def typeParameterEnv(typeParameters: Array[TypedAST.TypeParameter]): java.util.Map[String, TypedAST.TypeVariableType]
  def typeParametersFrom(variables: Array[java.lang.reflect.Type], baseEnv: java.util.Map[String, TypedAST.TypeVariableType]): ParsedParameters
  /** The type, or null when a class it names cannot be loaded. */
  def toOnionType(tp: java.lang.reflect.Type, env: java.util.Map[String, TypedAST.TypeVariableType]): TypedAST.Type
}

object ClassReading {
  /** The reading written in Onion. */
  val inOnion: ClassReading =
    try Class.forName("onion.compiler.environment.OnionClassReading").getConstructor().newInstance().asInstanceOf[ClassReading]
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: the compiler's Onion classes are missing (OnionClassReading)", e) }

  /** The same as [[inOnion]]; kept for the spec that names it. */
  def available: ClassReading = inOnion
}

/** What the Onion code cannot build without Scala: an `Option`, a default argument, a Scala list. */
object ReadingGlue {
  def typeVariable(name: String, upper: TypedAST.ClassType): TypedAST.TypeVariableType = new TypedAST.TypeVariableType(name, upper)
  def typeParameter(name: String, upper: TypedAST.ClassType): TypedAST.TypeParameter = TypedAST.TypeParameter(name, Some(upper))
  /** The upper bound of a type parameter, or null. */
  def upperOf(tp: TypedAST.TypeParameter): TypedAST.Type = tp.upperBound.orNull
  def applied(raw: TypedAST.ClassType, args: java.util.List[TypedAST.Type]): TypedAST.AppliedClassType =
    TypedAST.AppliedClassType(raw, args.asScala.toList)
  def wildcard(upper: TypedAST.Type, lower: TypedAST.Type): TypedAST.WildcardType = new TypedAST.WildcardType(upper, Option(lower))
  def loader(urls: Array[java.net.URL], parent: ClassLoader): ClassLoader = onion.compiler.ExplicitClasspathClassLoader(urls, parent)
  /** Every package of the boot layer's modules (`java.base`'s `java.util`, ...). */
  lazy val jdkPackages: java.util.Set[String] = {
    val out = new java.util.HashSet[String]()
    ModuleLayer.boot().modules().forEach(m => out.addAll(m.getPackages))
    java.util.Collections.unmodifiableSet(out)
  }

  def scalaEnv(env: java.util.Map[String, TypedAST.TypeVariableType]): Map[String, TypedAST.TypeVariableType] = env.asScala.toMap
}
