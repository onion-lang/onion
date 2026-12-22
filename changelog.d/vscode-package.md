### Fixed

- **The VS Code extension can be packaged again, and the package works.**
  - Before: `npm run package` stopped on a version mismatch, and an older package lacked the
    language client, so the extension failed to start.
  - Now: `npm run package` writes a `.vsix` with everything inside.
