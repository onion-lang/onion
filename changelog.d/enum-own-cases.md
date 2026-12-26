### Added

- **`case Ok(v) =>` and `case None =>` work in a `match` without `Result.` or `Option.`.**
  - The matched type says which case is meant. This holds for any sealed type with nested cases.
  - A case without fields needs no `_:` any more: `case Closed =>`. Before: E0091.
- **Two enums in a module may have a case of the same name.**
  - Write `new A.Num(1)` and `new B.Num(2.0)`; in a `match`, `case Num(n) =>` is enough.
  - Before: E0008, duplicated class definition.

### Fixed

- **`case [] =>` matches an empty `List[String]`.** Before: E0000, `List[Object]` is not `List[String]`.
- **`doubles.addAll([1, 2])` compiles and stores `1.0` and `2.0`.** Before: E0005.
