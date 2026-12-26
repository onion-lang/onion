### Added

- **`sql"""..."""` and `re"""..."""` take several lines and quotes as they are.**
  - Every prefix works, your own too. Nothing is escaped or interpolated.
  - Before: a syntax error, "unterminated string literal".
- **`"""say "hi""""` may end with a quote.** One or two quotes right before the closing three are text.
