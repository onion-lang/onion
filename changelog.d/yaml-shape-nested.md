### Added

- **`shape doc = yaml` reads lists and nested records, as `json` does.**
  - Before: E0061 for anything but scalars.
  - A defect names the line of its entry: `<input>:4: steps[1].run: expected String, found 5`.
