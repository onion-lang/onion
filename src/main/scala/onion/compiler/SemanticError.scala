/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

/**
 * Semantic Error Codes for the Onion Compiler
 *
 * This object defines all semantic error types that can be reported during
 * type checking. Each error has a unique code (E0000-E0119) for identification
 * and i18n message lookup.
 *
 * == Error Categories ==
 *
 * '''Type Errors (E0000-E0001, E0027)'''
 *   - INCOMPATIBLE_TYPE: Type mismatch in assignment, return, or expression
 *   - INCOMPATIBLE_OPERAND_TYPE: Invalid operand type for operator
 *   - IS_NOT_BOXABLE_TYPE: Value cannot be boxed into the expected reference type
 *
 * '''Resolution Errors (E0002-E0006, E0021-E0022)'''
 *   - VARIABLE_NOT_FOUND, CLASS_NOT_FOUND, FIELD_NOT_FOUND, METHOD_NOT_FOUND
 *   - CONSTRUCTOR_NOT_FOUND, AMBIGUOUS_METHOD, AMBIGUOUS_CONSTRUCTOR
 *
 * '''Duplication Errors (E0007-E0012, E0025-E0026, E0029, E0053-E0054, E0084, E0097, E0102)'''
 *   - DUPLICATE_LOCAL_VARIABLE, DUPLICATE_CLASS, DUPLICATE_FIELD, DUPLICATE_METHOD
 *   - DUPLICATE_GLOBAL_VARIABLE, DUPLICATE_FUNCTION, DUPLICATE_CONSTRUCTOR
 *   - DUPLICATE_GENERATED_METHOD, DUPLICATE_TYPE_PARAMETER, CYCLIC_TYPE_ALIAS
 *   - DUPLICATE_TYPE_ALIAS, DUPLICATE_EXTENSION_METHOD, DUPLICATE_TRAIT_INSTANCE
 *   - DUPLICATE_EXTENSION_BLOCK
 *
 * '''Access Errors (E0013-E0015)'''
 *   - METHOD_NOT_ACCESSIBLE, FIELD_NOT_ACCESSIBLE, CLASS_NOT_ACCESSIBLE
 *
 * '''Inheritance Errors (E0016, E0018, E0023, E0037-E0039, E0068, E0072, E0104, E0116)'''
 *   - CYCLIC_INHERITANCE, ILLEGAL_INHERITANCE, INTERFACE_REQUIRED
 *   - UNIMPLEMENTED_ABSTRACT_METHOD, ABSTRACT_CLASS_INSTANTIATION, FINAL_METHOD_OVERRIDE
 *   - OVERRIDE_TARGET_NOT_FOUND, ABSTRACT_METHOD_WITH_BODY, OVERRIDE_RETURN_TYPE_MISMATCH, CONFLICTING_INTERFACE_DEFAULTS
 *   (E0017, E0024, E0056, E0064, E0065, E0074, E0075, and E0080 are retired codes, kept unassigned rather than reused.)
 *
 * '''Call and Value-Use Errors (E0019-E0020, E0040-E0041, E0071, E0091-E0092, E0118-E0119)'''
 *   - ILLEGAL_METHOD_CALL, CANNOT_RETURN_VALUE, CANNOT_CALL_METHOD_ON_PRIMITIVE
 *   - INVALID_METHOD_CALL_TARGET, STATIC_CALL_ON_INSTANCE, CLASS_USED_AS_VALUE
 *   - CANNOT_INSTANTIATE_PRIMITIVE_TYPE, DO_STEP_NOT_MONAD, MISSING_NUMERIC_INSTANCE
 *
 * '''Assignment and Declaration Errors (E0028, E0036, E0051-E0052, E0055, E0069, E0085, E0096)'''
 *   - LVALUE_REQUIRED, CANNOT_ASSIGN_TO_VAL, RETURN_TYPE_REQUIRED
 *   - LAMBDA_PARAM_TYPE_REQUIRED, FUNCTION_BODY_REQUIRED, VAL_REQUIRES_INITIALIZER
 *   - STATIC_METHOD_WITHOUT_BODY, PRIVATE_ABSTRACT_METHOD
 *
 * '''Generic Type Errors (E0030-E0035, E0057, E0066)'''
 *   - TYPE_NOT_GENERIC, TYPE_ARGUMENT_ARITY_MISMATCH, TYPE_ARGUMENT_MUST_BE_REFERENCE
 *   - METHOD_NOT_GENERIC, METHOD_TYPE_ARGUMENT_ARITY_MISMATCH, ERASURE_SIGNATURE_COLLISION
 *   - TYPE_PARAMETER_MAY_BE_NULL, RAW_TYPE_NOT_ALLOWED
 *
 * '''Nullability Errors (E0070)'''
 *   - NULLABLE_MEMBER_ACCESS: Member access on a value whose static type may be null
 *
 * '''Control Flow Errors (E0048-E0050, E0067, E0073, E0083, E0117)'''
 *   - BREAK_OUTSIDE_LOOP, CONTINUE_OUTSIDE_LOOP, CURRENT_INSTANCE_NOT_AVAILABLE, SELF_RETIRED
 *   - MISSING_RETURN, MAP_NOT_DIRECTLY_ITERABLE, UNREACHABLE_CATCH_CLAUSE
 *
 * '''Pattern Matching Errors (E0042-E0047)'''
 *   - NON_EXHAUSTIVE_PATTERN_MATCH, UNKNOWN_PARAMETER_NAME, DUPLICATE_ARGUMENT
 *   - POSITIONAL_AFTER_NAMED, WRONG_BINDING_COUNT, NOT_A_RECORD_TYPE
 *
 * '''Regex and Label Errors (E0058-E0060)'''
 *   - LABEL_NOT_FOUND, REGEX_PATTERN_INVALID, REGEX_GROUP_MISMATCH
 *
 * '''Record Errors (E0061-E0063, E0086)'''
 *   - RECORD_FROM_COMPONENT_UNSUPPORTED, RECORD_DERIVE_COMPONENT_UNSUPPORTED
 *   - RECORD_DERIVE_UNKNOWN_MARKER, DUPLICATE_RECORD_COMPONENT
 *
 * '''Shape and Tool Errors (E0076-E0082, E0093-E0095)'''
 *   - SHAPE_FORMAT_UNKNOWN, TOOL_UNDECLARED_EFFECT, TOOL_UNUSED_CAPABILITY
 *   - TOOL_BAD_CAPABILITY, TOOL_PARAMETER_NOT_CLI_CONVERTIBLE
 *   - DUPLICATE_TOOL_NAME, CLI_FLAG_SPELLING_COLLISION, MAIN_PARAMETER_NOT_CLI_CONVERTIBLE
 *   - MAIN_PARAMETER_MISPLACED_ARRAY
 *
 * '''Constructor Errors (E0087-E0090)'''
 *   - SECONDARY_CONSTRUCTOR_MUST_DELEGATE, CONSTRUCTOR_DELEGATION_CYCLE
 *   - CONSTRUCTOR_IN_RECORD_OR_ENUM, THIS_BEFORE_CONSTRUCTOR_DELEGATION
 *
 * '''Enum Errors (E0098-E0099)'''
 *   - ADT_ENUM_MIXES_SHARED_PARAMS, HOMOGENEOUS_ENUM_WITH_TYPE_PARAMETERS
 *
 * '''Contract Errors (E0105-E0114), and E0115'''
 *   - CONTRACTS_NOT_ENABLED, CONTRACT_NOT_PURE, CONTRACT_MISPLACED, HISTORY_NOT_PREORDER, HISTORY_BROKEN_BY_WRITE, CONTRACT_FIELD_NOT_VALUE, CONTRACT_JAVA_SUPERCLASS, HISTORY_REPRODUCED, CLOSED_PREDICATE_FALSE, SHAPE_CONTRACT_BROKEN, SUPER_CALL_ABSTRACT_METHOD
 *
 * '''Pattern Matching Errors, continued (E0100)'''
 *   - MULTIPLE_BINDING_PATTERNS_IN_CASE
 *
 * '''Lambda Errors, continued (E0101)'''
 *   - LAMBDA_ARITY_MISMATCH
 *
 * '''Duplication Errors, continued (E0102)'''
 *   - DUPLICATE_EXTENSION_BLOCK
 *
 * '''Control Flow Errors, continued (E0103)'''
 *   - FOREACH_PAIR_NOT_MAP
 *
 * == Error Message Lookup ==
 *
 * Error messages are stored in `errorMessage.properties` (English) and
 * `errorMessage_ja.properties` (Japanese). The message key format is:
 * `error.semantic.<errorName>` (e.g., `error.semantic.incompatibleType`).
 *
 * == Usage ==
 *
 * {{{
 * import onion.compiler.SemanticError._
 *
 * // Report a type error
 * reporter.report(INCOMPATIBLE_TYPE, location, expectedType, actualType)
 * }}}
 *
 * @see [[SemanticErrorReporter]] for error reporting
 * @see [[CompileError]] for error representation
 */
object SemanticError {
  case object INCOMPATIBLE_TYPE extends SemanticError(0)
  case object INCOMPATIBLE_OPERAND_TYPE extends SemanticError(1)
  case object VARIABLE_NOT_FOUND extends SemanticError(2)
  case object CLASS_NOT_FOUND extends SemanticError(3)
  case object FIELD_NOT_FOUND extends SemanticError(4)
  case object METHOD_NOT_FOUND extends SemanticError(5)
  case object AMBIGUOUS_METHOD extends SemanticError(6)
  case object DUPLICATE_LOCAL_VARIABLE extends SemanticError(7)
  case object DUPLICATE_CLASS extends SemanticError(8)
  case object DUPLICATE_FIELD extends SemanticError(9)
  case object DUPLICATE_METHOD extends SemanticError(10)
  case object DUPLICATE_GLOBAL_VARIABLE extends SemanticError(11)
  case object DUPLICATE_FUNCTION extends SemanticError(12)
  case object METHOD_NOT_ACCESSIBLE extends SemanticError(13)
  case object FIELD_NOT_ACCESSIBLE extends SemanticError(14)
  case object CLASS_NOT_ACCESSIBLE extends SemanticError(15)
  case object CYCLIC_INHERITANCE extends SemanticError(16)
  case object ILLEGAL_INHERITANCE extends SemanticError(18)
  case object ILLEGAL_METHOD_CALL extends SemanticError(19)
  case object CANNOT_RETURN_VALUE extends SemanticError(20)
  case object CONSTRUCTOR_NOT_FOUND extends SemanticError(21)
  case object AMBIGUOUS_CONSTRUCTOR extends SemanticError(22)
  case object INTERFACE_REQUIRED extends SemanticError(23)
  case object DUPLICATE_CONSTRUCTOR extends SemanticError(25)
  case object DUPLICATE_GENERATED_METHOD extends SemanticError(26)
  case object IS_NOT_BOXABLE_TYPE extends SemanticError(27)
  case object LVALUE_REQUIRED extends SemanticError(28)
  case object DUPLICATE_TYPE_PARAMETER extends SemanticError(29)
  case object TYPE_NOT_GENERIC extends SemanticError(30)
  case object TYPE_ARGUMENT_ARITY_MISMATCH extends SemanticError(31)
  case object TYPE_ARGUMENT_MUST_BE_REFERENCE extends SemanticError(32)
  case object METHOD_NOT_GENERIC extends SemanticError(33)
  case object METHOD_TYPE_ARGUMENT_ARITY_MISMATCH extends SemanticError(34)
  case object ERASURE_SIGNATURE_COLLISION extends SemanticError(35)
  case object CANNOT_ASSIGN_TO_VAL extends SemanticError(36)
  case object UNIMPLEMENTED_ABSTRACT_METHOD extends SemanticError(37)
  case object ABSTRACT_CLASS_INSTANTIATION extends SemanticError(38)
  case object FINAL_METHOD_OVERRIDE extends SemanticError(39)
  case object CANNOT_CALL_METHOD_ON_PRIMITIVE extends SemanticError(40)
  case object INVALID_METHOD_CALL_TARGET extends SemanticError(41)
  case object NON_EXHAUSTIVE_PATTERN_MATCH extends SemanticError(42)
  case object UNKNOWN_PARAMETER_NAME extends SemanticError(43)
  case object DUPLICATE_ARGUMENT extends SemanticError(44)
  case object POSITIONAL_AFTER_NAMED extends SemanticError(45)
  case object WRONG_BINDING_COUNT extends SemanticError(46)
  case object NOT_A_RECORD_TYPE extends SemanticError(47)
  case object BREAK_OUTSIDE_LOOP extends SemanticError(48)
  case object CONTINUE_OUTSIDE_LOOP extends SemanticError(49)
  case object CURRENT_INSTANCE_NOT_AVAILABLE extends SemanticError(50)
  case object RETURN_TYPE_REQUIRED extends SemanticError(51)
  case object LAMBDA_PARAM_TYPE_REQUIRED extends SemanticError(52)
  case object CYCLIC_TYPE_ALIAS extends SemanticError(53)
  case object DUPLICATE_TYPE_ALIAS extends SemanticError(54)
  case object FUNCTION_BODY_REQUIRED extends SemanticError(55)
  case object TYPE_PARAMETER_MAY_BE_NULL extends SemanticError(57)
  case object LABEL_NOT_FOUND extends SemanticError(58)
  case object REGEX_PATTERN_INVALID extends SemanticError(59)
  case object REGEX_GROUP_MISMATCH extends SemanticError(60)
  case object RECORD_FROM_COMPONENT_UNSUPPORTED extends SemanticError(61)
  case object RECORD_DERIVE_COMPONENT_UNSUPPORTED extends SemanticError(62)
  case object RECORD_DERIVE_UNKNOWN_MARKER extends SemanticError(63)
  case object RAW_TYPE_NOT_ALLOWED extends SemanticError(66)
  case object MISSING_RETURN extends SemanticError(67)
  case object OVERRIDE_TARGET_NOT_FOUND extends SemanticError(68)
  case object VAL_REQUIRES_INITIALIZER extends SemanticError(69)
  case object NULLABLE_MEMBER_ACCESS extends SemanticError(70)
  case object STATIC_CALL_ON_INSTANCE extends SemanticError(71)
  case object ABSTRACT_METHOD_WITH_BODY extends SemanticError(72)
  case object MAP_NOT_DIRECTLY_ITERABLE extends SemanticError(73)
  case object SHAPE_FORMAT_UNKNOWN extends SemanticError(76)
  case object TOOL_UNDECLARED_EFFECT extends SemanticError(77)
  case object TOOL_UNUSED_CAPABILITY extends SemanticError(78)
  case object TOOL_BAD_CAPABILITY extends SemanticError(79)
  case object TOOL_PARAMETER_NOT_CLI_CONVERTIBLE extends SemanticError(81)
  case object DUPLICATE_TOOL_NAME extends SemanticError(82)
  case object UNREACHABLE_CATCH_CLAUSE extends SemanticError(83)
  case object DUPLICATE_EXTENSION_METHOD extends SemanticError(84)
  case object STATIC_METHOD_WITHOUT_BODY extends SemanticError(85)
  case object DUPLICATE_RECORD_COMPONENT extends SemanticError(86)
  /**
   * A `def this` in a class that has a primary constructor does not delegate to it. The
   * primary owns the superclass call and the `val`/`var` parameter fields; a secondary
   * that goes around it leaves those fields at their defaults and reaches the superclass
   * with the wrong constructor -- `class P(val x: Int) { def this { } }` used to compile
   * and give `new P().x == 0`.
   */
  case object SECONDARY_CONSTRUCTOR_MUST_DELEGATE extends SemanticError(87)
  /** `def this(a) : this(b)` and `def this(b) : this(a)` -- a StackOverflowError at `new`. */
  case object CONSTRUCTOR_DELEGATION_CYCLE extends SemanticError(88)
  /**
   * `def this` inside a record or enum body. Both have a canonical constructor and no
   * meaning for a user-written one; the body pass never typed it, and codegen then
   * emitted the record's synthetic parameter-to-field stores against a constructor with
   * the wrong arity -- a compiler crash, not a diagnostic.
   */
  case object CONSTRUCTOR_IN_RECORD_OR_ENUM extends SemanticError(89)
  /**
   * `this` -- explicitly, or through a bare field name -- inside the argument list of a
   * `: this(...)` delegation or an `extends B(...)` super call. The object does not exist
   * yet at that point: the JVM verifier rejects a field read on `uninitializedThis`, so
   * without this check the program compiled to a class that failed to load, reported as
   * an internal error. Java's "cannot reference x before supertype constructor has been
   * called" is the same rule.
   */
  case object THIS_BEFORE_CONSTRUCTOR_DELEGATION extends SemanticError(90)
  /**
   * A bare capitalized name that resolves to a real class, used where a value is
   * expected (typically as the target of `.member`) -- the mirror image of
   * STATIC_CALL_ON_INSTANCE (E0071): `System.currentTimeMillis()` instead of
   * `System::currentTimeMillis()`. Without this, the name simply fails ordinary
   * local-variable/field lookup and is reported as the generic VARIABLE_NOT_FOUND
   * (E0002), never mentioning `::`.
   */
  case object CLASS_USED_AS_VALUE extends SemanticError(91)
  /**
   * `new` applied to a primitive type name (`new Double(1.5)`, `new Int(3)`, ...).
   * Onion's capitalized primitive names (`Double`, `Int`, `Boolean`, ...) resolve
   * declared-type positions to a `BasicType`, not a class, so without this check the
   * mismatch surfaced as the generic INCOMPATIBLE_TYPE (E0000) reporting "type Object
   * is expected, but type Double is used" -- accurate but disconnected from the actual
   * mistake, and silent about the fix (drop `new`, or construct the `J`-prefixed boxed
   * wrapper instead).
   */
  case object CANNOT_INSTANTIATE_PRIMITIVE_TYPE extends SemanticError(92)
  /**
   * Two flag parameters of a `def main` auto-CLI or a `tool` answer to the same
   * command-line flag: a flag is accepted as the parameter's own name and as its
   * kebab-case spelling (`onion.Cli.kebab`), so `parseURL` and `parseUrl` are both
   * `--parse-url` and one of them could never be set. Reported during rewriting, at the
   * second parameter. Positionals have no flag and are not checked.
   */
  case object CLI_FLAG_SPELLING_COLLISION extends SemanticError(93)
  /**
   * A top-level auto-CLI `main` parameter whose type cannot be read from the
   * command line (e.g. `List[String]`, reached for by anyone wanting a repeated
   * `--tag a --tag b` option): it is neither one of the supported scalars nor,
   * in the last position, a `String[]` rest collector. Mirrors
   * TOOL_PARAMETER_NOT_CLI_CONVERTIBLE (E0081) but for `main` itself, which also
   * accepts the `String[]` shapes a `tool` does not. Reported at the offending
   * parameter (issue #1998).
   */
  case object MAIN_PARAMETER_NOT_CLI_CONVERTIBLE extends SemanticError(94)
  /**
   * A top-level auto-CLI `main` has a `String[]` parameter that is not in a
   * supported position: not the only parameter (raw argv) and not the last
   * parameter (a rest collector preceded only by required scalars). Reported at
   * the offending `String[]` parameter rather than at the `def` (issue #1998).
   */
  case object MAIN_PARAMETER_MISPLACED_ARRAY extends SemanticError(95)
  /**
   * An abstract method (a bodyless `def`) whose access is private: either it sits
   * above the first `public:`/`protected:` section (a member with no section is
   * private) or under `private:`. A private method cannot be overridden, so it can
   * never be implemented, and the JVM rejects ACC_PRIVATE|ACC_ABSTRACT with a raw
   * ClassFormatError at class-load time (issue #2012).
   */
  case object PRIVATE_ABSTRACT_METHOD extends SemanticError(96)
  /**
   * Two `instance` declarations for the same (trait, type) pair within one
   * compilation unit: both would lower to the same mangled class name, so the
   * second one is rejected here with a clear message instead of surfacing
   * later as an opaque duplicate-class error. Reported during rewriting, at
   * the second `instance` declaration. Cross-unit duplicates still surface as
   * a duplicate-class error, since they redefine the same class.
   */
  case object DUPLICATE_TRAIT_INSTANCE extends SemanticError(97)
  /**
   * A Scala-3-style ADT enum (one with `case` cases) also declares its own
   * shared constructor parameters (`enum Mixed(tag: String) { case A(x: Int) }`).
   * ADT enums carry fields per case only, via the generated record for each
   * case; enum-level shared parameters mixed with `case` cases is a separate,
   * unimplemented feature, not an oversight to silently ignore.
   */
  case object ADT_ENUM_MIXES_SHARED_PARAMS extends SemanticError(98)
  /**
   * A homogeneous enum (no `case` cases) declares type parameters
   * (`enum Color[T] { RED, GREEN }`). A homogeneous enum compiles to a
   * `java.lang.Enum`, which the JVM does not allow to be generic; only an ADT
   * enum (one with `case` cases, desugared to a sealed interface + records) can
   * be generic. Reported during rewriting (#311).
   */
  case object HOMOGENEOUS_ENUM_WITH_TYPE_PARAMETERS extends SemanticError(99)
  /**
   * A `select` case's comma-joined pattern list has 2+ alternatives where at
   * least one is a type pattern, destructuring pattern, regex pattern, or bare
   * binding pattern. Each of those introduces its own binding/cast; the generated
   * code can only use one, so whichever alternative wasn't recorded could match
   * at runtime and then be miscast to the recorded one's type (#2105). Write
   * each such alternative as its own `case` clause instead.
   */
  case object MULTIPLE_BINDING_PATTERNS_IN_CASE extends SemanticError(100)

  /**
   * A lambda's parameter count differs from that of the function type expected for it
   * (`m.filter { e -> ... }` where Map's filter takes a `(key, value)` function).
   * Arguments: lambda parameter count, expected function type, its parameter count.
   */
  case object LAMBDA_ARITY_MISMATCH extends SemanticError(101)

  /**
   * Two `extension` blocks for the same receiver type within one compilation
   * unit (the exact same concrete instantiation, e.g. `List[Int]` twice, or
   * the same non-generic type split across two blocks): both would lower to
   * the same mangled container class name (`Extension$...`), so the second
   * one is rejected here with a clear message naming the receiver type,
   * instead of surfacing later as an opaque duplicate-class error followed by
   * a misleading "method not found" on every member the rejected block
   * declared (issue #2204). Reported during rewriting, mirroring
   * DUPLICATE_TRAIT_INSTANCE's treatment of a duplicate `instance`.
   * Cross-unit duplicates still surface as a duplicate-class error, since
   * they redefine the same class.
   */
  case object DUPLICATE_EXTENSION_BLOCK extends SemanticError(102)

  /**
   * `foreach (a, b) in xs` where `xs` is not a Map. The parser rewrites the pair form
   * to a walk over `xs.entrySet()`, so a List of records used to report
   * "entrySet() not found" and "operator + for K, V" -- names the user never wrote
   * (issue #2301).
   */
  case object FOREACH_PAIR_NOT_MAP extends SemanticError(103)

  /**
   * A method (or a record component's accessor) overrides an inherited one with a different
   * return type where either is primitive: `area(): Int` over `area(): Integer` or
   * `area(): Double`. The JVM matches overrides by descriptor and no bridge is emitted, so
   * calls through the supertype ran the inherited method instead (issue #2372).
   */
  case object OVERRIDE_RETURN_TYPE_MISMATCH extends SemanticError(104)
  /**
   * A contract clause (`requires`, `ensures`, `invariant`, `history`) in a program compiled
   * with `--contracts off`, the default. It is an error rather than being ignored: a contract
   * that silently does nothing is worse than none (RFC #2557).
   */
  case object CONTRACTS_NOT_ENABLED extends SemanticError(105)
  /**
   * A contract expression that is not pure: it does I/O, writes memory, or calls something the
   * effect inference cannot vouch for. A contract states what holds; it may not change anything.
   */
  case object CONTRACT_NOT_PURE extends SemanticError(106)
  /** `old(e)` somewhere other than an `ensures` or a `history` (RFC #2557). */
  case object CONTRACT_MISPLACED extends SemanticError(107)
  /**
   * A `history` that is not a preorder (RFC #2557, design 3.3): not reflexive or not transitive,
   * so checking one call at a time would not check the whole life of the object.
   */
  case object HISTORY_NOT_PREORDER extends SemanticError(108)
  /**
   * A write to a field that can break a `history` on it (RFC #2557, design 4.1): the history says
   * the field never decreases (or never increases, or never changes) and this write can do that.
   * Reported only when the syntax settles it; anything else is left to the prover.
   */
  case object HISTORY_BROKEN_BY_WRITE extends SemanticError(109)
  /**
   * An `invariant` or `history` that names a field holding a mutable object (design 3.2, rule 1):
   * the field can change without the owner's code running, so the clause cannot be checked one
   * call at a time.
   */
  case object CONTRACT_FIELD_NOT_VALUE extends SemanticError(110)
  /** A class with an `invariant` or `history` that extends a Java class other than `Object` (design 3.2, rule 4). */
  case object CONTRACT_JAVA_SUPERCLASS extends SemanticError(111)
  /**
   * A history counterexample that was reproduced by running the compiled code (design 7.4): from
   * the values the solver found, the method really breaks the history. Raised by the
   * HistoryRepro phase, not the typer.
   */
  case object HISTORY_REPRODUCED extends SemanticError(112)
  /**
   * A closed predicate (a no-argument `static def` returning Boolean with an `ensures` clause) that
   * is false, or throws, when the build runs it (design 7.2). The replacement for a false `example`.
   */
  case object CLOSED_PREDICATE_FALSE extends SemanticError(113)
  /**
   * A `Shape` whose round-trip fails for a value it says it can print (design 5.1): `parse(print(v))`
   * is not `Ok(v)` although `canPrint()` and `printable(v)` hold. Raised by the ShapeContract phase.
   */
  case object SHAPE_CONTRACT_BROKEN extends SemanticError(114)
  /**
   * `super.f()` where the superclass's `f` has no body: the call compiled, then failed at run time with
   * AbstractMethodError (issue #2656). Java rejects it as well.
   */
  case object SUPER_CALL_ABSTRACT_METHOD extends SemanticError(115)
  /**
   * A concrete class inherits two or more unrelated interface defaults for one method and does not
   * override it: the call compiled, then threw AbstractMethodError (issue #2835). Java rejects the
   * class as well.
   */
  case object CONFLICTING_INTERFACE_DEFAULTS extends SemanticError(116)
  /**
   * `self`, the retired spelling of `this` (RFC #2788, issue #2737). It still parses as the current
   * instance, so every use in a file is reported at once, and `onion migrate` rewrites each one.
   * It takes precedence over E0050 in static code.
   */
  case object SELF_RETIRED extends SemanticError(117)
  /**
   * A do-block step that is not a value of the monad: the right side of `x <- e`, or a bare
   * statement. One code whatever the step's type (issue #3411); it used to borrow E0040 or
   * E0005 from the `bind` call the rewriter makes.
   */
  case object DO_STEP_NOT_MONAD extends SemanticError(118)
  /**
   * `sum` (or another call whose type parameter is bound by the built-in `Numeric`) on elements that
   * have no `Numeric` instance (RFC #2760). Before, it read as a missing type named `instance`.
   */
  case object MISSING_NUMERIC_INSTANCE extends SemanticError(119)
}
sealed abstract class SemanticError(val code: Int) {
  /** Returns the error code in format "E0001" */
  def errorCode: String = f"E${code}%04d"
}
