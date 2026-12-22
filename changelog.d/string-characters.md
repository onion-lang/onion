### Added

- **`s[0]` and `foreach c in s` work on a String.** Both were errors; now they give the characters.
- **`println()` prints an empty line.** It was E0005.
- **`Proc::run`, `capture` and `exec` take the command as a List.** Before, it had to be turned into an array.
- **`Files::createTempDir` and `Files::deleteDir`** make a temporary directory and remove one with its contents.
- **A `case` list may continue on the next line after a comma.**

### Fixed

- **`n.toLong()` on a number says to write `(n as Long)`.** The error had no hint.
- **`catch e: java.io.IOException | OtherException` compiles.** A qualified name before `|` was a syntax error.
