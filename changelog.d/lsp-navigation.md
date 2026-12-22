### Changed

- **Go to definition and hover follow what a name refers to, across the project.**
  - Before: they looked for a declaration with the same name in the open documents.
  - Now: `a.run()` leads to the `run` of `a`'s class, also in a file that is not open. Hover shows inferred types and doc comments.
- **Workspace symbol search covers the whole project**, not only the open documents.
