### Fixed

- **A method in `extension[T] T[] { ... }` runs its body.**
  - Before: the body was dropped without an error. The method did nothing and returned `0` or `null`.
- **An exception of your own can leave its cause out.**
  - `class DeployFailed(msg: String, cause: Throwable? = null) extends RuntimeException(msg, cause)` compiles. Before: E0021.

### Added

- **`arr.fill(x)` puts a value in every place of an array.**
- **`xs.toMap({ x -> key }, { x -> value })` builds a map from two functions.**
- **`Files::relativeName("site", "site/css/a.css")` is `css/a.css`.**
- **More names from other languages get a hint**, such as `keyBy`, `Files::createDirs` and `Archive::extract`.
