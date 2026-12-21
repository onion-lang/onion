### Changed

- **The whole of Onion is written in Onion.** The runtime library and `onion-llm` were the last Java sources. Programs and compiled classes keep working without changes, apart from the points under Breaking.
- **The API pages in the Maven `-javadoc.jar` files come from `oniondoc`.**

### Added

- **A record can check its components.** One `def this { ... }` without parameters runs on every construction, `copy` included:

  ```onion
  record Interval(lo: Int, hi: Int) {
  public:
    def this { if lo > hi { throw new IllegalArgumentException("lo > hi") } }
  }
  ```

- **A record from a compiled Onion library destructures in `select`.** Write its dotted name: `case Interval.Closed(lo, hi): ...`.

### Fixed

- **Reflection works on a class with `throws E`, `E` a type parameter.**
  - Before: `getMethods()` threw `NoClassDefFoundError: E`.
  - Now: the class file names the bound of `E`.

### Breaking

- **`Server.Request.headers()` and `params()` return `Map[String, String]`.** They returned a raw `Map`, which could be assigned to a `Map[String, Object]`; that is now E0000.
- **`Result.Ok`, `Option.Some`, `Outcome.Ok` and the other library records no longer extend `java.lang.Record`.** This affects Java callers only: read the value with its accessor (`ok.value()`) in place of a Java record pattern.
