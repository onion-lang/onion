### Added

- **`f(xs...)` hands the elements of a list to a `T...` parameter.** Before, a list had to become an array first:
  `f(xs.toArray(new String[0]))`.
  - `xs` may be any `Iterable` or an array, and other arguments may come before it: `String::format("%s-%s", parts...)`.
  - It is E0133 where there is no `T...` parameter.

### Fixed

- **An `extension` method with a `T...` parameter takes any number of arguments.** `"a".tag("b", "c")` was E0005 for
  `def tag(xs: String...)`. So does a record: `new Tags("a", "b")` for `record Tags(names: String...)`.
- **`new Int[] {xs[0], 1}` takes a number read out of a list.** It was E0000, `Int` expected but `Int` used.
- **`a[1..3]` on an array needs no capability in a `tool`.** It was E0077, `unknown`.
