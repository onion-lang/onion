### Breaking

- **An override takes the base method's parameter types exactly: `Int`, `Int?` and `JInteger` are three types.**
  - Before: `override def f(k: Int?)` over `f(k: Int)` overrode, and an unmarked one did too (W0029).
  - Now: `override` there is E0068, an abstract slot is E0037, and an unmarked one is an overload with W0030. W0029 is retired. See `docs/migration/pre-1.0.md`.
