### Fixed

- **A debugger shows the right variables and lines.**
  - Before: listing variables could fail with `InconsistentDebugInfoException` in a loop, and a lambda showed none.
  - Now: each variable is listed only where it has a value, lambdas and constructors included, and stepping through a `foreach` returns to its own line.
  - [How to set a breakpoint](docs/tools/script-runner.md#debugging-with-breakpoints).
