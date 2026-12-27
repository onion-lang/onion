### Added

- **A field takes its type from an enum constant or a library call.**
  `var state = State::IDLE` and `val pool = Executors::newFixedThreadPool(4)` need no type in a class.
  - Before: a syntax error that asked for the type.
  - A value that does not settle a type, such as `Math::abs(-3)`, is the new error E0135.
