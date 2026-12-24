### Changed

- **`onion test` says what to add when a test file never starts its suite.**
  - Before: `Entrypoint class cart_testMain was not found`.
  - Now: ``nothing runs here. End the file with `new CartSuite().run()`.``
