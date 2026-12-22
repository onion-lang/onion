### Breaking

- **Pattern matching is written `value match { case ... => ... }`, as in Scala; `select` is removed.**
  - Before: `select x { case 1, 2: a() case s is String when s.length() > 3: b(s) else: c() }`
  - Now: `x match { case 1 | 2 => a() case s: String if s.length() > 3 => b(s) case _ => c() }`
  - `onion migrate` rewrites old code. An old `select` is a syntax error that shows the new form.
- **A small-letter name in a `case` binds the value.** Write `` case `limit` => `` to compare with a variable. `onion migrate` adds the quotes.

### Added

- **`select` and `when` are ordinary names again.** `match` is a keyword only between a value and `{`.
