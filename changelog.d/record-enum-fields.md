### Fixed

- **A `static val` in a record or an enum gets its value.**
  - Before: `record A(x: Int) { public: static val E: String = "hey" }` compiled, and `A::E` was `null`.
  - Now: `A::E` is `"hey"`. Instance fields are initialized too, after the components.
- **An enum with an instance field runs.** Before, `val i: Int = 5` in an enum's body was a `VerifyError`.
- **A `static val` of an enum's own type is no longer listed by `values()`.**
- **`case A(x)` matches a record that has fields in its body.** Before, the body's fields counted as components.
- **A field named like a record component or an enum constant is E0009.** Before, it was accepted.

### Added

- **A record or enum body may start with members, before any `public:`.** They are private, as in a class. Before, this was a syntax error.

### Breaking

- **A field or a `def this` in the body of an enum with `case` cases is E0121.**
  - Before: it was dropped without an error.
  - Fix: make a constant a `static def`, and put per-case data in the case.
