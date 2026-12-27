### Added

- **A record read from JSON, YAML or TOML may have a `Set[T]`.** `record Todo(title: String, tags: Set[String]) { shape doc = json }`. Before: E0061.
- **A boxed number converts to a `Char`, and a boxed `Char` to a number,** as the plain ones do: `bytes.first()!! as Char`. Before: E0000.
- **`m[k] ?: [].toSet` takes the type of the map's sets,** as `m[k] ?: []` does. Before: E0001.
