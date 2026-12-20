package onion.compiler.environment

import onion.compiler.{TypedAST, Modifier, OnionTypeConversion, MultiTable, OrderedTable, ClassTable}
import onion.compiler.backend.asm.OnionSignature
import org.objectweb.asm.{ClassReader, ClassVisitor, MethodVisitor, Opcodes, Type}
import org.objectweb.asm.signature.{SignatureReader, SignatureVisitor}
import org.objectweb.asm.tree.{ClassNode, MethodNode, FieldNode}
import scala.collection.mutable

object AsmRefs {
  private val asmModifierMappings = Seq(
    Opcodes.ACC_PRIVATE -> Modifier.PRIVATE, Opcodes.ACC_PROTECTED -> Modifier.PROTECTED,
    Opcodes.ACC_PUBLIC -> Modifier.PUBLIC, Opcodes.ACC_STATIC -> Modifier.STATIC,
    Opcodes.ACC_SYNCHRONIZED -> Modifier.SYNCHRONIZED, Opcodes.ACC_ABSTRACT -> Modifier.ABSTRACT,
    Opcodes.ACC_FINAL -> Modifier.FINAL
  )
  private def toOnionModifier(access: Int): Int = {
    val reading = ClassReading.inOnion
    if (reading != null) reading.modifiers(access) else standInModifier(access)
  }
  private def standInModifier(access: Int): Int =
    asmModifierMappings.foldLeft(0) { case (acc, (srcFlag, dstFlag)) =>
      if ((access & srcFlag) != 0) acc | dstFlag else acc
    }

  final val CONSTRUCTOR_NAME = "<init>"

  private final class SignatureTypeMapper(table: ClassTable, baseEnv: Map[String, TypedAST.TypeVariableType], root0: () => TypedAST.ClassType) {
    private def root: TypedAST.ClassType = root0()

    private def typeParamEnv(typeParams: Array[TypedAST.TypeParameter]): Map[String, TypedAST.TypeVariableType] =
      baseEnv ++ typeParams.map { tp =>
        val upper = tp.upperBound match {
          case Some(ap: TypedAST.AppliedClassType) => ap.raw
          case Some(ct: TypedAST.ClassType) => ct
          case _ => root
        }
        tp.name -> new TypedAST.TypeVariableType(tp.name, upper)
      }.toMap

    final class TypeRefVisitor(onComplete: TypedAST.Type => Unit, env: Map[String, TypedAST.TypeVariableType])
      extends SignatureVisitor(Opcodes.ASM9) {

      private var arrayDim = 0
      private var internalName: String = null
      private val innerNames = mutable.ArrayBuffer[String]()
      private val typeArgs = mutable.ArrayBuffer[TypedAST.Type]()
      private var done = false

      private def finish(t: TypedAST.Type): Unit = {
        if (done) return
        done = true
        if (t == null) {
          onComplete(null)
          return
        }
        val wrapped =
          if (arrayDim == 0) t
          else table.loadArray(t, arrayDim)
        onComplete(wrapped)
      }

      override def visitArrayType(): SignatureVisitor = {
        arrayDim += 1
        this
      }

      override def visitBaseType(descriptor: Char): Unit = {
        val tpe: TypedAST.Type =
          descriptor match {
            case 'V' => TypedAST.BasicType.VOID
            case 'Z' => TypedAST.BasicType.BOOLEAN
            case 'B' => TypedAST.BasicType.BYTE
            case 'S' => TypedAST.BasicType.SHORT
            case 'C' => TypedAST.BasicType.CHAR
            case 'I' => TypedAST.BasicType.INT
            case 'J' => TypedAST.BasicType.LONG
            case 'F' => TypedAST.BasicType.FLOAT
            case 'D' => TypedAST.BasicType.DOUBLE
            case _ => null
          }
        finish(tpe)
      }

      override def visitTypeVariable(name: String): Unit = {
        val tv = env.getOrElse(name, new TypedAST.TypeVariableType(name, root))
        finish(tv)
      }

      override def visitClassType(name: String): Unit = {
        internalName = name
      }

      override def visitInnerClassType(name: String): Unit = {
        innerNames += name
      }

      override def visitTypeArgument(): Unit = {
        typeArgs += new TypedAST.WildcardType(root, None)
      }

      override def visitTypeArgument(wildcard: Char): SignatureVisitor = {
        new TypeRefVisitor(
          t =>
            wildcard match {
              case '+' =>
                typeArgs += new TypedAST.WildcardType(if (t == null) root else t, None)
              case '-' =>
                typeArgs += new TypedAST.WildcardType(root, Some(if (t == null) root else t))
              case _ =>
                typeArgs += (if (t == null) root else t)
            }
          ,
          env
        )
      }

      override def visitEnd(): Unit = {
        if (internalName == null) {
          finish(null)
          return
        }
        val fullInternal =
          if (innerNames.isEmpty) internalName
          else internalName + innerNames.mkString("$", "$", "")
        val fqcn = fullInternal.replace('/', '.')
        val raw = table.loadOrNull(fqcn)
        if (raw == null) {
          finish(null)
          return
        }
        if (typeArgs.isEmpty) finish(raw)
        else finish(TypedAST.AppliedClassType(raw, typeArgs.toList))
      }
    }

    /**
     * The `<T extends B, ...>` prefix a class or method signature may start with, collected
     * into `typeParamsBuf` (each bound resolved against the parameters seen so far); a
     * subclass adds what follows the prefix. `finishTypeParam()` closes the parameter being
     * read and must be called before the buffer is used.
     */
    abstract class FormalTypeParamsVisitor extends SignatureVisitor(Opcodes.ASM9) {
      val typeParamsBuf = mutable.ArrayBuffer[TypedAST.TypeParameter]()
      private var currentName: String = null
      private var currentUpper: TypedAST.ClassType = null
      private val tmpEnv = mutable.HashMap[String, TypedAST.TypeVariableType]() ++ baseEnv

      def finishTypeParam(): Unit = {
        if (currentName == null) return
        val upper = if (currentUpper == null) root else currentUpper
        typeParamsBuf += TypedAST.TypeParameter(currentName, Some(upper))
        currentName = null
        currentUpper = null
      }

      override def visitFormalTypeParameter(name: String): Unit = {
        finishTypeParam()
        currentName = name
        tmpEnv += name -> new TypedAST.TypeVariableType(name, root)
      }

      /** The first bound is the upper bound; further interface bounds are not tracked. */
      private def boundVisitor(): SignatureVisitor =
        new TypeRefVisitor(
          t =>
            if (currentUpper == null) {
              currentUpper = t match {
                case ap: TypedAST.AppliedClassType => ap.raw
                case ct: TypedAST.ClassType => ct
                case _ => root
              }
            },
          tmpEnv.toMap
        )

      override def visitClassBound(): SignatureVisitor = boundVisitor()
      override def visitInterfaceBound(): SignatureVisitor = boundVisitor()
    }


    final case class ClassInfo(
      typeParameters: Array[TypedAST.TypeParameter],
      superClass: TypedAST.ClassType,
      interfaces: Seq[TypedAST.ClassType],
      env: Map[String, TypedAST.TypeVariableType]
    )

    /** The same reading written in Onion, or null when the stand-ins are asked for. */
    private def inOnion: Signatures = {
      val reading = ClassReading.inOnion
      if (reading == null) null
      else reading.signatures(table, scala.jdk.CollectionConverters.MapHasAsJava(baseEnv).asJava, () => root)
    }

    def parseClass(signature: String, fallbackSuper: String, fallbackIfaces: java.util.List[String]): ClassInfo = {
      val signatures = inOnion
      if (signatures == null) standInParseClass(signature, fallbackSuper, fallbackIfaces)
      else {
        import scala.jdk.CollectionConverters._
        val parsed = signatures.parseClass(signature, fallbackSuper, fallbackIfaces)
        ClassInfo(parsed.typeParameters(), parsed.superClass(), parsed.interfaces().asScala.toIndexedSeq, ReadingGlue.scalaEnv(parsed.env()))
      }
    }

    private def standInParseClass(signature: String, fallbackSuper: String, fallbackIfaces: java.util.List[String]): ClassInfo = {
      var parsedSuper: TypedAST.ClassType = null
      val parsedIfaces = mutable.ArrayBuffer[TypedAST.ClassType]()
      val visitor = new FormalTypeParamsVisitor {
        override def visitSuperclass(): SignatureVisitor = {
          finishTypeParam()
          val nextEnv = typeParamEnv(typeParamsBuf.toArray)
          new TypeRefVisitor(
            t =>
              parsedSuper = t match {
                case ct: TypedAST.ClassType => ct
                case _ => null
              },
            nextEnv
          )
        }

        override def visitInterface(): SignatureVisitor =
          new TypeRefVisitor(
            t =>
              t match {
                case ct: TypedAST.ClassType => parsedIfaces += ct
                case _ =>
              },
            typeParamEnv(typeParamsBuf.toArray)
          )
      }
      new SignatureReader(signature).accept(visitor)

      visitor.finishTypeParam()
      val typeParams = visitor.typeParamsBuf.toArray
      val finalEnv = typeParamEnv(typeParams)

      val superClass0 =
        if (parsedSuper != null) parsedSuper
        else if (fallbackSuper == null) null
        else table.loadOrNull(fallbackSuper.replace('/', '.'))

      import scala.jdk.CollectionConverters._
      val interfaces0 =
        if (parsedIfaces.nonEmpty) parsedIfaces.toIndexedSeq
        else fallbackIfaces.asScala.map(n => table.loadOrNull(n.replace('/', '.'))).toIndexedSeq

      ClassInfo(typeParams, superClass0, interfaces0, finalEnv)
    }

    final case class MethodInfo(
      typeParameters: Array[TypedAST.TypeParameter],
      arguments: Array[TypedAST.Type],
      returnType: TypedAST.Type,
      env: Map[String, TypedAST.TypeVariableType]
    )

    def parseMethod(signature: String, desc: String): MethodInfo = {
      val signatures = inOnion
      if (signatures == null) standInParseMethod(signature, desc)
      else {
        val parsed = signatures.parseMethod(signature, desc)
        MethodInfo(parsed.typeParameters(), parsed.arguments(), parsed.returnType(), ReadingGlue.scalaEnv(parsed.env()))
      }
    }

    private def standInParseMethod(signature: String, desc: String): MethodInfo = {
      val argsBuf = mutable.ArrayBuffer[TypedAST.Type]()
      var return0: TypedAST.Type = null
      val visitor = new FormalTypeParamsVisitor {
        override def visitParameterType(): SignatureVisitor = {
          finishTypeParam()
          new TypeRefVisitor(t => argsBuf += t, typeParamEnv(typeParamsBuf.toArray))
        }

        override def visitReturnType(): SignatureVisitor = {
          finishTypeParam()
          new TypeRefVisitor(t => return0 = t, typeParamEnv(typeParamsBuf.toArray))
        }
      }
      new SignatureReader(signature).accept(visitor)

      val typeParams = visitor.typeParamsBuf.toArray
      val env = typeParamEnv(typeParams)

      if (argsBuf.isEmpty && return0 == null) {
        val bridge = new OnionTypeConversion(table)
        val argTypes = Type.getArgumentTypes(desc).map(bridge.toOnionType)
        MethodInfo(Array.empty, argTypes, bridge.toOnionType(Type.getReturnType(desc)), env)
      } else {
        MethodInfo(typeParams, argsBuf.toArray, return0, env)
      }
    }

    def parseField(signature: String, desc: String): TypedAST.Type = {
      val signatures = inOnion
      if (signatures == null) standInParseField(signature, desc) else signatures.parseField(signature, desc)
    }

    private def standInParseField(signature: String, desc: String): TypedAST.Type = {
      var result: TypedAST.Type = null
      val reader = new SignatureReader(signature)
      reader.acceptType(new TypeRefVisitor(t => result = t, baseEnv))
      if (result == null) {
        val bridge = new OnionTypeConversion(table)
        bridge.toOnionType(Type.getType(desc))
      } else result
    }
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
    val reading = ClassReading.inOnion
    if (reading == null) standInMarkNullable(method, args)
    else {
      val marked = reading.markedParameters(method, args.length, onion.compiler.backend.asm.NullabilityMetadata.NullableDescriptor)
      if (marked == null) args
      else args.zipWithIndex.map { case (arg, i) => if (marked(i)) TypedAST.NullableType.of(arg) else arg }
    }
  }

  private def standInMarkNullable(method: MethodNode, args: Array[TypedAST.Type]): Array[TypedAST.Type] = {
    val marks = method.invisibleParameterAnnotations
    if (marks == null || marks.length != args.length) args
    else args.zipWithIndex.map { case (arg, i) =>
      val list = marks(i)
      val nullable = list != null && {
        val it = list.iterator
        var found = false
        while (it.hasNext && !found) found = it.next().desc == onion.compiler.backend.asm.NullabilityMetadata.NullableDescriptor
        found
      }
      if (nullable) TypedAST.NullableType.of(arg) else arg
    }
  }

  class AsmMethodRef(method: MethodNode, override val affiliation: TypedAST.ClassType, table: ClassTable, classEnv: Map[String, TypedAST.TypeVariableType], onionCompiled: Boolean = false, parameterNames: () => Option[Array[String]] = () => None) extends TypedAST.Method {

    /**
     * The `@onion.Contract` an Onion compilation wrote on this method (RFC #2557): its clauses as
     * expressions, parsed back from the text. A clause that does not parse is dropped, never
     * guessed, so a module may pass on fewer contracts than it had but never a different one.
     */
    lazy val contract: onion.compiler.contracts.ContractClauses = {
      import scala.jdk.CollectionConverters._
      val note = Option(method.invisibleAnnotations).map(_.asScala).getOrElse(Nil)
        .find(_.desc == "Lonion/Contract;")
      val reading = ClassReading.inOnion
      def clauses(name: String): List[onion.compiler.AST.Expression] =
        texts(name).flatMap(onion.compiler.contracts.ContractText.read)
      def texts(name: String): List[String] =
        if (reading != null) reading.contractTexts(method, name).asScala.toList
        else standInTexts(name)
      def standInTexts(name: String): List[String] =
        note.flatMap(a => Option(a.values)).map(_.asScala.toList.grouped(2).collect {
          case List(key: String, values: java.util.List[?]) if key == name => values.asScala.toList.map(_.toString)
        }.flatten.toList).getOrElse(Nil)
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
      val reading = ClassReading.inOnion
      if (reading != null) {
        val marked = reading.markedParameters(method, argTypes.length, onion.compiler.backend.asm.NullabilityMetadata.DictionaryDescriptor)
        if (marked == null) Array() else argTypes.indices.filter(marked(_)).toArray
      } else standInDictionaryIndices
    }
    private def standInDictionaryIndices: Array[Int] = {
      val marks = method.invisibleParameterAnnotations
      if (marks == null || marks.length != argTypes.length) Array()
      else argTypes.indices.filter { i =>
        val list = marks(i)
        list != null && {
          val it = list.iterator
          var found = false
          while (it.hasNext && !found) found = it.next().desc == onion.compiler.backend.asm.NullabilityMetadata.DictionaryDescriptor
          found
        }
      }.toArray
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
    private val onionCompiled: Boolean = {
      val reading = ClassReading.inOnion
      if (reading != null) reading.onionCompiled(classBytes) else standInOnionCompiled
    }
    private def standInOnionCompiled: Boolean = {
      var source: String = null
      new ClassReader(classBytes).accept(new ClassVisitor(Opcodes.ASM9) {
        override def visitSource(file: String, debug: String): Unit = source = file
      }, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES)
      source != null && source.endsWith(".on")
    }

    /** The `MethodParameters` an Onion compilation wrote (#2635); ASM drops them with the debug info, so read them alone. */
    private lazy val parameterNames: Map[(String, String), Array[String]] =
      if (!onionCompiled) Map.empty
      else if (ClassReading.inOnion != null) {
        import scala.jdk.CollectionConverters._
        ClassReading.inOnion.parameterNames(classBytes).asScala.toMap.map { case (key, names) =>
          val at = key.indexOf('(')
          (key.substring(0, at), key.substring(at)) -> names
        }
      }
      else {
        val found = scala.collection.mutable.Map[(String, String), Array[String]]()
        new ClassReader(classBytes).accept(new ClassVisitor(Opcodes.ASM9) {
          override def visitMethod(access: Int, name: String, desc: String, sig: String, ex: Array[String]): MethodVisitor = {
            val names = scala.collection.mutable.ArrayBuffer[String]()
            new MethodVisitor(Opcodes.ASM9) {
              override def visitParameter(n: String, flags: Int): Unit = names += n
              override def visitEnd(): Unit = if (names.nonEmpty) found((name, desc)) = names.toArray
            }
          }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES)
        found.toMap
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
    private lazy val allMethods: Seq[TypedAST.Method] = methods_.values
    def methods: Seq[TypedAST.Method] = allMethods
    // Overload resolution asks for the same names over and over; the List-to-array copy
    // per call was visible in the profile. The array is handed out as-is: callers only read it.
    private val methodArrays = new java.util.concurrent.ConcurrentHashMap[String, Array[TypedAST.Method]]()
    def methods(name: String): Array[TypedAST.Method] =
      val cached = methodArrays.get(name)
      if cached != null then cached
      else
        val fresh = methods_.get(name).toArray
        val winner = methodArrays.putIfAbsent(name, fresh)
        if winner == null then fresh else winner
    def fields: Array[TypedAST.FieldRef] = fields_.values.toArray
    def field(name: String): TypedAST.FieldRef = fields_.get(name).orNull
    def constructors: Array[TypedAST.ConstructorRef] = constructors_.toArray

    override lazy val javaPermittedSubclassNames: Seq[String] = {
      import scala.jdk.CollectionConverters._
      val reading = ClassReading.inOnion
      if (reading != null) reading.permittedSubclassNames(node).asScala.toList
      else {
        val permitted = node.permittedSubclasses
        if (permitted == null) Nil else permitted.asScala.map(_.replace('/', '.')).toList
      }
    }

    override lazy val memberClassNames: Seq[String] = {
      import scala.jdk.CollectionConverters._
      val inner = node.innerClasses
      val reading = ClassReading.inOnion
      if (reading != null) reading.memberClassNames(node).asScala.toList
      else if (inner == null) Nil
      else inner.asScala.collect {
        case ic if ic.outerName == node.name && ic.innerName != null => ic.name.replace('/', '.')
      }.toList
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
  def isShadowedBridge(method: MethodNode, siblings: Iterable[MethodNode]): Boolean = {
    val reading = ClassReading.inOnion
    if (reading != null) {
      import scala.jdk.CollectionConverters._
      reading.isShadowedBridge(method, siblings.toSeq.asJava)
    } else standInIsShadowedBridge(method, siblings)
  }

  private def standInIsShadowedBridge(method: MethodNode, siblings: Iterable[MethodNode]): Boolean =
    (method.access & Opcodes.ACC_BRIDGE) != 0 && {
      val args = Type.getArgumentTypes(method.desc)
      siblings.exists { other =>
        (other.access & Opcodes.ACC_BRIDGE) == 0 && other.name == method.name && other.desc != method.desc && {
          val otherArgs = Type.getArgumentTypes(other.desc)
          otherArgs.length == args.length && sameShape(args.map(_.getSort), otherArgs.map(_.getSort))
        }
      }
    }

  /** The (name, descriptor) of every bridge in `classBytes` whose body calls the same method of another class with `invokespecial`. */
  def visibilityBridges(classBytes: Array[Byte], owner: String): Set[(String, String)] = {
    val reading = ClassReading.inOnion
    if (reading != null) {
      import scala.jdk.CollectionConverters._
      reading.visibilityBridges(classBytes, owner).asScala.map { key =>
        val at = key.indexOf('(')
        (key.substring(0, at), key.substring(at))
      }.toSet
    } else standInVisibilityBridges(classBytes, owner)
  }

  private def standInVisibilityBridges(classBytes: Array[Byte], owner: String): Set[(String, String)] = {
    val found = scala.collection.mutable.Set.empty[(String, String)]
    new ClassReader(classBytes).accept(new ClassVisitor(Opcodes.ASM9) {
      override def visitMethod(access: Int, name: String, desc: String, signature: String, exceptions: Array[String]): MethodVisitor =
        if ((access & Opcodes.ACC_BRIDGE) == 0) null
        else new MethodVisitor(Opcodes.ASM9) {
          override def visitMethodInsn(opcode: Int, insnOwner: String, insnName: String, insnDesc: String, isInterface: Boolean): Unit =
            if (opcode == Opcodes.INVOKESPECIAL && insnOwner != owner && insnName == name && insnDesc == desc) found += ((name, desc))
        }
    }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES)
    found.toSet
  }

  def isShadowedBridge(method: java.lang.reflect.Method, siblings: Array[java.lang.reflect.Method]): Boolean = {
    val reading = ClassReading.inOnion
    if (reading != null) reading.isShadowedReflectedBridge(method, siblings) else standInIsShadowedReflected(method, siblings)
  }

  private def standInIsShadowedReflected(method: java.lang.reflect.Method, siblings: Array[java.lang.reflect.Method]): Boolean =
    method.isBridge && !isVisibilityBridge(method) && {
      val args = method.getParameterTypes
      val desc = Type.getMethodDescriptor(method)
      siblings.exists { other =>
        !other.isBridge && other.getName == method.getName && other.getParameterCount == args.length &&
          Type.getMethodDescriptor(other) != desc &&
          sameShape(args.map(c => Type.getType(c).getSort), other.getParameterTypes.map(c => Type.getType(c).getSort))
      }
    }

  // Reflection has no method bodies: a visibility bridge is one that re-declares, with the exact
  // signature, a method of a non-public superclass.
  private def isVisibilityBridge(method: java.lang.reflect.Method): Boolean = {
    var c = method.getDeclaringClass.getSuperclass
    var found = false
    while (c != null && !found) {
      found = !java.lang.reflect.Modifier.isPublic(c.getModifiers) &&
        c.getDeclaredMethods.exists(m => m.getName == method.getName && Type.getMethodDescriptor(m) == Type.getMethodDescriptor(method))
      c = c.getSuperclass
    }
    found
  }

  // Reference parameters may differ (that is what a bridge erases); primitive ones may not.
  private def isReference(sort: Int): Boolean = sort == Type.OBJECT || sort == Type.ARRAY
  private def sameShape(a: Array[Int], b: Array[Int]): Boolean =
    a.indices.forall(i => (isReference(a(i)) && isReference(b(i))) || a(i) == b(i))
}
