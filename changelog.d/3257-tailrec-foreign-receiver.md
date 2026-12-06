### Fixed

- **`@TailRecursive` warns (W0016) when a tail call goes through another object.**
  - Before: `return mk().b(n - 1)` or `return next!!.sum2(acc)` compiled silently and could overflow the stack.
  - Now: W0016 says the call stays an ordinary call, because only calls on `this` become a loop.
