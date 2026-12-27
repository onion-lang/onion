### Breaking

- **`if s?.isEmpty() ?: true { return }` settles that `s` is not null**, and so does `s?.length == 3` or `s == "a"` where it holds.
  - Before: `s.length` after it was E0070.
