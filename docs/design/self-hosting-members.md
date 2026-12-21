# Self-hosting: member references

How `x.name`, `x?.name` and `x?.m(..)` are typed, and how a type name is resolved, written in Onion. Each part keeps its
Scala code as the stand-in (see [self-hosting-bootstrap.md](self-hosting-bootstrap.md),
"late sources"), and `-Donion.standins=check` compares the two.

| Part | Onion source | Forces the stand-in | Stand-in |
|---|---|---|---|
| Which receiver a selection reads, and what `name` is on it | `OnionMemberSelections.on` | `-Donion.memberselections=scala` | `MemberSelectionResolutionSupport` |
| `x?.name` and `x?.m(..)` | `OnionSafeNavigations.on` | `-Donion.safenavigations=scala` | `SafeNavigationTypingSupport` |
| The type a written type name means | `OnionNameResolution.on` | `-Donion.nameresolution=scala` | `NameResolver` |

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

Type names go through `NameResolutionHost`, one per `NameResolver`. The order a simple
name is looked up in stays in Onion:

1. a type parameter in scope (it also shadows a `type` alias, #2510)
2. a type nested in the owner, or in a class around it, innermost first
3. a class of the module
4. the imports, explicit ones before on-demand ones (#2025), memoized per resolver

A dotted name takes the longest prefix that is a class, then its member classes. A
primitive type argument is stored as its box, so `Int -> Int` is
`Function1[Integer, Integer]`.

A Scala `Option[Option[Term]]` crosses to Onion as an array: null when the case is not
handled, else one element, itself null when the error has been reported.

## Checks

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| The whole suite | passes in `en` and `ja` |
