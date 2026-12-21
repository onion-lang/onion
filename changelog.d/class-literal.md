### Added

- **`Type::class` gives a type's `java.lang.Class` object.**
  - `String::class` is a `Class[String]`, like Java's `String.class`; `Map.Entry::class` and `java.util.List::class` work too.
  - `Int::class` is `java.lang.Integer`; use `JInteger::TYPE` for `int.class`.
