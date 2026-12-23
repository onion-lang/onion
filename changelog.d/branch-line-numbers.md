### Fixed

- **A debugger and a stack trace see every line of `if` and `match`.**
  - Before: the condition of an `if` and a branch's value had no line of their own, so a
    breakpoint there never stopped.
  - Now: each condition, branch and `case` body has its line.
