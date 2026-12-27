### Added

- **`"a".isNotEmpty` and `"a".isNotBlank` work on a String**, as `isNotEmpty` does on a List.

### Fixed

- **`people.sort(Comparator::comparing(p -> p.age()))` needs no type for `p`.**
  - Before: E0004 or E0052. Now the method that takes the comparator says what `p` is.
  - The same for nested collectors, `Collectors::groupingBy(s -> s.length(), Collectors::mapping(..))`, and for functions of your own.
- **A function held in a field takes `x -> x + 1`.** Before: E0052.
- **A call of a function that does not exist says so.** `sortBy(xs) { x -> -x }` is E0005, no longer E0052 about `x`.
