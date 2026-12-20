### Added

- **`-Donion.bootstrap.classpathFirst=true`: a class on `-classpath` wins over the compiler's own.**
  - For building the compiler with a released compiler; `onion.*` and `scala.*` included.
  - Off by default: nothing changes for a program.

### Fixed

- **Passing a primitive array to a Java method no longer compiles a needless cast.**
  - `Arrays::copyOf(flags, n)` with a `Boolean[]` had a `checkcast` on the argument and the result.
