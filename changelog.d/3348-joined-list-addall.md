### Fixed

- **`xs.addAll(strs)` is E0005 when `xs` joins an `ArrayList[Int]` and an `ArrayList[String]`.**
  - Before: it compiled, then failed with a cast error when the `Int` list was read.
  - Now: rejected at compile time, like `xs.add("s")` (#3263). `containsAll` and `removeAll` still compile.
