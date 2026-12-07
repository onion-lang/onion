### Fixed

- **`S::s(Collections::emptyList())` and an unqualified `f(Collections::emptyList())` pick the `List` overload (#3307).**
  - Before: beside `s(List[String])` and `s(Object)`, both calls ran `s(Object)`.
  - Now: the factory's element type is taken from the slot, as in Java and as `c.f(..)` already did.
