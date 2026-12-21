# Self-hosting: typing method calls

> **Historical.** The Scala classes, stand-ins and `-Donion.standins` switches named below are
> gone: the compiler is all Onion. The Onion files and the behaviour described are current. See
> [status and verification](self-hosting-endgame.md).

Four kinds of method call are typed in Onion:
`src/main/onion-late/onion/compiler/typing/OnionMethodCalls.on`.
Their Scala stand-ins are deleted. `MethodCallTyping` hands each call over through a trait.

| Call | Onion class | Scala trait |
|---|---|---|
| `C::m(..)`, `C::f` | `OnionStaticCalls` | `StaticCalls` |
| `m(..)` answered by a static import | `OnionStaticImportCalls` | `StaticImportCalls` |
| `super.m(..)` | `OnionSuperCalls` | `SuperCalls` |
| `obj.m(..)` | `OnionInstanceCalls` | `InstanceCalls` |
| what every call shares | `OnionMethodCallLogic` | `MethodCallLogic` |

What the Onion code decides:

- **Static calls:** the overload among the accessible ones (#2981), re-typing a generic
  argument against its slot (#232, #3307), and an untyped lambda typed after the method is
  chosen (#256, #233, #3228). Also `C::f` as a field or a zero-argument static method, and
  E0071 for `s::m()` on a local variable.
- **Static imports:** the one imported method that fits, a tie (E0006), and the sole imported
  type for a call with an untyped lambda (#2667).
- **Super calls:** the superclass method or an interface's default one (#2675), E0013 and
  abstract-method errors, and the synthetic accessor a closure calls (#2636).
- **Shared logic:** the single method of a set (E0005, E0013, E0006), method type
  arguments, the walk over candidates, the target-typed retyping before a call is built
  (#3067), `getX`/`isX` names, and the arguments typed ahead of an untyped lambda.
- **Instance calls:** accessible overloads first (#2818), then an extension, then a bean
  getter, and record `copy`.

Notes:

- The Onion code reaches the compiler itself, through `MethodCallReach` in the same file; there
  is no Scala host. What needs Scala shapes (`Option`, `Either`, `Set`, the overload choice,
  curried builders) comes from `MethodCallGlue`, a stateless Scala object. Scala lists and
  type substitutions pass through unread.
- `Type::class` (`typeClassLiteral`, added after this port began) is still Scala only.
- Callers see the same method shapes as before, so the ports of `MethodCallTyping` and the
  call diagnostics can proceed beside it.

| Check | Result |
|---|---|
| Call-related specs under `-Donion.standins=check` | 2127 pass |
| Whole suite under `-Donion.standins=check` | 16513 pass, no disagreement (16620 with the shared logic) |
| `testFull` in en and ja | 16513 pass each (16620 with the shared logic) |
