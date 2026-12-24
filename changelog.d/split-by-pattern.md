### Added

- **`"a.b".split(".")` gives the warning W0034.** `split` reads its text as a regular expression, so this gave no parts at all, silently. The warning shows what to write: `split(re"\.")`.

### Fixed

- **A name whose declaration failed causes no more errors in the lambdas that read it.**
  - Before: `val d = bogus(1)` followed by `xs.filter { n -> n == d }` also reported that `filter` was not found.
  - Now: only the error in the declaration is reported.
- **An array passed where a `List` is wanted gets a hint to write `.toList`.**
