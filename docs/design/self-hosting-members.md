# Self-hosting: member references

> **Historical.** The Scala classes, stand-ins and `-Donion.standins` switches named below are
> gone: the compiler is all Onion. The Onion files and the behaviour described are current. See
> [status and verification](self-hosting-endgame.md).

How `x.name`, `x?.name` and `x?.m(..)` are typed, and how a type name is resolved, written in Onion. A part whose flag
reads "deleted" exists only in Onion now; the Scala class named only delegates (see
[self-hosting-bootstrap.md](self-hosting-bootstrap.md), "late sources"). For the others,
`-Donion.standins=check` compares the two.

| Part | Onion source | Forces the stand-in | Stand-in |
|---|---|---|---|
| Which receiver a selection reads, and what `name` is on it | `OnionMemberSelections.on` | deleted | deleted (trait `MemberSelections`) |
| `x?.name` and `x?.m(..)` | `OnionSafeNavigations.on` | deleted | deleted (trait `SafeNavigations`) |
| The type a written type name means | `OnionNameResolution.on` | deleted | `TypeNameResolver` |
| Which `extension` methods a call can mean | `OnionExtensionCandidates.on` | deleted | `ExtensionMethodFallbackSupport` |
| The call built against the chosen extension | `OnionExtensionCalls.on` | deleted | `ExtensionMethodFallbackSupport` |

The sources are under `src/main/onion-late/onion/compiler/typing/`.

## How they reach the typing

Both take a `MemberSelectionHost`, a small Scala class beside them. It types a
subexpression, finds fields and methods, builds the safe-access terms and reports errors.
The rules stay in Onion:

- a bare `[T]` receiver needs a null check (E0115); a nullable one needs `?.` (E0090)
- a primitive receiver is boxed; a nullable primitive is already its box
- an array has `length` and `size` only
- a field first, then the getters `name`, `getName`, `isName`
- `?.` on a static getter or method is E0018 (#2298)
- an untyped lambda argument is typed on a non-null view of the receiver (#3007)

`OnionNameResolution.on` implements `TypeNameResolver` for each declaration.
`NameResolutionAccess` reads the owner's imports and type parameters. A type
alias resolves its target with the alias's own imports and parameters, then
restores the caller's scope. A simple name is looked up in this order.

1. a type parameter in scope (it also shadows a `type` alias, #2510)
2. a type nested in the owner, or in a class around it, innermost first
3. a class of the module
4. the imports, explicit ones before on-demand ones (#2025), memoized per resolver

A dotted name takes the longest prefix that is a class, then its member classes. A
primitive type argument is stored as its box, so `Int -> Int` is
`Function1[Integer, Integer]`.

Extension calls go through `ExtensionHost`. `OnionExtensionCalls.on` has no Scala host of its
own: its second class, `ExtensionCallReach`, reaches the typing state directly. The rules stay
in Onion:

- a block for `List[Int]` is no candidate for a `List[String]` (#2457)
- an overload taking exactly the arguments written beats one needing a default (#2401)
- a user block shadows a builtin one; then the most specific receiver wins
- a call with untyped lambdas tries each user overload silently, keeps the fits, and
  prefers one that takes every lambda directly (#2447); the winner is remembered per
  call site (#2452)

A Scala `Option[Option[Term]]` crosses to Onion as an array: null when the case is not
handled, else one element, itself null when the error has been reported.

## Checks

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| The whole suite | passes in `en` and `ja` |
