### Breaking

- **After `if x == null { x = new N(1) }`, `x` is not null.**
  - Before: `x.v` was E0070 there, and right after `x = new N(1)` too.
  - Now: an assigned `var` keeps the non-null type until something may assign it again. A guard such as
    `if x == null { return }` also holds for a `var` that is assigned later, and for a top-level `var`.
  - A list made from such a `var`, `[x]`, is a `List[N]`. Write `val l: List[N?] = [x]` for the old type.
  - `if (line = next()) != null { ... }` settles it too, as `while` already did.
