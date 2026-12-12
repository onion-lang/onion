### Fixed

- **A bad `$` reference in a `Regex::replace` replacement names the function and the fix.**
  - Before: `Regex::replace(s, "(a)", "$2")` failed with `index out of range: No group 2`.
  - Now: `Regex::replace: invalid replacement "$2" (No group 2); ... a literal $ is written \\$ in an Onion string`. Same for `replaceFirst` and the `re"..."` overloads.
