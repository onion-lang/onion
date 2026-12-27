### Changed

- **More errors say what to write instead.**
  - `case (a, b) =>`: write `case Pair(a, b) =>`.
  - `Outer.this` in `new L { ... }`: keep `val outer = this` outside it.
  - `m.withDefault { 0 }`: write `m.getOrPut(key) { 0 }`.
- **`5000000000L.toInt` names the number that does not fit.**
  - Before: `integer overflow`. Now: `no Int holds 5000000000`.
