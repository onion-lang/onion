package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing
import scala.util.boundary
import scala.jdk.CollectionConverters.*
import scala.util.boundary.break

private[compiler] final class ExtensionMethodFallbackSupport(
  typing: Typing,
  calls: MethodCallTyping
) {
  private val overloadSupport = new CallOverloadSupport(typing, calls)
  private val mentionedNames = new MentionedNames
  /** `OnionExtensionCandidates.on`, which chooses the candidates. */
  private lazy val inOnion: ExtensionCandidates =
    ExtensionCandidates.create(new ExtensionHost(typing, calls, (t, n, w) => collectExtensionMethods(t, n, w)))

  /** `OnionExtensionCalls.on`, which types the calls. */
  private lazy val callsInOnion: ExtensionCalls =
    ExtensionCalls.create(new ExtensionCallHost(typing, calls,
      new ExtensionHost(typing, calls, (t, n, w) => collectExtensionMethods(t, n, w))), inOnion)
  private def twice(r: Array[Term]): Option[Option[Term]] = if (r == null) None else Some(Option(r(0)))

  def hasErasureTwinExtension(targetType: ObjectType, name: String, target: Term = null): Boolean =
    callsInOnion.hasErasureTwinExtension(targetType, name, target)

  def tryUserExtensionWithTypedArguments(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                                         context: LocalContext, expected: Type): Option[Option[Term]] =
    twice(callsInOnion.tryUserExtensionWithTypedArguments(node, target, targetType, params, context, expected))

  def isAmbiguousExtensionCall(targetType: ObjectType, name: String, params: Array[Term], target: Term = null): Boolean =
    callsInOnion.isAmbiguousExtensionCall(targetType, name, params, target)

  def tryExtensionMethodCall(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                             context: LocalContext, expected: Type, reportIfNotFound: Boolean = true): Option[Term] =
    Option(callsInOnion.tryExtensionMethodCall(node, target, targetType, params, context, expected, reportIfNotFound))

  private def namedArgsExtensionCall(node: AST.Node, name: String, nodeArgs: List[AST.Expression], typeArgs: List[AST.TypeNode],
                                     target: Term, targetType: ObjectType, context: LocalContext, expected: Type, safe: Boolean): Option[Option[Term]] =
    twice(callsInOnion.namedArgsExtensionCall(node, name, nodeArgs, typeArgs, target, targetType, context, expected, safe))

  def tryExtensionOperatorMethod(node: AST.Node, name: String, target: Term, targetType: ObjectType, param: Term, expected: Type): Option[Term] =
    Option(callsInOnion.tryExtensionOperatorMethod(node, name, target, targetType, param, expected))

  def tryExtensionMethodCallForSafeNav(node: AST.SafeMethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                                       context: LocalContext, expected: Type): Option[Term] =
    Option(callsInOnion.tryExtensionMethodCallForSafeNav(node, target, targetType, params, context, expected))

  def tryZeroArgExtensionAccessForSafeNav(node: AST.Node, name: String, target: Term, targetType: ObjectType,
                                          context: LocalContext, expected: Type): Option[Term] =
    Option(callsInOnion.tryZeroArgExtensionAccessForSafeNav(node, name, target, targetType, context, expected))

  def tryZeroArgExtensionAccess(node: AST.Node, name: String, target: Term, targetType: ObjectType,
                                context: LocalContext, expected: Type): Option[Term] =
    Option(callsInOnion.tryZeroArgExtensionAccess(node, name, target, targetType, context, expected))

  def tryExtensionMethodCallBidirectional(node: AST.MethodCall, target: Term, targetType: ObjectType, context: LocalContext,
                                          expected: Type, untypedClosureIndices: Set[Int]): Option[Term] =
    Option(callsInOnion.tryExtensionMethodCallBidirectional(node, target, targetType, context, expected,
      untypedClosureIndices.toArray.sorted))

  private def selectApplicableExtensionMethod(targetType: ObjectType, name: String, params: Array[Term], widen: Boolean): CandidateSelection[ExtensionMethodDefinition] =
    inOnion.choose(targetType, name, params, widen) match {
      case Array() => CandidateSelection.NoMatch
      case Array(m) => CandidateSelection.Selected(m)
      case Array(a, b) => CandidateSelection.Ambiguous(a, b)
      case other => throw new IllegalStateException("an extension selection of " + other.length)
    }
  private def isMoreSpecificReceiver(a: Type, b: Type): Boolean =
    inOnion.isMoreSpecificReceiver(a, b)
  private def backingStaticMethod(extMethod: ExtensionMethodDefinition): Option[Method] =
    Option(inOnion.backingStaticMethod(extMethod))
  private def isExtensionMethodApplicable(extMethod: ExtensionMethodDefinition, params: Array[Term]): Boolean =
    inOnion.isApplicable(extMethod, params)
  private def findStaticMethods(extMethod: ExtensionMethodDefinition, name: String, staticArgs: Array[Term]): Array[Method] =
    inOnion.findStaticMethods(extMethod, name, staticArgs)
  private def isLambdaSlot(param: Type): Boolean =
    inOnion.isLambdaSlot(param)
  private def takesLambdaDirectly(param: Type): Boolean =
    inOnion.takesLambdaDirectly(param)
  private def closestByArity(overloads: Seq[ExtensionMethodDefinition], args: Array[AST.Expression]): ExtensionMethodDefinition =
    inOnion.closestByArity(overloads.toArray, args)
  private def receiverKindMatches(firstParam: Type, receiver: Type): Boolean =
    inOnion.receiverKindMatches(firstParam, receiver)
  private def preludeBySpecificity(candidates: Seq[ExtensionMethodDefinition]): Seq[ExtensionMethodDefinition] =
    inOnion.preludeBySpecificity(candidates.toArray).toSeq
  private def isBoxedPrimitive(target: Term): Boolean =
    inOnion.isBoxedPrimitive(target)
  private def isBuiltinExtension(m: ExtensionMethodDefinition): Boolean =
    inOnion.isBuiltinExtension(m)
  private def dictionaryCount(m: Method): Int =
    inOnion.dictionaryCount(m)
  private def collectExtensionMethodsUncached(targetType: ObjectType, name: String): Seq[ExtensionMethodDefinition] =
    inOnion.collectUncached(targetType, name).toSeq

  /** The overload each lambda call site chose, per receiver, argument and expected types and
   *  what the call sees around it (a captured variable's type can differ between two
   *  overloads an enclosing lambda is tried against). */
  private val decisionsAt =
    new java.util.IdentityHashMap[AST.MethodCall, java.util.HashMap[(Type, List[Type], Type, AnyRef), ExtensionMethodDefinition]]()

  /** The keys under which a lambda call site fitted no overload, or two equally. */
  private val failedAt =
    new java.util.IdentityHashMap[AST.MethodCall, java.util.HashSet[(Type, List[Type], Type, AnyRef)]]()

  private def lambdaCouldRetypeToAnother(
    selected: ExtensionMethodDefinition,
    overloads: Seq[ExtensionMethodDefinition],
    node: AST.MethodCall,
    params: Array[Term]
  ): Boolean = {
    val lambdaIndices = node.args.indices.filter(i => node.args(i).isInstanceOf[AST.ClosureExpression])
    overloads.exists { o =>
      !(o eq selected) && o.arguments.length == params.length && lambdaIndices.exists { i =>
        val p = o.arguments(i)
        val functional = p match {
          case ct: ClassType => ct.name != "java.lang.Object" && isLambdaSlot(ct)
          case _ => false
        }
        functional && !calls.isAssignableWithBoxing(p, params(i).`type`)
      }
    }
  }

  /** Two extensions of this name apply equally well. `tryExtensionMethodCall` has then
   *  reported E0006, so the caller must not add an E0005 saying none exists (#2446). */

  /**
   * A receiver whose type arguments are all `?`, as a join of `List[Int]` and `List[String]`
   * is (#3255), is read at their bounds for an extension call: `j.map { x -> .. }` sees an
   * `Object` element, as it did on the raw join.
   */
  private def wildcardsAtBound(node: AST.Node, target: Term, targetType: ObjectType): Option[(Term, ObjectType)] =
    targetType match {
      case ap: AppliedClassType if ap.typeArguments.nonEmpty && ap.typeArguments.forall {
            case w: WildcardType => w.lowerBound.isEmpty
            case _ => false
          } =>
        val read = AppliedClassType(ap.raw, ap.typeArguments.toList.map(_.asInstanceOf[WildcardType].upperBound))
        Some((new AsInstanceOf(node.location, target, read), read))
      case _ => None
    }

  /**
   * A call with named arguments that no instance method takes: `"s".f(y = 1, x = 4)` on an
   * `extension String { def f(x: Int, y: Int) }` (#3248). The extension's backing static
   * method names the receiver `this` and then the declared parameters, so the receiver is
   * passed as an already-typed first argument and the named-argument rules of a static call
   * apply. None when the receiver has no extension of that name, so the caller reports.
   */
  def tryExtensionMethodCallWithNamedArgs(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    namedArgsExtensionCall(node, node.name, node.args, node.typeArgs, target, targetType, context, expected, safe = false)

  /**
   * The `?.` form of [[tryExtensionMethodCallWithNamedArgs]]: `s?.f(y = 2, x = 1)` on a
   * `String?` (#3405). The call is built as a SafeStaticExtensionCall, so a null receiver
   * yields null without running the arguments, as for a positional `s?.f(1, 2)`.
   */
  def tryExtensionMethodCallWithNamedArgsForSafeNav(
    node: AST.SafeMethodCall,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    namedArgsExtensionCall(node, node.name, node.args, node.typeArgs, target, targetType, context, expected, safe = true)

  /** A `List` pipeline call on an array of references (`line.split(" ").distinct()`):
   *  the array as `toList()` and that `List` type, when the array has no extension of
   *  the called name itself but `List` does. `map`/`filter` keep their own array
   *  overloads; an array of primitives (`Int[]`) is left alone, as `toList` takes `T[]`. */
  private def arrayAsList(node: AST.MethodCall, target: Term, targetType: ObjectType, context: LocalContext): Option[(Term, ObjectType)] =
    targetType match {
      case at: ArrayType if (at.dimension > 1 || !at.component.isBasicType) &&
          collectExtensionMethods(targetType, node.name).isEmpty =>
        selectApplicableExtensionMethod(targetType, "toList", Array.empty, widen = false) match {
          case CandidateSelection.Selected(toList) =>
            val toListNode = node.copy(name = "toList", args = Nil, typeArgs = Nil)
            buildExtensionCall(toListNode, target, targetType, Array.empty, context, null, toList).collect {
              case term if term.`type`.isInstanceOf[ObjectType] &&
                  collectExtensionMethods(term.`type`.asInstanceOf[ObjectType], node.name).nonEmpty =>
                (term, term.`type`.asInstanceOf[ObjectType])
            }
          case _ => None
        }
      case _ => None
    }

  private def rawOf(ct: ClassType): ClassType = ct match {
    case ap: AppliedClassType => ap.raw
    case other => other
  }

  private def staticReceiver(target: Term, extMethod: ExtensionMethodDefinition): Term =
    extMethod.receiverType match {
      case bt: BasicType => Boxing.unboxing(typing.table_, target, bt)
      case _ => target
    }

  /**
   * For safe-call extension lookup: the target may be NullableType-wrapped
   * (String?) rather than the inner type (String). Wrap it in AsInstanceOf to
   * give it the non-nullable inner type so findMethod can match the static
   * method's receiver parameter.
   */
  private def nonNullableReceiverForLookup(target: Term, extMethod: ExtensionMethodDefinition): Term =
    target.`type` match {
      case nt: NullableType =>
        // Reference nullable (e.g. String?) — strip the wrapper
        nt.innerType match {
          case objType: ObjectType => new AsInstanceOf(target, objType)
          case _ => target
        }
      case _ =>
        // Already non-nullable (primitives arrive as the boxed class type after
        // normalizeSafeMethodCallTarget wraps them in AsInstanceOf)
        target
    }

  /**
   * Build a SafeStaticExtensionCall for a ?. call that resolved to an extension method.
   * `target` is the nullable (boxed) receiver; it is stored in the node for the
   * null-check that the codegen emits. `params` are the non-receiver user arguments.
   */
  private def buildSafeExtensionCall(
    node: AST.SafeMethodCall,
    target: Term,
    targetType: ObjectType,
    params: Array[Term],
    context: LocalContext,
    expected: Type,
    extMethod: ExtensionMethodDefinition
  ): Option[Term] = {
    val containerClass = extMethod.containerClass
    val receiverBasicType: Option[BasicType] = extMethod.receiverType match {
      case bt: BasicType => Some(bt)
      case _ => None
    }
    // Build the lookup receiver with non-nullable inner type so findMethod matches
    val lookupReceiver = staticReceiver(nonNullableReceiverForLookup(target, extMethod), extMethod)
    val staticArgs = Array(lookupReceiver) ++ params

    val staticMethods =
      if (params.length < extMethod.arguments.length) findStaticMethods(extMethod, node.name, staticArgs)
      else containerClass.findMethod(node.name, staticArgs)
    staticMethods match {
      case Array() =>
        calls.reportMethodNotFound(node, targetType, node.name, calls.types(params))
        None
      case Array(staticMethod) =>
        val classSubst = TypeSubstitution.classSubstitution(containerClass)
        calls.buildResolvedCall(node, staticMethod, staticArgs, node.typeArgs, classSubst, expected, context)(
          // Defaults are filled before the dictionaries are injected, so a `[T: Trait]`
          // method's trailing dictionary slots line up with its formals (#3223).
          expectedArgs => calls.processParamsWithExpected(node, staticArgs, expectedArgs).map(withDefaults(staticMethod, _)),
          // finalParams(0) is the processed receiver; drop it — codegen handles
          // the receiver from node.target (null-check + optional unbox)
          finalParams => new SafeStaticExtensionCall(node.location, target, containerClass, staticMethod, receiverBasicType, finalParams.tail)
        )
      case multiple =>
        calls.reportAmbiguousMethods(node, node.name, multiple)
        None
    }
  }

  private def buildExtensionCall(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    params: Array[Term],
    context: LocalContext,
    expected: Type,
    extMethod: ExtensionMethodDefinition
  ): Option[Term] = {
    val containerClass = extMethod.containerClass
    val staticArgs = Array(staticReceiver(target, extMethod)) ++ params
    val staticMethods =
      if (params.length < extMethod.arguments.length) findStaticMethods(extMethod, node.name, staticArgs)
      else {
        backingStaticMethod(extMethod) match {
          case Some(method) => Array(method)
          case None => containerClass.findMethod(node.name, staticArgs)
        }
      }

    staticMethods match {
      case Array() =>
        calls.reportMethodNotFound(node, targetType, node.name, calls.types(params))
        None
      case Array(staticMethod) =>
        val classSubst = TypeSubstitution.classSubstitution(containerClass)
        calls.buildResolvedCall(node, staticMethod, staticArgs, node.typeArgs, classSubst, expected, context)(
          // Defaults first, then the dictionaries (#3223): injected into a short argument
          // list, a dictionary overwrote the last real argument and kept its null default.
          expectedArgs => calls.processParamsWithExpected(node, staticArgs, expectedArgs).map(withDefaults(staticMethod, _)),
          finalParams => new CallStatic(containerClass, staticMethod, finalParams)
        )
      case multiple =>
        calls.reportAmbiguousMethods(node, node.name, multiple)
        None
    }
  }

  /** -1 when parameters `a` rank above `b` the way class overloads do (subtypes, then the
   *  primitive tiebreak for `argTypes`: `Int` over `Object`, `Integer` or a type variable),
   *  1 for the reverse, 0 when they are equal or cannot be ranked. */
  private def rankParameters(
    methodA: Method, a: Array[Type], methodB: Method, b: Array[Type], argTypes: Array[Type],
    ranked: Seq[Int] = Nil
  ): Int = {
    val positions = if (ranked.isEmpty) a.indices else ranked
    val (pa, pb) = (positions.map(a(_)).toArray, positions.map(b(_)).toArray)
    if (TypeRules.isAllSuperType(pa, pb) && TypeRules.isAllSuperType(pb, pa)) {
      // Equal once type arguments are substituted: the non-generic overload wins, as for
      // class methods (`each2(String, g)` over `each2[A](A, g)`).
      (methodA.typeParameters.isEmpty, methodB.typeParameters.isEmpty) match {
        case (true, false) => -1
        case (false, true) => 1
        case _ => 0
      }
    } else {
      val (ma, mb) = (ApplicableMethod(methodA, a, Map.empty), ApplicableMethod(methodB, b, Map.empty))
      overloadSupport.selectMostSpecificApplicable(List(ma, mb), relevantIndices = ranked, argTypes = argTypes) match {
        case CandidateSelection.Selected(am) => if (am eq ma) -1 else 1
        case _ => 0
      }
    }
  }

  private def isPublicObjectMethod(m: Method): Boolean = m.name match {
    case "equals" => m.arguments.length == 1 && m.arguments(0).name == "java.lang.Object"
    case "hashCode" | "toString" => m.arguments.isEmpty
    case _ => false
  }

  private def collectExtensionMethods(
    targetType: ObjectType,
    name: String,
    widen: Boolean = false
  ): Seq[ExtensionMethodDefinition] = {
    // The receiver hierarchy walk and the per-type name filter depend only on the
    // (receiver type, name) pair; user extensions are all registered before body typing.
    val found = typing.table_.extensionCandidatesOf(targetType, name)(collectExtensionMethodsUncached(targetType, name))
    // A primitive receiver widens like a primitive argument: `5.bytes()` reaches
    // `extension Long` (#2724). Only when the whole supertype walk (`Integer`, `Number`,
    // `Comparable`, `Object`) found no extension of that name, so widening never competes
    // with a supertype extension; then the nearest wider type wins. A boxed receiver
    // (`xs[0]` of a `List[Int]`) does not widen, as a boxed argument does not.
    if (found.nonEmpty || !widen) found
    else inOnion.widened(targetType, name).toSeq
  }

  /** `extension List[Int]` and `extension List[String]` can both declare `describe`: a block
   *  whose type arguments differ from the receiver's own (`List[Int]`) is not a candidate
   *  (#2457). A raw receiver type, or a different class, is not compared. A type argument
   *  that mentions a type parameter (`extension[T] List[T]`) is left to inference. */
  private def receiverArgumentsMatch(declared: Type, actual: ClassType): Boolean =
    (declared, actual) match {
      case (d: AppliedClassType, a: AppliedClassType) if d.raw.name == a.raw.name && d.typeArguments.length == a.typeArguments.length =>
        d.typeArguments.zip(a.typeArguments).forall { (x, y) =>
          mentionsTypeVariable(x) || (TypeRules.isSuperType(x, y) && TypeRules.isSuperType(y, x))
        }
      case _ => true
    }

  private def mentionsTypeVariable(tp: Type): Boolean = tp match {
    case _: TypeVariableType => true
    case a: AppliedClassType => a.typeArguments.exists(mentionsTypeVariable)
    case a: ArrayType => mentionsTypeVariable(a.component)
    case _ => false
  }

  /** A `T[]` receiver cannot bind `T` to a primitive, as in Java (#2458), so a primitive
   *  array (`Int[]`) is matched only against a receiver of exactly its own array type. */
  private def arrayReceiverAccepts(receiverType: Type, actual: ArrayType): Boolean = {
    def primitiveArray(t: Type): Boolean = t match {
      case a: ArrayType => a.dimension == 1 && a.component.isBasicType
      case _ => false
    }
    if (primitiveArray(actual) || primitiveArray(receiverType)) receiverType match {
      case a: ArrayType => a.dimension == actual.dimension && a.component == actual.component
      case _ => false
    }
    else receiverType match {
      case a: ArrayType => TypeRules.isAssignable(a, actual)
      case _ => true
    }
  }

  private def withDefaults(method: Method, finalParams: Array[Term]): Array[Term] =
    ArgumentHelpers.fillDefaultArguments(finalParams, method).getOrElse(finalParams)
}

private[compiler] object ExtensionMethodFallbackSupport {
  /** Boxed number classes an extension receiver of a wider primitive also serves. */
  val WideningReceivers: Map[String, List[String]] = Map(
    "java.lang.Byte" -> List("java.lang.Short", "java.lang.Integer", "java.lang.Long", "java.lang.Float", "java.lang.Double"),
    "java.lang.Short" -> List("java.lang.Integer", "java.lang.Long", "java.lang.Float", "java.lang.Double"),
    "java.lang.Integer" -> List("java.lang.Long", "java.lang.Float", "java.lang.Double"),
    "java.lang.Long" -> List("java.lang.Float", "java.lang.Double"),
    "java.lang.Float" -> List("java.lang.Double")
  )

  /** The single source of truth for which stdlib containers' static helpers are
   *  registered as builtin extension methods -- consumed both by
   *  `Typing.registerBuiltinExtensions` (which registers them, in this order: for
   *  an overlapping receiver+name+signature the first container listed wins) and by
   *  `isBuiltinExtension` above (so a user-declared `extension` of the same name
   *  shadows these rather than colliding as an ambiguity). Kept as an ordered `Seq`
   *  rather than a `Set` so that registration order -- and with it, which container
   *  wins an overlap -- stays defined. */
  /** The containers of the `extension` blocks in `src/main/onion/onion/prelude/Prelude.on`:
   *  extension methods written in Onion, compiled into `onion.jar` by the build and visible
   *  to every program without an import. One name per block in that file. */
  val PreludeExtensionContainers: Seq[String] =
    Seq("Set_T", "Map_K_V", "List_T", "List_C", "Iterable_T", "onion_Range", "int_Array", "long_Array", "double_Array", "float_Array",
      "boolean_Array", "char_Array", "byte_Array", "short_Array").map("onion.prelude.Extension$" + _)

  /** The prelude containers that replaced a Java helper class and so are registered first:
   *  their methods win over a same-signature method that `onion.Colls` still declares
   *  (`union`, `intersection`, `difference`, `toList` on a `Set`; `keys`, `mapValues` on a
   *  `Map`; `groupBy` on a `List`). */
  private val LeadingPreludeContainers: Seq[String] =
    Seq("Set_T", "Map_K_V", "List_T").map("onion.prelude.Extension$" + _)

  /** `Iterable`'s methods (`map`, `filter`, `toList`, `foldl`, `exists`, `forAll`) replaced
   *  `onion.Iterables` and keep its place, right after `onion.Colls`. */
  private val IterablePreludeContainer: String = "onion.prelude.Extension$Iterable_T"

  val BuiltinExtensionContainers: Seq[String] =
    LeadingPreludeContainers ++
      Seq("onion.Colls", IterablePreludeContainer, "onion.Strings", "onion.Hash", "onion.Codec", "onion.Text", "onion.Stats", "onion.Format") ++
      PreludeExtensionContainers.filterNot(c => LeadingPreludeContainers.contains(c) || c == IterablePreludeContainer)
}
