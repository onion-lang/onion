### Fixed

- **`readText(42)` no longer hints at `Files::readText(...)`.**
  - Before: E0005 suggested qualifying the call, and the qualified call failed with E0005 again.
  - Now: the "no longer a default import" hint appears only when a `Files`/`System`/`Http`/`DateTime`/`Runtime` overload takes the arguments.
