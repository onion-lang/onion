package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.{NameResolutionContext, TypingUnitContext}

import scala.jdk.CollectionConverters.*

/**
 * The outline pass as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionOutlinePass.on`). [[TypingOutlinePass]]
 * delegates here and keeps its Scala bodies as the stand-in (`-Donion.outlinepass=scala`);
 * each method is documented there.
 */
trait OutlinePass {
  def registerTypeParameterPlaceholders(host: OutlinePassHost): Unit
  def registerTypeParameters(host: OutlinePassHost): Unit
  def run(host: OutlinePassHost): Unit
}

object OutlinePass {
  private val chosen: OutlinePass =
    if (System.getProperty("onion.outlinepass", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionOutlinePass").getConstructor().newInstance().asInstanceOf[OutlinePass]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.outlinepass=scala` and inside [[StandIns.run]]. */
  def inOnion: OutlinePass = if (chosen == null || StandIns.forced) null else chosen
}

/**
 * What the outline pass written in Onion asks of the typing in progress. A list of type
 * parameters (`TypeParams`) is opaque to the Onion code: it only passes one back here.
 */
final class OutlinePassHost(typing: Typing, unitContext: TypingUnitContext) {
  type TypeParams = Seq[TypeParam]

  def unit: AST.CompilationUnit = unitContext.unit
  def toplevels: Array[AST.Toplevel] = unitContext.unit.toplevels.toArray
  def table: ClassTable = typing.table_
  def rootClass: ClassType = typing.rootClass
  def stringType: ClassType = typing.loadRequired("java.lang.String")
  def enumType: ClassType = typing.loadRequired("java.lang.Enum")
  def arrayOf(tp: Type): Type = typing.table_.loadArray(tp, 1)
  def topClass: ClassType = typing.loadTopClass.orNull
  /** A name declared in this unit, qualified by its module. */
  def fqcn(name: String): String =
    typing.createFQCN(if (unit.module != null) unit.module.name else null, name)

  /** The typed node of a declaration; null when it has none. */
  def kernelOf(node: AST.Node): Node = typing.lookupKernelNode(node).orNull
  /** The declaration of a typed node; null when it has none. */
  def astOf(node: Node): AST.Node = typing.lookupAST(node).orNull
  def put(node: AST.Node, kernel: Node): Unit = typing.put(node, kernel)

  def useTopClassMapper(): Unit = typing.findTopClassMapper.foreach(unitContext.currentMapper = _)
  /** Makes `definition` the class being outlined, with its own name resolver. */
  def enter(definition: ClassDefinition): Unit = {
    unitContext.currentDefinition = definition
    typing.find(definition.name).foreach(unitContext.currentMapper = _)
  }
  def useMapperOf(name: String): Unit = typing.find(name).foreach(unitContext.currentMapper = _)
  def currentDefinition: ClassDefinition = unitContext.currentDefinition
  def currentMapper: NameResolver = unitContext.currentMapper
  /** The name resolver of class `name`; null when it has none. */
  def resolverOf(name: String): NameResolver = typing.find(name).orNull
  def currentAccess: Int = unitContext.currentAccess
  def setCurrentAccess(access: Int): Unit = unitContext.currentAccess = access

  // ----- type parameters -----
  def createTypeParams(nodes: List[AST.TypeParameter]): TypeParams = typing.createTypeParams(nodes)
  /** The type parameters already registered for `node`, else new ones from `nodes`. */
  def declaredOr(node: AST.Node, nodes: List[AST.TypeParameter]): TypeParams =
    typing.declaredTypeParams_.getOrElse(node, typing.createTypeParams(nodes))
  /** As above, and registered when new. */
  def declaredOrUpdate(node: AST.Node, nodes: List[AST.TypeParameter]): TypeParams =
    typing.declaredTypeParams_.getOrElseUpdate(node, typing.createTypeParams(nodes))
  def setDeclared(node: AST.Node, params: TypeParams): Unit = typing.declaredTypeParams_(node) = params
  def concat(first: AnyRef, second: TypeParams): TypeParams = first.asInstanceOf[TypeParams] ++ second
  val noAnnotations: Set[String] = Set.empty
  def reportNowhere(error: SemanticError, items: Array[AnyRef]): Unit = typing.report(error, null: Location, items*)
  def typeParameters(params: TypeParams): Array[TypedAST.TypeParameter] =
    params.map(p => TypedAST.TypeParameter(p.name, Some(p.upperBound), p.variableType.nullability, p.constraints)).toArray
  /** Gives a declared type its own type parameters and type variables. */
  def setOwnTypeParameters(definition: ClassDefinition, params: TypeParams): Unit = {
    definition.setTypeParameters(typeParameters(params))
    definition.ownTypeVariables = params.map(_.variableType).toArray
  }
  /** Phase A: as many type parameters as `nodes`, each bounded by Object, before any bound is resolved. */
  def setPlaceholderTypeParameters(definition: ClassDefinition, nodes: List[AST.TypeParameter]): Unit =
    if (nodes.nonEmpty) definition.setTypeParameters(nodes.map(tp => TypedAST.TypeParameter(tp.name, Some(typing.rootClass))).toArray)
  /** Runs `body` with `params` in scope, over none (`fresh`) or over those in scope now. */
  def withTypeParams(params: TypeParams, fresh: Boolean, body: Runnable): Unit =
    typing.openTypeParams((if (fresh) typing.emptyTypeParams else unitContext.currentTypeParams) ++ params)(body.run())

  // ----- types -----
  /** The parameter types; null when one does not resolve (reported). */
  def typesOf(args: List[AST.Argument]): Array[Type] = typing.typesOf(args).map(_.toArray).orNull
  /** A declared type (raw generics refused); null when it does not resolve (reported). */
  def mapFrom(node: AST.TypeNode): Type = typing.mapFromDeclared(node).orNull
  def mapFrom(node: AST.TypeNode, mapper: NameResolver): Type = typing.mapFromDeclared(node, mapper).orNull
  /** The written type `String`, as this file resolves it; null when it does not. */
  def plainString(at: AST.TypeNode): Type =
    typing.mapFromDeclared(AST.TypeNode(at.location, AST.ReferenceType("String", false), at.isRelaxed)).orNull
  def receiverType(node: AST.ExtensionDeclaration): Type = typing.mapFromExtensionReceiver(node.receiverType).orNull
  def throwsTypes(nodes: List[AST.TypeNode]): Array[ClassType] =
    nodes.flatMap(t => typing.mapFromDeclared(t).collect { case ct: ClassType => ct }).toArray
  /** The erased descriptors of a method's parameter types, reporting nothing; null when one does not resolve. */
  def erasedParameterDescriptors(m: AST.MethodDeclaration): Array[String] =
    typing.withSuppressedReporting {
      typing.openTypeParams(unitContext.currentTypeParams ++ typing.createTypeParams(m.typeParameters)) { typing.typesOf(m.args) }
    }.map(_.map(t => onion.compiler.generics.Erasure.asmType(t).getDescriptor).toArray).orNull
  /** Runs `body` with generic bound checks over supertype references held until it returns (#2967). */
  def withDeferredBoundChecks(body: java.util.function.Supplier[ClassType]): ClassType = typing.withDeferredBoundChecks(body.get())
  def displayName(tp: Type): String = tp.displayName
  def nameOf(tp: Type): String = tp.name
  def interfacesOf(tp: ClassType): Array[ClassType] = tp.interfaces.toArray
  def methodsOf(tp: ClassType, name: String): Array[Method] = tp.methods(name)
  def isObjectType(tp: Type): Boolean = tp.isInstanceOf[ObjectType]
  /** The class an extension receiver is registered under: a primitive's box, `<array>` for an array. */
  def receiverName(receiverType: Type): String = receiverType match {
    case ct: ClassType => ct.name
    case _: ArrayType => Typing.ArrayExtensionReceiver
    case bt: BasicType if bt != BasicType.VOID => Boxing.boxedType(typing.table_, bt).name
    case _ => receiverType.toString
  }
  def claimExtensionReceiver(receiver: String, container: ClassDefinition): Boolean = typing.claimExtensionReceiver(receiver, container)
  def registerExtensionMethod(receiver: String, method: ExtensionMethodDefinition): Unit = typing.registerExtensionMethod(receiver, method)
  def addCyclic(definition: ClassDefinition): Unit = typing.cyclicDefinitions += definition
  def writtenForm(desc: AST.TypeDescriptor): String = TypeCheckingHelpers.writtenForm(desc)

  // ----- typed nodes -----
  def annotationNames(nodes: List[AST.Annotation]): Set[String] = nodes.map(_.name).toSet
  def isTool(node: AST.FunctionDeclaration): Boolean = node.annotations.exists(_.name == "onion.tool")
  def newMethod(location: Location, modifiers: Int, owner: ClassType, name: String, args: Array[Type], ret: Type,
    typeParams: Array[TypedAST.TypeParameter], throwsTypes: Array[ClassType], vararg: Boolean, annotations: Set[String]): MethodDefinition =
    new MethodDefinition(location, modifiers, owner, name, args, ret, null, typeParams, throwsTypes, vararg, annotations)
  def newMethod(location: Location, modifiers: Int, owner: ClassType, name: String, args: Array[Type], ret: Type): MethodDefinition =
    new MethodDefinition(location, modifiers, owner, name, args, ret, null)
  def newExtensionMethod(location: Location, modifiers: Int, receiverType: Type, container: ClassType, name: String,
    args: Array[Type], ret: Type, typeParams: Array[TypedAST.TypeParameter]): ExtensionMethodDefinition =
    new ExtensionMethodDefinition(location, modifiers, receiverType, container, name, args, ret, null, typeParams)
  def newField(location: Location, modifiers: Int, owner: ClassType, name: String, tp: Type): FieldDefinition =
    new FieldDefinition(location, modifiers, owner, name, tp)
  def setReadOnly(field: FieldDefinition): Unit = field.readOnly = true
  def newConstructor(location: Location, modifiers: Int, owner: ClassType, args: Array[Type], block: StatementBlock, superInit: TypedAST.Super): ConstructorDefinition =
    new ConstructorDefinition(location, modifiers, owner, args, block, superInit)
  def setVararg(ctor: ConstructorDefinition): Unit = ctor.vararg = true
  /** The parameter names, known before the defaults are typed. */
  def nameArguments(ctor: ConstructorDefinition, args: List[AST.Argument], types: Array[Type]): Unit =
    ctor.setArgumentsWithDefaults(args.zip(types).map((arg, tp) => TypedAST.MethodArgument(arg.name, tp, None)).toArray)
  def binding(index: Int, tp: Type): ClosureLocalBinding = new ClosureLocalBinding(0, index, tp, false)
  def newSuper(superClass: ClassType, args: Array[Type], terms: Array[Term]): TypedAST.Super = new TypedAST.Super(superClass, args, terms)
  def block(statements: Array[ActionStatement]): StatementBlock = new StatementBlock(statements.toIndexedSeq*)
  def setRecordComponents(definition: ClassDefinition, names: Array[String], types: Array[Type]): Unit =
    definition.setRecordComponents(names.zip(types))
  def setClashedGeneratedMethodNames(definition: ClassDefinition, names: java.util.Collection[String]): Unit =
    definition.clashedGeneratedMethodNames = names.asScala.toSet

  // ----- records -----
  def isDerivable(tp: Type): Boolean = ScalarConversions.isDerivable(tp)
  def isDerivableOrNullable(tp: Type): Boolean = ScalarConversions.isDerivableOrNullable(tp)
  def scalarNames: String = ScalarConversions.supportedNames
  def jsonSupportedDescription: String = JsonShapeComponents.supportedDescription
  def isSupportedDerive(marker: String): Boolean = DeriveMarkers.isSupported(marker)
  def deriveNames: String = DeriveMarkers.supportedNames
  def isSupportedShapeFormat(format: String): Boolean = ShapeFormats.isSupported(format)
  def shapeFormatNames: String = ShapeFormats.supportedNames
  def isJsonFormat(format: String): Boolean = JsonShapeComponents.isJsonFormat(format)
  def hiddenShapeMethod: String = JsonShapeComponents.HiddenShapeMethod
  def hasJsonClause(declaration: AST.RecordDeclaration): Boolean = JsonShapeComponents.firstJsonClause(declaration).isDefined
  /** What a json shape reads a component as, from its resolved type; null when it cannot read it. */
  def jsonTagOfType(tp: Type, isJsonRecord: java.util.function.Predicate[ClassType]): String =
    JsonShapeComponents.tagOfType(tp, ct => isJsonRecord.test(ct)).orNull
  /** What a json shape reads a component as, from the written type; null when it cannot read it. */
  def jsonTagOfAst(node: AST.TypeNode): String = JsonShapeComponents.tagOfAst(node).orNull
  /** The type Rewriting synthesized component `i` from; the written one when it recorded none. */
  def synthesisArgType(node: AST.RecordDeclaration, i: Int, arg: AST.Argument): AST.TypeNode =
    node.synthesisArgTypes.lift(i).getOrElse(arg.typeRef)
  def generatedClashesComponent(componentType: Type): AnyRef = SemanticErrorReporter.GeneratedMethodClashesComponent(componentType)
  /** `static def name(): onion.Shape[R]`, the signature Rewriting gives a shape accessor; only ever registered signature-only. */
  def shapeAccessorSignature(node: AST.RecordDeclaration, sc: AST.ShapeClause): AST.MethodDeclaration = {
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

  // ----- type aliases -----
  /** The alias registered under `fqcn`; null when none is. */
  def typeAlias(fqcn: String): TypeAliasEntry = typing.typeAliases_.get(fqcn).orNull
  def setAliasTypeParams(entry: TypeAliasEntry, params: TypeParams): Unit =
    typing.typeAliases_(entry.fqcn) = entry.copy(typeParameters = params)
  /** E0003 when an alias's target names no class, with the alias file's imports. */
  def checkAliasTarget(node: AST.TypeAliasDeclaration, entry: TypeAliasEntry): Unit = {
    val mapper = new NameResolver(NameResolutionContext.fromTyping(typing, entry.imports))
    if (mapper.map(node.targetType.desc) == null)
      typing.report(SemanticError.CLASS_NOT_FOUND, node.targetType, node.targetType.desc.toString, mapper.getCandidateClassNames)
  }

  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = typing.report(error, node, items*)
  def report(error: SemanticError, location: Location, items: Array[AnyRef]): Unit = typing.report(error, location, items*)

  def CYCLIC_INHERITANCE: SemanticError = SemanticError.CYCLIC_INHERITANCE
  def RECORD_FROM_COMPONENT_UNSUPPORTED: SemanticError = SemanticError.RECORD_FROM_COMPONENT_UNSUPPORTED
  def RECORD_DERIVE_COMPONENT_UNSUPPORTED: SemanticError = SemanticError.RECORD_DERIVE_COMPONENT_UNSUPPORTED
  def RECORD_DERIVE_UNKNOWN_MARKER: SemanticError = SemanticError.RECORD_DERIVE_UNKNOWN_MARKER
  def DUPLICATE_GENERATED_METHOD: SemanticError = SemanticError.DUPLICATE_GENERATED_METHOD
  def REGEX_GROUP_MISMATCH: SemanticError = SemanticError.REGEX_GROUP_MISMATCH
  def REGEX_PATTERN_INVALID: SemanticError = SemanticError.REGEX_PATTERN_INVALID
  def SHAPE_FORMAT_UNKNOWN: SemanticError = SemanticError.SHAPE_FORMAT_UNKNOWN
  def DUPLICATE_EXTENSION_BLOCK: SemanticError = SemanticError.DUPLICATE_EXTENSION_BLOCK
  def RETURN_TYPE_REQUIRED: SemanticError = SemanticError.RETURN_TYPE_REQUIRED
  def STATIC_METHOD_WITHOUT_BODY: SemanticError = SemanticError.STATIC_METHOD_WITHOUT_BODY
  def PRIVATE_ABSTRACT_METHOD: SemanticError = SemanticError.PRIVATE_ABSTRACT_METHOD
  def INTERFACE_REQUIRED: SemanticError = SemanticError.INTERFACE_REQUIRED
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def ILLEGAL_INHERITANCE: SemanticError = SemanticError.ILLEGAL_INHERITANCE
}
