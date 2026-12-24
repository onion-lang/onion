### Breaking

- **A `match` whose record patterns look into a component must cover the other values too.**
  - Before: `w match { case W(s: String) => 5 }` compiled, and gave 0 or null for any other `W`.
  - Now: E0129, or E0042 on a sealed type. The message names what is left out, such as `Add(Num(_), Add)`.
  - Cases that cover a record together need no `case _`: `F(true, _)`, `F(false, true)`, `F(false, false)`.
