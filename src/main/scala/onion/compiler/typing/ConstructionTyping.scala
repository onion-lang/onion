package onion.compiler.typing

import ArgumentHelpers.hasNamedArguments

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

import scala.util.boundary
import scala.util.boundary.break

final class ConstructionTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {

  private val inOnion: Constructions = Constructions.create(new ConstructionHost(typing, bodyContext, body))

  /**
   * `m[1]` on a `Map[Long, V]`: widen a primitive index to the key's own primitive, as
   * `val k: Long = 1` does. Boxed as it stands, the Int becomes an Integer, which never
   * equals a Long key, so the lookup silently missed (#2825).
   */
  private def widenMapIndex(receiver: Type, index: Term): Term = {
    val from = index.`type`
    val keyType = receiver match {
      case app: AppliedClassType if app.raw.name == "java.util.Map" && app.typeArguments.length == 2 =>
        Some(app.typeArguments(0) match { case n: NullableType => n.innerType; case other => other })
      case _ => None
    }
    keyType match {
      case Some(key) if from.isInstanceOf[BasicType] && from != BasicType.VOID && from != BasicType.BOOLEAN =>
        (key match { case bt: BasicType => Some(bt); case other => Boxing.unboxedType(bodyContext.table, other) }) match {
          case Some(target) if target != BasicType.VOID && target != BasicType.BOOLEAN && target != from && TypeRules.isAssignable(target, from) =>
            new AsInstanceOf(index.location, index, target)
          case _ => index
        }
      case _ => index
    }
  }

  def typeIndexing(node: AST.Indexing, context: LocalContext): Option[Term] = {
    Option(inOnion.typeIndexing(node, context))
  }

  /**
   * Safe indexing: target?[index] yields null when target is null. Arrays
   * use a null-guarded load (SafeRefArray); collections route through a
   * SafeCall to get(), so the element type widens to nullable either way.
   */
  def typeSafeIndexing(node: AST.SafeIndexing, context: LocalContext): Option[Term] = {
    Option(inOnion.typeSafeIndexing(node, context))
  }

  def typeNewArray(node: AST.NewArray, context: LocalContext): Option[Term] = {
    Option(inOnion.typeNewArray(node, context))
  }

  def typeNewArrayWithValues(node: AST.NewArrayWithValues, context: LocalContext): Option[Term] = {
    Option(inOnion.typeNewArrayWithValues(node, context))
  }

  /**
   * Constructor diamond: when `new C(...)` names a generic class without type
   * arguments and the expected type is a parameterization of that same class,
   * adopt the expected type's arguments (e.g. `val b: Box[String] = new Box("x")`)
   * instead of rejecting the bare type as raw (E0066). Returns None when there is
   * nothing to infer, so the caller falls back to the raw-checking resolution.
   */
  private def diamondType(node: AST.NewObject, expected: Type): Option[ClassType] =
    expected match {
      case exp: AppliedClassType =>
        typing.mapFrom(node.typeRef) match {
          case Some(raw: ClassType) if !raw.isInstanceOf[AppliedClassType] && raw.typeParameters.nonEmpty =>
            if (TypeRelations.sameClass(raw, exp.raw) && exp.typeArguments.length == raw.typeParameters.length)
              Some(AppliedClassType(raw, exp.typeArguments.toList))
            else
              diamondTypeFromSupertype(raw, exp)
          case _ => None
        }
      case _ => None
    }

  /**
   * `new C(...)` where `C` conforms to the expected applied type through a
   * supertype/interface rather than being that exact class -- e.g. a generic
   * ADT enum's singleton case, `Nothing` in `enum Opt[T] { case Some(value: T);
   * case Nothing }`, constructed as `val o: Opt[String] = new Nothing()`.
   * `Nothing` passes its own type parameter straight through to `Opt[T]`, so
   * `T` can be recovered from `exp`'s arguments the same way [[diamondType]]
   * already does for an exact-class match.
   *
   * Only that exact shape is trusted: `raw`'s conforms/extends clause must
   * name `exp`'s class with each argument a bare, distinct reference to one
   * of `raw`'s own type parameters. A concrete type, a nested application, or
   * a dropped/repeated parameter falls through to `None`, leaving the
   * existing raw-type diagnostic in place rather than guessing.
   */
  private def diamondTypeFromSupertype(raw: ClassType, exp: AppliedClassType): Option[ClassType] = {
    def rawOf(ct: ClassType): ClassType = ct match {
      case a: AppliedClassType => a.raw
      case c => c
    }
    val parents = Option(raw.superClass).toSeq ++ raw.interfaces
    parents.collectFirst {
      case p: AppliedClassType
        if TypeRelations.sameClass(rawOf(p), exp.raw) && p.typeArguments.length == exp.typeArguments.length => p
    }.flatMap { parent =>
      val bindings = parent.typeArguments.zip(exp.typeArguments).foldLeft(Option(Map.empty[String, Type])) {
        case (Some(acc), (tv: TypeVariableType, arg)) if raw.typeParameters.exists(_.name == tv.name) && !acc.contains(tv.name) =>
          Some(acc + (tv.name -> arg))
        case _ => None
      }
      bindings.flatMap { b =>
        if (raw.typeParameters.forall(tp => b.contains(tp.name)))
          Some(AppliedClassType(raw, raw.typeParameters.map(tp => b(tp.name)).toList))
        else None
      }
    }
  }

  /**
   * The bare generic class named by `new C(...)`, or None when `C` is not a
   * generic class written without type arguments. Uses `mapFrom` rather than
   * `mapFromDeclared` so probing does not itself report E0066 for the very raw
   * type we are about to infer arguments for.
   */
  private def bareGenericTarget(node: AST.NewObject): Option[ClassType] =
    typing.mapFrom(node.typeRef) match {
      case Some(raw: ClassType)
        if !raw.isInstanceOf[AppliedClassType] && raw.typeParameters.nonEmpty => Some(raw)
      case _ => None
    }

  /**
   * Constructor diamond from the arguments: when `new C(...)` names a generic
   * class without type arguments and no expected type supplies them, infer them
   * from the constructor arguments the way a generic *method* call already does
   * (`id("hi")` infers T = String), instead of rejecting the bare type as raw
   * (E0066) -- issue #305.
   *
   * The inference reuses the generic-method engine by describing the candidate
   * constructor as a synthetic method carrying the *class's* type parameters, so
   * both paths bind type variables by exactly the same rules.
   *
   * Only unambiguous cases are inferred: every candidate constructor that
   * matches the argument shape must agree on the resulting type arguments, and
   * every class type parameter must actually be constrained by an argument.
   * Anything else returns None, leaving the existing raw-type diagnostic in
   * place rather than silently guessing.
   */
  private def diamondTypeFromArguments(node: AST.NewObject, context: LocalContext): Option[ClassType] = {
    // A closure argument cannot be typed before its target type is known, so a
    // closure keeps the existing behavior rather than participating in inference.
    if (node.args.exists(c => c.isInstanceOf[AST.ClosureExpression] ||
        (c.isInstanceOf[AST.NamedArgument] && c.asInstanceOf[AST.NamedArgument].value.isInstanceOf[AST.ClosureExpression]))) return None

    bareGenericTarget(node).flatMap { raw =>
      boundary[Option[ClassType]] {
        val typeParams = raw.typeParameters
        val named = hasNamedArguments(node.args)

        // Each candidate constructor with the arguments to type against it, in
        // parameter order. A named call may leave defaulted parameters out (null
        // slots); each class type parameter must still be pinned by a real argument.
        val shaped: List[(ConstructorDefinition, List[AST.Expression])] =
          if (!named) {
            raw.constructors.toList.collect {
              case cd: ConstructorDefinition
                if cd.getArgs.length == node.args.length ||
                  (cd.isVararg && node.args.length >= cd.getArgs.length - 1) ||
                  (cd.argumentsWithDefaults != null && node.args.length < cd.argumentsWithDefaults.length && node.args.length >= cd.minArguments) =>
                (cd, node.args)
            }
          } else {
            val namedInfo = extractNamedArgInfo(node.args)
            filterConstructorsByNamedArgs(raw.constructors.toIndexedSeq, namedInfo).toList.collect {
              case cd: ConstructorDefinition if cd.argumentsWithDefaults != null =>
                val params = cd.argumentsWithDefaults
                val slots = new Array[AST.Expression](params.length)
                var next = 0
                var ok = true
                node.args.foreach {
                  case n: AST.NamedArgument =>
                    val i = params.indexWhere(_.name == n.name)
                    if (i < 0 || slots(i) != null) ok = false else slots(i) = n.value
                  case e =>
                    while (next < slots.length && slots(next) != null) next += 1
                    if (next >= slots.length) ok = false else { slots(next) = e; next += 1 }
                }
                // A parameter left out is fine when it has a default: its slot stays
                // null and is skipped when typing, as a generic method call does.
                val omittable = params.indices.forall(i => slots(i) != null || params(i).defaultValue.nonEmpty || i >= cd.defaultsOmittableFrom)
                if (ok && omittable) Some((cd, slots.toList)) else None
            }.flatten
          }
        if (shaped.isEmpty) break(None)

        // Probe-type the arguments: a genuine error here is reported once by the
        // real resolution path below, not twice by this speculative pass.
        val solutions: List[List[Type]] = shaped.flatMap { case (candidate, ordered) =>
          val present = ordered.filter(_ != null)
          val typedPresent = typing.withSuppressedReporting(typedTerms(present.toArray, context))
          val args: Array[Term] =
            if (typedPresent == null || typedPresent.exists(_ == null)) null
            else {
              var k = 0
              ordered.toArray.map(e => if (e == null) null else { val t = typedPresent(k); k += 1; t })
            }
          if (args == null) None
          else {
            // A varargs constructor takes its trailing arguments one by one, so its array
            // parameter stands for as many elements as there are arguments (#2868).
            val formals: Array[Type] = candidate.getArgs match {
              case fs if candidate.isVararg && fs.nonEmpty && fs.last.isInstanceOf[ArrayType] &&
                  !(args.length == fs.length && args.last != null && args.last.`type`.isInstanceOf[ArrayType]) =>
                fs.init ++ Array.fill(args.length - (fs.length - 1))(fs.last.asInstanceOf[ArrayType].component)
              case fs => fs.take(args.length)
            }
            val synthetic = new MethodDefinition(
              node.location,
              candidate.modifier,
              raw,
              "<init>",
              formals,
              raw,
              null,
              typeParams
            )
            val bindings = typing.withSuppressedReporting {
              GenericMethodTypeArguments.inferWithoutDefaults(
                typing, node, synthetic, args, scala.collection.immutable.Map.empty)
            }
            // Every class type parameter must be pinned by an argument; a partially
            // inferred type would otherwise silently default the rest to their bound.
            if (typeParams.forall(tp => bindings.contains(tp.name)))
              Some(typeParams.map(tp => bindings(tp.name)).toList)
            else None
          }
        }.distinct

        solutions match {
          case only :: Nil =>
            val applied = AppliedClassType(raw, only)
            // Inference read a bound that names another parameter (`T extends B`) with
            // that parameter erased; check it with the real arguments (#2539).
            if (typeParams.exists(_.upperBound.isDefined)) typing.checkInferredTypeArgumentBounds(node.typeRef, applied)
            Some(applied)
          case _ => None
        }
      }
    }
  }

  def typeNewObject(node: AST.NewObject, context: LocalContext, expected: Type = null): Option[Term] = {
    Option(inOnion.typeNewObject(node, context, expected))
  }

  /** The varargs constructors that accept `parameters` spread into their trailing array. */
  private def varargCandidates(typeRef: ClassType, parameters: Array[Term])
      : Seq[(ConstructorRef, Array[Type], ArrayType)] = {
    val table = bodyContext.table
    def formalsOf(c: ConstructorRef): Array[Type] = typeRef match {
      case applied: TypedAST.AppliedClassType =>
        val classSubst = TypeSubstitution.classSubstitution(applied)
        c.getArgs.map(t =>
          TypeSubstitution.substituteType(t, classSubst, scala.collection.immutable.Map.empty, defaultToBound = false))
      case _ => c.getArgs
    }
    typeRef.constructors.toSeq.filter(_.isVararg).flatMap { c =>
      val formals = formalsOf(c)
      val fixed = formals.length - 1
      formals.lastOption match {
        case Some(arrayType: ArrayType) if parameters.length >= fixed =>
          // A slot typed by a type variable is abstract: only that variable fits it (#2332),
          // as on the exact-arity path, so `T...` never takes an `Object` (#2839).
          val fixedFit = (0 until fixed).forall(i =>
            TypeRelations.isAssignableWithBoxing(formals(i), parameters(i).`type`, table) &&
              AssignabilitySupport.typeVariableSlotFits(formals(i), parameters(i), table) &&
              !primitiveIntoTypeVariable(typeRef, formals(i), parameters(i)))
          val restFit = parameters.drop(fixed).forall(p =>
            TypeRelations.isAssignableWithBoxing(arrayType.base, p.`type`, table) &&
              AssignabilitySupport.typeVariableSlotFits(arrayType.base, p, table) &&
              !primitiveIntoTypeVariable(typeRef, arrayType.base, p))
          if (fixedFit && restFit) Some((c, formals, arrayType)) else None
        case _ => None
      }
    }
  }

  /**
   * Resolves `new C(a, b, c)` against a varargs constructor `C(x: X, ys: Y...)` when no
   * constructor takes the arguments as written: the fixed arguments must fit their slots
   * and every trailing one the array's element type, as for a varargs method (#2839).
   * Returns None when no varargs constructor fits, so the caller reports E0021;
   * Some(None) when it reported an error itself; Some(Some(term)) on success.
   */
  private def varargConstruction(node: AST.NewObject, typeRef: ClassType, parameters: Array[Term]): Option[Option[Term]] = {
    inOnion.varargConstruction(node, typeRef, parameters) match {
      case null => None
      case r if r eq ConstructionHost.reported => Some(None)
      case t: Term => Some(Some(t))
      case other => throw new IllegalStateException(String.valueOf(other))
    }
  }

  /**
   * Reports E0013 when the resolved constructor is not accessible from the
   * current class. Every `new` resolution path (exact, varargs, defaults,
   * named arguments, lambda and malleable arguments) checks this before it
   * builds a NewObject; the paths that skipped it compiled a private
   * constructor call that threw IllegalAccessError at run time (#2827).
   */
  private def constructorAccessible(node: AST.NewObject, ctor: ConstructorRef): Boolean = {
    inOnion.constructorAccessible(node, ctor)
  }

  /**
   * Adapts already-matched arguments to their constructor's formal types:
   * boxes a primitive argument for a non-primitive formal, and inserts an
   * explicit numeric conversion (widening or constant-narrowing alike)
   * whenever both sides are primitive but differ. A resolved match can need
   * either even outside the boxing-fallback path -- `record Game(price:
   * Double)` called as `new Game(99)` matches directly via `findConstructor`'s
   * own widening-aware comparison, and leaving that `Int` argument
   * unconverted left codegen pushing a 1-slot value where the constructor's
   * descriptor declares a 2-slot `double`, corrupting the JVM stack map
   * frames (`NegativeArraySizeException` in ASM's `Frame.merge`, or a
   * `VerifyError` at class-load time). Found via `MutationFuzzSpec` mutating
   * a decimal literal down to an `Int` in `run/GameStore.on`.
   */
  private def adaptToFormals(parameters: Array[Term], formals: Array[Type]): Array[Term] =
    Boxing.adaptArguments(bodyContext.table, parameters, formals)

  /** `null` into a constructor slot declared as a class type variable whose type argument is
   *  a primitive (`new Box[Int](null)`, `new R[Int](null)`) is E0000 with the `Int?` hint, as
   *  for a method parameter (#2991): the stored value is unboxed later and crashes then.
   *  True when it reported. */
  private def nullIntoPrimitiveTypeArgument(args: Array[? <: AST.Node], params: Array[Term], declared: Array[Type], formals: Array[Type]): Boolean = {
    inOnion.nullIntoPrimitiveTypeArgument(args.asInstanceOf[Array[AST.Node]], params, declared, formals)
  }

  /** W0012 for a `null` argument to an Onion-declared constructor's non-null
   *  parameter, as a method call already warns (#2464). A Java constructor's
   *  parameter nullness is unknown, so it stays silent (#2116). */
  private def warnNullArguments(ctor: ConstructorRef, args: Array[? <: AST.Node], params: Array[Term], formals: Array[Type]): Unit = {
    inOnion.warnNullArguments(ctor, args.asInstanceOf[Array[AST.Node]], params, formals)
  }

  /** Whether `actual` can fill a parameter declared `formal`, either through
    * ordinary boxing-aware assignability or -- for a literal like `-3` against
    * a `Byte`/`Short`/`Char` formal -- constant narrowing (issue #374). */
  private def formalAccepts(formal: Type, actual: Term): Boolean = {
    inOnion.formalAccepts(formal, actual)
  }

  /**
   * Boxing-aware constructor fallback: substitutes class type arguments into
   * the constructor signatures and matches with primitive boxing or constant
   * narrowing. Argument adaptation (boxing, numeric conversion) happens once
   * the caller has settled on the unique match, in `adaptToFormals`.
   */
  private def findConstructorWithBoxing(typeRef: ClassType, parameters: Array[Term]): Array[ConstructorRef] = {
    inOnion.findConstructorWithBoxing(typeRef, parameters)
  }

  /**
   * A primitive argument for a slot that is still a type variable after the class's type
   * arguments are substituted (`new Box[T](i)` inside `G[T]`, with `i: Int`). Boxing gives an
   * `Integer`, which fits no abstract `T`: `new G[String]().wrapInt(3)` compiled and its `v`
   * read threw a ClassCastException (#2840). A method call `take(3)` against `take(t: T)` is
   * already rejected. Only for an applied type (`Box[T]`, `Box[String]`): there every slot
   * left as a type variable is the caller's own; a raw `new Box(3)` still infers `T`.
   */
  private def primitiveIntoTypeVariable(typeRef: ClassType, formal: Type, arg: Term): Boolean = {
    inOnion.primitiveIntoTypeVariable(typeRef, formal, arg)
  }

  private def primitiveIntoTypeVariable(formal: Type, arg: Term): Boolean =
    arg != null && arg.`type` != null && arg.`type`.isBasicType && (formal match {
      case _: TypedAST.TypeVariableType => true
      case n: TypedAST.NullableType => n.innerType.isInstanceOf[TypedAST.TypeVariableType]
      case _ => false
    })

  /**
   * Whether the default-parameter or varargs fallback already resolves a call with `params`.
   * With overloads, `main` lets that fallback choose (`this(o: Object...)` beside
   * `this(xs: List[String])`), so retyping must not override it silently.
   */
  private def fallbackResolves(typeRef: ClassType, params: Array[Term]): Boolean =
    typeRef.constructors.exists {
      case cd: ConstructorDefinition =>
        cd.argumentsWithDefaults != null &&
          params.length < cd.argumentsWithDefaults.length &&
          params.length >= cd.minArguments
      case _ => false
    } || varargCandidates(typeRef, params).nonEmpty

  /**
   * When no constructor matched the eagerly-typed arguments, retype malleable
   * arguments (list/map literals, and generic static/unqualified/new-object
   * calls) against a uniquely arity-matched constructor's substituted formal
   * types, and return the updated arguments if at least one changed type.
   * Returns None when there is no single arity-matched candidate or nothing
   * changed, so the caller falls back to the original not-found diagnostic.
   */
  private def retypeConstructorArguments(
    typeRef: ClassType,
    args: Array[AST.Expression],
    params: Array[Term],
    context: LocalContext,
    fits: (ConstructorRef, Array[Term]) => Boolean
  ): Option[Array[Term]] = {
    Option(inOnion.retypeConstructorArguments(typeRef, args, params, context, (c, p) => fits(c, p)))
  }

  /** An argument whose inferred type can shift under an expected type: a
    * generic static/unqualified/new-object call, or a collection literal
    * (whose element/entry types are target-typed). Mirrors
    * [[ArgumentExpectedTypeRetyping.isMalleable]] for constructor arguments. */
  private def isMalleableArgument(expr: AST.Expression): Boolean = {
    inOnion.isMalleableArgument(expr)
  }

  /**
   * Resolve a constructor when one or more arguments are malleable (see
   * isMalleableArgument) and typing them with no expected type fails
   * outright -- e.g. `new Leaf()` for a zero-field generic case with
   * nothing of its own to pin its type parameter from. Types the
   * non-malleable arguments first, narrows to a uniquely arity- and
   * type-matched constructor candidate from those, then retypes the
   * malleable arguments against that candidate's resolved parameter types.
   * Returns None (to fall back to the eager path, which reports the
   * original diagnostic) when a non-malleable argument itself fails to
   * type, no candidate uniquely matches, or a malleable argument still
   * fails to type against the resolved expected type. Mirrors
   * resolveConstructorForClosures for a malleable, non-closure argument.
   * Some(None) means the one match is not accessible (E0013 is reported).
   */
  private def resolveConstructorForMalleableArgs(
    node: AST.NewObject,
    typeRef: ClassType,
    context: LocalContext,
    indices: Set[Int]
  ): Option[Option[Term]] = {
    inOnion.resolveConstructorForMalleableArgs(node, typeRef, context, indices.toArray.sorted) match {
      case null => None
      case r if r eq ConstructionHost.reported => Some(None)
      case t: Term => Some(Some(t))
      case other => throw new IllegalStateException(String.valueOf(other))
    }
  }

  /**
   * Resolve a constructor when some arguments are lambdas with untyped
   * parameters: type the non-closure arguments, pick the unique constructor
   * that matches on arity and those arguments, then type each closure against
   * the constructor's corresponding parameter type. Returns None (to fall back
   * to eager handling) when resolution is ambiguous or finds no single match,
   * and Some(None) when the one match is not accessible (E0013 is reported).
   */
  /** Whether a lambda with `arity` parameters can be converted to `formal` --
    * i.e. `formal` is an onion.FunctionN type or a Java functional interface
    * (a single abstract non-Object method) whose SAM takes `arity` arguments.
    * Used to disambiguate constructor overloads at a closure argument position
    * (e.g. Thread(Runnable) vs Thread(String) for `new Thread(() -> ...)`). */
  private def closureCanTarget(formal: Type, arity: Int): Boolean = {
    inOnion.closureCanTarget(formal, arity)
  }

  private def resolveConstructorForClosures(
    node: AST.NewObject,
    typeRef: ClassType,
    context: LocalContext,
    indices: Set[Int]
  ): Option[Option[Term]] = {
    inOnion.resolveConstructorForClosures(node, typeRef, context, indices.toArray.sorted) match {
      case null => None
      case r if r eq ConstructionHost.reported => Some(None)
      case t: Term => Some(Some(t))
      case other => throw new IllegalStateException(String.valueOf(other))
    }
  }

  /**
   * Handle constructor call with named arguments
   */
  private def typeNewObjectWithNamedArgs(
    node: AST.NewObject,
    typeRef: ClassType,
    context: LocalContext,
    positional: Array[Term] = null,
    only: Seq[ConstructorRef] = null
  ): Option[Term] = {
    Option(inOnion.typeNewObjectWithNamedArgs(node, typeRef, context, positional, if (only == null) null else only.toArray))
  }

  /**
   * Resolves a constructor of `typeRef` for an argument list with named
   * arguments, binding each by name and filling omitted ones from their
   * defaults. Shared by `new A(b = 1)` and the delegations `extends A(b = 1)`
   * and `: this(b = 1)`, which used to bind them by position (#2659).
   * Returns the constructor, its full argument list, and the source node of
   * each argument (null where a default was filled in).
   *
   * `positional`, when given, holds the already-typed arguments of an
   * all-positional call. Two constructors that both take that many arguments
   * once their defaults are filled are then told apart by type, as a method
   * call is: `new A(7)` picks `A(a: Int, b: Int = 2)` over `A(s: String)`
   * (#2660).
   */
  def resolveConstructorWithNamedArgs(
    node: AST.Node,
    args: List[AST.Expression],
    typeRef: ClassType,
    context: LocalContext,
    positional: Array[Term] = null,
    only: Seq[ConstructorRef] = null
  ): Option[(ConstructorDefinition, Array[Term], Array[AST.Node])] = {
    Option(inOnion.resolveConstructorWithNamedArgs(node, args.toArray, typeRef, context, positional, if (only == null) null else only.toArray))
      .map(r => (r(0).asInstanceOf[ConstructorDefinition], r(1).asInstanceOf[Array[Term]], r(2).asInstanceOf[Array[AST.Node]]))
  }

  /**
   * Extract (positionalCount, namedNames) from argument list
   */
  private def extractNamedArgInfo(args: List[AST.Expression]): (Int, Set[String]) = {
    var positionalCount = 0
    val namedNames = scala.collection.mutable.Set[String]()
    args.foreach {
      case named: AST.NamedArgument => namedNames += named.name
      case _ => positionalCount += 1
    }
    (positionalCount, namedNames.toSet)
  }

  /**
   * Filter constructors that can accept the given named arguments
   */
  private def filterConstructorsByNamedArgs(
    constructors: Seq[ConstructorRef],
    namedInfo: (Int, Set[String])
  ): Seq[ConstructorRef] = {
    val (positionalCount, namedNames) = namedInfo
    constructors.filter {
      case cd: ConstructorDefinition =>
        val argsWithDefaults = cd.argumentsWithDefaults
        val paramNames = argsWithDefaults.map(_.name).toSet
        // All named arguments must exist as parameters
        namedNames.subsetOf(paramNames) &&
        // Total arguments must not exceed parameter count
        positionalCount + namedNames.size <= argsWithDefaults.length &&
        // Arguments provided must meet minimum required
        positionalCount + namedNames.size >= cd.minArguments
      case _ =>
        // Non-ConstructorDefinition (e.g., from Java classes) - no named arg support
        namedNames.isEmpty
    }
  }

  private def typedTerms(nodes: Array[AST.Expression], context: LocalContext): Array[Term] =
    body.typedTerms(nodes, context)

}
