### Breaking

- **`Option::of(s)` of a `String?` is an `Option[String]`.** `Result::ofNullable` and `Outcome::ofNullable` drop the null from the type too.
  - Before: `Option[String?]`, so `Option::of(s).map { x -> x.length() }` was E0070 although `x` is never null.
  - A variable put in a list for a `List[Option[String?]]` needs its type written.
