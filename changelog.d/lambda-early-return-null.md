### Fixed

- **`(x: Int?) -> { if x == null { return "none" }; "v" + x }` compiles.** Before: E0001, `==` between `Int` and `null`.
  - A null check inside a lambda no longer counts for a later variable of the same name.
