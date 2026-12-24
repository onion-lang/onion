### Changed

- **`Regex` functions with a pattern given as text no longer compile it on each call.** `Regex::matches(line, "...")` in a loop is as fast as with a `re"..."` literal.
- **`Strings::split`, `words` and `lines` are faster, too.** The results are the same.
