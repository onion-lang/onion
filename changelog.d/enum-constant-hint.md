### Changed

- **`LOW` without its enum suggests `Level::LOW`.** Before, the error said only that the variable is not found.
- **`xs[-1]` says how to count from the end:** the error at run time names `xs.last`.
- **`val x = value else { ... }` and `readLine("name? ")` get a hint:** `val x = value ?: return` and `IO::input(prompt)`.
- **`xs.average ?: 0.0` says that a `Double` is never null** and that `?:` can go.
