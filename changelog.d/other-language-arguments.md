### Changed

- **More habits of other languages get an answer in the error.**
  - `f(1, name: "a")` says to write `f(name = ...)`.
  - `199.5bd`, `10n` and `5ms` name `new BigDecimal("...")`, `new BigInteger("...")` and `duration"..."`.
  - `{1, 2}`, `1...3` and a default in a lambda name what to write.
  - `m[r, c]` says to write `m[r][c]` or `m.get(r, c)`.
- **`xs[-1]` gives a warning, W0041.** It always throws; the warning says to write `xs[xs.size - 1]`.
- **`[[0] * 3] * 2` gives a warning, W0042.** Both rows are one list, so a change to one shows in both.

### Added

- **`m.toMap()` copies a map.**
- **`"5".padLeft(3, "0")` pads with a text**, not only with a `Char`.
