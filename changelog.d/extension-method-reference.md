### Added

- **`xs.map(String::toInt)` works, as `xs.map(String::trim)` did.** So do the other built-in methods (`String::toIntOrNull`, `List::sort`, `Double::round`) and the extension methods you write.
  - Before: E0004, "field String.toInt is not found".
- **`Int::parseInt` and `Double::isNaN` work as functions too:** `xs.fold(0, Int::sum)`.
