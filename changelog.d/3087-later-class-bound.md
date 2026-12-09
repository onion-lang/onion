### Fixed

- **`Box[MyNum]` compiles above `class MyNum extends Number`.**
  - Before: in a method bound, a field type or a superclass argument, a class declared later was E0000 "Number is expected, but MyNum is used".
  - Now: declaration order no longer changes whether a type argument meets its bound.
