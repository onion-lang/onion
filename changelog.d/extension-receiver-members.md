### Added

- **An `extension` method may leave out `this.`.** `extension String { def shout(): String = toUpperCase() + "!" }`
  - Before: E0005 (a method) or E0002 (a field).
  - A local variable or a function of the same name still comes first.
