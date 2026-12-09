### Fixed

- **`def n(x: Int?)` overrides an inherited `n(x: JInteger)`.**
  - Before: E0000 "type Int is expected, but type Int? is used", pointing at the method name.
  - Now: it compiles; both parameters are a nullable `java.lang.Integer`.
