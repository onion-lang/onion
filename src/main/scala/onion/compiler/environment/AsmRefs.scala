package onion.compiler.environment

import scala.jdk.CollectionConverters.*

import onion.compiler.{TypedAST, Modifier, OnionTypeConversion, MultiTable, OrderedTable, ClassTable}
import onion.compiler.backend.asm.OnionSignature
import org.objectweb.asm.{ClassReader, Opcodes, Type}
import org.objectweb.asm.tree.{ClassNode, MethodNode, FieldNode}

object AsmRefs {
  private def toOnionModifier(access: Int): Int = ClassReading.inOnion.modifiers(access)

  final val CONSTRUCTOR_NAME = "<init>"

  /** A generic `Signature` attribute as the checker's types, read by the code written in Onion ([[Signatures]]). */
  private final class SignatureTypeMapper(table: ClassTable, baseEnv: Map[String, TypedAST.TypeVariableType], root0: () => TypedAST.ClassType) {
    final case class ClassInfo(
      typeParameters: Array[TypedAST.TypeParameter],
      superClass: TypedAST.ClassType,
      interfaces: Seq[TypedAST.ClassType],
      env: Map[String, TypedAST.TypeVariableType]
    )

    final case class MethodInfo(
      typeParameters: Array[TypedAST.TypeParameter],
      arguments: Array[TypedAST.Type],
      returnType: TypedAST.Type,
      env: Map[String, TypedAST.TypeVariableType]
    )

    private def inOnion: Signatures =
      ClassReading.inOnion.signatures(table, scala.jdk.CollectionConverters.MapHasAsJava(baseEnv).asJava, () => root0())

    def parseClass(signature: String, fallbackSuper: String, fallbackIfaces: java.util.List[String]): ClassInfo = {
      import scala.jdk.CollectionConverters._
      val parsed = inOnion.parseClass(signature, fallbackSuper, fallbackIfaces)
      ClassInfo(parsed.typeParameters(), parsed.superClass(), parsed.interfaces().asScala.toIndexedSeq, ReadingGlue.scalaEnv(parsed.env()))
    }

    def parseMethod(signature: String, desc: String): MethodInfo = {
      val parsed = inOnion.parseMethod(signature, desc)
      MethodInfo(parsed.typeParameters(), parsed.arguments(), parsed.returnType(), ReadingGlue.scalaEnv(parsed.env()))
    }

    def parseField(signature: String, desc: String): TypedAST.Type = inOnion.parseField(signature, desc)
  }

  /**
   * How the names in an `OnionSignature` attribute resolve for one member: classes through the
   * compilation's table, type variables through the member's own and its class's parameters.
   */
  private def signatureResolver(table: ClassTable, env: Map[String, TypedAST.TypeVariableType]): OnionSignature.Resolver =
    new OnionSignature.Resolver {
      def loadClass(name: String): TypedAST.ClassType = table.loadOrNull(name)
      def typeVariable(name: String): TypedAST.TypeVariableType = env.getOrElse(name, null)
      def array(component: TypedAST.Type, dimension: Int): TypedAST.Type = table.loadArray(component, dimension)
      def root: TypedAST.ClassType = table.loadRequired("java.lang.Object")
    }

  /**
   * A method's or constructor's types as its `OnionSignature` attribute gives them: the source
   * of truth when present and readable. None for a Java class, an older Onion class or an
   * attribute that cannot be used; the member is then read from its descriptor and Signature.
   */
  private def onionTypes(method: MethodNode, table: ClassTable, env: Map[String, TypedAST.TypeVariableType]): Option[(Array[TypedAST.Type], TypedAST.Type)] = {
    val text = OnionSignature.find(method.attrs)
    if (text == null) None else OnionSignature.readMethod(text, method.desc, signatureResolver(table, env))
  }

  /**
   * Re-applies the `T?` an older Onion compilation recorded on a parameter with a marker
   * annotation (see NullabilityMetadata); a current one writes an `OnionSignature` attribute.
   */
  private def markNullable(method: MethodNode, args: Array[TypedAST.Type]): Array[TypedAST.Type] = {
    val marked = ClassReading.inOnion.markedParameters(method, args.length, onion.compiler.backend.asm.NullabilityMetadata.NullableDescriptor)
    if (marked == null) args
    else args.zipWithIndex.map { case (arg, i) => if (marked(i)) TypedAST.NullableType.of(arg) else arg }
  }

  class AsmMethodRef(method: MethodNode, override val affiliation: TypedAST.ClassType, table: ClassTable, classEnv: Map[String, TypedAST.TypeVariableType], onionCompiled: Boolean = false, parameterNames: () => Option[Array[String]] = () => None) extends TypedAST.Method {

    /**
     * The `@onion.Contract` an Onion compilation wrote on this method (RFC #2557): its clauses as
     * expressions, parsed back from the text. A clause that does not parse is dropped, never
     * guessed, so a module may pass on fewer contracts than it had but never a different one.
     */
    lazy val contract: onion.compiler.contracts.ContractClauses = {
      import scala.jdk.CollectionConverters._
      def clauses(name: String): List[onion.compiler.AST.Expression] =
        texts(name).flatMap(onion.compiler.contracts.ContractText.read)
      def texts(name: String): List[String] = ClassReading.inOnion.contractTexts(method, name).asScala.toList
      onion.compiler.contracts.ContractClauses(clauses("requires"), clauses("ensures"), texts("params"))
    }
    // A class file that javac (or any non-Onion compiler) wrote -- the JDK and every
    // hand-written src/main/java/onion/* stdlib class. A separately compiled Onion class
    // records its parameters' nullness (NullabilityMetadata), so it is not Java origin.
    // See RFC #2117 / issue #2116.
    override val isJavaOrigin: Boolean = !onionCompiled
    override val modifier: Int = toOnionModifier(method.access)
    override val name: String = method.name
    override val isVararg: Boolean = (method.access & Opcodes.ACC_VARARGS) != 0
    private val bridge = new OnionTypeConversion(table)
    private val mapper = new SignatureTypeMapper(table, classEnv, () => table.loadRequired("java.lang.Object"))
    private val parsed =
      if (method.signature != null) mapper.parseMethod(method.signature, method.desc)
      else null
    private val recorded = onionTypes(method, table, if (parsed == null) classEnv else parsed.env)
    private val argTypes: Array[TypedAST.Type] = recorded match {
      case Some((args, _)) => args
      case None =>
        markNullable(method,
          if (parsed == null) Type.getArgumentTypes(method.desc).map(bridge.toOnionType)
          else parsed.arguments)
    }
    // The trailing parameters an Onion compilation marked as type-class dictionaries (#2768):
    // each is `Trait[T]?` for one `[T: Trait]` constraint, in declaration order.
    private val dictionaryIndices: Array[Int] = {
      val marked = ClassReading.inOnion.markedParameters(method, argTypes.length, onion.compiler.backend.asm.NullabilityMetadata.DictionaryDescriptor)
      if (marked == null) Array() else argTypes.indices.filter(marked(_)).toArray
    }
    override val typeParameters: Array[TypedAST.TypeParameter] = {
      val tps = if (parsed == null) Array[TypedAST.TypeParameter]() else parsed.typeParameters.clone()
      dictionaryIndices.foreach { i =>
        val dictionary = argTypes(i) match {
          case n: TypedAST.NullableType => n.innerType
          case other => other
        }
        dictionary match {
          case a: TypedAST.AppliedClassType if a.typeArguments.length == 1 =>
            a.typeArguments(0) match {
              case tv: TypedAST.TypeVariableType =>
                val at = tps.indexWhere(_.name == tv.name)
                if (at >= 0) tps(at) = tps(at).copy(constraints = tps(at).constraints :+ a.raw)
              case _ =>
            }
          case _ =>
        }
      }
      tps
    }
    // A dictionary is never written at a call: the typer fills it, so it counts as defaulted.
    private lazy val withDefaults: Array[TypedAST.MethodArgument] =
      argTypes.indices.map { i =>
        val default = if (dictionaryIndices.contains(i)) Some(new TypedAST.NullValue(null)) else None
        TypedAST.MethodArgument(s"arg$i", argTypes(i), default)
      }.toArray
    // An Onion-compiled class writes each default as a method `f$default$<i>$<Class>` taking the
    // parameters before it (#2635); the class file records no more than that, so a default is
    // found by that name and parameter prefix. The call then computes it on the same receiver.
    private lazy val classFileDefaults: Option[Array[TypedAST.MethodArgument]] =
      if (!onionCompiled || method.name.contains("$default$") || argTypes.isEmpty || method.name == "<init>" ||
          method.name == "<clinit>") None
      else {
        val declared = affiliation.methods.filter(_.name.startsWith(method.name + "$default$"))
        if (declared.isEmpty) None
        else {
          def erased(ts: Array[TypedAST.Type]) = ts.map(t => onion.compiler.generics.Erasure.asmType(t).getDescriptor).toList
          val args = argTypes.indices.map { i =>
            val tag = method.name + "$default$" + (i + 1) + "$"
            val prefix = erased(argTypes.take(i))
            val found = declared.find(m => m.name.startsWith(tag) && m.arguments.length == i && erased(m.arguments) == prefix)
            TypedAST.MethodArgument(s"arg$i", argTypes(i),
              found.map(m => new TypedAST.DefaultArgument(null, argTypes(i), m, i)))
          }.toArray
          if (args.exists(_.defaultValue.isDefined)) Some(args) else None
        }
      }
    private lazy val namedArguments: Array[TypedAST.MethodArgument] = {
      val base = if (dictionaryIndices.isEmpty) classFileDefaults.getOrElse(super.argumentsWithDefaults) else withDefaults
      if (!onionCompiled) base
      else parameterNames() match {
        case Some(names) if names.length == base.length => base.zip(names).map { case (a, n) => a.copy(name = n) }
        case _ => base
      }
    }
    override def argumentsWithDefaults: Array[TypedAST.MethodArgument] = namedArguments
    // Keep the stored signature isolated from callers. Count-only queries need
    // not allocate the defensive array.
    override def arguments: Array[TypedAST.Type] = argTypes.clone()
    override def argumentCount: Int = argTypes.length
    override def argumentTypeAt(index: Int): TypedAST.Type = argTypes(index)
    override val returnType: TypedAST.Type = recorded match {
      case Some((_, result)) => result
      case None =>
        if (parsed == null) bridge.toOnionType(Type.getReturnType(method.desc))
        else parsed.returnType
    }
    val underlying: MethodNode = method
  }

  class AsmFieldRef(field: FieldNode, override val affiliation: TypedAST.ClassType, table: ClassTable, classEnv: Map[String, TypedAST.TypeVariableType]) extends TypedAST.FieldRef {
    override val modifier: Int = toOnionModifier(field.access)
    override val name: String = field.name
    private val mapper = new SignatureTypeMapper(table, classEnv, () => table.loadRequired("java.lang.Object"))
    override val `type`: TypedAST.Type = {
      val text = OnionSignature.find(field.attrs)
      val recorded = if (text == null) None else OnionSignature.readField(text, field.desc, signatureResolver(table, classEnv))
      recorded.getOrElse(
        if (field.signature != null) mapper.parseField(field.signature, field.desc)
        else new OnionTypeConversion(table).toOnionType(Type.getType(field.desc)))
    }
    val underlying: FieldNode = field
  }

  class AsmConstructorRef(method: MethodNode, override val affiliation: TypedAST.ClassType, table: ClassTable, classEnv: Map[String, TypedAST.TypeVariableType]) extends TypedAST.ConstructorRef {
    override val modifier: Int = toOnionModifier(method.access)
    override val name: String = CONSTRUCTOR_NAME
    override val isVararg: Boolean = (method.access & Opcodes.ACC_VARARGS) != 0
    private val bridge = new OnionTypeConversion(table)
    private val mapper = new SignatureTypeMapper(table, classEnv, () => table.loadRequired("java.lang.Object"))
    private val parsed =
      if (method.signature != null) mapper.parseMethod(method.signature, method.desc)
      else null
    override val typeParameters: Array[TypedAST.TypeParameter] =
      if (parsed == null) Array()
      else parsed.typeParameters.clone()
    private val args0 = onionTypes(method, table, if (parsed == null) classEnv else parsed.env) match {
      case Some((args, _)) => args
      case None =>
        markNullable(method,
          if (parsed == null) Type.getArgumentTypes(method.desc).map(bridge.toOnionType)
          else parsed.arguments)
    }
    override def getArgs: Array[TypedAST.Type] = args0.clone()
    val underlying: MethodNode = method
  }

  class AsmClassType(classBytes: Array[Byte], table: ClassTable) extends TypedAST.AbstractClassType {
    private val node = {
      val cr = new ClassReader(classBytes)
      val n = new ClassNode()
      // The prototype is what makes ASM hand the OnionSignature attributes over (in
      // MethodNode.attrs / FieldNode.attrs) instead of skipping them as unknown.
      cr.accept(n, OnionSignature.prototypes, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES)
      n
    }

    // Whether an Onion compilation wrote this class: its SourceFile attribute names a `.on`
    // file (codegen always emits one). SKIP_DEBUG above drops that attribute, so read it alone.
    private val onionCompiled: Boolean = ClassReading.inOnion.onionCompiled(classBytes)

    /** The `MethodParameters` an Onion compilation wrote (#2635); ASM drops them with the debug info, so read them alone. */
    private lazy val parameterNames: Map[(String, String), Array[String]] =
      if (!onionCompiled) Map.empty
      else {
        import scala.jdk.CollectionConverters._
        ClassReading.inOnion.parameterNames(classBytes).asScala.toMap.map { case (key, names) =>
          val at = key.indexOf('(')
          (key.substring(0, at), key.substring(at)) -> names
        }
      }
    private def parameterNamesOf(name: String, desc: String): Option[Array[String]] = parameterNames.get((name, desc))

    // A class that is not public is package-private: visible in its package only, as an
    // `internal` Onion type is in its module
    private val modifier_ =
      toOnionModifier(node.access) | (if ((node.access & Opcodes.ACC_PUBLIC) == 0) Modifier.INTERNAL else 0)
    private def root: TypedAST.ClassType = if (node.name == "java/lang/Object") this else table.loadRequired("java.lang.Object")
    private val genericMapper = new SignatureTypeMapper(table, Map.empty, () => root)
    private lazy val classInfo =
      if (node.signature != null) genericMapper.parseClass(node.signature, node.superName, node.interfaces.asInstanceOf[java.util.List[String]])
      else {
        import scala.jdk.CollectionConverters._
        val super0 = if (node.superName == null) null else table.loadOrNull(node.superName.replace('/', '.'))
        val ifaces0 = node.interfaces.asInstanceOf[java.util.List[String]].asScala.map(n => table.loadOrNull(n.replace('/', '.'))).toIndexedSeq
        genericMapper.ClassInfo(Array.empty, super0, ifaces0, Map.empty)
      }

    override def typeParameters: Array[TypedAST.TypeParameter] = classInfo.typeParameters.clone()
    private lazy val classEnv: Map[String, TypedAST.TypeVariableType] = classInfo.env

    private lazy val methods_ : MultiTable[TypedAST.Method] = {
      val m = new MultiTable[TypedAST.Method]
      import scala.jdk.CollectionConverters._
      val all = node.methods.asInstanceOf[java.util.List[MethodNode]].asScala.filter(_.name != CONSTRUCTOR_NAME)
      val shadowed = all.filter(BridgeMethods.isShadowedBridge(_, all))
      // A visibility bridge with a same-name overload passes the sibling test too; only its body tells
      // it apart (#2837), and the node was read without code, so read the candidates' bodies alone.
      val visibility = if (shadowed.isEmpty) Set.empty[(String, String)] else BridgeMethods.visibilityBridges(classBytes, node.name)
      for (method <- all if !(shadowed.contains(method) && !visibility.contains((method.name, method.desc)))) {
        m.add(new AsmMethodRef(method, this, table, classEnv, onionCompiled, () => parameterNamesOf(method.name, method.desc)))
      }
      m
    }

    private lazy val fields_ : OrderedTable[TypedAST.FieldRef] = {
      val f = new OrderedTable[TypedAST.FieldRef]
      import scala.jdk.CollectionConverters._
      for (field <- node.fields.asInstanceOf[java.util.List[FieldNode]].asScala) {
        f.add(new AsmFieldRef(field, this, table, classEnv))
      }
      f
    }

    private lazy val constructors_ : Seq[TypedAST.ConstructorRef] = {
      import scala.jdk.CollectionConverters._
      node.methods.asInstanceOf[java.util.List[MethodNode]].asScala.collect {
        case m if m.name == CONSTRUCTOR_NAME => new AsmConstructorRef(m, this, table, classEnv)
      }.toSeq
    }

    def isInterface: Boolean = (node.access & Opcodes.ACC_INTERFACE) != 0
    def modifier: Int = modifier_
    // Computed once: every method/field lookup asks for the owner's name, and the
    // replace() allocated a fresh String each time -- it showed in both CPU and
    // allocation profiles of the type checker.
    val name: String = node.name.replace('/', '.')
    def superClass: TypedAST.ClassType = {
      classInfo.superClass
    }
    def interfaces: Seq[TypedAST.ClassType] = {
      classInfo.interfaces
    }

    // `values` flattened the whole table into a fresh List per call; SAM/closure typing
    // asks for it per lambda.
    private lazy val allMethods: Seq[TypedAST.Method] = methods_.values.asScala.toSeq
    def methods: Seq[TypedAST.Method] = allMethods
    // Overload resolution asks for the same names over and over; the List-to-array copy
    // per call was visible in the profile. The array is handed out as-is: callers only read it.
    private val methodArrays = new java.util.concurrent.ConcurrentHashMap[String, Array[TypedAST.Method]]()
    def methods(name: String): Array[TypedAST.Method] =
      val cached = methodArrays.get(name)
      if cached != null then cached
      else
        val fresh = methods_.get(name).asScala.toArray
        val winner = methodArrays.putIfAbsent(name, fresh)
        if winner == null then fresh else winner
    def fields: Array[TypedAST.FieldRef] = fields_.values.asScala.toArray
    def field(name: String): TypedAST.FieldRef = fields_.getOrNull(name)
    def constructors: Array[TypedAST.ConstructorRef] = constructors_.toArray

    override lazy val javaPermittedSubclassNames: Seq[String] = {
      import scala.jdk.CollectionConverters._
      ClassReading.inOnion.permittedSubclassNames(node).asScala.toList
    }

    override lazy val memberClassNames: Seq[String] = {
      import scala.jdk.CollectionConverters._
      ClassReading.inOnion.memberClassNames(node).asScala.toList
    }
  }
}

/**
 * A bridge the compiler emitted for a generic or covariant override (`Integer.compareTo(Object)`
 * next to `compareTo(Integer)`) is not a method the source can name: javac never resolves a call
 * to it, and resolving to it lets a wrong argument through (`i.compareTo("x")` compiled, then threw
 * ClassCastException, #2708). Such a bridge forwards to a method of its own class, which sits next
 * to it with the same name and arity and the same primitive parameters; it is dropped.
 *
 * A visibility bridge (`StringBuilder.length()`, or `Pub.foo(String)` over a package-private
 * `Base.foo(String)`) re-declares an inherited method so that it is reachable through the public
 * class. It is the only public way in, so it stays, even when an overload such as `Pub.foo(Integer)`
 * makes it look like a generic bridge: its body calls the superclass method with `invokespecial`.
 */
private[environment] object BridgeMethods {
  import scala.jdk.CollectionConverters._

  def isShadowedBridge(method: MethodNode, siblings: Iterable[MethodNode]): Boolean =
    ClassReading.inOnion.isShadowedBridge(method, siblings.toSeq.asJava)

  /** The (name, descriptor) of every bridge in `classBytes` whose body calls the same method of another class with `invokespecial`. */
  def visibilityBridges(classBytes: Array[Byte], owner: String): Set[(String, String)] =
    ClassReading.inOnion.visibilityBridges(classBytes, owner).asScala.map { key =>
      val at = key.indexOf('(')
      (key.substring(0, at), key.substring(at))
    }.toSet

  def isShadowedBridge(method: java.lang.reflect.Method, siblings: Array[java.lang.reflect.Method]): Boolean =
    ClassReading.inOnion.isShadowedReflectedBridge(method, siblings)
}
