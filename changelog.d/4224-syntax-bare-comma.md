### Fixed

- **A `syntax` pattern takes a bare comma between two variables: `two!(a:Expr[T], b:Expr[T])`.**
  - Before: syntax error, expecting `<ID>`; only `","` worked.
  - Now: a bare `,` is the same as `","`.
