### Added

- **`Hash::sha256Bytes(Files::readBytes(p))` hashes a file's bytes; the digest matches `sha256sum`.**
  - Before: `Hash` only hashed a string's UTF-8 bytes, and the JDK workaround printed a wrong digest.
  - Now: `md5Bytes`, `sha1Bytes`, `sha256Bytes` and `sha512Bytes` take a `Byte[]`.
