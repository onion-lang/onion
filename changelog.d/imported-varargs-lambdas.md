### Fixed

- **`assertAll({ -> f() }, { -> g() })` of JUnit 5 compiles** after `import { org.junit.jupiter.api.Assertions::* }`. An imported function takes lambdas for a varargs parameter of a Java interface.
  - Before: E0005; only `Assertions::assertAll(...)` worked.
