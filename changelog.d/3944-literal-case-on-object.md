### Fixed

- **An `Int`, `Char`, `Double` or `Boolean` literal case matches a value typed `Object` or `Number`.**
  - Before: `x match { case 1 => ... }` with `x: Object` was E0000 "type Object is expected, but type Int is used".
  - Now: the literal is boxed and compared with `==`, as a `String` case is. `case 1` does not match `1L`.
