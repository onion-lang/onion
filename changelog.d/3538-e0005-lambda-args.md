### Fixed

- **E0005 names a lambda argument instead of printing an empty call.**
  - Before: `xs.sortBy { x -> x }` reported `List[Int].sortBy()`.
  - Now: it reports `List[Int].sortBy(<lambda>)`; a named argument shows as `f = <lambda>`.
