### Added

- **`"""...""".trimIndent()` takes away the indentation of the code around a text,** and a blank first and last line. `trimMargin()` does it up to a `|`.
- **`Server::json(422, body)` sets the status,** and so do `text` and `html`. Before, it took `.withStatus(422)`.
- **`"x".center(5)` pads with spaces,** as `padLeft` does.
