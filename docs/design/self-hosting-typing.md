# Self-hosting: the typing ports

The typing parts written in Onion after those in [self-hosting.md](self-hosting.md).

**The stand-ins below are gone (2026-12-21).** The seed compiles these parts before stage 1
runs (see [self-hosting-bootstrap.md](self-hosting-bootstrap.md), "Removing the stand-ins"),
so their Scala copies were deleted. These switches no longer exist: `operators` (typing),
`assignments`, `literals`, `names`, `unqualified`, `typebodies`, `casts`, `elvis`,
`tryexpressions`, `interpolation`, `addition`, `typingchecks`, `typeviews`,
`typesubstitution`, `typerelations`, `typejoins`, `overloads`, `narrowings`,
`assignability`, `typeinference`, `specificity`, `duplicationchecks`, `lowering`, `control`,
`expressiondispatch`. A missing Onion class is now an internal error. The sections below
still describe each port; read "stand-in" there as history.

## Typing: the type arguments of a generic call

Inferring a generic method's type arguments is Onion code:
`src/main/onion-late/onion/compiler/typing/OnionMethodTypeInference.on`. It unifies each
argument (and the expected return type) with the formals, collects bindings and wildcard
limits, defaults the rest to their bounds, and checks every bound. `-Donion.typeinference=scala`
forces the Scala stand-in, `GenericMethodTypeArguments`' `Constraints`. The Onion code reaches
the typing through `InferenceHost`, a small Scala class.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: which overload a call takes

Choosing among applicable overloads is Onion code:
`src/main/onion-late/onion/compiler/typing/OnionOverloadSpecificity.on`. It applies Java's
phases (fixed arity first, `null` avoids primitive slots), ranks by the instantiated and
then the declared parameter types, breaks a tie by boxing, and decides whether a static
candidate applies at all. `-Donion.specificity=scala` forces the Scala stand-in, kept in
`CallOverloadSupport`.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: string interpolation and `+`

The first expression forms typed by Onion code:

- `"a #{x} b"`: `OnionStringInterpolations.on` (`-Donion.interpolation=scala` forces the stand-in)
- `a + b`, numeric, an operator method, or concatenation: `OnionAdditions.on` (`-Donion.addition=scala`)

They reach the typing in progress through `BodyHost`, a small Scala class: typing a
subexpression, loading a class, finding a method, reporting an error. The later expression
ports share it. Each Onion part is created once per typing pass, like the Scala class it
stands beside, so its caches (`append` by type, `String.concat`) last as long.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: `try`, `synchronized`, casts, `is` and `!!`

- `try` (resources, catch clauses, finally) and `synchronized`: `OnionTryExpressions.on`
  (`-Donion.tryexpressions=scala` forces the stand-in, `TryExpressionTyping`)
- `x as T`, `x is T`, `x!!`, and whether a cast is valid at all: `OnionCasts.on`
  (`-Donion.casts=scala`; the stand-in stays in `ExpressionFormTyping`)

`BodyHost` grew what these reach: a scope of the local context, the control-flow helpers
(block typing, branch joins, statements), the catch clauses of a `try`, and W0011.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: `match`

- `match` with every kind of `case` (values, type patterns, record destructuring with nested
  patterns, regex patterns, `if` guards), the exhaustiveness check (E0042) and bare enum
  constants: `OnionMatchExpressions.on`. `ControlExpressionTyping` creates it through the
  Scala trait `SelectExpressions`; the Scala stand-in and the Scala facade are deleted.

It has no Scala host of its own. Its second class, `MatchReach`, reaches the typing state
directly: the pattern nodes of the AST, scrutinee specialization, the guard's narrowing, the
term builders a case becomes, and the error codes. It still shares `BodyHost` with the other
expression parts.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: `?:` and the operators

- `a ?: b`: `OnionElvis.on` (`-Donion.elvis=scala` forces the stand-in)
- the binary and unary operators (`==` `===` `+ - * / %` `< <= > >=` `<< >>` `& | ^`
  `&& ||` `- + ~ !`), including operator methods, `compareTo` and the narrowing `&&` and
  `||` give their right operand: `OnionOperatorTyping.on` (`-Donion.operators=scala`)

`x++` and `x--` are typed in the same class: a local, a field, a static field, an array
element, and a `List` or `Map` element (lowered like `xs[i] += 1`). The operator kinds cross into Onion as
plain values that `BodyHost` turns back into terms, so the Onion code never names a Scala
enum.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: assignments

`OnionAssignments.on` types every assignment: a local, a bare field name (through `this`,
or the class for a static field or a top-level `var`), `a[i] = v` on an array or as the
`set`/`put` call on a `List` or `Map`, `o.f = v` (or the setter `setF(v)`), and `C::f = v`.
Compound assignment `x op= v` is there too: `x = x op v`, with Java's cast back for a
`Byte`, `Short` or `Char` variable, and the receiver and index of `a[i] op= v` bound to
temps so each runs once.
`AssignmentTyping` stays as the stand-in; `-Donion.assignments=scala` forces it.

The check that a `List[E]` variable given another `Iterable[E]` should be declared
`Iterable[E]` stays in Scala for now, in the `AssignmentTyping` object, and the Onion code
reaches it through `BodyHost`.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: list and map literals

`OnionCollectionLiterals.on` types `[a, b]` and `[k: v]`. The element (key, value) type is
the expected one when every element fits it, else the elements' join; a `null` element
makes it nullable. An empty `[]` or `[:]` is typed after its siblings, from theirs.
`SimpleExpressionTypingSupport` stays as the stand-in; `-Donion.literals=scala` forces it.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: the helpers around a method call

- `OnionArgumentHelpers.on`, `OnionCallArguments.on`, `OnionCallReporting.on`, `OnionRecordCopy.on` and `OnionCallFallback.on` (the Scala stand-ins are deleted; each Scala class below only delegates):
  - named arguments, defaults, untyped lambda arguments and the written order of named
    arguments (#2767): `OnionArgumentHelpers`, beside `ArgumentHelpers`
  - checking and packing a call's arguments (varargs, Java callees, named calls):
    `OnionCallArguments`
  - E0005 and the ambiguity errors with their hints: `OnionCallReporting`
  - `p.copy()` and `p.copy(y = 9)` on a record: `OnionRecordCopy`
  - the overload for a call with untyped lambda arguments: `OnionCallFallback`, beside
    `MethodCallFallbackSupport`

They have no Scala host: three reach classes in the same file (`CallArgumentReach`,
`CallReportingReach`, `CallReach`) reach the typing state directly. One overload choice made over
Scala collections stays in `CallSupportGlue` (`CallSupports.scala`). `MethodCallTyping` holds
the Onion parts through their traits; the Scala wrapper classes are deleted.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: names, `this` and string literals

`OnionNames.on` types a bare name (a local, smart-cast when narrowed; else a field of the
current class, a zero-argument method of it, or a top-level val/var), `this` (and the
retired `self`), `.name` written without a receiver, and a string literal with its W0026
check. The E0003 hints (the qualified form, E0124 for a class name) are there too.
`SimpleExpressionTypingSupport` stays as the stand-in; `-Donion.names=scala` forces it.

## Typing: building a resolved call

- `OnionInvocationBuilder.on` (its Scala stand-in and wrapper are deleted;
  `MethodCallTyping` holds it through the `InvocationBuilder` trait): a call's method type arguments, the dictionaries a
  `[T: Trait]` method takes (an instance class, or the caller's own dictionary), and the cast
  of the result, which stays nullable after `?.`.
- Its Scala host is `InvocationBuilderHost.scala`.
- Overload applicability (`MethodResolutionSupport`) was already in Onion: `OverloadCheck` in
  `OnionOverloads.on` (`-Donion.overloads=scala`).

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: reading written types, and which rule an expression goes to

- Reading a written type (`List[String]`, `T?`, `(Int) -> Int`) and declaring type parameters:
  `OnionTypeNodes.on` (its Scala stand-in is removed: the seed compiles the late sources, and
  a missing Onion class is an internal error). It covers E0003 with its hints, E0015 for a hidden nested class,
  arity and bound checks of a type application, W0033, raw types, and the type parameter
  order and placeholder links of `[A extends B, B]`.
- Handing an expression to its typing rule: `OnionExpressionDispatch.on`
  (`-Donion.expressiondispatch=scala`, stand-in `ExpressionDispatchSupport`). Operator kinds
  cross as opaque values the host names once, when the class is created.

The written-type part has no Scala host any more: `Typing` calls it through the trait
`TypeNodeResolution`, and `OnionTypeNodes.on` reaches the typing itself (its class
`TypeNodeAccess`). What Onion cannot spell in Scala, such as a `case object` error, a Scala
collection, a by-name or varargs argument, goes through `ScalaInterop`, one small Scala object
shared by every folded part. The dispatch part keeps its host (`ExpressionDispatchHost`).

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: unqualified calls

`OnionUnqualifiedCalls.on` types a call with no receiver, `f(a, b)`. It looks in this order:

1. `old(e)` in a contract.
2. Named arguments, among the current class's methods.
3. A lambda with untyped parameters, typed once the overload is known.
4. `copy()` on a record.
5. A method of the current class, then a local holding a function, a statically
   imported function, and a top-level function of this file or another one.

What it needs from the typing pass (argument retyping, the fallbacks, building the
resolved call) comes through `UnqualifiedHost`. The Scala stand-in is deleted;
`MethodCallTyping` reaches it through the `UnqualifiedCalls` trait.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Typing: access rules, a call's receiver, and `expr.name`

- `OnionMemberAccess.on` (the Scala stand-ins are deleted; the classes named below only delegate):
  - `OnionAccessRules`: which types and members a class may reach (`internal`, protected
    through a receiver, #2900, and protected constructors through `new`, #2918). Reached
    through `MemberAccess`.
  - `OnionMethodTargets`: the receiver a method is looked up on (a primitive boxed, `Int?`
    retyped, a wildcard's bound, E0057 for a bare `[T]`, a `do[M]` step of another monad).
    Reached through `MethodCallTyping`.
  - `OnionMemberSelectionTyping`: `expr.name` as a field, a getter, then a zero-argument
    extension. Reached through `MethodCallTyping`.
- Their Scala host is `MemberAccessHost.scala`.

## Typing: declaration bodies

`OnionTypeBodies.on` walks the bodies of declarations:

- a method's body, contract clauses and parameter defaults (an `abstract` method with a
  body is an error);
- a record's synthesized and user methods, an interface's default methods;
- each enum constant, lowered to `A = new E("A", 0, ..)` in the static initializer, its
  arguments bound as `new R(..)` binds a record's;
- a script's top-level `var`/`val`, a public static field of the script class.

It reaches the typing pass through `TypeBodyHost`. `TypingBodyPass` stays as the stand-in;
`-Donion.typebodies=scala` forces it.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
