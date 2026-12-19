### Changed

- **`onion.Assert` and `onion.OnionMath` are now written in Onion.**
  - Before: Java classes. Now: `src/main/onion/onion/Assert.on` and `OnionMath.on`, compiled by the build.
  - Calls, results and JVM signatures are unchanged.

### Fixed

- **A runtime error raised inside the standard library is reported at your line, not at a library `.on` file.**
  - Before: with a library class written in Onion, the report could point at a line of that class.
  - Now: `onion.*` frames are never shown as your code, as with the Java classes.
