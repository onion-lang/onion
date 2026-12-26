### Added

- **`new ArrayList(xs)` and `new HashMap(m)` need no type arguments.** Any Java class takes them from its arguments, as an Onion class does.
  - Before: E0066, and `new ArrayList[Int](xs)` was needed.
  - Also `new TreeSet(comparator)` and `new PriorityQueue((a: Job, b: Job) -> b.p() - a.p())`.
- **`flatMap`, `mapNotNull`, `find`, `partition` and `fold` on a `Map`.** Each takes the key and the value: `m.find { k, v -> v > 1 }`.

### Fixed

- `f(new Box(1))` finds `f(Box[Object])` when there is another `f`, as it did when there was only one.
