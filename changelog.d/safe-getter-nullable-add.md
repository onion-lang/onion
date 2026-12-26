### Fixed

- **`e?.message()` works as `e.message()` does.** It was E0005; only `e?.message` and `e?.getMessage()` compiled.
- **`names << name` compiles for a `List[String?]` and a `String?`.** It was E0070, while `names.add(name)` worked.
