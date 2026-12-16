### Fixed

- **`future.get()` and `future.join()` now hint `did you mean: await`.**
  - Before: E0005 suggested `map`, which does not wait for the result.
