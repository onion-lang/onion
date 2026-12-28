### Added

- **A sort can promise to keep the numbers, and the compiler proves it.**
  - `ensures xs.toList.sorted() == old(xs.toList.sorted())`: a `sort` that fills the array with zeros no longer passes.
  - It works for arrays of whole numbers and `Char` whose elements are swapped.
