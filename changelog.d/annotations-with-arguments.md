### Added

- **Annotations take arguments and go on any declaration.** `@GetMapping("/users") def list(): ...`
  - Before: only a bare `@Name` before `def`, and it was never written to the class file.
  - Now: classes, records, enums, methods, constructors, fields and parameters. So JUnit, Jackson, Spring and JPA read them.
  - A wrong annotation is E0134. A bare `@Name` on a method that has no effect is the warning W0043.
- **A default in an `annotation` declaration may be any constant**: an enum constant, a class, a `static val` or another annotation.
