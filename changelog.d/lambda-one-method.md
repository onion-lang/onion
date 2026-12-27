### Added

- **`new Class[0]` needs no type arguments.** It is a `Class[?][]`, as is `new List[3]` a `List[?][]`. Before: E0066.

### Fixed

- **A lambda for an interface with two methods to write is always an error (E0005).** When one of the two was inherited,
  it compiled, and calling the inherited one threw `AbstractMethodError`. The hint shows the `new L { ... }` to write.
