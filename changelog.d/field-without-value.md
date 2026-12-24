### Breaking

- **A field left without a value is an error, E0130.**
  - Before: `class A { val name: String }` compiled, and `name` was null.
  - Now: give it a value at the declaration or in every constructor, or declare it `String?`. `var n: Int` still starts at 0.
