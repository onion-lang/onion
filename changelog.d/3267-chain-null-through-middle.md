### Fixed

- **A `null` through `B` no longer throws in a chain `A.f(Int)`, `B.f(Int?)`, `C.f(Int)`.**
  - Before: `C.f(Int)` took over `B.f(Int?)`, so `b.f(null)` threw in the unboxing bridge.
  - Now: `b.f(null)` runs `B.f`; `C.f(Int)` still runs for an `Int` call.
