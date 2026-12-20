### Fixed
- **E0008 for two nested types of one name says `Dup.X`, not `Dup$X`.**
  - Before: `duplicated class definition Dup$X.` (the JVM name).
  - Now: `duplicated class definition Dup.X.`, as you write it in source.
