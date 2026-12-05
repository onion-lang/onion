### Fixed

- **`xs.add("s")` on a join of `ArrayList[Int]` and `ArrayList[String]` is now a compile error.**
  - Before: it compiled, put a String into the `List[Int]`, and crashed later with "invalid type cast".
  - Now: E0005 at the call; as with Java's `List<?>`, the join still reads, removes and takes `null`.
