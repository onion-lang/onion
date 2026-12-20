package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Classes
import onion.compiler.typing.session.TypingUnitContext

import scala.jdk.CollectionConverters.*
import scala.reflect.ClassTag
import java.util.{TreeSet => JTreeSet}

/**
 * The fourth typing pass: the members a declaration has twice. Written in Onion
 * (`OnionDuplicationPass.on`, through [[DuplicationPass]]); these Scala bodies are its
 * stand-in (`-Donion.duplicationpass=scala`) and must be changed with it.
 */
final class TypingDuplicationPass(private val typing: Typing, private val unitContext: TypingUnitContext) {
  private val unit = unitContext.unit

  // Kept in sync with Rewriting.scala's synthesizeLawMethod/synthesizeExampleMethod.
  private val LawMethodPrefix = "onion$$law$$"
  private val ExampleMethodPrefix = "onion$$example$$"

  private val seenMethods = new JTreeSet[Method](new MethodComparator)
  private val seenFields = new JTreeSet[FieldRef](new FieldComparator)
  private val seenConstructors = new JTreeSet[ConstructorRef](new ConstructorComparator)
  private val seenGlobalVariables = new JTreeSet[FieldRef](new FieldComparator)
  private val seenFunctions = new JTreeSet[Method](new MethodComparator)
  // Distinct overloads can still erase to one JVM method (`f[T](x: T, y: T)` beside
  // `f[T](x: T, y: Object)`); a class gets E0035 from checkErasureSignatureCollisions,
  // top-level functions and extension methods get it here (#2448).
  private val seenFunctionErasures = scala.collection.mutable.HashSet[(String, String)]()
  private val seenExtensionErasures = scala.collection.mutable.HashSet[(String, String)]()
  // Constructors too: `this(x: T)` beside `this(x: Object)` are two `<init>(Object)V`
  // in one class file, a ClassFormatError at load time (#2498).
  private val seenConstructorErasures = scala.collection.mutable.HashSet[String]()

  private def withKernel[T <: Node : ClassTag](ast: AST.Node)(f: T => Unit): Unit =
    typing.kernelNodeOf[T](ast).foreach(f)

  def run(): Unit = {
    val inOnion = DuplicationPass.inOnion
    if (inOnion != null) inOnion.run(new DuplicationPassHost(typing, unitContext)) else standInRun()
  }

  private def standInRun(): Unit = {
    typing.findTopClassMapper.foreach(unitContext.currentMapper = _)
    seenGlobalVariables.clear()
    seenFunctions.clear()
    seenFunctionErasures.clear()
    unit.toplevels.foreach {
      case node: AST.ClassDeclaration => processClassDeclaration(node)
      case node: AST.InterfaceDeclaration => processInterfaceDeclaration(node)
      case node: AST.RecordDeclaration => processRecordDeclaration(node)
      case node: AST.EnumDeclaration => processEnumDeclaration(node)
      case node: AST.GlobalVariableDeclaration => processGlobalVariableDeclaration(node)
      case node: AST.FunctionDeclaration => processFunctionDeclaration(node)
      case node: AST.ExtensionDeclaration => processExtensionDeclaration(node)
      case _ =>
    }
  }

  private def resetForTypeDeclaration(clazz: ClassDefinition): Unit = {
    seenMethods.clear()
    seenFields.clear()
    seenConstructors.clear()
    seenConstructorErasures.clear()
    unitContext.currentDefinition = clazz
    typing.find(clazz.name).foreach(unitContext.currentMapper = _)
  }

  private def registerField(ast: AST.Node, field: FieldDefinition): Unit =
    if (seenFields.contains(field)) typing.report(SemanticError.DUPLICATE_FIELD, ast, field.affiliation, field.name)
    else seenFields.add(field)

  // Components of the record being checked, by name: each one already generates a public
  // zero-argument accessor, so a body method of that name would be a duplicate (#2396).
  private var recordComponents = Map.empty[String, Type]

  // True while the body of a record is checked: every record generates public instance
  // `equals(Object)`, `hashCode()` and `toString()`, and only a public or protected instance
  // method of that signature replaces one (TypingOutlinePass, #2746, #2754).
  private var inRecordBody = false

  private def clashesWithGeneratedObjectMethod(method: MethodDefinition): Boolean =
    inRecordBody && (Modifier.isStatic(method.modifier) || Modifier.isPrivate(method.modifier)) && (method.name match {
      case "equals" =>
        method.arguments.length == 1 &&
          onion.compiler.generics.Erasure.asmType(method.arguments(0)).getDescriptor == "Ljava/lang/Object;"
      case "hashCode" | "toString" => method.arguments.isEmpty
      case _ => false
    })

  private def registerMethod(ast: AST.Node, method: MethodDefinition): Unit = {
    val redefinedAccessor = if (method.arguments.isEmpty) recordComponents.get(method.name) else None
    redefinedAccessor match {
      case Some(componentType) =>
        typing.report(SemanticError.DUPLICATE_METHOD, ast, method.affiliation, method.name, method.arguments,
          SemanticErrorReporter.RecordAccessorRedefined(componentType))
      case None if clashesWithGeneratedObjectMethod(method) =>
        typing.report(SemanticError.DUPLICATE_METHOD, ast, method.affiliation, method.name, method.arguments,
          SemanticErrorReporter.RecordObjectMethodClash(Modifier.isStatic(method.modifier)))
      case None =>
        if (seenMethods.contains(method)) typing.report(SemanticError.DUPLICATE_METHOD, ast, method.affiliation, method.name, method.arguments)
        else seenMethods.add(method)
    }
  }

  private def registerConstructor(ast: AST.Node, constructor: ConstructorDefinition): Unit =
    if (seenConstructors.contains(constructor)) typing.report(SemanticError.DUPLICATE_CONSTRUCTOR, ast, constructor.affiliation, constructor.getArgs)
    else {
      seenConstructors.add(constructor)
      val desc = DuplicationChecks.erasedConstructorDescriptor(constructor)
      if (!seenConstructorErasures.add(desc))
        typing.report(SemanticError.ERASURE_SIGNATURE_COLLISION, ast, constructor.affiliation, "this", desc)
    }

  private def processFieldLikeDeclaration(ast: AST.Node): Unit =
    withKernel[FieldDefinition](ast)(field => registerField(ast, field))

  private def processMethodDeclaration(node: AST.MethodDeclaration): Unit =
    withKernel[MethodDefinition](node)(method => registerMethod(node, method))

  private def processConstructorDeclaration(node: AST.ConstructorDeclaration): Unit =
    withKernel[ConstructorDefinition](node)(ctor => registerConstructor(node, ctor))

  private def processAccessSection(node: AST.AccessSection): Unit = {
    for (member <- node.members)
      member match {
        case node: AST.FieldDeclaration => processFieldLikeDeclaration(node)
        case node: AST.DelegatedFieldDeclaration => processFieldLikeDeclaration(node)
        case node: AST.MethodDeclaration => processMethodDeclaration(node)
        case node: AST.ConstructorDeclaration => processConstructorDeclaration(node)
      }
  }

  private def processGlobalVariableDeclaration(node: AST.GlobalVariableDeclaration): Unit =
    withKernel[FieldDefinition](node) { field =>
      if (seenGlobalVariables.contains(field)) typing.report(SemanticError.DUPLICATE_GLOBAL_VARIABLE, node, field.name)
      else seenGlobalVariables.add(field)
    }

  private def processFunctionDeclaration(node: AST.FunctionDeclaration): Unit =
    withKernel[MethodDefinition](node) { method =>
      if (seenFunctions.contains(method)) typing.report(SemanticError.DUPLICATE_FUNCTION, node, method.name, method.arguments)
      else {
        seenFunctions.add(method)
        registerErasure(seenFunctionErasures, node, method, method.affiliation)
      }
    }

  private def registerErasure(seen: scala.collection.mutable.HashSet[(String, String)], node: AST.Node, method: Method, owner: Type): Unit = {
    val key = DuplicationChecks.erasedSignatureKey(method)
    if (!seen.add(key)) typing.report(SemanticError.ERASURE_SIGNATURE_COLLISION, node, owner, key._1, key._2)
  }

  private def makeDelegationMethod(delegated: FieldRef, delegator: Method): MethodDefinition = {
    // Substitute the forwarded interface's type parameters with the field's type
    // arguments, so `forward val x: Container[Int]` generates get(): Int (the
    // specialized signature the class must implement), not the raw get(): T. Use
    // the hierarchy substitution keyed on the method's declaring interface so an
    // inherited method's own type parameters are mapped through the extends chain;
    // a method-level type parameter (unbound by the class) erases to its bound.
    val classSubst = TypeSubstitution.hierarchySubstitution(delegated.`type`, delegator.affiliation)
    def sub(t: Type): Type =
      TypeSubstitution.substituteType(t, classSubst, scala.collection.immutable.Map.empty, defaultToBound = true)
    val args = delegator.arguments.map(sub)
    val returnType = sub(delegator.returnType)
    val params = new Array[Term](args.length)
    val frame = new LocalFrame(null)
    for (i <- 0 until params.length) {
      val index = frame.add("arg" + i, args(i))
      params(i) = new RefLocal(new ClosureLocalBinding(0, index, args(i), isMutable = true))
    }
    val call = new Call(new RefField(new This(unitContext.currentDefinition), delegated), delegator, params)
    // The delegate call keeps the raw (erased) return type; cast it to the
    // substituted return type so the generated method's `areturn` is well-typed.
    val target: Term =
      if (returnType != BasicType.VOID && !(call.`type` eq returnType) && !returnType.isBasicType)
        new AsInstanceOf(call, returnType)
      else call
    val statement =
      if (returnType != BasicType.VOID) new StatementBlock(new Return(target))
      else new StatementBlock(new ExpressionActionStatement(target), new Return(null))
    val node = new MethodDefinition(null, AST.M_PUBLIC, unitContext.currentDefinition, delegator.name, args, returnType, statement)
    node.setFrame(frame)
    node
  }

  /** The JVM (erased) signature of a method — name plus each argument's bytecode
    * descriptor. Two methods with the same key define the same bytecode method. */
  private def bytecodeSignature(method: Method): String =
    method.name + method.arguments.map(a => onion.compiler.generics.Erasure.asmType(a).getDescriptor).mkString("(", "", ")")

  private def generateForwardedMethods(): Unit = {
    // Track emitted JVM signatures, seeded with the class's own methods. A method
    // declared at several levels of the forwarded interface's hierarchy (e.g.
    // addLast on both List and SequencedCollection) substitutes to the same
    // specialized signature, so key on that to emit each once; a second copy
    // would be a ClassFormatError.
    val generatedKeys = scala.collection.mutable.HashSet[String]()
    unitContext.currentDefinition.methods.foreach(m => generatedKeys.add(bytecodeSignature(m)))

    def generateDelegationMethods(field: FieldDefinition): Unit = {
      field.`type` match {
        case typeRef: ClassType =>
          val src = Classes.getInterfaceMethods(typeRef)
          for (method <- src.asScala) {
            if (!seenMethods.contains(method)) {
              val generatedMethod = makeDelegationMethod(field, method)
              val key = bytecodeSignature(generatedMethod)
              if (!generatedKeys.contains(key)) {
                generatedKeys.add(key)
                unitContext.currentDefinition.add(generatedMethod)
              }
            }
          }
        case _ =>
          // Forwarded fields must be interface/class types; non-class types
          // cannot generate delegation methods. Skip rather than crash.
          ()
      }
    }

    for (field <- seenFields.asScala) {
      if ((AST.M_FORWARDED & field.modifier) != 0) generateDelegationMethods(field.asInstanceOf[FieldDefinition])
    }
  }

  private def processClassDeclaration(node: AST.ClassDeclaration): Unit =
    withKernel[ClassDefinition](node) { clazz =>
      resetForTypeDeclaration(clazz)
      checkTraitInstanceCoherence(node, clazz)
      for (defaultSection <- node.defaultSection) processAccessSection(defaultSection)
      for (section <- node.sections) processAccessSection(section)
      generateForwardedMethods()
      DuplicationChecks.checkOverrideContracts(typing, clazz, node.location)
      DuplicationChecks.checkOverrideTargets(typing, clazz, node.location)
      DuplicationChecks.checkAbstractMethodImplementation(typing, clazz, node.location)
      DuplicationChecks.checkConflictingInterfaceDefaults(typing, clazz, node.location)
      DuplicationChecks.checkErasureSignatureCollisions(typing, clazz, node.location)
    }

  /** At most one `instance` per (trait, type argument) in the whole program, whatever package each one
    * is declared in. An `instance` lowers to a class named `<Trait>$$<Type>` (Rewriting; `$` is
    * not an identifier character, so only an instance has such a name) in its own unit's
    * package, so two of them in different packages are two classes, and the call site's package
    * would decide which one a `[T: Trait]` dictionary gets (#2770). Rewriting already rejects a
    * duplicate within one unit. */
  private def checkTraitInstanceCoherence(node: AST.ClassDeclaration, clazz: ClassDefinition): Unit =
    if (node.name.contains("$$") && node.superClass == null && node.superInterfaces.size == 1) {
      clazz.interfaces.headOption.foreach { traitType =>
        val (traitRaw, typeArg) = traitType match {
          case a: AppliedClassType => (a.raw, a.typeArguments.headOption.map(TraitInstanceKeys.typeArgumentName))
          case c => (c, None)
        }
        // Keyed on the type argument's full name: `Show[a.Foo]` and `Show[b.Foo]` are two
        // instances even though both lower to `Show$$Foo`.
        val key = (traitRaw.name, typeArg.getOrElse(node.name))
        if (typing.traitInstances.contains(key) || shippedInstanceExists(traitRaw, node.name, typeArg))
          typing.report(SemanticError.DUPLICATE_TRAIT_INSTANCE, node, traitType.displayName)
        else typing.traitInstances(key) = clazz.name
      }
    }

  /** Whether a trait read from the classpath (`onion.typeclass.Numeric`) already ships an
    * instance for this type beside it (`onion.typeclass.Numeric$$Integer`). A user instance
    * for the same type would be a second one: which of the two a `[T: Trait]` dictionary got
    * would depend on the caller's package (#2964). */
  private def shippedInstanceExists(traitRaw: ClassType, mangled: String, typeArg: Option[String]): Boolean =
    !traitRaw.isInstanceOf[ClassDefinition] && {
      val i = traitRaw.name.lastIndexOf('.')
      val pkg = if (i >= 0) traitRaw.name.substring(0, i) else null
      typing.load(typing.createFQCN(pkg, mangled)).exists { c =>
        !c.isInstanceOf[ClassDefinition] && c.interfaces.exists {
          case a: AppliedClassType if a.raw.name == traitRaw.name =>
            typeArg.forall(t => a.typeArguments.headOption.forall(arg => TraitInstanceKeys.typeArgumentName(arg) == t))
          case c2 => c2.name == traitRaw.name
        }
      }
    }

  // A record can declare `conforms Interface`, but its only methods are the synthesized
  // accessors; an interface method with no matching accessor was previously
  // unchecked, so the record compiled and threw AbstractMethodError at runtime.
  //
  // A record's user-written body (`sections`) and compiler-synthesized methods
  // (`synthesizedMethods`: from/data/json/yaml/law/example) went unchecked for
  // duplicates entirely — two `law roundtrip(p: Point) { ... }` clauses on the same
  // record both mangle to `onion$$law$$roundtrip(Point): Boolean` and only blew up
  // later as a JVM ClassFormatError ("Duplicate method name ... in class file ..."),
  // surfaced as an internal compiler error (I0000) instead of a normal diagnostic.
  private def processRecordDeclaration(node: AST.RecordDeclaration): Unit =
    withKernel[ClassDefinition](node) { clazz =>
      resetForTypeDeclaration(clazz)
      checkDuplicateRecordComponents(node, clazz)
      recordComponents = node.args.flatMap(arg => Option(clazz.field(arg.name)).map(f => arg.name -> f.`type`)).toMap
      inRecordBody = true
      try for (section <- node.sections) processAccessSection(section)
      finally { recordComponents = Map.empty; inRecordBody = false }
      node.synthesizedMethods.foreach(processSynthesizedMethodDeclaration)
      DuplicationChecks.checkOverrideContracts(
        typing, clazz, node.location, skipObject = true, memberLocations = node.args.map(a => a.name -> a.location).toMap)
      DuplicationChecks.checkRecordFinalObjectOverrides(typing, clazz, node.args.map(_.name).toSet, node.location)
      DuplicationChecks.checkAbstractMethodImplementation(typing, clazz, node.location)
      DuplicationChecks.checkConflictingInterfaceDefaults(typing, clazz, node.location)
    }

  // A component name repeated in the record's parameter list (`record R(a: Int, a: Int)`)
  // makes TypingOutlinePass generate two same-named private fields and two same-named
  // public accessor methods for the same record, which went completely unchecked: the
  // record compiled clean and only failed later as a JVM ClassFormatError ("Duplicate
  // method name ... in class file ...") once something loaded the class, surfaced as an
  // internal compiler error (I0000) instead of a normal diagnostic (issue #666). Checked
  // against the raw `node.args` names directly, mirroring the law/example and extension
  // duplicate-name checks above.
  private def checkDuplicateRecordComponents(node: AST.RecordDeclaration, clazz: ClassDefinition): Unit = {
    var seen = Set.empty[String]
    for (arg <- node.args) {
      if (seen.contains(arg.name)) typing.report(SemanticError.DUPLICATE_RECORD_COMPONENT, arg, clazz, arg.name)
      else {
        seen += arg.name
        // The accessor of `hashCode: Int` or `toString: String` has the same signature as the
        // method the record generates itself: a ClassFormatError at load (#2391). The accessor
        // of `getClass: Class` would override the final Object.getClass() (#2512). Any other
        // type loads, but sits next to Object's method of the same name, so one object would
        // answer that call two ways (#2546): rejected too.
        val field = clazz.field(arg.name)
        if (clashesWithGeneratedMethod(arg.name, field))
          typing.report(SemanticError.DUPLICATE_METHOD, arg, clazz, arg.name, Array.empty[Type],
            SemanticErrorReporter.RecordComponentClash(field.`type`, overridesFinal = arg.name == "getClass"))
        else if (changesObjectMethodReturn(arg.name, field))
          // `hashCode: Long` gives the accessor `hashCode()J`: the JVM loads it next to
          // Object's `hashCode()I`, so one object answers two different hashCode() calls
          // (#2546). Java rejects `record R(long hashCode)` as well.
          typing.report(SemanticError.DUPLICATE_METHOD, arg, clazz, arg.name, Array.empty[Type],
            SemanticErrorReporter.RecordComponentClash(field.`type`, otherReturnType = true))
      }
    }
  }

  // Compared by erasure: `toString: X` with `X extends String` gets the accessor
  // `toString()Ljava/lang/String;`, the same as `toString: String` (#2522).
  private def clashesWithGeneratedMethod(name: String, field: FieldRef): Boolean =
    field != null && (name match {
      case "hashCode" => field.`type` == BasicType.INT
      case "toString" => erasedDescriptor(field) == "Ljava/lang/String;"
      // Object.getClass() is final: an accessor `getClass(): Class` fails to load (#2512).
      case "getClass" => erasedDescriptor(field) == "Ljava/lang/Class;"
      case _ => false
    })

  // A component named like Object's hashCode(), toString() or getClass() but typed
  // differently: `getClass: Int` answers 5 to r.getClass() and R to (r as Object).getClass().
  private def changesObjectMethodReturn(name: String, field: FieldRef): Boolean =
    field != null && (name == "hashCode" || name == "toString" || name == "getClass")

  private def erasedDescriptor(field: FieldRef): String =
    onion.compiler.generics.Erasure.asmType(field.`type`).getDescriptor

  private def processSynthesizedMethodDeclaration(node: AST.MethodDeclaration): Unit =
    withKernel[MethodDefinition](node) { method =>
      if (seenMethods.contains(method))
        typing.report(SemanticError.DUPLICATE_GENERATED_METHOD, node, method.affiliation, generatedMethodLabel(method.name), method.arguments)
      else seenMethods.add(method)
    }

  /** Undo the `onion$$law$$`/`onion$$example$$` mangling (Rewriting.scala) so a
    * duplicate-generated-method diagnostic names the clause the user actually wrote. */
  private def generatedMethodLabel(mangledName: String): String =
    if (mangledName.startsWith(LawMethodPrefix)) s"law '${mangledName.stripPrefix(LawMethodPrefix)}'"
    else if (mangledName.startsWith(ExampleMethodPrefix)) s"example '${mangledName.stripPrefix(ExampleMethodPrefix)}'"
    else mangledName

  // Two `extension Double { }` blocks for the same receiver already collide as
  // DUPLICATE_CLASS (their synthesized container class shares a generated name),
  // but two methods declared within the *same* block went unchecked entirely: a
  // duplicate compiled clean and only blew up later as a JVM ClassFormatError
  // ("Duplicate method name ... in class file Extension$...") once the container
  // class was loaded, surfaced as an internal compiler error (I0000) instead of a
  // normal diagnostic — the same failure mode fixed for record law/example clauses
  // above.
  private def processExtensionDeclaration(node: AST.ExtensionDeclaration): Unit =
    withKernel[ClassDefinition](node) { clazz =>
      seenMethods.clear()
      seenExtensionErasures.clear()
      unitContext.currentDefinition = clazz
      typing.find(clazz.name).foreach(unitContext.currentMapper = _)
      node.methods.foreach(processExtensionMethodDeclaration)
    }

  private def processExtensionMethodDeclaration(node: AST.MethodDeclaration): Unit =
    withKernel[ExtensionMethodDefinition](node) { method =>
      if (seenMethods.contains(method))
        typing.report(SemanticError.DUPLICATE_EXTENSION_METHOD, node, method.receiverType, method.name, method.arguments)
      else {
        seenMethods.add(method)
        registerErasure(seenExtensionErasures, node, method, method.receiverType)
        ExtensionShadowCheck.check(typing, node, method)
      }
    }

  private def processInterfaceDeclaration(node: AST.InterfaceDeclaration): Unit =
    withKernel[ClassDefinition](node) { clazz =>
      resetForTypeDeclaration(clazz)
      for (methodDecl <- node.methods) processMethodDeclaration(methodDecl)
      DuplicationChecks.checkInterfaceFinalObjectOverrides(typing, clazz, node.location)
      DuplicationChecks.checkErasureSignatureCollisions(typing, clazz, node.location)
    }

  // ADT enums are desugared by Rewriting into interface + records before this
  // pass runs, so only homogeneous (java.lang.Enum) declarations reach here.
  private def processEnumDeclaration(node: AST.EnumDeclaration): Unit =
    withKernel[ClassDefinition](node) { clazz =>
      resetForTypeDeclaration(clazz)
      for (section <- node.sections) processAccessSection(section)
      // Check for final-method overrides against java.lang.Enum (e.g. name(),
      // ordinal()): without this the JVM crashes with IncompatibleClassChangeError
      // at class-load time instead of giving a compile-time E0039.
      DuplicationChecks.checkOverrideContracts(typing, clazz, node.location)
      DuplicationChecks.checkErasureSignatureCollisions(typing, clazz, node.location)
    }
}
