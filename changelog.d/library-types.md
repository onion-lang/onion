### Added

- **A `type` alias works across compiled code.** With `type Id = Long` in library `geo`, a program that
  imports `geo.*` can write `Id`. Before: E0003.
- **An alias can be imported by name: `import { geo.Names; geo.Table as T }`.** Before: E0003, even from
  a source file.
- **`match` takes the bare constants of any enum**, as `case DAYS =>` for a `TimeUnit`.
  - Before: E0002 when the enum came from a class file.
  - A `match` on an Onion library's enum that leaves out a constant is E0042, as in one compilation.
