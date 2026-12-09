### Fixed

- **`"#{ 1 2 }"` and `"#{ 1; 2 }"` are now syntax errors.**
  - Before: the leftover `2` was dropped silently and the string printed `1`.
  - Now: the leftover token is reported. `#{x,5}` is unchanged for now; it is still ignored.
