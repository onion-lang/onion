### Added

- **The compiler proves contracts in ordinary code.**
  - Before: only methods of a class that used `Int` alone, without a loop, were looked at.
  - Now: top-level functions, loops, early `return`, `Long`, `Boolean`, arrays, records, fields and calls too.
  - The size of a list is followed through `add`, `clear` and `remove(position)`.
  - A broken clause comes with values: `lo = 536870914, hi = 1619001342, result = -1069547520` (`W0028`).
- **`while c invariant e { ... }` says what stays true in every round of a loop.** `for` and `foreach` take it too.
- **`@Verified` on a class or a method makes an incomplete specification an error.**
  - `ensures true` is refused: the clauses must settle the result and what the public methods answer afterwards.
  - `@Loose` on a method says that more than one outcome is meant.
- **`--contracts verify` makes a broken or unproved contract an error** (`E0136`, `E0137`).

### Changed

- **A contract that cannot be proved gives the new warning `W0048`.** The message names the missing clause and its line. A build with `--warn error` may need one more clause, or `--Wno W0048`.
- **A call that can break a `requires` gives the warning `W0028`.**
