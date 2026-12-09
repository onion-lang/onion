### Fixed

- **`w2(x, y)` compiles for `w2[B, T extends B]` when the caller passes its own `X` and `Y extends X`.**
  - Before: E0005, "a function applicable for w2(X, Y) is not found".
  - Now: the call is accepted; an unrelated type variable is still rejected.
