### Fixed

- **`if t is Node` keeps the type arguments of `t`, as `case n: Node` does.**
  - For a `t: Tree[Int, String]`, `t.v().length()` compiles inside the `if`. Before: E0000 or E0057.
  - `xs is List` for an `xs: ArrayList[Int]` no longer forgets that it is an `ArrayList`.
- **After `if shape is Closeable`, `shape` is still a `Shape` too.** `shape.area()` compiles beside `shape.close()`,
  and it may be passed on as either. Before: E0005.
