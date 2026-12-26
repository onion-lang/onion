### Changed

- **`enum Light { RED(30) }` says what is missing:** `enum Light(value: Int) { ... }`. Before, the hint was about a public constructor.
