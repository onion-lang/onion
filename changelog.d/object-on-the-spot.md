### Added

- **`new L { ... }` implements an interface, or extends a class, on the spot.**
  - Before: a syntax error; an interface with two methods needed a named class.
  - Now: `new Iterator[Int] { def hasNext(): Boolean = ...; def next(): Int = ... }`. The body may hold fields, and uses the locals and private members around it.
