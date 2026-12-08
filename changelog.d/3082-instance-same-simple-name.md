### Fixed

- **`instance Show[java.util.Date]` and `instance Show[java.sql.Date]` compile together.**
  - Before: E0097 (or E0008 across two files), because both lowered to one class name.
  - Now: each is its own instance, and each call reaches the right one.
