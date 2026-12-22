### Fixed

- **The error for a used `xs.sort { a, b -> ... }` names `sortedBy`.** Before: only that `void` does not fit.
- **A null check of a local `x` no longer changes the type of the field `this.x`.** Before: E0005 for a method that the field has. A checked field no longer changes a local that hides it either.
