### Fixed

- **A `null` element in a `List[String]` / `Map[_, String]` literal now gets W0012.**
  - Before: `t(["x", null])` compiled silently, then crashed at the read.
  - Now: W0012 points at the `null`, as for `val s: String = null`.
