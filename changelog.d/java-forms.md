### Added

- **A constructor or a new array goes where a function is wanted.** `names.map(User::new)`, `stream.toArray(String[]::new)`, `Collectors::toCollection(TreeSet::new)`.
- **`Named.super.hello()` calls the default method of one interface.** `super.hello()` stays E0006 where two interfaces give one.
- **`String[]::class` and `Int[]::class` are the classes of arrays.**
- **`transient var cache: Int = 0` is left out by Java serialization.**

### Fixed

- **`java.lang.Double`, `java.lang.Long` and the like are names of classes everywhere.** They were a syntax error as a type or before `::`.
- **A `match` that names every constant of a Java enum needs no `case _`,** also when the constants have bodies. It was E0129.
- **`user.name = "a"` calls `setName` when the Java class keeps `name` private.** It was E0014.
