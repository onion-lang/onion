### Added

- **Extension methods work across compiled code.** `import { geo.text.* }` brings in the extensions of
  the library's module, with their defaults and named arguments.
  - Before: E0005. A library could not offer an extension method.
  - A project's tests see the extensions of its `src/`.
