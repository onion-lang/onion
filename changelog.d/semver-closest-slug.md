### Added

- **`SemVer` compares version numbers.** `SemVer::of("1.10.0") > SemVer::of("1.9.2")`, `v.nextMinor()`, and ranges as npm and Cargo write them: `v.satisfies("^1.2")`.
- **`Text::closest("stauts", commands)`** finds the word meant, for "did you mean". `Text::distance(a, b)` counts the letters to change.
- **`Text::slug("Crème Brûlée, 2 ways!")`** is `creme-brulee-2-ways`, for an address or a file name.
