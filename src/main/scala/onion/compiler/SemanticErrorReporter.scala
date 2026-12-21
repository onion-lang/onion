package onion.compiler

/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */

import java.util.function.Predicate

/** Scala-facing API for the per-compilation semantic diagnostics kept in Onion. */
trait SemanticLog:
  def report(error: SemanticError, position: Location, items: Array[AnyRef]): Unit
  def getProblems: Array[CompileError]
  def problemCount: Int
  def dropAmbiguityExplainedBy(abstractOwner: AnyRef, implOwner: AnyRef, name: String, implArgs: Array[AnyRef]): Unit
  def dropMatching(start: Int, drop: Predicate[CompileError]): Unit
  def setSourceFile(sourceFile: String): Unit
  def setContext(ctx: CompilationContext): Unit
  def getContext: CompilationContext
  def enterClass(className: String): Unit
  def enterMethod(methodName: String): Unit
  def leaveMethod(): Unit
  def leaveClass(): Unit
  def setPhase(phase: String): Unit
  def resetContext(): Unit

class SemanticErrorReporter(threshold: Int):
  private val log = SemanticErrorReporter.implementation.newInstance(Int.box(threshold)).asInstanceOf[SemanticLog]
  export log.{report, getProblems, problemCount, setSourceFile, setContext, getContext,
    enterClass, enterMethod, leaveMethod, leaveClass, setPhase, resetContext}

  def dropAmbiguityExplainedBy(abstractOwner: AnyRef, implOwner: AnyRef, name: String, implArgs: Array[? <: AnyRef]): Unit =
    log.dropAmbiguityExplainedBy(abstractOwner, implOwner, name, implArgs.asInstanceOf[Array[AnyRef]])

  def dropProblemsSince(start: Int)(drop: CompileError => Boolean): Unit =
    log.dropMatching(start, error => drop(error))

object SemanticErrorReporter {
  private lazy val implementation = typing.LateClass.load("onion.compiler.OnionSemanticLog").getConstructor(classOf[Int])

  /**
   * An extra item on INCOMPATIBLE_TYPE (third) or METHOD_NOT_FOUND (ninth): the failing value
   * is a hex literal ending in `B`, which was a Byte before #2324, so the error says why.
   */
  private[compiler] case object HexDigitBHint

  /** An extra (third) item on INCOMPATIBLE_TYPE: a `do[M]` bind returned another error type than
    * the block's first bind, so the hint says to convert it with `.mapError` (#2670). */
  private[compiler] case object DoBindErrorTypeHint

  /** An extra (third) item on INCOMPATIBLE_TYPE: a `val`/`var` named `name` is initialized by a
    * call that returns `void`, so the hint says there is no value to store (#3528). */
  private[compiler] final case class VoidInitializerHint(name: String, isCall: Boolean = true)

  /** An extra (third) item on INCOMPATIBLE_TYPE: `null` went into a slot typed by a class
   *  type variable whose type argument is a primitive (`xs.add(null)` on a `List[Int]`), so
   *  the hint names the nullable type argument that accepts it (#2872). */
  private[compiler] case object PrimitiveTypeArgumentNullHint

  /** An extra (third) item on INCOMPATIBLE_TYPE: the variable `name` is a `List`, the value
   *  another `Iterable`, and declaring the variable `wider` (`Iterable[E]`) would accept it.
   *  `var xs = (1..3).map { ... }` is a `List` since #2496, so this is the migration hint. */
  private[compiler] final case class WidenToIterableHint(name: String, wider: TypedAST.Type)

  /**
   * An extra (third) item on INCOMPATIBLE_TYPE for every rejected `as` cast (#2309, #2388),
   * so no `!!` hint is offered (`!!` never makes a rejected cast valid): how the source is
   * written when it is a plain name (else null), and whether its type was nullable. The
   * List/array hint then names that variable and stays null-safe (`xs!!.toArray(..)`).
   */
  private[compiler] final case class CastSource(name: String, nullable: Boolean)

  /**
   * An extra (third) item on INCOMPATIBLE_TYPE: the value is a contract clause (`requires`,
   * `ensures`, `invariant`, `history`; the word is `keyword`) that is not a Boolean condition
   * (#2605). No cast makes an `Int` a condition, so the message shows one instead.
   */
  private[compiler] final case class ContractClauseHint(keyword: String)

  /** An extra (third) item on CANNOT_CALL_METHOD_ON_PRIMITIVE: the void value is a bare
   *  statement of a `do[M]` block, which the rewriter turned into a `bind` call (#2715). */
  private[compiler] case object DoStatementVoidHint

  /** The same, for the right side of a `<-` bind (or the final `map`) in a `do[M]` block (#3124). */
  private[compiler] case object DoBindVoidHint

  /** An extra (third) item on AMBIGUOUS_METHOD: a lambda fits two overloaded extension
   *  methods equally, so the error says how to pick one (#2447). */
  private[compiler] case object LambdaOverloadHint

  /** An extra (third) item on AMBIGUOUS_METHOD: the call's argument types (null for a
   *  lambda) and whether each candidate is varargs, so a hint can name an argument (#2845). */
  private[compiler] final case class AmbiguousCallArguments(argTypes: Array[TypedAST.Type], firstVararg: Boolean, secondVararg: Boolean)

  /** An extra (fourth) item on DUPLICATE_METHOD: the duplicate is a record component's
   *  accessor colliding with a method the record generates, so the error says so (#2391).
   *  `overridesFinal`: the accessor would instead override a final `Object` method, which no
   *  record generates (`getClass: Class`, #2512), so the error names that method. */
  private[compiler] final case class RecordComponentClash(componentType: TypedAST.Type, overridesFinal: Boolean = false, otherReturnType: Boolean = false)

  /** An extra (fourth) item on DUPLICATE_METHOD: the duplicate is a record body method
   *  `a()` that redefines component `a`'s generated accessor, so the error says so (#2396). */
  private[compiler] final case class RecordAccessorRedefined(componentType: TypedAST.Type)

  /** An extra (fourth) item on DUPLICATE_METHOD: a `static` or private record body method with
   *  the signature of the generated `equals(Object)`, `hashCode()` or `toString()`. It cannot
   *  replace the public instance method `==` and string conversion call (#2746, #2754). */
  private[compiler] final case class RecordObjectMethodClash(isStatic: Boolean)

  /** An extra (fourth) item on DUPLICATE_GENERATED_METHOD: a clause (`shape x = ...`,
   *  `derive!`) generates a no-argument method named like component `x`, whose accessor
   *  `x()` already exists (#2531). */
  private[compiler] final case class GeneratedMethodClashesComponent(componentType: TypedAST.Type)
}
