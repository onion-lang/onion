### Fixed

- **`Archive::zip` refuses two files with the same name before it writes anything.**
  - Before: it failed midway, left a half-written zip and destroyed any archive already at that path.
  - Now: `IllegalArgumentException` naming both files; the target is untouched.
