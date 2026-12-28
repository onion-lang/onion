### Added

- **Contracts can speak of every element, and the compiler proves it.**
  - `ensures (0..<xs.length).all { i -> xs[i] == v }`. `any` and `none` work too, over ranges, arrays and lists.
  - Before: such a clause was always reported as not proved (`W0048`). Now a binary search or a sort is proved for arrays of every length: `run/VerifiedSearch.on`.
- **An example that breaks a contract shows what is in a short array:** `xs = [2, 3, 0]`.
- **An `invariant` may name the length of an array that a `val` holds:** `invariant n <= items.length`. Before: `E0110`.

### Changed

- **`@Verified` also asks what a returned array holds, and wants an `ensures` on a method that writes into one** (`E0137`).
