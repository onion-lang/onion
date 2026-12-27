### Added

- **Java code can leave out Onion's default arguments.** For `def tax(item: Item, count: Int = 1)`, `till.tax(item)` compiles in Java.
  - Constructors too: a class whose parameters all have defaults has a constructor without arguments, which many Java frameworks want.
