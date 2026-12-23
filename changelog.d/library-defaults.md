### Fixed

- **A compiled record or class keeps the defaults of its constructor.**
  - Before: `new Endpoint("a")` for `record Endpoint(host: String, port: Int = 8080)` was E0021 when
    `Endpoint` came from a library, or from `src/` in a test.
  - Now: it compiles, as in one file. So do named arguments, `copy(port = 9)`, `new Pair("a", 1)`
    without type arguments, and `val (a, b) = pair`.
- **A function of another file or a library takes named arguments: `scale(by = 5, n = 2)`.** Before: E0005.
- **It also takes a lambda without parameter types: `each2(xs) { x -> x + 1 }`.** Before: E0052.
- **Two overloads that begin with the same parameters each keep their own default in a class file.**
  Before: a call from another program could get the other overload's default.
- **`p.copy(5, y = 9)` compiles.** Before: `copy` took only positional or only named arguments.
