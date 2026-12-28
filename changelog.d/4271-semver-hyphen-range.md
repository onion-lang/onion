### Fixed

- **`SemVer::of("1.3.0").satisfies("1.2.0 - 1.4.0")` is `true` (#4271).**
  - Before: npm's hyphen range threw `IllegalArgumentException`.
  - Now: `A - B` means `>=A <=B`, so `1.2 - 1.4` takes any 1.4, as in npm.
