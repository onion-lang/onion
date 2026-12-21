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
 * The rendering is written in Onion (`OnionTypeForms.on`, see [[TypeForms]]).
 */
object TypeFormatting {

  /** Whether `tp` is a source file's synthetic top-level container (`<file>Main`). */
  def isTopLevelContainer(tp: TypedAST.Type): Boolean = tp match {
    case cd: ClassDefinition => cd.isTopLevelContainer
    case _ => false
  }

  /**
   * A method as a diagnostic names it: `Owner::name` for a static method (how Onion writes
   * a static call), `Owner.name` for an instance method (how a call on a value reads; #2605),
   * `String.shout` for an extension method (#2846), or just `name` for a top-level function,
   * whose owner is a synthetic class the user never wrote.
   */
  def methodReference(owner: TypedAST.ClassType, name: String, isStatic: Boolean = true): String =
    TypeForms.inOnion.methodReference(owner, name, isStatic)

  /** [[methodReference]] for `m`, with `::` or `.` chosen by whether `m` is static. */
  def methodReference(m: TypedAST.Method): String =
    methodReference(m.affiliation, m.name, onion.compiler.Modifier.isStatic(m.modifier))

  /**
   * The name the user wrote for a method. A default argument is computed by a synthesized
   * method (`f$default$1$A`); a diagnostic, `--effects` or a runtime frame names it after
   * the method it belongs to (`f`), never under a name the user did not write (#2548).
   */
  def sourceMethodName(name: String): String = TypeForms.inOnion.sourceMethodName(name)

  /** Like [[sourceForm]], but an array of a boxed wrapper keeps the name a program writes for
    * it (`JInteger[]`): `Int[]` would be a different, primitive array type. */
  def arrayWrittenForm(arr: ArrayType): String =
    componentWrittenForm(arr.component) + ("[]" * math.max(1, arr.dimension))

  def componentWrittenForm(component: TypedAST.Type): String = TypeForms.inOnion.componentWrittenForm(component)

  def sourceForm(tp: TypedAST.Type): String = TypeForms.inOnion.sourceForm(tp)
}
