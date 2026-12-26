### Added

- **A `tool` and a typed `main` take a `List`.** `def main(files: List[String], tags: List[String] = [], depth: Int = 3)`
  - `files` collects the arguments that are left; before, it could not stand beside a flag (E0095), nor in a `tool` (E0081).
  - `tags` has a default, so it is a flag that may be repeated: `--tags x --tags y`.
  - The elements may be of any type an argument can be read as, an enum included.
