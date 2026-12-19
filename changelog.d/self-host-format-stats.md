### Changed

- **`onion.Format` and `onion.Stats` are now written in Onion.**
  - Before: Java classes. Now: `src/main/onion/onion/Format.on` and `Stats.on`, compiled by the build.
  - Calls, results and JVM signatures are unchanged. The plan is in `docs/design/self-hosting.md`.
