### Breaking

- **After `case Pair(null, _) =>`, the `a` of `case Pair(a, _) =>` is not null.** Before, `a.length()` was E0070.
  - A list made from it, `[a]`, is a `List[String]` now. Declare `val l: List[String?] = [a]` where the other type is wanted.
- **A branch such as `{ println(e); [] }` takes the type of the other branch, as `{ [] }` does.** Before, the elements were `Object`.
  - Where the result is passed on as a `List[Object]`, declare that type.
