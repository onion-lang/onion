### Fixed

- **`ArrayListMultimap::create[String, Int]().put("a", 1)` of Guava runs.** A public Java class whose method comes from a class private to its package works, and so do its fields.
  - Before: it compiled, and stopped with `IllegalAccessError`.
