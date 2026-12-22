### Changed

- **Rename in the editor follows scopes and covers the whole project.**
  - Before: it replaced every occurrence of the word in the open file, unrelated names included.
  - Now: it changes only what refers to the same thing, in every file, tests included. A rename that would clash or change what the program means is refused with the reason.
