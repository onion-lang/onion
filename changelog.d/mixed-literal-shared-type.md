### Breaking

- **`[new Circle(1), new Square(2)]` is a `List[Shape]` when both are a `Shape`.**
  - Before: a `List[Object]`, so `match` and method calls on the elements needed an annotation.
  - Now: the class or interface they share, in map literals too. Write `val xs: List[Object] = ...` to keep the old type.
