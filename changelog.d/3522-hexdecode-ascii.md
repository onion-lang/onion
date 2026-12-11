### Fixed

- **`Codec::hexDecode` rejects fullwidth and other non-ASCII digits.**
  - Before: `Codec::hexDecode("４１")` returned `"A"`.
  - Now: it throws `IllegalArgumentException` ("invalid hex digit"), as for any non-hex character.
