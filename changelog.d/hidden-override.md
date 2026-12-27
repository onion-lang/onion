### Added

- **W0044 warns about an `override` that is private and so replaces nothing.**
  - `class A { override def toString(): String = "a" }` still prints `A@1b2c3d`: a member with no section is private.
  - Move the method under `public:`.
