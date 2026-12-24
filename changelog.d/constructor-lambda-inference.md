### Added

- **`new Lru(2, (k: String) -> k.length())` needs no type arguments.**
  - Before: E0066, so it had to be `new Lru[String, Int](...)`.
  - Now: a lambda that declares its parameter types gives them, as in a generic call.

### Fixed

- **An error inside an argument of `new Box(...)` is reported as such.**
  - Before: `new Box(nope)` said E0066, a missing type argument.
  - Now: E0002, `nope` is not found.
