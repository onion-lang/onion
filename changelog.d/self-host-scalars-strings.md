### Changed

- **`onion.Strings` and `onion.Scalars` are now written in Onion.** Results are unchanged.
- **The null-safe library methods take a nullable value.**
  - Before: `Strings::trim(s)` with `s: String?` was E0005, although `Strings::trim(null)` returns `""`.
  - Now: it compiles. The same holds for `Codec`, `Hash`, `Text`, `Stats` and `Scalars` methods that handle `null`.

### Added

- **`Scalars::isStrictDecimal(text)` and `Scalars::integral(n, min, max)` are public.** They are the checks `Scalars::read` and `coerce` use.
