### Fixed

- **`foreach x in xs` over a `List[Int]` field no longer warns (W0015) that `x` may be null.**
  - It holds for `class A(val xs: List[Int])`, for a record's list, and for a field its class fills itself.
  - A field that is given a list Java made still warns.
