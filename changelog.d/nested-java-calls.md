### Fixed

- **A nested call takes the declared type, as in Java.**
  - `val m: Map[String, List[Order]] = orders.stream().collect(Collectors::groupingBy(o -> o.name(), Collectors::toList()))` compiles.
  - Before: E0000, because `toList()` gave a `List[Object]`.
- **One mistake gives one error.** A last `match` or `if` on a value that failed no longer adds E0067.
- **No false W0015** for the parts of `var (a, b) = pair` when the variables are never reassigned.
- `@Volatile var` names the modifier to write, `volatile var`.
