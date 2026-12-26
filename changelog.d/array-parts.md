### Added

- **`a[1..3]` takes a part of an array,** and gives a new array of the same type. Before, E0000.
- **`xs.toIntArray`, `toLongArray`, `toDoubleArray` and `toByteArray`** turn a list into the array a Java method wants.

### Fixed

- **`foreach line in text.lines()` knows that `line` is a `String`.** Before, it was an `Object`. The same for other Java streams.
- **`stack.removeLast()`, `queue.pop()` and `xs.remove(0)` on numbers no longer warn (W0015).** They throw when there is no element; they never give `null`.
- **`9.downTo(0)` and `0.until(9)` say what Onion writes:** `(0..n).reversed()` and `a..<b`.
