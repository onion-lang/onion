package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.generics.Erasure
import onion.compiler.toolbox.Boxing

import scala.collection.mutable

private[compiler] object DuplicationChecks {
  private val emptyMethodSubst: scala.collection.immutable.Map[String, Type] =
    scala.collection.immutable.Map.empty

  private def erasedMethodDesc(method: Method): String =
    Erasure.methodDescriptor(method.returnType, method.arguments)

  // A parameter or return type as written in source, keeping `JInteger` apart from `Int`:
  // E0068's hint must show the difference that made the override miss (#2896).
  private val boxedAliases: Map[String, String] = Map(
    "java.lang.Integer" -> "JInteger", "java.lang.Long" -> "JLong", "java.lang.Double" -> "JDouble",
    "java.lang.Float" -> "JFloat", "java.lang.Boolean" -> "JBoolean", "java.lang.Byte" -> "JByte",
    "java.lang.Short" -> "JShort", "java.lang.Character" -> "JCharacter")
  private def sourceForm(tp: Type): String = tp match
    case nt: NullableType => sourceForm(nt.innerType) + "?"
    case ct: ClassType if !ct.isInstanceOf[AppliedClassType] && boxedAliases.contains(ct.name) => boxedAliases(ct.name)
    case other => onion.compiler.toolbox.TypeFormatting.sourceForm(other)

  private def primitiveAwareSuperType(implArg: Type, contractArg: Type, typing: Typing): Boolean = {
    if TypeRules.isSuperType(implArg, contractArg) then return true
    (implArg, contractArg) match
      case (bt: BasicType, ct: ClassType) if bt != BasicType.VOID &&
          typing.boxedTypeArgument(bt).name == ct.name =>
        true
      case (ct: ClassType, bt: BasicType) if bt != BasicType.VOID &&
          typing.boxedTypeArgument(bt).name == ct.name =>
        true
      // `Int?` is a nullable `java.lang.Integer`, the same slot as `JInteger` (#3179).
      case (n: NullableType, ct: ClassType) if n.innerType.isInstanceOf[BasicType] =>
        primitiveAwareSuperType(n.innerType, ct, typing)
      case _ => false
  }

  /**
   * An interface method with the name and full descriptor of a final `java.lang.Object` method
   * (`notify()V`, `getClass()Ljava/lang/Class;`) makes the interface fail to load with
   * `IncompatibleClassChangeError` (#2572). Report E0039 at the method, as a class gets.
   * A same-named method with another descriptor is a different method and stays legal.
   */
  def checkInterfaceFinalObjectOverrides(typing: Typing, clazz: ClassDefinition, fallback: Location): Unit = {
    val inOnion = DuplicationCheckers.inOnion
    inOnion.interfaceFinalObjectOverrides(new DuplicationHost(typing), clazz, fallback)
  }

  /**
   * A record skips the `java.lang.Object` contracts in [[checkOverrideContracts]], because a
   * component may be named like an Object method (`wait: Int`) and the JVM tells the two apart
   * by descriptor. A body method with the full descriptor of a final Object method (`notify()V`,
   * `getClass()Ljava/lang/Class;`) does override it, and the class then fails to load (#2533).
   * Report E0039 for exactly those; a same-named method with another descriptor still runs.
   * Only a component's own accessor (no parameters) is left to E0010 (#2518): a body overload
   * named like a component, `wait(ms: Long)` beside `wait: Int`, is checked like any other.
   */
  def checkRecordFinalObjectOverrides(
    typing: Typing,
    clazz: ClassDefinition,
    componentNames: Set[String],
    fallback: Location
  ): Unit = {
    val inOnion = DuplicationCheckers.inOnion
    inOnion.recordFinalObjectOverrides(new DuplicationHost(typing), clazz, componentNames, fallback)
  }

  def checkOverrideContracts(
    typing: Typing,
    clazz: ClassDefinition,
    fallback: Location,
    skipObject: Boolean = false,
    memberLocations: scala.collection.immutable.Map[String, Location] = scala.collection.immutable.Map.empty
  ): Unit = {
    val inOnion = DuplicationCheckers.inOnion
    inOnion.overrideContracts(new DuplicationHost(typing), clazz, fallback, skipObject, memberLocations)
  }

  /**
   * Verify that every method marked `override` actually overrides (or implements)
   * a method of the same name and an override-compatible signature declared by a
   * base class or an implemented interface. If nothing is overridden, report
   * OVERRIDE_TARGET_NOT_FOUND.
   *
   * An implementation counts as overriding a base method when they share the same
   * name and the same erased parameter descriptor, or when codegen bridges the two
   * (`BridgeMethodEmitter`): through an applied generic supertype a primitive/boxed
   * difference counts; through a non-generic one only a difference in `?`
   * (`k: Int?` for `k: Int`), with a return the bridge can pass on (#2896). Only
   * when NO base method matches is the override rejected.
   */
  def checkOverrideTargets(typing: Typing, clazz: ClassDefinition, fallback: Location): Unit = {
    val inOnion = DuplicationCheckers.inOnion
    inOnion.overrideTargets(new DuplicationHost(typing), clazz, fallback)
  }

  /**
   * Reports E0083 when catch clause `index`'s exception type is already covered by an
   * earlier clause in the same `try`, making it unreachable. Alternatives of the same
   * `catch e: A | B` clause are exempt from shadowing each other: the grammar desugars
   * them to entries sharing one body, but `block.copy(...)` in Rewriting gives each a
   * fresh object, so `eq` cannot tell them apart post-rewrite — compare the
   * (structurally-equal) source location instead, which `.copy` preserves. Shared by
   * both places a `try`/`catch` is typed: `TryExpressionTyping` (try-as-expression) and
   * `BlockElementLowering` (try-as-statement).
   *
   * `validTypes` flags which clauses actually passed the sibling "must be a Throwable"
   * check (E0000/INCOMPATIBLE_TYPE). A clause whose own type is illegal is never a real
   * shadow candidate (its "fix" of moving another clause after it is nonsensical, since
   * the illegal clause itself doesn't compile), and an illegal clause's own reachability
   * is not worth reporting on top of the type error it already has.
   */
  def checkUnreachableCatchClause(
    bodyContext: onion.compiler.typing.session.TypingBodyContext,
    recClauses: List[(AST.Argument, AST.BlockExpression)],
    catchTypes: Array[Type],
    validTypes: Array[Boolean],
    index: Int,
    argument: AST.Argument,
    argType: Type,
    catchBody: AST.BlockExpression
  ): Unit = {
    val inOnion = DuplicationCheckers.inOnion
    if (inOnion != null) {
      val shadowedBy = inOnion.shadowingCatch(recClauses.map(_._2).toArray, catchTypes, validTypes, index, argType, catchBody)
      if (shadowedBy != null) bodyContext.report(SemanticError.UNREACHABLE_CATCH_CLAUSE, argument, argType, shadowedBy)
      return
    }
    if (!validTypes(index)) return
    var j = 0
    var shadowedBy: Type = null
    while (j < index && shadowedBy == null) {
      val earlierBody = recClauses(j)._2
      if (validTypes(j) && earlierBody.location != catchBody.location && TypeRules.isSuperType(catchTypes(j), argType)) {
        shadowedBy = catchTypes(j)
      }
      j += 1
    }
    if (shadowedBy != null) {
      bodyContext.report(SemanticError.UNREACHABLE_CATCH_CLAUSE, argument, argType, shadowedBy)
    }
  }

  def checkErasureSignatureCollisions(typing: Typing, clazz: ClassDefinition, fallback: Location): Unit = {
    val inOnion = DuplicationCheckers.inOnion
    inOnion.erasureSignatureCollisions(new DuplicationHost(typing), clazz, fallback)
  }

  /** The JVM identity of a method: its name and erased descriptor. Two methods with the same
    * key cannot both be emitted into one class file. */
  def erasedSignatureKey(m: Method): (String, String) = (m.name, erasedMethodDesc(m))

  /** The JVM descriptor of a constructor (`(Ljava/lang/Object;)V`). Two constructors with
    * the same one cannot both be emitted into one class file. */
  def erasedConstructorDescriptor(c: ConstructorRef): String =
    Erasure.methodDescriptor(BasicType.VOID, c.getArgs)

  /** A concrete class whose interfaces give the same method two or more unrelated defaults, and
    * which declares or inherits no class method of that signature to settle it, is E0116. The
    * JVM finds no single maximally specific default, so the call throws AbstractMethodError
    * (#2835); javac rejects the class as "inherits unrelated defaults". A default that a more
    * specific interface overrides (`interface B conforms A`) does not count. */
  def checkConflictingInterfaceDefaults(typing: Typing, clazz: ClassDefinition, fallback: Location): Unit = {
    val inOnion = DuplicationCheckers.inOnion
    inOnion.conflictingInterfaceDefaults(new DuplicationHost(typing), clazz, fallback)
  }

  def checkAbstractMethodImplementation(typing: Typing, clazz: ClassDefinition, fallback: Location): Unit = {
    val inOnion = DuplicationCheckers.inOnion
    inOnion.abstractMethodImplementation(new DuplicationHost(typing), clazz, fallback)
  }

}
