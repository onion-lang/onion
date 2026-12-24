### Added

- **`new Fn { x -> x + 1 }` passes the lambda as the constructor's last argument,** as a call does. Before, it was a syntax error.
- **`toCamelCase()`, `toPascalCase()`, `toSnakeCase()` and `toKebabCase()` on a string.** `"HTTPServerPort".toSnakeCase()` is `http_server_port`.
