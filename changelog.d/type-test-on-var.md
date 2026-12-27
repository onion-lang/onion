### Breaking

- **`while t is Node { t = t.left() }` compiles: `is` narrows a `var`, as it does a `val`.**
  - Before: E0005, and `(t as Node).left()` had to be written.
  - It holds until something may assign the variable, and not for one that a lambda assigns.
  - A list `[t]` made after the check is a `List[Node]`, and an overload for `Node` is chosen.
