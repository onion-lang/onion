### Fixed

- **`Collectors::groupingBy(e -> e.length(), () -> new TreeMap[Int, Long](), Collectors::counting())` compiles.** A `() -> ...` beside a lambda without parameter types was E0005.
- **`IntStream::range(0, 3).mapToObj(i -> "#{i}")` compiles.** The result type of an `IntFunction` was not worked out: E0000.
- **Hints:** `flags & MASK == 0` needs parentheses; `n.toString(2)` is `n.toRadix(2)`; a Java `Predicate` goes to `filter` as `p::test`; `f(x)::m` is a lambda.
