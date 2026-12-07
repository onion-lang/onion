### Fixed

- **W0026 for a record `invariant` names the right file.**
  - Before: with the record first in its file, the warning named the previous file, or none (`:1:1:`).
  - Now: it names the file that holds the record.
