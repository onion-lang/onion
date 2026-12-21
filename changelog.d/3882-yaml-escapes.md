### Fixed

- **`Yaml::parse` reads every YAML 1.2 escape in a double-quoted value.**
  - Before: `name: "caf\u00e9"` failed with "Unknown escape", so a file from Python's `yaml.dump` could not be read.
  - Now: `\xe9`, `\u00e9`, `\U0001F600` and the short escapes such as `\0` and `\/` give the character.
