### Added

- **A Java method can take a type-class dictionary that Onion fills in (#2760).**
  - Mark its trailing parameter `@onion.internal.Dictionary Numeric<T> num`; an Onion caller then writes `Agg::total(xs)`.
  - Without the mark, the same parameter stays an ordinary argument, as before.
