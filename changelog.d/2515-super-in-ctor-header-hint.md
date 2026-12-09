### Fixed

- **`def this(cap: Int): super(...)` gets a hint to use the `extends` clause.**
  - Before: `Syntax error. Encountered "super", but expecting "this"`.
  - Now: the same error plus a hint showing `class Sub(x: Int) extends Base(x)`.
