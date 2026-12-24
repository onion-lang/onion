### Added

- **`Files::withTempDir { dir -> ... }`** gives the block a temporary directory and deletes it afterwards.
- **`Files::replaceText(path, text)`** replaces a file in one step, so no reader sees half of it.
- **`xs.join(", ", "[", "]")`** joins with a prefix and a suffix.
