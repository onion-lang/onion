### Breaking

- **`Db`'s `queryOne` and `queryValue` return nullable types.**
  - Before: `Map[String, Object]` and `Object`; `db.queryOne(...).size()` compiled and failed at run time when no row matched.
  - Now: `Map[String, Object]?` and `Object?`, so that call is E0070. Write `row?.size() ?: 0`, or `!!` where a row must exist.
