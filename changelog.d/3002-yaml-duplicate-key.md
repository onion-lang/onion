### Fixed

- **`Yaml::parse` rejects a repeated key.**
  - Before: `a: 1` then `a: 2` read as `{a=2}`, with no error.
  - Now: `YamlParseException` names the key and its line. `Json::parse` still keeps the last value (RFC 8259 leaves it open).
