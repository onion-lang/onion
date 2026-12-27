### Added

- **`"\u{1F600}"` writes a character by its number.** Before, an emoji needed two `\uXXXX`.

### Fixed

- **A backslash before a `u` is only an escape in a string: `file"C:\users\x"` and `// C:\users` compile.** Before, they were a syntax error at 1:1.
- **A comment without its `*/` is named in the error.**
