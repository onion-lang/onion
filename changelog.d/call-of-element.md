### Fixed

- **`handlers[name](x)` calls the function that a variable chooses.**
  - Before: `name` was read as a type argument, E0003. Only `handlers["add"](x)` worked.
- **`m["vip"] == true` compiles when the value is an `Object`.** A `Char` compares too. Before: E0001.
- **`bits.bitCount()` is told that `bitCount` is static** and called as `Int::bitCount(...)`. Before: a missing argument.

### Added

- **`xs - ys` is a new list without the elements of `ys`,** and `xs -= [x]` drops an element. `xs - x` gets a hint.
- **`#{flags:08b}` writes a whole number in binary,** as `x` does in hexadecimal.
