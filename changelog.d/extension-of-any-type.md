### Fixed

- **`extension[T] T { ... }` adds a method to every value.**
  - Before: the block compiled, but no call found its methods (E0005).
  - Now: `[1, 2].also { xs -> println(xs) }.size` works. A bound narrows it: `extension[C extends Comparable[C]] C`.
- **`extension String? { ... }` runs on a null.** `name.orText("none")` needs no check first when the receiver is written with `?`. Before: E0005 or E0070.
