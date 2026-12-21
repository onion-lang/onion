package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

/** `x as T`, `x is T` and `x!!` typed. `OnionCasts.on` implements it; [[ExpressionFormTyping]] keeps the stand-in. */
trait Casts {
  /** The typed expression; null when it fails (its error reported). */
  def typeCast(node: AST.Cast, context: LocalContext): Term
  def typeIsInstance(node: AST.IsInstance, context: LocalContext): Term
  def typeNotNullAssertion(node: AST.NotNullAssertion, context: LocalContext): Term
  def castTerm(term: Term, destination: Type): Term
  def isValidCast(source: Type, destination: Type): Boolean
}

/** `a ?: b` typed. `OnionElvis.on` implements it; [[ExpressionFormTyping]] keeps the stand-in. */
trait Elvises {
  /** The typed expression; null when it fails (its error reported). */
  def typeElvis(node: AST.Elvis, context: LocalContext, expected: Type): Term
}

object Elvises {
  private val chosen: Class[?] =
    if (System.getProperty("onion.elvis", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionElvis")
      catch { case _: ClassNotFoundException => null }
  def create(host: BodyHost): Elvises =
    if (chosen == null) null
    else chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[Elvises]
}

object Casts {
  private val chosen: Class[?] =
    if (System.getProperty("onion.casts", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionCasts")
      catch { case _: ClassNotFoundException => null }
  def create(host: BodyHost): Casts =
    if (chosen == null) null
    else chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[Casts]
}

final class ExpressionFormTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {
  private val constructionTyping = new ConstructionTyping(typing, bodyContext, body)
  private val stringInterpolationTyping = new StringInterpolationTyping(bodyContext, body)
  private val casts: Casts = Casts.create(new BodyHost(bodyContext, body))
  private def onion: Casts = if (casts == null || StandIns.forced) null else casts
  private val elvises: Elvises = Elvises.create(new BodyHost(bodyContext, body))

  def typeIndexing(node: AST.Indexing, context: LocalContext): Option[Term] =
    constructionTyping.typeIndexing(node, context)

  def typeSafeIndexing(node: AST.SafeIndexing, context: LocalContext): Option[Term] =
    constructionTyping.typeSafeIndexing(node, context)

  def typeNewArray(node: AST.NewArray, context: LocalContext): Option[Term] =
    constructionTyping.typeNewArray(node, context)

  def typeNewArrayWithValues(node: AST.NewArrayWithValues, context: LocalContext): Option[Term] =
    constructionTyping.typeNewArrayWithValues(node, context)

  def resolveConstructorWithNamedArgs(
    node: AST.Node, args: List[AST.Expression], typeRef: ClassType, context: LocalContext,
    positional: Array[Term] = null
  ): Option[(ConstructorDefinition, Array[Term], Array[AST.Node])] =
    constructionTyping.resolveConstructorWithNamedArgs(node, args, typeRef, context, positional)

  def typeNewObject(node: AST.NewObject, context: LocalContext, expected: Type = null): Option[Term] =
    constructionTyping.typeNewObject(node, context, expected)

  def typeStringInterpolation(node: AST.StringInterpolation, context: LocalContext): Option[Term] =
    stringInterpolationTyping.typeStringInterpolation(node, context)

  def typeElvis(node: AST.Elvis, context: LocalContext, expected: Type = null): Option[Term] =
    if (elvises != null && !StandIns.forced) Option(elvises.typeElvis(node, context, expected))
    else standInTypeElvis(node, context, expected)

  private def standInTypeElvis(node: AST.Elvis, context: LocalContext, expected: Type): Option[Term] =
    // Thread the expected result type into the RIGHT operand (the fallback) so an
    // under-determined empty collection literal there (`o ?: []`) target-types its
    // element type from the expected type, mirroring if/else, select, and
    // argument/block-trailing positions (issue #301). Only the fallback benefits:
    // the left operand keeps its own (nullable) type. A null expected leaves
    // right-operand typing unchanged.
    val rightExpected: Type =
      if (expected != null && !expected.isBottomType && expected != BasicType.VOID) expected else null
    for {
      left <- typed(node.lhs, context)
      right0 <- typed(node.rhs, context, rightExpected)
      result <- {
        val leftT = left.`type`
        // A nullable primitive (Int?) stores a primitive inner in the type but a
        // boxed value at runtime (asmType(Int?) == Integer), so its non-null form
        // is the boxed type.
        def boxedInner(inner: Type): Type = inner match {
          case bt: BasicType if bt != BasicType.VOID => Boxing.boxedType(bodyContext.table, bt)
          case other => other
        }
        // The non-null value type carried by the left operand.
        val leftNonNull: Type = leftT match {
          case n: NullableType => boxedInner(n.innerType)
          case tv: TypeVariableType if tv.nullability == Nullability.Nullable => tv.nonNullView
          case t => t
        }
        // The elvis is emitted as `dup; ifnonnull; pop; <rhs>`: the left must be
        // a reference and both branches must leave the same stack type. A
        // primitive fallback against a boxed result (e.g. `Int? ?: -1`, where the
        // left is a boxed Integer) is boxed so both branches agree; the boxed
        // result unboxes at the use site as usual. The fallback takes the left's
        // slot like any other argument, so `Long? ?: 5` boxes a Long (#2727).
        val right: Term =
          if (right0.isBasicType && !leftNonNull.isBasicType) Boxing.boxForSlot(bodyContext.table, right0, leftT)
          else right0
        // Compare against the right operand's non-null core: a nullable fallback
        // (`a ?: b` where both are T?) is valid and yields a nullable result
        // (computed below), which also makes chained `a ?: b ?: c` type-check.
        val rightNonNull: Type = right.`type` match {
          case n: NullableType => boxedInner(n.innerType)
          case tv: TypeVariableType if tv.nullability == Nullability.Nullable => tv.nonNullView
          case other => other
        }
        // `o ?: 5` with `o: Comparable[String]?` boxes 5 to an `Integer`, whose own view
        // is `Comparable[Integer]`: the erasure fits, the arguments do not (#2649).
        if (leftT.isBasicType || (!leftNonNull.isBottomType && (!TypeRules.isAssignable(leftNonNull, rightNonNull) ||
            TypeRelations.ownViewRejects(bodyContext.table, leftNonNull, rightNonNull)))) {
          bodyContext.report(INCOMPATIBLE_OPERAND_TYPE, node, node.symbol, Array[Type](leftT, right0.`type`))
          None
        } else {
          // When the fallback can't be null, the whole expression can't be
          // null either: T? ?: T yields T, and a nullable type variable
          // yields its non-null view
          def definitelyNonNull(t: Type): Boolean = t match {
            case _: NullableType => false
            case t if t.isNullType => false
            case tv: TypeVariableType => tv.nullability == Nullability.NonNull
            case _ => true
          }
          val resultType = leftT match {
            case n: NullableType if definitelyNonNull(right.`type`) => boxedInner(n.innerType)
            case tv: TypeVariableType if tv.nullability == Nullability.Nullable && definitelyNonNull(right.`type`) =>
              tv.nonNullView
            case t => t
          }
          Some(new BinaryTerm(ELVIS, resultType, left, right))
        }
      }
    } yield result

  /**
   * Non-null assertion expr!!: strips one level of nullability, trading a
   * possible NullPointerException at the assertion site. Primitives can't
   * be null, so the assertion is a no-op for them.
   */
  def typeNotNullAssertion(node: AST.NotNullAssertion, context: LocalContext): Option[Term] =
    if (onion != null) Option(onion.typeNotNullAssertion(node, context)) else standInTypeNotNullAssertion(node, context)

  private def standInTypeNotNullAssertion(node: AST.NotNullAssertion, context: LocalContext): Option[Term] =
    typed(node.term, context).map { target =>
      target.`type` match {
        case n: NullableType => new NonNullAssert(target, n.innerType)
        case tv: TypeVariableType if tv.nullability == Nullability.Nullable =>
          new NonNullAssert(target, tv.nonNullView)
        case bt if bt.isBasicType => target
        case t if t.isNullType =>
          // null!! always throws; type as Object so the expression stays usable
          new NonNullAssert(target, bodyContext.rootClass)
        case other =>
          // Platform / non-null reference values still get the runtime check
          new NonNullAssert(target, other)
      }
    }

  def typeCast(node: AST.Cast, context: LocalContext): Option[Term] =
    if (onion != null) Option(onion.typeCast(node, context)) else standInTypeCast(node, context)

  private def standInTypeCast(node: AST.Cast, context: LocalContext): Option[Term] = node.src match {
    // A lambda takes its type from its target, so `(() -> ...) as Runnable` must
    // type the lambda against the cast destination -- enabling SAM conversion to
    // a functional interface (a bare lambda would default to onion.FunctionN).
    case _: AST.ClosureExpression =>
      typing.mapFrom(node.to, bodyContext.mapper).flatMap { destination =>
        typed(node.src, context, destination).flatMap { term =>
          if (!standInIsValidCast(term.`type`, destination)) {
            bodyContext.report(INCOMPATIBLE_TYPE, node, destination, term.`type`, SemanticErrorReporter.CastSource(null, false))
            None
          } else {
            Some(new AsInstanceOf(term, destination))
          }
        }
      }
    case _ =>
      typed(node.src, context).flatMap { term =>
        typing.mapFrom(node.to, bodyContext.mapper).flatMap { destination =>
          if (term.`type` == BasicType.VOID) {
            // A void call has no value to cast (#2891).
            bodyContext.report(IS_NOT_BOXABLE_TYPE, node.src, term.`type`)
            None
          } else if (!standInIsValidCast(term.`type`, destination)) {
            // `!!` cannot fix a nullable cast that is rejected here: the non-null value
            // does not cast either. Report that type, so its own hint shows (#2309, #2388).
            // The message still shows the `?`, and a List/array hint stays null-safe (`xs!!`).
            val (reported, nullable) = term.`type` match {
              case n: NullableType if !standInIsValidCast(n.innerType, destination) => (n.innerType, true)
              case other => (other, false)
            }
            val name = node.src match {
              case id: AST.Id => id.name
              case _ => null
            }
            bodyContext.report(INCOMPATIBLE_TYPE, node, destination, reported, SemanticErrorReporter.CastSource(name, nullable))
            None
          } else {
            // `[] as List[Contact]` and `[:] as Map[K, V]` type an empty literal: there is no
            // element whose type the cast takes on trust, so they do not warn.
            val emptyLiteral = node.src match {
              case l: AST.ListLiteral => l.elements.isEmpty
              case m: AST.MapLiteral => m.entries.isEmpty
              case _ => false
            }
            if (!node.synthetic && !emptyLiteral && isUncheckedCast(term.`type`, destination)) {
              // The reporter's file is whichever unit last set it; name this cast's own (#2848).
              bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
              bodyContext.warningReporter.uncheckedCast(node.location, term.`type`.displayName, destination.displayName)
            }
            Some(standInCastTerm(term, destination))
          }
        }
      }
  }

  /** `i as Long?` with `i: Int` converts the primitive first and then boxes it, as
    * `val l: Long? = i` does; a single cast would check an `Integer` against `Long` (#2730). */
  private[typing] def castTerm(term: Term, destination: Type): Term =
    if (onion != null) onion.castTerm(term, destination) else standInCastTerm(term, destination)

  private def standInCastTerm(term: Term, destination: Type): Term = (term.`type`, destination) match {
    case (bt: BasicType, d: NullableType) if d.innerType.isBasicType && (bt ne d.innerType) =>
      new AsInstanceOf(new AsInstanceOf(term, d.innerType), destination)
    case _ => new AsInstanceOf(term, destination)
  }

  /**
   * Determine whether a cast from `source` to `destination` is statically valid.
   * Allows reference-to-reference casts along the type hierarchy, boxing/unboxing
   * between a primitive and its single boxed counterpart, and casts from Object
   * (which may fail at runtime). Rejects unrelated casts such as String -> Int.
   */
  private[typing] def isValidCast(source: Type, destination: Type): Boolean =
    if (onion != null) onion.isValidCast(source, destination) else standInIsValidCast(source, destination)

  private def standInIsValidCast(source: Type, destination: Type): Boolean = {
    if (source eq destination) return true
    (source, destination) match {
      // `?` only admits null, which passes any reference cast, so the inner types decide
      // (#2388; arrays first, #2309). `null` itself fits every nullable type, a nullable
      // primitive (`null as Int?`) too.
      case (_: NullType, _: NullableType) => true
      // A nullable primitive holds a boxed value, and a box never converts to another
      // box (`Integer as Long` fails), so `Int? as Long?` is checked as the boxes (#2542).
      case (n: NullableType, d: NullableType) if n.innerType.isBasicType && d.innerType.isBasicType =>
        n.innerType eq d.innerType
      case (n: NullableType, _) => standInIsValidCast(n.innerType, destination)
      // The same holds for a non-null box: `k as Long?` with `k: JInteger` is
      // `Integer` into a `Long` box (#2730). `k as Long` still unboxes and converts.
      case (ct: ClassType, d: NullableType) if d.innerType.isBasicType &&
          Boxing.unboxedType(bodyContext.table, ct).exists(p => p ne d.innerType) =>
        false
      case (_, n: NullableType) => standInIsValidCast(source, n.innerType)
      case (_: NullType, _: BasicType) =>
        false
      case (bt: BasicType, ct: ClassType) =>
        // The exact wrapper (`Int as JInteger`) and boxing supertypes
        // (`Int as Object` / `as Number` / `as Comparable` / `as Serializable`)
        // are all valid: codegen boxes the primitive and then checkcasts to the
        // destination. Anything the boxed value is assignable to is accepted.
        // An applied target is matched against the box's own applied view, so
        // `5 as Comparable[JInteger]` passes and `5 as Comparable[String]` does not
        // (#2561), as in the opposite direction (#2551).
        val boxed = Boxing.boxedType(bodyContext.table, bt)
        (boxed eq ct) || boxSupertypeAccepts(ct, boxed) || ct.isInstanceOf[TypeVariableType]
      case (ct: ClassType, bt: BasicType) =>
        // Codegen unboxes through `Number.xxxValue()` for a numeric primitive other than
        // Char (and checkcasts to the exact box for Boolean/Char), so a valid source is:
        // - the exact box (`Integer as Int`),
        // - a supertype of the box, narrowed then unboxed as in Java (`Number as Int`,
        //   `Serializable as Int`, `Comparable[JInteger] as Int`; #2551),
        // - another numeric box, like the primitive cast (`Integer as Long`; #2551).
        val boxed = Boxing.boxedType(bodyContext.table, bt)
        def viaNumber(t: BasicType) = numericCastTypes.contains(t)
        (boxed eq ct) || (ct eq bodyContext.rootClass) || ct.isInstanceOf[TypeVariableType] ||
          boxSupertypeAccepts(ct, boxed) ||
          (viaNumber(bt) && numericCastTypes.exists(p => Boxing.boxedType(bodyContext.table, p) eq ct))
      case (ct: ClassType, dt: ClassType) =>
        // Generics are erasure-based, so a cast between two parameterizations of
        // erasure-compatible raw classes (e.g. `List[String] as List[Object]`) is
        // valid: at runtime both are the same raw type, and the checkcast targets
        // the erased class. Comparing the raw erasures lets such casts through even
        // though invariant type arguments make neither applied type a supertype of
        // the other (Java allows this as an unchecked cast).
        def erasure(t: ClassType): ClassType = t match {
          case a: AppliedClassType => a.raw
          case _ => t
        }
        // Per JLS 5.5.1, a reference cast where one operand is a non-final
        // interface is permitted at compile time unless the OTHER operand is a
        // final class that provably does not implement that interface. A cast
        // between sibling interfaces (e.g. `Named as Aged`) is such a case: a
        // single object may implement both, so the check is deferred to the
        // runtime checkcast the codegen already emits. We still reject a cast
        // from a final class to an interface it does not implement, and between
        // two unrelated final classes.
        def isNonFinal(t: ClassType): Boolean = !Modifier.isFinal(t.modifier)
        def interfaceCastAllowed: Boolean = {
          val srcIface = ct.isInterface && isNonFinal(ct)
          val dstIface = dt.isInterface && isNonFinal(dt)
          // The operand paired with a non-final interface must not be a final
          // class that cannot possibly relate to it.
          if (dstIface && !ct.isInterface && Modifier.isFinal(ct.modifier)) false
          else if (srcIface && !dt.isInterface && Modifier.isFinal(dt.modifier)) false
          else srcIface || dstIface
        }
        // A class's own view of an interface fixes its arguments, so `b as
        // Comparable[String]` with `b: JInteger` can never succeed (#2649); JLS 5.5.1
        // rejects it too. Either direction, as a cast from the interface back is the same.
        !TypeRelations.ownViewRejects(bodyContext.table, dt, ct) &&
          !TypeRelations.ownViewRejects(bodyContext.table, ct, dt) && (
        TypeRules.isSuperType(dt, ct) || TypeRules.isSuperType(ct, dt) ||
          TypeRules.isSuperType(erasure(dt), erasure(ct)) ||
          TypeRules.isSuperType(erasure(ct), erasure(dt)) ||
          ct.isInstanceOf[TypeVariableType] || dt.isInstanceOf[TypeVariableType] ||
          interfaceCastAllowed)
      case (bt1: BasicType, bt2: BasicType) =>
        (bt1 eq bt2) || (isNumericBasic(bt1) && isNumericBasic(bt2))
      case (ct: ClassType, _: ArrayType) =>
        // A JVM array implements only Object, Serializable and Cloneable, so a cast
        // between an array and any other reference type (e.g. `List[String] as
        // String[]`) can never succeed. It used to fall through to the catch-all
        // `true` below, compiling to a checkcast that always threw ClassCastException.
        isArrayRelatedType(ct) || ct.isInstanceOf[TypeVariableType]
      case (_: ArrayType, ct: ClassType) =>
        isArrayRelatedType(ct) || ct.isInstanceOf[TypeVariableType]
      case (sa: ArrayType, da: ArrayType) =>
        // The JVM casts `A[]` to `B[]` only when the elements cast: the same primitive,
        // or reference elements that cast (#2309). Past the shorter array's dimensions,
        // its elements must be able to hold an array.
        val (se, sd) = jvmArrayShape(sa)
        val (de, dd) = jvmArrayShape(da)
        if (sd == dd) {
          if (se.isBasicType || de.isBasicType) se eq de
          else standInIsValidCast(se, de)
        } else {
          (if (sd < dd) se else de) match {
            case ct: ClassType => isArrayRelatedType(ct) || ct.isInstanceOf[TypeVariableType]
            case _ => false
          }
        }
      case _ => true
    }
  }

  /**
   * W0011 (#2665): the run-time check of `src as D` tests only D's erased class, so a type
   * argument of D, or a type-variable D, is taken on trust. Such a cast warns, as Java's
   * unchecked cast does, unless nothing is taken on trust:
   *   - every type argument of D is `Object` (with or without `?`), so the class test is all;
   *   - the value already has type D (an upcast, or the same type);
   *   - D only narrows the class and its arguments follow from the source's
   *     (`List[String] as ArrayList[String]`).
   */
  private def isUncheckedCast(source: Type, destination: Type): Boolean = {
    def strip(t: Type): Type = t match {
      case n: NullableType => n.innerType
      case other => other
    }
    def isObject(t: Type): Boolean = strip(t) match {
      case ct: ClassType => ct.name == "java.lang.Object" && !ct.isInstanceOf[TypeVariableType]
      case _ => false
    }
    val src = strip(source)
    val dst = strip(destination)
    if (src.isInstanceOf[NullType] || src.isBasicType) return false
    val takesOnTrust = dst match {
      case _: TypeVariableType => true
      case a: AppliedClassType => a.typeArguments.exists(arg => !isObject(arg))
      case _ => false
    }
    if (!takesOnTrust) false
    else if (dst.isInstanceOf[TypeVariableType]) !(src eq dst)
    else if (TypeRules.isSuperType(dst, src)) false
    else (src, dst) match {
      case (s: AppliedClassType, d: AppliedClassType) => !argumentsFollowFrom(s, d)
      case _ => true
    }
  }

  // `d`'s own view of `s`'s class is `s` itself, and each of `d`'s type arguments shows up
  // in that view, so a value of class `d.raw` that is an `s` can only be a `d`.
  private def argumentsFollowFrom(s: AppliedClassType, d: AppliedClassType): Boolean = {
    val views = bodyContext.table.appliedViewsOf(d)(AppliedTypeViews.collectAppliedViewsFrom(d))
    views.collectFirst { case (raw, view) if TypeRelations.sameClass(raw, s.raw) => view } match {
      case Some(view) =>
        val viewArgs = view.typeArguments.map(_.displayName).toSeq
        viewArgs == s.typeArguments.map(_.displayName).toSeq &&
          d.typeArguments.forall(arg => viewArgs.contains(arg.displayName))
      case None => false
    }
  }

  // An array's element type and dimension count as the JVM sees them: a `T[]` whose
  // `T` is `String[]` is a `String[][]`, and an `Int?[]` is an `Integer[]`. Null fits
  // any reference element, so a nullable element's non-null type is what must cast.
  private def jvmArrayShape(array: ArrayType): (Type, Int) = {
    var element: Type = array.component
    var dimension = array.dimension
    var done = false
    while (!done) element match {
      case n: NullableType =>
        element = n.innerType match {
          case bt: BasicType => Boxing.boxedType(bodyContext.table, bt)
          case other => other
        }
      case inner: ArrayType =>
        dimension += inner.dimension
        element = inner.component
      case _ =>
        done = true
    }
    (element, dimension)
  }

  private def isArrayRelatedType(ct: ClassType): Boolean =
    ct.name == "java.lang.Object" || ct.name == "java.io.Serializable" || ct.name == "java.lang.Cloneable"

  // `ct` is a supertype of the box `boxed`. The box is a raw class, which an applied
  // type accepts by erasure, so an applied `ct` is matched against the box's own view
  // of that class instead: `Comparable[JInteger]` fits `Integer`, `Comparable[String]`
  // does not.
  private def boxSupertypeAccepts(ct: ClassType, boxed: ClassType): Boolean =
    TypeRelations.boxSupertypeAccepts(bodyContext.table, ct, boxed)

  // The numeric primitives codegen unboxes through `java.lang.Number` (not Char).
  private val numericCastTypes: Seq[BasicType] =
    Seq(BasicType.INT, BasicType.LONG, BasicType.SHORT, BasicType.BYTE, BasicType.FLOAT, BasicType.DOUBLE)

  private def isNumericBasic(bt: BasicType): Boolean = bt match {
    case BasicType.INT | BasicType.LONG | BasicType.SHORT | BasicType.BYTE |
         BasicType.FLOAT | BasicType.DOUBLE | BasicType.CHAR => true
    case _ => false
  }

  def typeIsInstance(node: AST.IsInstance, context: LocalContext): Option[Term] =
    if (onion != null) Option(onion.typeIsInstance(node, context)) else standInTypeIsInstance(node, context)

  private def standInTypeIsInstance(node: AST.IsInstance, context: LocalContext): Option[Term] =
    for {
      target <- typed(node.target, context)
      destinationType <- typing.mapFrom(node.typeRef, bodyContext.mapper)
      operand <-
        if (target.`type` == BasicType.VOID) {
          // A void call leaves nothing on the stack to test.
          bodyContext.report(SemanticError.IS_NOT_BOXABLE_TYPE, node.target, target.`type`)
          None
        } else Some(target)
    } yield {
      // `instanceof` tests a reference; a primitive operand is tested boxed.
      new InstanceOf(Boxing.asReference(bodyContext.table, operand), destinationType)
    }

  private def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)
}
