package onion.compiler

import SemanticErrorReporter.*

/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */

import scala.collection.mutable.Buffer
import onion.compiler.exceptions.CompilationException

/**
 * Collects the semantic errors of a compile: the error list, duplicates, the cap and the
 * compilation context (class, method, phase). The text of each error is written in Onion
 * (`OnionSemanticMessages.on`, through [[SemanticMessages]]).
 *
 * @param threshold Maximum number of errors before throwing CompilationException
 */
class SemanticErrorReporter(threshold: Int) {
  private val problems = Buffer[CompileError]()
  private var sourceFile: String = null
  private var currentError: SemanticError = null
  private var context: CompilationContext = CompilationContext.empty

  // ========== Main report method ==========

  /** Lambdas already reported as LAMBDA_ARITY_MISMATCH. Overload resolution can type
   *  the same lambda once per candidate (`map(List)` and `map(Iterable)`), and its
   *  parameter count is wrong against every one of them alike, so one report is enough. */
  private val arityMismatchPositions = scala.collection.mutable.Set.empty[(String, Location)]

  def report(error: SemanticError, position: Location, items: Array[AnyRef]): Unit = {
    if (error == SemanticError.LAMBDA_ARITY_MISMATCH && position != null && !arityMismatchPositions.add((sourceFile, position))) return
    currentError = error
    if (error == SemanticError.AMBIGUOUS_METHOD) noteAmbiguity(position, items)

    problem(position, SemanticMessages.inOnion.render(error, items))

    // The cap counts the errors kept, not the reports: a duplicate is stored once, so counting
    // it would stop the compile below the cap and hide that it stopped (#3214).
    if (problems.length >= threshold) {
      throw new CompilationException(problems.toSeq)
    }
  }

  def getProblems: Array[CompileError] = problems.toArray

  /** Number of errors collected so far. Lets callers checkpoint before/after a
   *  speculative typing attempt (e.g. a trailing-closure body) to detect whether
   *  it reported a fresh error, so a redundant outer method-not-found can be
   *  suppressed (issue #316). */
  def problemCount: Int = problems.length

  // Each E0006's two candidates as (owner, name, parameter types), by where it was reported.
  private val ambiguities = Buffer[(String, Location, Seq[(Any, Any, Array[_])])]()

  private def noteAmbiguity(position: Location, items: Array[AnyRef]): Unit =
    val sides = items.take(2).toSeq.collect { case Array(owner, name, args: Array[_]) => (owner, name, args) }
    if sides.length == 2 then ambiguities += ((sourceFile, position, sides))

  /** Drops each E0006 whose candidates were exactly `abstractOwner`'s abstract method and its
   *  near miss `implOwner.name(implArgs)`: the E0037 that names the pair explains the call (#3494). */
  def dropAmbiguityExplainedBy(abstractOwner: Any, implOwner: Any, name: String, implArgs: Array[_]): Unit =
    val sites = ambiguities.collect {
      case (file, location, sides) if sides.forall(_._2 == name) &&
        sides.exists(s => s._1 == implOwner && s._3.sameElements(implArgs)) &&
        sides.exists(_._1 == abstractOwner) => (file, location)
    }.toSet
    if sites.nonEmpty then
      dropProblemsSince(0)(e => e.errorCode.contains("E0006") && sites.contains((e.sourceFile, e.location)))

  /** Drops the errors collected since `start` (a [[problemCount]] checkpoint) that `drop`
   *  accepts. Lets a caller keep an inner diagnostic and discard a redundant outer one (#2550). */
  def dropProblemsSince(start: Int)(drop: CompileError => Boolean): Unit = {
    val kept = problems.drop(start).filterNot(drop)
    problems.remove(start, problems.length - start)
    problems ++= kept
  }

  def setSourceFile(sourceFile: String): Unit = {
    this.sourceFile = sourceFile
  }

  // ========== Context management ==========

  /** Sets the current compilation context */
  def setContext(ctx: CompilationContext): Unit = {
    this.context = ctx
  }

  /** Gets the current compilation context */
  def getContext: CompilationContext = context

  /** Enters a class context */
  def enterClass(className: String): Unit = {
    context = context.withClass(className)
  }

  /** Enters a method context */
  def enterMethod(methodName: String): Unit = {
    context = context.withMethod(methodName)
  }

  /** Leaves the current method context */
  def leaveMethod(): Unit = {
    context = context.clearMethod
  }

  /** Leaves the current class context */
  def leaveClass(): Unit = {
    context = context.clearClass
  }

  /** Sets the compilation phase */
  def setPhase(phase: String): Unit = {
    context = context.withPhase(phase)
  }

  /** Resets the context to empty */
  def resetContext(): Unit = {
    context = CompilationContext.empty
  }

  private def problem(position: Location, message: String): Unit = {
    val errorCode = Option(currentError).map(_.errorCode)
    val ctx = if (context == CompilationContext.empty) None else Some(context)
    // Closure bodies are typed more than once (return-type inference,
    // bidirectional trials); drop exact duplicates so each problem is
    // reported a single time
    val duplicate = problems.exists(p =>
      p.sourceFile == sourceFile && p.location == position && p.message == message
    )
    if (!duplicate) {
      problems.append(CompileError(sourceFile, position, message, errorCode, ctx))
    }
  }
}

/**
 * The error-definition table and its pure helpers live on the companion object: they
 * carry no per-compilation state, and as class members the ~90-entry map with a closure
 * per entry was rebuilt for every `new SemanticErrorReporter` -- once per compilation.
 * The reporter's constructor showed up in profiles of a one-line program for that reason.
 */
object SemanticErrorReporter {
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
