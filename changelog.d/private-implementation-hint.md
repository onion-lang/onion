### Fixed

- **E0037 says when the method is there but private.** Members before the first section are private, so `class A conforms Shape { def area(): Double = 1.0 }` implements nothing until `public:` stands before `area`.
- **A function called wrongly from inside a class shows its parameters** and the argument to mend, as a call from a function did.
- **`class M(c: String) { val s = c.trim(); public: ... }` on one line gets the hint about the field's type,** no longer one about return types.
- **`c as Int` with a `Char?` gives the character's code.** Before: `ClassCastException` at run time.
