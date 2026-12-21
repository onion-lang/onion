# Self-hosting: typing method calls

Four kinds of method call are typed in Onion:
`src/main/onion-late/onion/compiler/typing/OnionMethodCalls.on`.
Each keeps its Scala class as the stand-in, and `-Donion.standins=check` compares the two.

| Call | Onion class | Scala stand-in | Force the stand-in |
|---|---|---|---|
| `C::m(..)`, `C::f` | `OnionStaticCalls` | `StaticMethodCallSupport` | `-Donion.staticcalls=scala` |
| `m(..)` answered by a static import | `OnionStaticImportCalls` | `StaticImportMethodCallSupport` | `-Donion.staticimportcalls=scala` |
| `super.m(..)` | `OnionSuperCalls` | `SuperMethodCallSupport` | `-Donion.supercalls=scala` |
| `obj.m(..)` | `OnionInstanceCalls` | `InstanceMethodCallSupport` | `-Donion.instancecalls=scala` |
| what every call shares | `OnionMethodCallLogic` | `MethodCallTyping` | `-Donion.methodcalls=scala` |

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

- The Onion code reaches the compiler through `MethodCallHost`, a small Scala class. It turns
  Scala `Option`, `Either` and the overload choice into values Onion reads, and passes Scala
  lists and type substitutions through unread.
- `Type::class` (`typeClassLiteral`, added after this port began) is still Scala only.
- Callers see the same method shapes as before, so the ports of `MethodCallTyping` and the
  call diagnostics can proceed beside it.

| Check | Result |
|---|---|
| Call-related specs under `-Donion.standins=check` | 2127 pass |
| Whole suite under `-Donion.standins=check` | 16513 pass, no disagreement (16620 with the shared logic) |
| `testFull` in en and ja | 16513 pass each (16620 with the shared logic) |
