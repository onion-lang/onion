### Breaking

- **`val s = numbers.stream().collect(Collectors::toList())` is a `List[Int]`, without a declared type.** Before, it was a `List[Object]`, and `s[0] + 1` an error.
  - Where `s` is passed on as a `List[Object]`, declare that type.
