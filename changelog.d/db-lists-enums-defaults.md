### Added

- **A List fills `in (?)`:** `db.query("select * from t where id in (?)", ids)`.
  - Before: an error that asked for one `?` per element.
  - An empty List matches no row. An empty List for `not in (?)` is an error.
- **`queryAs` uses a component's default value when the query has no such column.**
  - `record Product(id: Int, tags: List[String] = [])` reads a row that has only `id`.
- **A parameter of a local function may have a default value:** `def log(text: String, level: Int = 1): void { ... }` inside a method.

### Fixed

- **An enum constant can be an SQL parameter.** It is written by its name, as `queryAs` reads it. H2 used to refuse it.
- **A call with the wrong arguments to a local function or a function value names the function's type.**
  - Before: `(String, Int) -> Object.call(String) is not found`.
