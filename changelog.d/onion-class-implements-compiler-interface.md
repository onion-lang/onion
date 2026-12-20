### Fixed

- **An Onion class can implement an `onion.*` interface whose method returns a Scala type.**
  - Before: E0000, `List[...] is expected, but type List[...] is used`.
  - Now: it compiles; `scala.` classes are one type wherever they are named.
