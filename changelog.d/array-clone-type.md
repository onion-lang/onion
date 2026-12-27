### Fixed

- **`array.clone()` has the type of the array, as in Java.** Before, it was an `Object` and needed a cast.
- **An imported class wins over a hidden class of the standard library.** `CsvSource` of JUnit was E0015, because `onion` has an internal class of that name.
