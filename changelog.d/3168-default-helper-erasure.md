### Fixed

- **Two overloads over function types that both default a later parameter compile.**
  - Before: E0035 on an internal `g$default$2$B` helper.
  - Now: each overload gets its own default helper.
