### Added

- **`price > 0` and `100 - price` compile when `price` is a `BigDecimal` or `BigInteger`.** An `Int` or a `Long` may stand on either side of `<` `<=` `>` `>=` and of `+ - * / %`. Before, both were E0001.
- **A default inside a string may have another type.** `"due #{day ?: "never"}"` compiles, and so does `val cell: Object = n ?: "none"`. Before, both were E0001.

### Fixed

- **A broken top-level `val` gives one error.** A function that reads it no longer adds an E0002.
- **E0002 says when the name is declared further down.** Before, it only said that the name was not found.
- **More hints for names of other libraries:** `Db::open`, `db.execute`, `Server::listen`, `Http::fetch`, `map.each`, `text.json()`.
