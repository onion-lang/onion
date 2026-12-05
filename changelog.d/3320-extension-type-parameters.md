### Added

- **An `extension` block can declare type parameters: `extension[K, V] Map[K, V] { ... }`.**
  - Before: a method on a generic receiver could not name the receiver's type arguments (`extension List[T]` was E0003).
  - Now: they are in scope for the receiver and every method, and a call infers them from the receiver. Bounds work as in a class.
- **`(0..<10).step(3)`, `m.toList` on a map, and `arr.toList` on a primitive array.**
  - Before: E0005 and E0004; the only spellings were `Colls::rangeWithStep` and `Maps::toList`.
  - Now: all three work without an import. They are extension methods written in Onion and compiled into `onion.jar`.
