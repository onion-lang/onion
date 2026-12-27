### Breaking

- **`[1, 2.5]` is a `List[Double]`.** A whole-number literal takes the type of the numbers beside it.
  - Before: a `List[Object]`, so `[1, 2.5].sum` was E0119.
- **Results of different types side by side stay results:** a `Result[Int, String]` and a `Result[User, String]`
  make a `List[Result[Object, String]]`. The same goes for `Option`, `Outcome`, `Future` and `Pair`.
  - Before: a `List[Object]`.
