### Fixed

- **`r?.path` keeps the type arguments of `r`.** It covers a field and a method without parentheses.
  - Before: with `r: Route[String]?`, an element of `r?.path` had the type `N`, and `r?.path?.map { s -> s.length }` was E0057.
  - Now: it is a `String`, as in `r.path`.
