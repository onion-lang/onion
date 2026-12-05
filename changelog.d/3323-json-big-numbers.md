### Fixed

- **`Json::parse` keeps integers beyond `Long` and rejects `1e400`.**
  - Before: `18446744073709551615` failed with "Invalid number format"; `1e400` became Infinity, then `null` on `stringify`.
  - Now: the integer is read as a `BigInteger` and round-trips; `1e400` is "Number out of range".
