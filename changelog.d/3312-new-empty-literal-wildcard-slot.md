### Fixed

- **`new ArrayList[String]([])` compiles (#3312).**
  - Before: E0021, because `[]` was typed as `List[Object]`.
  - Now: `[]` takes its element type from the constructor slot, as it does after `extends`.
