### Fixed

- **`Yaml::stringify` writes what other YAML tools read back as the same value.**
  - `"no"`, `"on"`, `"0x1F"`, `"1_000"` and `".inf"` are quoted. Before, PyYAML and others took them for a Boolean or a number.
  - A control character is written as an escape. Before, it was lost when the file was read.
  - A large number is `1.5E+10`. Before, `1.5E10` was a text to PyYAML.
- **`Yaml::parse` reads a key with a lone `"`, as in `5" pipe: 3`.**
  - Before: "found no colon".
