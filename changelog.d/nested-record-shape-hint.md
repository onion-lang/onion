### Changed

- **E0061 names the nested record that lacks a shape.** With `lines: List[Line]` in a `shape doc = json` record, the error now shows the line to add: `record Line(...) { shape doc = json }`.
