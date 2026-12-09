### Fixed

- **`new W("a", "b")` picks `W(String...)` over `W(Object...)`.**
  - Before: E0022, ambiguous; a varargs method already picked the more specific overload.
  - Now: the constructor does too.
