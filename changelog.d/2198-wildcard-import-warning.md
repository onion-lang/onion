### Added

- **A wildcard import of a package with no class warns (W0031).**
  - Before: `import { totally.nonexistent.pkg.* }` compiled with no message.
  - Now: a warning at the import, naming the package.
