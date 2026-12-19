### Changed

- **An `internal` member is visible in its module only.**
  - Before: `internal def f()` in a `public:` section was public; elsewhere it was private.
  - Now: any class of the same module calls it; another module gets E0013. It is package-private on the JVM.
- **An `internal class` is package-private on the JVM**, and naming it from another module is E0015.

### Added

- **A module uses the package-private Java members of its package.**
  - `module jp` calls `Hidden::twice(1)` on a Java `jp.Hidden` with no access modifier.
  - Naming a non-public Java class from another package is E0015.
