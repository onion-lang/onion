### Fixed

- **`flux.subscribe { x -> println(x) }` of Reactor compiles.** An interface that inherits further abstract methods takes no lambda, so the overload with it does not compete.
  - Before: E0006, ambiguous between `subscribe(Consumer)` and `subscribe(CoreSubscriber)`.
