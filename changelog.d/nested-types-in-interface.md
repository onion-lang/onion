### Added

- **An interface body may declare types.**
  - `sealed interface Res { record Ok(v: Int) conforms Res }` declares `Res.Ok`.
  - Before: a syntax error. Such a type is public.
