### Fixed

- **E0077 and the other effect and contract errors name the right file.**
  - Before: in a program of several files, a mistake in `lib.on` was reported in the last file, as `main.on:5:34`.
  - Now: `lib.on:5:34`, with the source line. The same goes for E0078, E0079, E0106, E0110 and E0111.
