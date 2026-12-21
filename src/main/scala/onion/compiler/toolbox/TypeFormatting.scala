package onion.compiler.toolbox

import onion.compiler.TypedAST
import onion.compiler.TypedAST.*

/**
 * Renders a type the way it is written in Onion source (e.g. `Map[String, Int]`
 * rather than the JVM form `java.util.Map[java.lang.String, java.lang.Integer]`).
 * Shared by the REPL (`:type`, result display) and the diagnostic reporter so
 * user-facing type names are consistent. `TypedAST.Type#displayName` remains the
 * JVM-oriented form used internally and in codegen.
 *
 * The compiler calls the version written in Onion (`OnionTypeForms.on`, see [[TypeForms]]);
 * the bodies here are its stand-in.
 */
object TypeFormatting {

  private val boxedToPrimitive: Map[String, String] = Map(
    "java.lang.Integer" -> "Int", "java.lang.Long" -> "Long",
    "java.lang.Double" -> "Double", "java.lang.Float" -> "Float",
    "java.lang.Boolean" -> "Boolean", "java.lang.Byte" -> "Byte",
    "java.lang.Short" -> "Short", "java.lang.Character" -> "Char"
  )

  /** A fully-qualified class name in source form: strip the package, turn nested
    * `$` into `.`, and map boxed wrappers to their Onion primitive names. */
  private def sourceClassName(fqcn: String): String =
    boxedToPrimitive.getOrElse(fqcn, {
      val dot = fqcn.lastIndexOf('.')
      val simple = if (dot >= 0) fqcn.substring(dot + 1) else fqcn
      simple.replace('$', '.')
    })

  /** Whether `tp` is a source file's synthetic top-level container (`<file>Main`). */
  def isTopLevelContainer(tp: TypedAST.Type): Boolean = tp match {
    case cd: ClassDefinition => cd.isTopLevelContainer
    case _ => false
  }

  /**
   * A method as a diagnostic names it: `Owner::name` for a static method (how Onion writes
   * a static call), `Owner.name` for an instance method (how a call on a value reads; #2605),
   * or just `name` for a top-level function, whose owner is a synthetic class the user
   * never wrote.
   */
  def methodReference(owner: TypedAST.ClassType, name: String, isStatic: Boolean = true): String = {
    val inOnion = TypeForms.inOnion
    if (inOnion != null) inOnion.methodReference(owner, name, isStatic) else standInMethodReference(owner, name, isStatic)
  }

  private def standInMethodReference(owner: TypedAST.ClassType, name: String, isStatic: Boolean): String = {
    val written = sourceMethodName(name)
    if (owner == null || isTopLevelContainer(owner)) written
    else if (extensionReceiver(owner).isDefined) s"${extensionReceiver(owner).get}.$written"
    else if (isStatic) s"${owner.name}::$written"
    else s"${owner.name}.$written"
  }

  /**
   * The receiver type an extension block's synthetic container (`Extension$String`) stands
   * for. A call to an extension method reads `"a".shout()`, so a diagnostic names it
   * `String.shout`; the container is a class the user never wrote (#2846).
   */
  private def extensionReceiver(owner: TypedAST.ClassType): Option[String] = owner match {
    case cd: ClassDefinition if cd.extensionReceiverName.isDefined => cd.extensionReceiverName
    case _ => extensionReceiverFromName(owner.name)
  }

  private def extensionReceiverFromName(className: String): Option[String] = {
    val simple = className.substring(className.lastIndexOf('.') + 1)
    if (simple.startsWith("Extension$") && simple.length > "Extension$".length)
      Some(simple.substring("Extension$".length).replace('_', '.'))
    else None
  }

  /** [[methodReference]] for `m`, with `::` or `.` chosen by whether `m` is static. */
  def methodReference(m: TypedAST.Method): String =
    methodReference(m.affiliation, m.name, onion.compiler.Modifier.isStatic(m.modifier))

  private val DefaultArgumentMethod = """(.+)\$default\$\d+(?:\$.*)?""".r

  /**
   * The name the user wrote for a method. A default argument is computed by a synthesized
   * method (`f$default$1$A`); a diagnostic, `--effects` or a runtime frame names it after
   * the method it belongs to (`f`), never under a name the user did not write (#2548).
   */
  def sourceMethodName(name: String): String = {
    val inOnion = TypeForms.inOnion
    if (inOnion != null) inOnion.sourceMethodName(name) else standInSourceMethodName(name)
  }

  private def standInSourceMethodName(name: String): String = name match {
    case DefaultArgumentMethod(method) => method
    case _ => name
  }

  /** Like [[sourceForm]], but an array of a boxed wrapper keeps the name a program writes for
    * it (`JInteger[]`): `Int[]` would be a different, primitive array type. */
  def arrayWrittenForm(arr: ArrayType): String =
    componentWrittenForm(arr.component) + ("[]" * math.max(1, arr.dimension))

  def componentWrittenForm(component: TypedAST.Type): String = {
    val inOnion = TypeForms.inOnion
    if (inOnion != null) inOnion.componentWrittenForm(component) else standInComponentWrittenForm(component)
  }

  private def standInComponentWrittenForm(component: TypedAST.Type): String = component match {
    case ct: ClassType if boxedToPrimitive.contains(ct.name) =>
      "J" + ct.name.substring(ct.name.lastIndexOf('.') + 1)
    case other => sourceForm(other)
  }

  /** `onion.Function0` .. `onion.Function10` applied to `arity + 1` type arguments. */
  private def isFunctionType(a: AppliedClassType): Boolean = {
    val n = a.raw.name
    n.startsWith("onion.Function") && n.length > "onion.Function".length &&
      n.drop("onion.Function".length).forall(_.isDigit) &&
      n.drop("onion.Function".length).toInt == a.typeArguments.length - 1
  }

  def sourceForm(tp: TypedAST.Type): String = {
    val inOnion = TypeForms.inOnion
    if (inOnion != null) inOnion.sourceForm(tp) else standInSourceForm(tp)
  }

  private def standInSourceForm(tp: TypedAST.Type): String = tp match {
    case null => "<unknown>"
    case n: NullableType =>
      n.innerType match {
        case f: AppliedClassType if isFunctionType(f) => "(" + sourceForm(f) + ")?"
        case inner => sourceForm(inner) + "?"
      }
    // `onion.FunctionN[A.., R]` is shown as the arrow the user writes (#3319).
    case a: AppliedClassType if isFunctionType(a) =>
      val params = a.typeArguments.init.toList
      val result = sourceForm(a.typeArguments.last)
      params match {
        case List(one) if !(one.isInstanceOf[AppliedClassType] && isFunctionType(one.asInstanceOf[AppliedClassType])) &&
            !one.isInstanceOf[NullableType] || params.length == 1 && one.isInstanceOf[NullableType] &&
            !one.asInstanceOf[NullableType].innerType.isInstanceOf[AppliedClassType] =>
          sourceForm(one) + " -> " + result
        case _ => params.map(sourceForm).mkString("(", ", ", ")") + " -> " + result
      }
    case a: AppliedClassType =>
      val base = sourceClassName(a.raw.name)
      if (a.typeArguments.isEmpty) base
      else base + "[" + a.typeArguments.map(sourceForm).mkString(", ") + "]"
    case arr: ArrayType => sourceForm(arr.component) + ("[]" * math.max(1, arr.dimension))
    case w: WildcardType =>
      w.lowerBound match {
        case Some(lo) => "? super " + sourceForm(lo)
        case None if w.upperBound.name == "java.lang.Object" => "?"
        case None => "? extends " + sourceForm(w.upperBound)
      }
    case bt: BasicType => bt.displayName
    case tv: TypeVariableType => tv.name
    case ct: ClassType => sourceClassName(ct.name)
    case other => sourceClassName(other.name)
  }
}
