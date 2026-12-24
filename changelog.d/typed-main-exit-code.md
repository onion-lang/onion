### Breaking

- **The `Int` that a typed `main` returns is the exit code.**
  - Before: `def main(path: String): Int { return 1 }` exited with 0, so a CI job did not see the failure.
  - Now: 1, as `def main(args: String[]): Int` always did. This holds for `onion`, `onion run`, `onion test` and a packaged jar.
