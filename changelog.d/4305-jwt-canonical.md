### Fixed

- **`Jwt.verify` accepts only the exact text `sign` returned.**
  - Before: a `=` added, or the last character of a part changed in bits decoding drops, still verified.
  - Now: such a token is `MALFORMED`, as `Crypt.decrypt` already refuses re-spelled text.
