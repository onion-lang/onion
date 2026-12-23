### Added

- **A `tool` takes an enum as a parameter.** `tool list(dir: String, order: Order = Order::SIZE)`
  reads `--order name`.
  - Before: E0081.
  - Now: a wrong value lists the constants, and so do `--help` and `--contract` (`"choices"`).
- **An enum parameter of a tool or of `main` may be declared in another file of the module.**
  Before, `main` found only an enum of its own file (E0094).
