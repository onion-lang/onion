### Added

- **`MethodHandle` and `VarHandle` calls work.** `length.invokeExact("abcd") as Int` uses the types written at the call,
  as in Java. Before, it compiled and threw `WrongMethodTypeException` when run.
- **An interface may have `private def` and `private static def` methods.** Only the interface's own methods call them.
- **`static { ... }` in a class has a hint:** give the `static val` its value where it is declared.
