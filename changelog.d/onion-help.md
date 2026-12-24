### Added

- **`onion help` lists the commands, and `onion help test` or `onion test --help` explains one.**
  - Before: `onion --help` showed the options of a script and no command at all.
- **A mistyped command gets a suggestion:** `onion buidl` answers "Did you mean `onion build`?".
  - Before: "read error: cannot read file buidl".
  - A wrong option is named, and a wrong use of a command shows how that one is written, not all 30.
