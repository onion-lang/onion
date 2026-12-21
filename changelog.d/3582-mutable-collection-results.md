### Breaking

- **A collection method returns a new collection you can change.**
  - Before: `xs.take(2).add(9)` or `s.union(t).add(9)` threw `UnsupportedOperationException`; `m.filterValues { ... }` did not.
  - Now: every one works, and the receiver never changes. `Colls::listOf` and the other factories stay unmodifiable.
