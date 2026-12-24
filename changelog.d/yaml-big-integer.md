### Fixed

- **`Yaml::parse` reads an integer beyond `Long`.** It is a `BigInteger`, as in `Json::parse`; before, it was "Invalid integer", even for text that `Yaml::stringify` wrote.
