### Fixed

- **A local `void` function may `return` early.** Before, the `return` was E0020 when the function
  called itself or ended in an expression with a value.
