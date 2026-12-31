### Fixed

- **`Codec::base64UrlDecode` skips whitespace and names a bad character, as `base64Decode` does.**
  - Before: a trailing newline failed with `Illegal base64 character a`, the JDK's hex code and no position.
  - Now: whitespace is skipped; a bad one says `invalid URL-safe Base64 character '+' at index 1`, with a hint for `+` and `/`.
