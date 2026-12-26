### Fixed

- **E0070 says why a null check did not help.** `if head != null { head.next }` on a `var` field now shows the way out: `val t = head; if t != null { ... }`. Before, it only told you to check for null.
- **A resource of `try` that does not compile is one error.** Before, each use of its name in the block was E0002 as well.
