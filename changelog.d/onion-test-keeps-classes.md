### Changed

- **`onion test` compiles only the test files that need it.** With 51 test files and nothing changed, a run takes 0.4 seconds instead of 0.9.
  - A change in the project's sources, a dependency or Onion itself still compiles every test file again.
