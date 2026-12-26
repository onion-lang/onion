### Added

- **`x in xs` and `x !in xs` ask whether a collection contains a value.** They work on lists, sets, ranges, arrays, strings, map keys and any class with `contains`.
- **A map has `any`, `all`, `none` and `contains`,** as a list does. `anyEntry` and `allEntries` still work.
- **`Strings::contains` takes one character:** `'e' in "hello"`.
