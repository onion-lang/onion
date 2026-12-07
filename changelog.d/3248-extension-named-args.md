### Fixed

- **Named arguments work on extension methods: `"s".f(y = 1, x = 4)`.**
  - Before: E0005 "a method applicable for String.f() is not found", in any order.
  - Now: they bind by name as for a class method, also when the `extension` block comes after the call.
