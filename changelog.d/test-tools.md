### Added

- **`FunSuite` has `skip`, `assertSnapshot`, `assertClose` and `timeout`.**
  - `skip("needs Docker")` leaves a test out; the summary and the JUnit report count it as skipped.
  - `assertSnapshot("receipt", text)` compares with a kept file; `onion test --update-snapshots` writes it.
- **`Bench` measures the time and memory of a piece of code.** `new Bench().measure("split") { line.split(",") }`; `compare()` ranks them.
