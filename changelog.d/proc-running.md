### Added

- **`Proc::command(...).eachLine { line -> }` gives a command's output as it arrives.** It returns the exit status. Before, `capture()` and `run()` gave it all at the end.
- **`Proc::command(...).start()` runs a command beside the program.** `try (val api = command.start()) { ... }` stops it, and the processes it started, at the end.
- **`Proc::capture(...).lines()` is the output as a `List[String]`.**
