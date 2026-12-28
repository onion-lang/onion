### Breaking

- **An extension method that takes a function gets the lambda before one that takes an `Object`.**
  - Before: `"a".put(() -> "x")` called `put(o: Object)`, although `put(s: Supplier[String])` stood beside it.
  - Now: it calls the second, as for any other method. Write `(() -> "x") as Object` for the first.

### Fixed

- **`h.invokeExact(JLong::valueOf(9L))` passes the boxed value.**
  - Before: `WrongMethodTypeException`, because the value was unboxed.
