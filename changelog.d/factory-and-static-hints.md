### Added

- **More hints name the call you meant.**
  - `new Json()` and `new Math()`: the class has only static members, so write `` `Json::name(...)` ``.
  - `new Concurrent.Channel(4)`: call `Concurrent::channel(...)`.
  - `result.output` on what `Proc::capture` gives: `stdout()`; `.status` on a text from `Proc::run`: use `Proc::capture`.
