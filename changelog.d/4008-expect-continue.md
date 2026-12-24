### Fixed

- **`Server` refuses an upload over the body limit before the client sends it.**
  - Before: `Expect: 100-continue` got `100 Continue` at once, so curl sent the whole file, then got `413`.
  - Now: the answer is `413` right away and nothing is uploaded; `100 Continue` comes only when the handler is about to read the body.
