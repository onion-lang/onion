### Added

- **A lookup that can never succeed is a warning (W0035).** `longs.contains(1)` on a `List[Long]`,
  `byId.get("7")` on a `Map[Int, V]` and `"a" in numbers` compiled and always answered "not there".
  - Write a value of the element's type, such as `longs.contains(1L)`, or turn it off with `--Wno mismatched-lookup`.

### Changed

- **Errors and warnings about null name a type as you write it:** `String?` and `List[Int]?`, no longer
  `java.lang.String?` and `java.util.List[java.lang.Integer]?`.
