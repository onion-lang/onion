### Added

- **`counts[w] += 1` on a map that is still empty is a warning, W0036.**
  - Before: it compiled quietly and threw a NullPointerException on the first key. So did `groups[k] << x`.
  - Now: the warning names the way to write it, `counts[w] = (counts[w] ?: 0) + 1`.

### Fixed

- **`if k in m { val n: Int = m[k] }` no longer warns (W0015).** `m.containsKey(k)` and `m[k] != null` settle the lookup too.
- **A missing key says so.** The NullPointerException of `m["b"] + 1` now suggests `m[key] ?: default`.
