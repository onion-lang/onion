### Changed

- **`onion.Archive`, `HttpResource`, `ContractViolation` and `Residue` are now written in Onion.** Results are unchanged.
- **`http"...".get()` and the other `HttpResource` methods declare no checked exception.** Java callers no longer need `throws Exception`; a `catch` of a checked exception around them must go.
