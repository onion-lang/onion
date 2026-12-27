### Breaking

- **An overload that names a type comes before one that takes anything, as in Java.** `assertThat([1, 2]).hasSize(2)` of AssertJ compiles.
  - Before: `t([1, 2])` called `t[T](x: T)` although `t[E](xs: List[? extends E])` was there, too.
  - Now: the more specific one is called. Write `t([1, 2] as Object)` for the other.
