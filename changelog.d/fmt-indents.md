### Changed

- **`onion fmt` indents the code and puts spaces around operators.**
  - Before: it only tidied commas, dots and minus signs.
  - `onion fmt --check` may therefore list files it accepted before. Run `onion fmt` once and commit the result.

### Fixed

- **`onion fmt` keeps an escape as you wrote it.** `"\uFEFF"` was written back as the character itself.
