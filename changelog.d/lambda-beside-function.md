### Added

- **A lambda beside a function value needs no parameter types:** `val f = filters[name] ?: s -> s`.
  - It works in the branches of `if` and `match`, and among the values of a list or a map, too.
  - Before: E0052.
- **`a.or(new Spec("first", i -> i.id == 0))` needs no `new Spec[Item]`.** The parameter's type settles the class's type arguments. Before: E0066.

### Fixed

- **`m.map { k, v -> ... }` compiles for a `Map[Int, ?]`,** as `xs.withIndex` gives for a `List[?]`. Before: E0000, "type ? is expected".
- **`cell.value = text.toDoubleOrNull() ?: text` compiles where `value` is an `Object?`.** Before: E0001; only `Object` was taken.
- **Hint:** `{ (a: Int, b: Int) -> ... }` points at `{ a, b -> ... }`.
- **Hint:** `if c { a } else b` asks for a block after `else`. It used to ask for an `if` that was there.
