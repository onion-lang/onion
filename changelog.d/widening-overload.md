### Fixed

- **`f(1)` takes `f(x: Long)` when the other overload is `f(x: Object)`, as in Java.** Before: E0006. It also holds for Java's own, such as `sb.append(aByte)`.
- **`enum Op { ADD, MUL; public: ... }` parses.** Java's `;` after the constants is allowed, and so is one after a constructor.
