package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

/**
 * `xs[i]`, `xs?[i]`, `new T[n]` and `new T[] { ... }` as the compiler calls the version written in
 * Onion (`src/main/onion-late/onion/compiler/typing/OnionConstructionTyping.on`).
 * [[ConstructionTyping]] delegates here and keeps its Scala bodies as the stand-in
 * (`-Donion.construction=scala`). A result of null means the expression failed (its error reported).
 */
trait Constructions {
  def typeIndexing(node: AST.Indexing, context: LocalContext): Term
  def typeSafeIndexing(node: AST.SafeIndexing, context: LocalContext): Term
  def typeNewArray(node: AST.NewArray, context: LocalContext): Term
  def typeNewArrayWithValues(node: AST.NewArrayWithValues, context: LocalContext): Term
}

object Constructions {
  private val chosen: Class[?] =
    if (System.getProperty("onion.construction", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionConstructionTyping")
      catch { case _: ClassNotFoundException => null }
  def create(host: ConstructionHost): Constructions =
    if (chosen == null) null
    else chosen.getConstructor(classOf[ConstructionHost]).newInstance(host).asInstanceOf[Constructions]
}

/** What the Onion construction typing reaches of the typing in progress. */
final class ConstructionHost(typing: Typing, bodyContext: TypingBodyContext, body: TypingBodyPass) {
  /** `node` typed against `expected` (null for none); null when it fails, its error reported. */
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term = body.typed(node, context, expected).orNull
  /** Every node typed; null when any fails. */
  def typedTerms(nodes: Array[AST.Expression], context: LocalContext): Array[Term] = body.typedTerms(nodes, context)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def rootClass: ClassType = bodyContext.rootClass
  def types(terms: Array[Term]): Array[Type] = body.types(terms)
  /** The method a call means; null when there is none (nothing reported). */
  def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Method =
    body.tryFindMethod(node, target, name, params).toOption.orNull

  def tryUnboxToInteger(term: Term): Term = Boxing.tryUnboxToInteger(bodyContext.table, term)
  /** The primitive a box stands for; null for any other type. */
  def unboxedType(tp: Type): BasicType = Boxing.unboxedType(bodyContext.table, tp).orNull
  def isAssignable(target: Type, source: Type): Boolean = TypeRules.isAssignable(target, source)
  def isIntegerTerm(term: Term): Boolean = term.isBasicType && term.`type`.asInstanceOf[BasicType].isInteger
  def isVoidOrBoolean(tp: Type): Boolean = (tp eq BasicType.VOID) || (tp eq BasicType.BOOLEAN)
  def intType: Type = BasicType.INT
  def isNullableTypeVariable(tp: Type): Boolean = tp match {
    case tv: TypeVariableType => tv.nullability == Nullability.Nullable
    case _ => false
  }
  def withClassOnly(tp: Type, target: Type): Type = TypeSubst.withClassOnly(tp, target)
  def withCast(term: Term, target: Type): Term = TypeSubst.withCast(term, target)
  def nullableOf(tp: Type): Type = NullableType.of(tp)

  /** The declared type `node` names, read with this body's names; null when it does not resolve (reported). */
  def mapFromDeclared(node: AST.TypeNode): Type = typing.mapFromDeclared(node, bodyContext.mapper).orNull
  def loadArray(base: Type, dimension: Int): ArrayType = typing.loadArray(base, dimension)

  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def TYPE_PARAMETER_MAY_BE_NULL: SemanticError = SemanticError.TYPE_PARAMETER_MAY_BE_NULL
  def METHOD_NOT_FOUND: SemanticError = SemanticError.METHOD_NOT_FOUND
  def NULLABLE_MEMBER_ACCESS: SemanticError = SemanticError.NULLABLE_MEMBER_ACCESS
  def INVALID_METHOD_CALL_TARGET: SemanticError = SemanticError.INVALID_METHOD_CALL_TARGET
}
