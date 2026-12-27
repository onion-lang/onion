### Added

- **W0047 warns when `names + name` gives a text, not a longer list.** Write `names + [name]`.

### Fixed

- **A call of a function value says which argument is wrong.** `g("a")` for a `List[String] -> Int` named only the types before.
