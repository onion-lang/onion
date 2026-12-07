### Fixed

- **E0008 names both files when a class is listed after a script of the same container name.**
  - Before: `onionc e2/y.on j1/y.on` (a script, then `class yMain`) gave a bare "duplicated class yMain".
  - Now: the note names `e2/y.on` and `j1/y.on`, as it does with the files in the other order.
