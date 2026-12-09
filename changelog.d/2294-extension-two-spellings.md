### Fixed

- **`extension List` and `extension java.util.List` in one file are now a duplicate block (E0102).**
  - Before: two blocks registered, and every call failed with E0006 plus a misleading E0005.
  - Now: the second block is rejected at its declaration, as for the same spelling twice.
