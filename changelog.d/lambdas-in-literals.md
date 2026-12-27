### Added

- **A list or a map of lambdas can stand beside another lambda in a call:** `compose([(req, next) -> next(req)], req -> "ok")`.
  Before: E0052, the parameters needed types.
- **A lambda in braces can follow `<<`:** `handlers << { e -> log(e) }`. Before: a syntax error.
- **`new` takes its type arguments from any supertype that is expected:** `val m: Map[String, Int] = new TreeMap()`.
  So does one at the end of a lambda in a call: `rooms.getOrPut(name) { new TreeMap() }`.
  Before: E0066 unless the expected type was the class itself or its direct parent.
- **`List[_]` means `List[?]`:** `case xs: List[_] => xs.size`. Before: E0003, no type `_`.
- **A date format in a string takes quoted text:** `"#{at:yyyyMMdd'T'HHmmss'Z'}"` gives `20260304T150600Z`.
  Before: "not a format".

### Fixed

- **`q.add(Option::none())` compiles inside a generic class or function,** where `q` is a `List[Option[A]]`.
  Before: E0000, `Option[Object]` instead of `Option[A]`. `Result::err("late")` as well.
- **An error on a call with a lambda says which argument is wrong.** Before, `b(3, x -> x + 1)` was shown as `b(Int)`,
  sometimes with the hint that the lambda is missing.
- **A local `val` with an error hides a top-level one of the same name.** Before, each use of it was checked against the
  outer one, with an error of its own.
- **No W0015 for `fs.fold(1) { x, f -> f(x) }`** when each `f` returns an `Int`.
- **No W0012 for `case null => null` in a `match` whose value may be null,** when the other cases give unlike types.
- **Hints:** `{ [a, b] -> ... }` points at `{ (a, b) -> ... }`; `new Thread { work() }` points at `new Thread(() -> work())`.
