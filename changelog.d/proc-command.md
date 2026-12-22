### Added

- **`Proc::command(...)` gives a command standard input, environment variables and a time limit.**
  - `Proc::command("sort").input(text).env("LC_ALL", "C").timeoutSeconds(5).run()`
- **`Regex::replace` takes a function that computes each replacement.**
  - `Regex::replace(s, re"\d+") { g -> "<" + g[0] + ">" }`
