### Fixed

- **The language server no longer fills the memory while you edit.** It kept the result of every earlier check. In a project of 9,000 lines, 200 edits left over 2 GB behind, now about 25 MB.
