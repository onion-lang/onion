### Fixed

- **`val name: String? = option.fold(() -> null, x -> x)` compiles.** Before: E0000, `String?` expected but `Object` used.
