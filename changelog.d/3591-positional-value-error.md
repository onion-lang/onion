### Fixed

- **A bad value for a positional `main` argument names it as `<b>` and shows the usage.**
  - Before: `onion add.on 1 two` said `invalid value for --b`, a flag that does not exist, with no usage line.
  - Now: `error: invalid value for <b>: 'two' (expected Int)`, then `usage: add.on <a> <b> [--help]`. A bad flag value also shows the usage now.
