### Fixed

- **`Proc::captureIn`/`runIn`/`execIn` name a missing working directory.**
  - Before: `Cannot run program "ls" (in directory "/x") ... No such file or directory`, which blames the program.
  - Now: `Proc: working directory does not exist: /x` (or `... is not a directory: ...`).
