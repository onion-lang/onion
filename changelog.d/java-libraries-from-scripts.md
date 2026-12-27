### Fixed

- **A script's libraries are the versions it asks for.** With Logback 1.5, `LoggerFactory` came from the old slf4j inside Onion's tools, and nothing was logged.
- **`jdbi.withHandle { h -> h.createQuery(sql).mapTo(String::class).list() }` compiles.** The lambda's result was read as the wrong type parameter when an interface has more of them (`HandleCallback[T, X]`).
  - Before: E0000.
- **`assertThat("abc").startsWith("a").endsWith("c")` of AssertJ compiles.** A value whose type is unknown (`?`) has the methods of the bound it was declared with.
  - Before: E0005, `Object.endsWith`.
- **`Enum[?]` is accepted**, as is any `?` where the parameter has a bound. Before: E0000.
- **`ctx.transaction { c -> c.delete() }` of jOOQ compiles.** Before: E0006, although the other overload takes a lambda without parameters.
- **A library that cannot be fetched says why:** `repo.maven.apache.org answered HTTP 429: too many requests`. Before: `not found`, also for a busy, closed or unreachable repository.

### Changed

- **`Files::readString(path)` after `import { java.nio.file.* }` explains itself:** `Files` is `onion.Files` there, and the hint names the import to write.
