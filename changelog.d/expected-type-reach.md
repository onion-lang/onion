### Fixed

- **`val r: Result[Int, String] = xs.fold(Result::ok(0)) { r, x -> ... }` compiles.** The declared type now fills what an argument leaves open.
  - Before: E0000, because `Result::ok(0)` does not say what its error is.
  - The same holds for `Option::none()`, `Result::ok([])` and `pick(Result::ok(1)) { Result::err("x") }`.
- **`val b: Box[List[Int]]? = new Box([])` compiles**, as it does without the `?`. It was E0000.
