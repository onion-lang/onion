package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.NameResolutionContext
import onion.compiler.typing.session.TypingUnitContext
import onion.compiler.toolbox.Boxing

import scala.collection.mutable.{Buffer, Set => MutableSet}

final class TypingOutlinePass(private val typing: Typing, private val unitContext: TypingUnitContext) {
  private val unit = unitContext.unit
  private def table_ = typing.table_
  private def definition_ = unitContext.currentDefinition
  private def mapper_ = unitContext.currentMapper
  private def access_ = unitContext.currentAccess
  private def topClass = typing.topClass
  private def rootClass = typing.rootClass
  private def typeAliases_ = typing.typeAliases_
  private def declaredTypeParams_ = typing.declaredTypeParams_
  private def typeParams_ = unitContext.currentTypeParams
  private def emptyTypeParams = typing.emptyTypeParams
  private def report(error: SemanticError, node: AST.Node, items: AnyRef*): Unit =
    typing.report(error, node, items*)
  private def report(error: SemanticError, location: Location, items: AnyRef*): Unit =
    typing.report(error, location, items*)
  private def put(ast: AST.Node, kernel: TypedAST.Node): Unit =
    typing.put(ast, kernel)
  private def find(name: String): Option[NameResolver] =
    typing.find(name)
  private def lookupAST(kernel: TypedAST.Node): Option[AST.Node] =
    typing.lookupAST(kernel)
  private def loadRequired(name: String): ClassType =
    typing.loadRequired(name)
  private def loadTopClass: ClassType =
    typing.loadTopClass.orNull
  // Outline-pass type references are all declared positions (return types,
  // fields, globals, throws, inheritance, extension receivers), so raw generic
  // types are forbidden here.
  private def mapFrom(typeNode: AST.TypeNode): Option[Type] =
    typing.mapFromDeclared(typeNode)
  private def mapFrom(typeNode: AST.TypeNode, mapper: NameResolver): Option[Type] =
    typing.mapFromDeclared(typeNode, mapper)
  private def typesOf(arguments: List[AST.Argument]): Option[List[Type]] =
    typing.typesOf(arguments)
  private def createTypeParams(nodes: List[AST.TypeParameter]): Seq[TypeParam] =
    typing.createTypeParams(nodes)
  private def openTypeParams[A](scope: TypeParamScope)(block: => A): A =
    typing.openTypeParams(scope)(block)
  private def registerExtensionMethod(receiverFqcn: String, method: ExtensionMethodDefinition): Unit =
    typing.registerExtensionMethod(receiverFqcn, method)
  private def createFQCN(moduleName: String, className: String): String =
    typing.createFQCN(moduleName, className)

  private var constructorCount = 0

  /**
   * Phase A, run for every unit before any unit's [[registerTypeParameters]]: a placeholder
   * type-parameter arity (Object bounds) for every generic type in this unit.
   */
  def registerTypeParameterPlaceholders(): Unit = {
    val onion = OutlinePass.inOnion
    if (onion != null) onion.registerTypeParameterPlaceholders(new OutlinePassHost(typing, unitContext)) else standInRegisterTypeParameterPlaceholders()
  }

  private def standInRegisterTypeParameterPlaceholders(): Unit = {
    typing.findTopClassMapper.foreach(unitContext.currentMapper = _)
    // Phase A: register a placeholder type-parameter arity (Object bounds) for every
    // generic type BEFORE any bounds are resolved, so a self-referential bound like
    // `class C[T extends C[T]]` can resolve `C[T]` (C is already known to be generic)
    // while its own bounds are resolved in the pre-pass below.
    def placeholders(node: AST.Node, tps: List[AST.TypeParameter]): Unit =
      if (tps.nonEmpty) typing.kernelNodeOf[ClassDefinition](node).foreach(
        _.setTypeParameters(tps.map(tp => TypedAST.TypeParameter(tp.name, Some(rootClass))).toArray))
    unit.toplevels.foreach {
      case node: AST.ClassDeclaration => placeholders(node, node.typeParameters)
      case node: AST.InterfaceDeclaration => placeholders(node, node.typeParameters)
      case node: AST.RecordDeclaration => placeholders(node, node.typeParameters)
      case _ =>
    }
  }

  /**
   * Runs for every unit before any unit's [[run]], so a generic type declared in a later
   * file already has its type parameters when an earlier file names it (`Crate[Int]`, #2853).
   */
  def registerTypeParameters(): Unit = {
    val onion = OutlinePass.inOnion
    if (onion != null) onion.registerTypeParameters(new OutlinePassHost(typing, unitContext)) else standInRegisterTypeParameters()
  }

  private def standInRegisterTypeParameters(): Unit = {
    // Pre-pass: register every declared type's type parameters before any
    // hierarchy resolution, so 'class A : B[String]' works even when B is
    // declared later in the file, or in a later file.
    unit.toplevels.foreach {
      case node: AST.ClassDeclaration =>
        typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
          find(definition.name).foreach(unitContext.currentMapper = _)
          val tps = createTypeParams(node.typeParameters)
          declaredTypeParams_(node) = tps
          definition.setTypeParameters(tps.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray)
          definition.ownTypeVariables = tps.map(_.variableType).toArray
        }
      case node: AST.InterfaceDeclaration =>
        typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
          find(definition.name).foreach(unitContext.currentMapper = _)
          val tps = createTypeParams(node.typeParameters)
          declaredTypeParams_(node) = tps
          definition.setTypeParameters(tps.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray)
          definition.ownTypeVariables = tps.map(_.variableType).toArray
        }
      case node: AST.RecordDeclaration =>
        typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
          find(definition.name).foreach(unitContext.currentMapper = _)
          val tps = createTypeParams(node.typeParameters)
          declaredTypeParams_(node) = tps
          definition.setTypeParameters(tps.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray)
          definition.ownTypeVariables = tps.map(_.variableType).toArray
        }
      case _ =>
    }
  }

  def run(): Unit = {
    val onion = OutlinePass.inOnion
    if (onion != null) onion.run(new OutlinePassHost(typing, unitContext)) else standInRun()
  }

  private def standInRun(): Unit = {
    typing.findTopClassMapper.foreach(unitContext.currentMapper = _)
    unit.toplevels.foreach {
      case node: AST.ClassDeclaration => processClassDeclaration(node)
      case node: AST.InterfaceDeclaration => processInterfaceDeclaration(node)
      case node: AST.RecordDeclaration => processRecordDeclaration(node)
      case node: AST.EnumDeclaration => processEnumDeclaration(node)
      case node: AST.ExtensionDeclaration => atTopLevel(processExtensionDeclaration(node))
      case node: AST.GlobalVariableDeclaration => atTopLevel(processGlobalVariableDeclaration(node))
      case node: AST.FunctionDeclaration => atTopLevel(processFunctionDeclaration(node))
      case node: AST.TypeAliasDeclaration => atTopLevel(processTypeAliasDeclaration(node))
      case _ =>
    }
  }

  /**
   * A top-level declaration resolves names as the unit does, not as the type declared just
   * before it: that type's resolver also sees the types nested in it.
   */
  private def atTopLevel(process: => Unit): Unit = {
    typing.findTopClassMapper.foreach(unitContext.currentMapper = _)
    process
  }

  private def processClassDeclaration(node: AST.ClassDeclaration): Unit = typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
    constructorCount = 0
    unitContext.currentDefinition = definition
    find(definition.name).foreach(unitContext.currentMapper = _)

    val classTypeParams = declaredTypeParams_.getOrElse(node, createTypeParams(node.typeParameters))
    declaredTypeParams_(node) = classTypeParams
    definition_.setTypeParameters(classTypeParams.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray)
    definition_.ownTypeVariables = classTypeParams.map(_.variableType).toArray
    constructTypeHierarchy(definition_, MutableSet[ClassType]())
    if (cyclic(definition_)) { report(SemanticError.CYCLIC_INHERITANCE, node, definition_.name); typing.cyclicDefinitions += definition_ }

    openTypeParams(emptyTypeParams ++ classTypeParams) {
      node.defaultSection.foreach(processAccessSection)
      node.sections.foreach(processAccessSection)
    }

    if (constructorCount == 0) definition_.addDefaultConstructor
  }

  private def processInterfaceDeclaration(node: AST.InterfaceDeclaration): Unit = typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
    unitContext.currentDefinition = definition
    find(definition.name).foreach(unitContext.currentMapper = _)

    val interfaceTypeParams = declaredTypeParams_.getOrElse(node, createTypeParams(node.typeParameters))
    declaredTypeParams_(node) = interfaceTypeParams
    definition_.setTypeParameters(interfaceTypeParams.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray)
    definition_.ownTypeVariables = interfaceTypeParams.map(_.variableType).toArray
    constructTypeHierarchy(definition_, MutableSet[ClassType]())
    if (cyclic(definition_)) { report(SemanticError.CYCLIC_INHERITANCE, node, definition_.name); typing.cyclicDefinitions += definition_ }

    openTypeParams(emptyTypeParams ++ interfaceTypeParams) {
      node.methods.foreach(processInterfaceMethodDeclaration)
    }
  }

  private def processRecordDeclaration(node: AST.RecordDeclaration): Unit = typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
    unitContext.currentDefinition = definition
    find(definition.name).foreach(unitContext.currentMapper = _)

    val recordTypeParams = declaredTypeParams_.getOrElse(node, createTypeParams(node.typeParameters))
    declaredTypeParams_(node) = recordTypeParams
    definition_.setTypeParameters(recordTypeParams.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray)
    definition_.ownTypeVariables = recordTypeParams.map(_.variableType).toArray

    // Record extends Object, may implement interfaces
    definition_.setSuperClass(rootClass)

    // Process super interfaces if any — with the record's type parameters in
    // scope, so a generic supertype like `Bar[T]` resolves (T is the record's
    // own type parameter). Without this scope, `record Foo[T](v: T) conforms Bar[T]`
    // failed with E0003 while the equivalent generic class (which resolves its
    // supertypes inside its type-parameter scope) worked.
    val interfaces = Buffer[ClassType]()
    openTypeParams(emptyTypeParams ++ recordTypeParams) {
      for (typeSpec <- node.superInterfaces) {
        val superType = validateSuperType(typeSpec, mustBeInterface = true, mapper_)
        if (superType != null) {
          interfaces += superType
          // Register this record as a subtype of sealed interfaces. A generic
          // record implements a *parameterization* of the interface
          // (`record Some[T](..) conforms Opt[T]`), which is an AppliedClassType, so
          // the raw class has to be unwrapped or the subtype goes unregistered
          // and exhaustiveness silently passes any select over it (#311).
          sealedOwnerOf(superType).foreach(_.addSealedSubtype(definition_))
        }
      }
    }
    definition_.setInterfaces(interfaces.toArray)
    definition_.setResolutionComplete(true)

    // Process record components (args) to create fields and getters,
    // with the record's type parameters in scope
    openTypeParams(emptyTypeParams ++ recordTypeParams) {
    val argsOption = typesOf(node.args)
    for (args <- argsOption) {
      val argTypes = args.toArray

      // Store record components for codegen
      val components = node.args.zip(argTypes).map { case (arg, argType) =>
        (arg.name, argType)
      }.toArray
      definition_.setRecordComponents(components)

      // Create private final fields for each component
      node.args.zip(argTypes).foreach { case (arg, argType) =>
        val fieldModifier = Modifier.PRIVATE | Modifier.FINAL
        val field = new FieldDefinition(node.location, fieldModifier, definition_, arg.name, argType)
        definition_.add(field)
      }

      // Create public getter methods for each component
      node.args.zip(argTypes).foreach { case (arg, argType) =>
        val getterModifier = Modifier.PUBLIC
        val getter = new MethodDefinition(node.location, getterModifier, definition_, arg.name, Array.empty, argType, null)
        definition_.add(getter)
      }

      // Create constructor
      val ctorModifier = Modifier.PUBLIC
      val ctor = new ConstructorDefinition(node.location, ctorModifier, definition_, argTypes, null, null)
      // Argument names for named arguments; component defaults are typed by the body pass (#2829)
      val methodArgs = node.args.zip(argTypes).map { case (arg, argType) =>
        MethodArgument(arg.name, argType, None)
      }.toArray
      ctor.setArgumentsWithDefaults(methodArgs)
      definition_.add(ctor)

      // Collect method names declared in user-provided body sections so we can
      // skip generating a synthetic where the user has supplied an override.
      val userMethods: List[AST.MethodDeclaration] =
        node.sections.flatMap(_.members).collect { case m: AST.MethodDeclaration => m }
      // A method under no access section, or under `private:`, is private; with `static`
      // it is a class method. Neither can stand in for the public instance
      // `equals`/`hashCode`/`toString` that `==` and string conversion call (#2746, #2754),
      // so the generated method stays and the duplication pass reports the clash.
      val publicInstanceMethods: Set[AST.MethodDeclaration] =
        node.sections.flatMap { section =>
          section.members.collect {
            case m: AST.MethodDeclaration
                if ((m.modifiers | section.modifiers) & (AST.M_PUBLIC | AST.M_PROTECTED)) != 0 &&
                  ((m.modifiers | section.modifiers) & AST.M_STATIC) == 0 => m
          }
        }.toSet
      // `toString`/`hashCode`/`equals` are replaced only by a method with the
      // generated method's erased signature (#2717), the test the override and
      // duplicate checks use: `equals(o: Object?)`, an alias of Object and an erased
      // `T` all count; an overload (`toString(n: Int)`) does not.
      // Any method named `copy` still replaces the generated `copy`: a call such as
      // `copy()` or `copy(name = v)` can reach a user overload, so keeping both would
      // let the generated shallow copy win silently (#2743 panel, run/MatrixLab.on).
      def erasedArgDescriptors(m: AST.MethodDeclaration): Option[List[String]] =
        typing.withSuppressedReporting {
          openTypeParams(typeParams_ ++ createTypeParams(m.typeParameters)) { typesOf(m.args) }
        }.map(_.map(t => onion.compiler.generics.Erasure.asmType(t).getDescriptor))
      val objectDesc = "Ljava/lang/Object;"
      def replacesGenerated(m: AST.MethodDeclaration): Boolean = m.name match {
        case "equals"                => m.args.length == 1 && publicInstanceMethods.contains(m) && erasedArgDescriptors(m).contains(List(objectDesc))
        case "hashCode" | "toString" => m.args.isEmpty && publicInstanceMethods.contains(m)
        case _                       => true
      }
      val userDefinedMethodNames: Set[String] =
        userMethods.filter(replacesGenerated).map(_.name).toSet

      // A record whose declared super interface already supplies a concrete
      // (default) method of the same name/arity needs a REAL forwarding method
      // here, not a plain skip: java.lang.Object already provides concrete
      // equals/hashCode/toString, and per the JVM's method-resolution rules a
      // class's inherited-from-Object implementation always wins over an
      // interface default of the same signature unless the class declares its
      // own override. So without a class-level method the interface default is
      // unreachable no matter what. Emitting `Modifier.SYNTHETIC_INTERFACE_FORWARD`
      // (block == null, handled in AsmCodeGeneration by an INVOKESPECIAL back to
      // the interface's default) gives the class its own override while keeping
      // the interface's body as the single source of behavior. This is what makes
      // an ADT case-enum's shared-body `override def toString`/`equals`/`hashCode`
      // (desugared to a sealed-interface default method, with each `case`
      // becoming a bodyless `record ... conforms Enum`) actually take effect for
      // every case, instead of every case silently keeping the field-based
      // synthetic (which shadowed it) or Object's identity-based one (which a
      // bare skip fell back to).
      def hasDefaultInterfaceMethod(name: String, arity: Int): Boolean =
        interfaces.exists(_.methods(name).exists(m => !Modifier.isAbstract(m.modifier) && m.arguments.length == arity))

      // Generate equals(Object): Boolean method
      if (!userDefinedMethodNames.contains("equals")) {
        val equalsModifier = Modifier.PUBLIC |
          (if (hasDefaultInterfaceMethod("equals", 1)) Modifier.SYNTHETIC_INTERFACE_FORWARD else Modifier.SYNTHETIC_RECORD)
        val equalsMethod = new MethodDefinition(
          node.location, equalsModifier, definition_, "equals",
          Array(rootClass), BasicType.BOOLEAN, null
        )
        definition_.add(equalsMethod)
      }

      // Generate hashCode(): Int method
      if (!userDefinedMethodNames.contains("hashCode")) {
        val hashCodeModifier = Modifier.PUBLIC |
          (if (hasDefaultInterfaceMethod("hashCode", 0)) Modifier.SYNTHETIC_INTERFACE_FORWARD else Modifier.SYNTHETIC_RECORD)
        val hashCodeMethod = new MethodDefinition(
          node.location, hashCodeModifier, definition_, "hashCode",
          Array.empty, BasicType.INT, null
        )
        definition_.add(hashCodeMethod)
      }

      // Generate toString(): String method
      val stringType = loadRequired("java.lang.String")
      if (!userDefinedMethodNames.contains("toString")) {
        val toStringModifier = Modifier.PUBLIC |
          (if (hasDefaultInterfaceMethod("toString", 0)) Modifier.SYNTHETIC_INTERFACE_FORWARD else Modifier.SYNTHETIC_RECORD)
        val toStringMethod = new MethodDefinition(
          node.location, toStringModifier, definition_, "toString",
          Array.empty, stringType, null
        )
        definition_.add(toStringMethod)
      }

      // Generate copy(components...): ThisType method
      if (!userDefinedMethodNames.contains("copy")) {
        val copyModifier = Modifier.PUBLIC | Modifier.SYNTHETIC_RECORD
        // A generic record's copy returns the record at its own type arguments
        // (`P[A, B]`, not the raw `P`), so `p.copy(y = 1).x()` on a `P[String, Int]`
        // is a String (#3101).
        val copyMethod = new MethodDefinition(
          node.location, copyModifier, definition_, "copy",
          argTypes, definition_.selfType, null
        )
        definition_.add(copyMethod)
      }

      // Pattern-attached records (`record ... from re"..."`): validate that every
      // component type can be derived from a captured String, then register the
      // synthesized parse/parseAll static methods so their bodies type normally.
      // When a component type is unsupported we report E0061 and register only the
      // methods' signatures, so neither the otherwise-invalid bodies nor the call sites
      // produce noisy follow-on errors.
      // A componentless record has nothing to parse into, so a `from` clause on it
      // is meaningless; skip synthesis (no parse/parseAll) rather than emit a select
      // whose zero bindings would also dodge the E0060 group-count check.
      val hasFrom = node.fromPattern.isDefined
      val hasData = node.derives.exists(DeriveMarkers.isSupported)
      val hasShapes = node.shapes.nonEmpty
      // law/example methods (B3) register unconditionally — independent of from/derive and of
      // args.nonEmpty (a componentless record can still carry laws/examples; the law's own
      // params drive the check). from/data methods stay gated on the component-type check.
      val (checkMethods, derivedMethods) = node.synthesizedMethods.partition(m =>
        m.name.startsWith("onion$$law$$") || m.name.startsWith("onion$$example$$"))
      checkMethods.foreach(processMethodDeclaration(_))
      if ((hasFrom || hasData || hasShapes) && node.args.nonEmpty) {
        val unsupportedFrom =
          if (hasFrom) node.args.zip(argTypes).filterNot { case (_, argType) => isFromReDerivableType(argType) }
          else Nil
        unsupportedFrom.foreach { case (arg, argType) =>
          report(SemanticError.RECORD_FROM_COMPONENT_UNSUPPORTED, arg, arg.name, argType.displayName,
            ScalarConversions.supportedNames, "from re\"...\"")
        }
        val unsupportedData =
          if (hasData) node.args.zip(argTypes).filterNot { case (_, argType) => isDataDerivableType(argType) }
          else Nil
        unsupportedData.foreach { case (arg, argType) =>
          report(SemanticError.RECORD_DERIVE_COMPONENT_UNSUPPORTED, arg, arg.name, argType.displayName,
            ScalarConversions.supportedNames)
        }
        // A shape reads its components out of captured text or a document, so every
        // format reads the scalars `from` does. A json shape also reads lists, nested
        // records with a json shape of their own, and absent keys (JsonShapeComponents) --
        // but only when every shape clause of the record is json, since the others share
        // the same components and cannot read them.
        val unsupportedShape: List[(AST.Argument, Type, AST.ShapeClause)] =
          if (hasShapes) node.args.zip(argTypes).zipWithIndex.flatMap { case ((arg, argType), i) =>
            // The runtime reads what Rewriting classified from the type it synthesized
            // from (the written type, with the record file's own aliases expanded,
            // #2507); accept the component only when that agrees with the resolved type.
            val resolved = JsonShapeComponents.tagOfType(argType, isJsonRecord)
            val synthesized = node.synthesisArgTypes.lift(i).getOrElse(arg.typeRef)
            // An alias from another file expands to a bare `String`, which this file may read
            // as another class (`import { p.String }`): the generated bodies would then
            // build the wrong type, so the component is rejected here (#2530).
            val writtenDesc = TypeCheckingHelpers.writtenForm(arg.typeRef.desc)
            val aliasStringShadowed =
              argType.displayName.contains("java.lang.String") && !writtenDesc.contains("String") &&
                !writtenDesc.contains("java.lang") &&
                mapFrom(AST.TypeNode(arg.typeRef.location, AST.ReferenceType("String", false), arg.typeRef.isRelaxed))
                  .exists(_.displayName != "java.lang.String")
            val jsonReadable = !aliasStringShadowed && resolved.isDefined && resolved == JsonShapeComponents.tagOfAst(synthesized)
            // A scalar is readable by every format, except by a json shape that classified
            // it as something else: an alias Rewriting could not expand (`type N = JS`,
            // `JS` imported as java.lang.String) reads as a nested record there (#2517).
            if (isFromDerivableType(argType) && (jsonReadable || !node.shapes.exists(isJsonClause))) None
            else {
              // A nullable scalar (`T?`) is also readable by a regex shape clause: an
              // unmatched optional capture group becomes a real `null`, the same as
              // `from re"..."` (#1967, #1969).
              val regexReadable = isFromReDerivableType(argType)
              // ...and by a yaml or config shape clause: a missing key already reads as
              // `null` for a nullable component (`MappedShape.readComponent` for yaml,
              // shared with json; `ConfigShape.parseLossless` for config) (#1969).
              val yamlReadable = isFromReDerivableType(argType)
              val configReadable = isFromReDerivableType(argType)
              node.shapes.find(sc => !((jsonReadable && isJsonClause(sc)) || (regexReadable && isRegexClause(sc)) || (yamlReadable && isYamlClause(sc)) || (configReadable && isConfigClause(sc)))).map(sc => (arg, argType, sc))
            }
          } else Nil
        // Name the clause the user wrote, not `from`: a `shape doc = json` record has no `from`.
        if (hasShapes && unsupportedFrom.isEmpty) unsupportedShape.foreach { case (arg, argType, sc) =>
          val supported =
            if (isJsonClause(sc)) JsonShapeComponents.supportedDescription else ScalarConversions.supportedNames
          // A component written as an alias (`n: Name`, `type Name = JS` in another file) is named
          // by what it resolved to, so the message would never mention `Name` (#2530).
          val resolvedName = argType.displayName
          // `D?` and `List[D]` too: the component is shown as written when an alias hides in it
          // (#3159). Without one, the resolved name is the written one minus its packages.
          val shown = arg.typeRef.desc match {
            case AST.ReferenceType(written, _) if written != resolvedName && !resolvedName.endsWith("." + written) =>
              s"$written (= $resolvedName)"
            case _: AST.NullableType | _: AST.ParameterizedType =>
              val written = TypeCheckingHelpers.writtenForm(arg.typeRef.desc)
              def bare(t: String) = t.replaceAll("\\b(?:[a-z_][A-Za-z0-9_]*\\.)+", "").replace(" ", "")
              if (bare(written) == bare(resolvedName)) resolvedName else s"$written (= $resolvedName)"
            case _ => resolvedName
          }
          report(SemanticError.RECORD_FROM_COMPONENT_UNSUPPORTED, arg, arg.name, shown,
            supported, shapeClauseSyntax(sc))
        }
        // The `from` synthesis inherits E0059/E0060 by lowering to a regex select pattern;
        // a shape lowers to a Shapes.regex call, so the same two checks are made here.
        val badShapes = if (hasShapes) node.shapes.filterNot(sc => checkShapePattern(sc, node.args.length)) else Nil
        // A generated method with no arguments named like a component (`shape x = ...` next
        // to component `x`) would sit beside that component's accessor `x()`, and no call
        // could tell the two apart (#2531). Reported here, before any body is typed, so the
        // clause's error comes first and the clashing method is never registered: a call
        // `R::x()` then sees only the accessor instead of an E0005 listing `x(), x()`.
        val componentTypeByName = node.args.map(_.name).zip(argTypes).toMap
        val clashing = derivedMethods.filter(m => m.args.isEmpty && componentTypeByName.contains(m.name))
        clashing.distinctBy(_.name).foreach { m =>
          report(SemanticError.DUPLICATE_GENERATED_METHOD, m, definition_, m.name, Array.empty[Type],
            SemanticErrorReporter.GeneratedMethodClashesComponent(componentTypeByName(m.name)))
        }
        if (unsupportedFrom.isEmpty && unsupportedData.isEmpty && unsupportedShape.isEmpty && badShapes.isEmpty && clashing.isEmpty)
          derivedMethods.foreach(processMethodDeclaration(_))
        else
          // Every path into this branch has reported an error (E0026/E0059/E0060/E0061/E0062),
          // so compilation stops before codegen. Register the synthesized methods' signatures
          // anyway -- `R::doc()`, `R::parse(s)`, `R::fromJson(s)` -- so each call site still
          // resolves instead of cascading into an E0005 "not found" per use. The bodies are
          // never typed: without a kernel binding the body and duplication passes skip them.
          val clashingNames = clashing.map(_.name).toSet
          definition_.clashedGeneratedMethodNames = clashingNames
          derivedMethods.filterNot(m => m.args.isEmpty && clashingNames.contains(m.name))
            .foreach(processMethodDeclaration(_, signatureOnly = true))
          // Rewriting synthesizes no accessor at all for a shape whose component types it
          // cannot classify from the written types (`xs: Map[String, String]`) or whose
          // format is unknown; give those the accessor's signature too.
          val synthesized = derivedMethods.map(_.name).toSet
          node.shapes.filterNot(sc => synthesized.contains(sc.name) || clashingNames.contains(sc.name)).foreach { sc =>
            processMethodDeclaration(shapeAccessorSignature(node, sc), signatureOnly = true)
          }
      }
      // Unknown derive! markers.
      node.derives.filterNot(DeriveMarkers.isSupported).foreach { mk =>
        report(SemanticError.RECORD_DERIVE_UNKNOWN_MARKER, node, mk, DeriveMarkers.supportedNames)
      }
    }
    // User-defined members (access sections in the record body), mirroring enums.
    // Added to the same ClassDefinition that carries the synthesized accessors, so
    // section methods can call `x()` / bare fields and each other.
    node.sections.foreach(processAccessSection)
    }
  }

  /**
   * `static def name(): onion.Shape[R]`, the signature Rewriting gives a shape accessor.
   * Only ever registered signature-only, so the empty body is never typed or emitted.
   */
  private def shapeAccessorSignature(node: AST.RecordDeclaration, sc: AST.ShapeClause): AST.MethodDeclaration = {
    val loc = sc.location
    // A generic record's accessor is generic over its type parameters, as Rewriting's is (#2321).
    val raw = AST.ReferenceType(node.name, false)
    val record =
      if (node.typeParameters.isEmpty) raw
      else AST.ParameterizedType(raw, node.typeParameters.map(tp => AST.ReferenceType(tp.name, false)))
    val shapeType = AST.TypeNode(loc, AST.ParameterizedType(AST.ReferenceType("onion.Shape", true), List(record)), false)
    AST.MethodDeclaration(loc, AST.M_PUBLIC | AST.M_STATIC, sc.name, Nil, shapeType, AST.BlockExpression(loc, Nil),
      typeParameters = node.typeParameters.map(_.copy(constraints = Nil)))
  }

  /** How a shape clause reads in source, for diagnostics: `shape doc = json`, `shape s = re"..."`. */
  private def shapeClauseSyntax(sc: AST.ShapeClause): String = sc.source match
    case AST.FormatSource(format) => s"shape ${sc.name} = $format"
    case AST.RegexSource(_)       => s"""shape ${sc.name} = re"...""""

  private def isJsonClause(sc: AST.ShapeClause): Boolean = sc.source match
    case AST.FormatSource(format) => JsonShapeComponents.isJsonFormat(format)
    case AST.RegexSource(_)       => false

  private def isRegexClause(sc: AST.ShapeClause): Boolean = sc.source match
    case AST.RegexSource(_)  => true
    case AST.FormatSource(_) => false

  private def isYamlClause(sc: AST.ShapeClause): Boolean = sc.source match
    case AST.FormatSource(format) => format.equalsIgnoreCase("yaml")
    case AST.RegexSource(_)       => false

  private def isConfigClause(sc: AST.ShapeClause): Boolean = sc.source match
    case AST.FormatSource(format) => format.equalsIgnoreCase("config")
    case AST.RegexSource(_)       => false

  /**
   * Whether a class is a record a json shape can nest: one that declares a json shape of
   * its own (and so gets the hidden `onion$$jsonShape()`), without type parameters. A
   * record compiled in this run is judged by its declaration, since its members may not be
   * registered yet; a class from the classpath by the hidden method itself.
   */
  private def isJsonRecord(ct: ClassType): Boolean = ct match
    case cd: ClassDefinition =>
      typing.lookupAST(cd) match
        case Some(rd: AST.RecordDeclaration) =>
          rd.typeParameters.isEmpty && rd.args.nonEmpty && JsonShapeComponents.firstJsonClause(rd).isDefined
        case _ => false
    case other =>
      other.methods(JsonShapeComponents.HiddenShapeMethod)
        .exists(m => Modifier.isStatic(m.modifier) && m.arguments.isEmpty)

  /** Component types a `from re"..."` clause can produce from a captured String. */
  private def isFromDerivableType(tp: Type): Boolean = ScalarConversions.isDerivable(tp)

  /**
   * Same as `isFromDerivableType`, but also accepts `T?` of a supported scalar. `from
   * re"..."` and a regex `shape` clause read it from an unmatched optional capture group
   * (#1967, #1969); a yaml or config `shape` clause reads it from an absent document key
   * or config key, the same as json's (#1969); `derive!(Json, Yaml)` reads it from an
   * absent/JSON-null key the same way, and writes a null component as a real JSON/YAML
   * null rather than omitting it (#1969).
   */
  private def isFromReDerivableType(tp: Type): Boolean = ScalarConversions.isDerivableOrNullable(tp)

  /**
   * A shape's pattern must compile (E0059) and expose exactly one capture group per
   * component (E0060) -- the same two checks the `from` clause gets by lowering through a
   * regex select pattern. Returns false when it reported a problem.
   */
  private def checkShapePattern(clause: AST.ShapeClause, componentCount: Int): Boolean = clause.source match {
    case AST.RegexSource(pattern) =>
      try {
        val compiled = java.util.regex.Pattern.compile(pattern)
        val groups = compiled.matcher("").groupCount()
        if (groups != componentCount) {
          report(SemanticError.REGEX_GROUP_MISMATCH, clause, groups.toString, componentCount.toString)
          false
        } else true
      } catch {
        case e: java.util.regex.PatternSyntaxException =>
          report(SemanticError.REGEX_PATTERN_INVALID, clause, e.getDescription + " (at index " + e.getIndex + ")")
          false
      }
    case AST.FormatSource(format) =>
      // The same reasoning as derive!'s marker check: an unknown name is a typo, and
      // guessing at it would produce a shape that silently reads nothing.
      if (ShapeFormats.isSupported(format)) true
      else {
        report(SemanticError.SHAPE_FORMAT_UNKNOWN, clause, format, ShapeFormats.supportedNames)
        false
      }
  }

  /**
   * Component types `derive!` (see `DeriveMarkers`) can serialize — the same scalar set as
   * `from`, plus `T?` of any of them (#1969): a missing/JSON-null key reads as `null`
   * rather than failing the whole record, mirroring the `shape`/`from` formats' nullable
   * support above.
   */
  private def isDataDerivableType(tp: Type): Boolean = isFromReDerivableType(tp)

  private def processEnumDeclaration(node: AST.EnumDeclaration): Unit = typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
    unitContext.currentDefinition = definition
    find(definition.name).foreach(unitContext.currentMapper = _)

    // Enum extends java.lang.Enum<E>
    definition_.setSuperClass(loadRequired("java.lang.Enum"))
    definition_.setInterfaces(Array.empty)
    definition_.setResolutionComplete(true)

    val paramTypes: Array[Type] = typesOf(node.params).map(_.toArray).getOrElse(Array.empty)

    // Create static final fields for each enum constant
    node.constants.zipWithIndex.foreach { case (constant, _) =>
      val fieldModifier = Modifier.PUBLIC | Modifier.STATIC | Modifier.FINAL
      val field = new FieldDefinition(constant.location, fieldModifier, definition_, constant.name, definition_)
      definition_.add(field)
    }

    // Record-style parameters become private final fields with public
    // accessors (the synthetic-getter codegen path emits the bodies)
    node.params.zip(paramTypes).foreach { case (param, paramType) =>
      val field = new FieldDefinition(node.location, Modifier.PRIVATE | Modifier.FINAL, definition_, param.name, paramType)
      definition_.add(field)
      val getter = new MethodDefinition(node.location, Modifier.PUBLIC, definition_, param.name, Array.empty, paramType, null)
      definition_.add(getter)
    }

    // Create values() static method that returns array of all constants
    val valuesModifier = Modifier.PUBLIC | Modifier.STATIC
    val valuesMethod = new MethodDefinition(
      node.location, valuesModifier, definition_, "values",
      Array.empty, table_.loadArray(definition_, 1), null
    )
    definition_.add(valuesMethod)

    // Create valueOf(String) static method
    val stringType = loadRequired("java.lang.String")
    val valueOfModifier = Modifier.PUBLIC | Modifier.STATIC
    val valueOfMethod = new MethodDefinition(
      node.location, valueOfModifier, definition_, "valueOf",
      Array(stringType), definition_, null
    )
    definition_.add(valueOfMethod)

    // Create private constructor(String name, int ordinal, params...)
    // The constructor calls super(name, ordinal) on java.lang.Enum and
    // stores each parameter into its field
    val ctorModifier = Modifier.PRIVATE
    locally {
      val ctorArgs = Array[Type](stringType, BasicType.INT) ++ paramTypes
      // Create super initializer that passes both parameters to Enum constructor
      val superArgs = Array[Type](stringType, BasicType.INT)
      // Reference to constructor parameters (index 0 = name, index 1 = ordinal)
      val superTerms = Array[Term](
        new RefLocal(new ClosureLocalBinding(0, 0, stringType, false)),
        new RefLocal(new ClosureLocalBinding(0, 1, BasicType.INT, false))
      )
      val superInit = new TypedAST.Super(definition_.superClass, superArgs, superTerms)
      val fieldStores: Array[ActionStatement] = node.params.zip(paramTypes).zipWithIndex.map { case ((param, paramType), i) =>
        val field = definition_.field(param.name)
        val paramRef = new RefLocal(new ClosureLocalBinding(0, i + 2, paramType, false))
        new ExpressionActionStatement(new SetField(new This(definition_), field, paramRef)): ActionStatement
      }.toArray
      val block = if (fieldStores.isEmpty) null else new StatementBlock(fieldStores.toIndexedSeq*)
      val ctor = new ConstructorDefinition(node.location, ctorModifier, definition_, ctorArgs, block, superInit)
      definition_.add(ctor)
    }

    // User-defined members (access sections after the constant list)
    node.sections.foreach(processAccessSection)
  }

  private def processExtensionDeclaration(node: AST.ExtensionDeclaration): Unit = typing.kernelNodeOf[ClassDefinition](node).foreach { definition =>
    // The container class was registered in HeaderPass
    unitContext.currentDefinition = definition
    find(definition.name).foreach(unitContext.currentMapper = _)

    // Resolve the receiver type (the type being extended). An extension on a
    // generic type applies across all instantiations under erasure, so the
    // receiver is a raw-exempt position (like `is`/`as`); use the lenient
    // resolver rather than the declared (raw-banning) one. `mapFromExtensionReceiver`
    // (rather than plain `mapFrom`) adds a dedicated hint for `extension List[T] { ... }`,
    // where `T` is meant as a fresh type parameter -- `extension` has no such syntax.
    // The block's own type parameters (`extension[K, V] Map[K, V]`) are in scope for the
    // receiver type and for every method. Each method carries them in front of its own, so
    // the receiver is argument 0 of a generic static method and a call infers them from it.
    val blockTypeParams = declaredTypeParams_.getOrElseUpdate(node, createTypeParams(node.typeParameters))
    openTypeParams(typeParams_ ++ blockTypeParams) {
    typing.mapFromExtensionReceiver(node.receiverType).foreach { receiverType =>
      // Get the FQCN for the receiver type (for extension method lookup).
      // Primitive receivers are registered under their boxed class name because
      // method-call targets are boxed before extension resolution.
      val receiverFqcn = receiverType match {
        case ct: ClassType => ct.name
        case _: ArrayType => Typing.ArrayExtensionReceiver  // looked up by array receivers
        case bt: BasicType if bt != BasicType.VOID => Boxing.boxedType(typing.table_, bt).name
        case _ => receiverType.toString
      }

      // The same type spelled two ways (`List` and `java.util.List`) is one receiver: the
      // second block is a duplicate even though its written form differs (#2294).
      if (!typing.claimExtensionReceiver(receiverType.toString, definition))
        typing.report(SemanticError.DUPLICATE_EXTENSION_BLOCK, node, TypeCheckingHelpers.writtenForm(node.receiverType.desc))
      else
      // Process each method in the extension
      for (method <- node.methods) {
        processExtensionMethodDeclaration(method, receiverType, receiverFqcn, blockTypeParams)
      }

      // Add default constructor to container class
      definition.addDefaultConstructor
    }
    }
  }

  private def processExtensionMethodDeclaration(
    node: AST.MethodDeclaration,
    receiverType: Type,
    receiverFqcn: String,
    blockTypeParams: Seq[TypeParam]
  ): Unit = {
    val methodTypeParams = blockTypeParams ++ createTypeParams(node.typeParameters)
    declaredTypeParams_(node) = methodTypeParams

    openTypeParams(typeParams_ ++ methodTypeParams) {
      val argsOption = typesOf(node.args)
      val returnTypeOption =
        if (node.returnType == null) {
          report(SemanticError.RETURN_TYPE_REQUIRED, node, s"extension ${receiverFqcn}.${node.name}")
          None
        } else mapFrom(node.returnType)

      for (args <- argsOption; returnType <- returnTypeOption) {
        // Extension methods are always public and static in the container class
        val modifier = Modifier.PUBLIC | Modifier.STATIC
        val throwsTypes = node.throwsTypes.flatMap(t => mapFrom(t).collect { case ct: ClassType => ct }).toArray
        val hasVararg = node.args.lastOption.exists(_.isVararg)

        // Create ExtensionMethodDefinition
        val extensionMethod = new ExtensionMethodDefinition(
          node.location,
          modifier,
          receiverType,
          definition_,  // container class
          node.name,
          args.toArray,
          returnType,
          null,  // block will be set in BodyPass
          methodTypeParams.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray
        )
        put(node, extensionMethod)

        // Register the extension method for lookup during method resolution
        registerExtensionMethod(receiverFqcn, extensionMethod)

        // Also create a static method in the container class
        // The static method has an extra first parameter for the receiver
        val staticArgs = Array(receiverType) ++ args.toArray
        val staticMethod = new MethodDefinition(
          node.location,
          modifier,
          definition_,
          node.name,
          staticArgs,
          returnType,
          null,
          methodTypeParams.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray,
          throwsTypes,
          hasVararg
        )
        definition_.add(staticMethod)
      }
    }
  }

  private def processAccessSection(section: AST.AccessSection): Unit = {
    unitContext.currentAccess = section.modifiers
    section.members.foreach {
      case node: AST.FieldDeclaration => processFieldDeclaration(node)
      case node: AST.MethodDeclaration => processMethodDeclaration(node)
      case node: AST.ConstructorDeclaration => processConstructorDeclaration(node)
      case node: AST.DelegatedFieldDeclaration => processDelegatedFieldDeclaration(node)
    }
  }

  private def processGlobalVariableDeclaration(node: AST.GlobalVariableDeclaration): Unit = mapFrom(node.typeRef).foreach { typeRef =>
    // Strip M_FINAL: the initializer runs in `start` (a regular method), and JVM
    // forbids writing a static-final field from anywhere other than <clinit>.
    // Onion's own type-checker still enforces val immutability at the language level.
    val modifier = (node.modifiers | AST.M_PUBLIC) & ~AST.M_FINAL
    loadTopClass match {
      case classType: ClassDefinition =>
        val field = new FieldDefinition(node.location, modifier, classType, node.name, typeRef)
        field.readOnly = AST.hasModifier(node.modifiers, AST.M_FINAL)
        put(node, field)
        classType.add(field)
      case _ =>
        // The top-level class was resolved to something other than a source
        // class definition (e.g., a classpath collision); skip rather than crash.
        ()
    }
  }

  private def processFunctionDeclaration(node: AST.FunctionDeclaration): Unit = {
    val functionTypeParams = createTypeParams(node.typeParameters)
    declaredTypeParams_(node) = functionTypeParams
    openTypeParams(emptyTypeParams ++ functionTypeParams) {
      val argsOption = typesOf(node.args)
      val returnTypeOption =
        if (node.returnType == null) {
          // A `tool` declaration's return type is genuinely optional, both in the
          // grammar (`tool_decl`'s `[":" ty=return_type()]`) and in the documented
          // syntax (`tool name(args) [: T] ...`); an omitted one defaults to void,
          // same as writing `: void` explicitly. Every other top-level function still
          // requires an explicit return type.
          if (node.annotations.exists(_.name == "onion.tool")) Some(BasicType.VOID)
          else {
            report(SemanticError.RETURN_TYPE_REQUIRED, node, node.name)
            None
          }
        } else mapFrom(node.returnType)
      for (args <- argsOption; returnType <- returnTypeOption) {
        loadTopClass match {
          case classType: ClassDefinition =>
            // final: top-level functions are never overridden, and marking them so
            // lets tail-call optimization rewrite direct self-recursion into a loop.
            val modifier = node.modifiers | AST.M_PUBLIC | AST.M_FINAL | AST.M_STATIC
            val throwsTypes = node.throwsTypes.flatMap(t => mapFrom(t).collect { case ct: ClassType => ct }).toArray
            val hasVararg = node.args.lastOption.exists(_.isVararg)
            val annotations = node.annotations.map(_.name).toSet
            val typeParams = functionTypeParams.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray
            val method = new MethodDefinition(node.location, modifier, classType, node.name, args.toArray, returnType, null, typeParams, throwsTypes, hasVararg, annotations)
            put(node, method)
            classType.add(method)
          case _ =>
            // Top-level class not available as a source definition; skip.
            ()
        }
      }
    }
  }

  /**
   * A member's modifiers with the access of the section it is written in. An `internal`
   * member takes no section access: it is visible in its module only, whatever the section,
   * and is package-private on the JVM. An interface's members stay public.
   */
  private def withSectionAccess(declared: Int): Int =
    if ((declared & AST.M_INTERNAL) != 0 && !definition_.isInterface) declared else declared | access_

  private def processFieldDeclaration(node: AST.FieldDeclaration): Unit = mapFrom(node.typeRef).foreach { typeRef =>
    val modifier = withSectionAccess(node.modifiers)
    val field = new FieldDefinition(node.location, modifier, definition_, node.name, typeRef)
    put(node, field)
    definition_.add(field)
  }

  /**
   * Registers a method's signature on the current definition. With `signatureOnly`, the
   * method is added without binding it to its AST node, so later passes never type or
   * check its body; used for a record's synthesized methods once their derivation has
   * already been rejected with an error.
   */
  private def processMethodDeclaration(node: AST.MethodDeclaration, signatureOnly: Boolean = false): Unit = {
    val methodTypeParams = createTypeParams(node.typeParameters)
    declaredTypeParams_(node) = methodTypeParams
    openTypeParams(typeParams_ ++ methodTypeParams) {
      val argsOption = typesOf(node.args)
      val returnTypeOption =
        if (node.returnType == null) {
          report(SemanticError.RETURN_TYPE_REQUIRED, node, s"${definition_.name}.${node.name}")
          None
        } else mapFrom(node.returnType)
      for (args <- argsOption; returnType <- returnTypeOption) {
        var modifier = withSectionAccess(node.modifiers)
        if (node.block == null) {
          // A static method can never be abstract (the JVM rejects a method
          // carrying both ACC_STATIC and ACC_ABSTRACT); OR-ing in M_ABSTRACT
          // here regardless of staticness used to produce exactly that illegal
          // combination, which only surfaced later as a raw ClassFormatError
          // when something loaded the class (e.g. LawCheckPhase).
          if ((node.modifiers & AST.M_STATIC) != 0) {
            report(SemanticError.STATIC_METHOD_WITHOUT_BODY, node, node.name)
          } else if ((modifier & AST.M_PRIVATE) != 0) {
            // ACC_PRIVATE|ACC_ABSTRACT is likewise a ClassFormatError at load time.
            report(SemanticError.PRIVATE_ABSTRACT_METHOD, node, node.name)
          } else {
            modifier |= AST.M_ABSTRACT
          }
        }
        val throwsTypes = node.throwsTypes.flatMap(t => mapFrom(t).collect { case ct: ClassType => ct }).toArray
        val hasVararg = node.args.lastOption.exists(_.isVararg)
        val annotations = node.annotations.map(_.name).toSet
        val method = new MethodDefinition(
          node.location,
          modifier,
          definition_,
          node.name,
          args.toArray,
          returnType,
          null,
          methodTypeParams.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray,
          throwsTypes,
          hasVararg,
          annotations
        )
        if (!signatureOnly) put(node, method)
        definition_.add(method)
      }
    }
  }

  private def processInterfaceMethodDeclaration(node: AST.MethodDeclaration): Unit = {
    val methodTypeParams = createTypeParams(node.typeParameters)
    declaredTypeParams_(node) = methodTypeParams
    openTypeParams(typeParams_ ++ methodTypeParams) {
      val argsOption = typesOf(node.args)
      val returnTypeOption =
        if (node.returnType == null) {
          report(SemanticError.RETURN_TYPE_REQUIRED, node, s"${definition_.name}.${node.name}")
          None
        } else mapFrom(node.returnType)
      for (args <- argsOption; returnType <- returnTypeOption) {
        // A body makes this a default (non-abstract) method.  Preserve the
        // static modifier when present: ADT case-enum static factory methods
        // (e.g. `static def fromScore(...)`) arrive here via desugarAdtEnum
        // and must retain M_STATIC so collectMethodsMatching(isStaticMethod)
        // can find them for a `Grade::fromScore(x)` call site.
        val isStatic = (node.modifiers & AST.M_STATIC) != 0
        val modifier =
          if (isStatic) AST.M_PUBLIC | AST.M_STATIC
          else if (node.block == null) AST.M_PUBLIC | AST.M_ABSTRACT
          else AST.M_PUBLIC
        val throwsTypes = node.throwsTypes.flatMap(t => mapFrom(t).collect { case ct: ClassType => ct }).toArray
        val hasVararg = node.args.lastOption.exists(_.isVararg)
        val method = new MethodDefinition(
          node.location,
          modifier,
          definition_,
          node.name,
          args.toArray,
          returnType,
          null,
          methodTypeParams.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray,
          throwsTypes,
          hasVararg
        )
        put(node, method)
        definition_.add(method)
      }
    }
  }

  private def processConstructorDeclaration(node: AST.ConstructorDeclaration): Unit = {
    constructorCount += 1
    val argsOption = typesOf(node.args)
    for (args <- argsOption) {
      val modifier = withSectionAccess(node.modifiers)
      val constructor = new ConstructorDefinition(node.location, modifier, definition_, args.toArray, null, null)
      constructor.vararg = node.args.lastOption.exists(_.isVararg)
      // The parameter names are known now, so a named call or delegation typed before this
      // constructor's body (`: this(z = 1)` above the primary, `extends A(a = x)` above `A`)
      // binds them. The body pass replaces this with the typed defaults.
      constructor.setArgumentsWithDefaults(node.args.zip(args).map { (arg, tp) =>
        TypedAST.MethodArgument(arg.name, tp, None)
      }.toArray)
      put(node, constructor)
      definition_.add(constructor)
    }
  }

  private def processDelegatedFieldDeclaration(node: AST.DelegatedFieldDeclaration): Unit = mapFrom(node.typeRef).foreach { typeRef =>
    typeRef match {
      case objectType: ObjectType if objectType.isInterface =>
        val modifier = node.modifiers | access_ | AST.M_FORWARDED
        val field = new FieldDefinition(node.location, modifier, definition_, node.name, typeRef)
        put(node, field)
        definition_.add(field)
      case _ =>
        report(SemanticError.INTERFACE_REQUIRED, node, typeRef)
    }
  }

  private def cyclic(start: ClassDefinition): Boolean = {
    // `A[T]` and `A[U]` are different applied types but the same class, so the
    // walk goes through the raw class: a cycle via a generic supertype is a cycle.
    def loop(node: ClassType, visited: Set[ClassType]): Boolean = node != null && {
      val raw = node match {
        case applied: AppliedClassType => applied.raw
        case other => other
      }
      if (visited.contains(raw)) true
      else {
        val next = visited + raw
        loop(raw.superClass, next) || raw.interfaces.exists(loop(_, next))
      }
    }

    loop(start, Set.empty)
  }

  /**
   * The sealed class a supertype reference names, if any. A generic supertype
   * is an `AppliedClassType` (`Opt[T]`) whose sealedness lives on the raw
   * class, so it has to be unwrapped before the check.
   */
  private def sealedOwnerOf(parent: ClassType): Option[ClassDefinition] = {
    val raw = parent match {
      case applied: AppliedClassType => applied.raw
      case other => other
    }
    raw match {
      case parentDef: ClassDefinition if parentDef.isSealed => Some(parentDef)
      case _ => None
    }
  }

  private def validateSuperType(node: AST.TypeNode, mustBeInterface: Boolean, mapper: NameResolver): ClassType = {
    if (node == null) {
      return if (mustBeInterface) null else table_.rootClass
    }
    val typeRef = mapFrom(node, mapper) match {
      case Some(ct: ClassType) => ct
      case Some(mapped) =>
        report(SemanticError.INCOMPATIBLE_TYPE, node, table_.rootClass, mapped)
        return if (mustBeInterface) null else table_.rootClass
      case None =>
        return if (mustBeInterface) null else table_.rootClass
    }
    val isInterface = typeRef.isInterface
    if (((!isInterface) && mustBeInterface) || (isInterface && (!mustBeInterface))) {
      val location =
        typeRef match
          case cd: ClassDefinition => cd.location
          case _ => null
      report(SemanticError.ILLEGAL_INHERITANCE, location, typeRef.name, "kindMismatch")
    }
    // A final superclass used to escape typing entirely and blow up only when the
    // generated class was loaded (JVM IncompatibleClassChangeError at the law-check
    // step — an uncaught crash, found by the 0.10.1 E-code sweep). Report it where
    // the user can see it, on the supertype reference itself.
    if (!mustBeInterface && !isInterface && Modifier.isFinal(typeRef.modifier)) {
      report(SemanticError.ILLEGAL_INHERITANCE, node, typeRef.name, "finalSuper")
    }
    typeRef
  }

  private def constructTypeHierarchy(start: ClassType, visit: MutableSet[ClassType]): Unit = {
    // `I[String]` and `I[List[String]]` are different applied types of one class. Walk the
    // raw class, or `interface I[T] conforms I[List[T]]` never reaches a visited node.
    val node = start match {
      case applied: AppliedClassType => applied.raw
      case other => other
    }
    if (node == null || visit.contains(node)) return
    visit += node
    node match {
      case node: ClassDefinition =>
        if (node.isResolutionComplete) return
        val interfaces = Buffer[ClassType]()
        // The node's own type parameters must be in scope while resolving its
        // supertypes so that 'class Sub[T] : Super[T]' can mention T.
        def ownTypeParams(astNode: AST.Node, params: List[AST.TypeParameter]): Seq[TypeParam] =
          declaredTypeParams_.getOrElse(astNode, createTypeParams(params))
        // Defer generic type-argument bound checks over the supertype references
        // until AFTER this node's own supertype chain is set (setSuperClass /
        // setInterfaces below). A self/forward F-bound like `class Sub : Base[Sub]`
        // (Base[T extends Base[T]]) can only be validated once `Sub IS-A Base[Sub]`
        // is established; the deferred checks flush at the end of this block, when
        // it is. Non-self bound violations (`Base[String]`) still fail on flush.
        val superClass = typing.withDeferredBoundChecks {
        val resolvedSuperClass = (find(node.name), lookupAST(node)) match {
          case (Some(resolver), Some(ast: AST.InterfaceDeclaration)) =>
            openTypeParams(typing.emptyTypeParams ++ ownTypeParams(ast, ast.typeParameters)) {
              for (typeSpec <- ast.superInterfaces) {
                val superType = validateSuperType(typeSpec, mustBeInterface = true, resolver)
                if (superType != null) interfaces += superType
              }
            }
            rootClass
          case (Some(resolver), Some(ast: AST.ClassDeclaration)) =>
            openTypeParams(typing.emptyTypeParams ++ ownTypeParams(ast, ast.typeParameters)) {
              val superClass0 = validateSuperType(ast.superClass, mustBeInterface = false, resolver)
              for (typeSpec <- ast.superInterfaces) {
                val superType = validateSuperType(typeSpec, mustBeInterface = true, resolver)
                if (superType != null) interfaces += superType
              }
              superClass0
            }
          case _ => rootClass
        }

        constructTypeHierarchy(resolvedSuperClass, visit)
        interfaces.foreach(constructTypeHierarchy(_, visit))
        node.setSuperClass(resolvedSuperClass)
        node.setInterfaces(interfaces.toArray)
        // Bound checks flush here (block exit) — the chain above is now in place.
        resolvedSuperClass
        }
        // Register this class/interface as a subtype of any sealed parent so the
        // `select` exhaustiveness check sees it. (Record subtypes are registered
        // separately in processRecordDeclaration.)
        def registerSealedParent(parent: ClassType): Unit =
          sealedOwnerOf(parent).foreach(_.addSealedSubtype(node))
        registerSealedParent(superClass)
        interfaces.foreach(registerSealedParent)
        node.setResolutionComplete(true)
      case _ =>
        constructTypeHierarchy(node.superClass, visit)
        node.interfaces.foreach(constructTypeHierarchy(_, visit))
    }
  }

  private def processTypeAliasDeclaration(node: AST.TypeAliasDeclaration): Unit = {
    val moduleName = if (unit.module != null) unit.module.name else null
    val fqcn = createFQCN(moduleName, node.name)

    typeAliases_.get(fqcn).foreach { entry =>
      // Create type parameters for generic aliases
      val aliasTypeParams = createTypeParams(node.typeParameters)

      // Update entry with resolved type parameters
      typeAliases_(fqcn) = entry.copy(typeParameters = aliasTypeParams)

      // Validate target type can be resolved
      openTypeParams(emptyTypeParams ++ aliasTypeParams) {
        val mapper = new NameResolver(NameResolutionContext.fromTyping(typing, entry.imports))
        val targetType = mapper.map(node.targetType.desc)
        if (targetType == null) {
          report(SemanticError.CLASS_NOT_FOUND, node.targetType, node.targetType.desc.toString, mapper.getCandidateClassNames)
        }
      }
    }
  }
}
