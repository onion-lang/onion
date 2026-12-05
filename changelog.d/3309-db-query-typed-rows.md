### Fixed

- **`foreach r in db.query(..) { r["name"] }` compiles without annotating the row (#3309).**
  - Before: E0005 naming a type variable `E`, because `query` returned a raw `List`.
  - Now: `query` returns `List[Map[String, Object]]` and `queryOne` a `Map[String, Object]?`.
