### Fixed

- **A local `def` wins over a top-level function or method of the same name.**
  - Before: `def label() = "local"` in a block, then `label()`, ran the outer `label` and warned W0001 "unused variable".
  - Now: the local function runs, like a local variable. An outer one is still called when the local one does not accept the arguments.
