### Fixed

- **A `Runnable` lambda may end in a generic call.**
  - Before: `test("x") { retry.run { println(1) } }` was E0000, "type Object is expected, but type void is used".
  - Now: the result of the last call is dropped, as in any other `void` body.
