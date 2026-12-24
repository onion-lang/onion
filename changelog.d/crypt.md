### Added

- **`Crypt::encrypt(key, text)` and `Crypt::decrypt` keep a text secret** with AES-256-GCM; a changed text decrypts to `null`.
- **`Hash::hmacSha256(key, text)` signs a message**, and `Hash::same(a, b)` compares signatures safely.
- **`Rand::token()` makes a secret for a reset link or an API key.**
- **`Codec` encodes bytes too**, such as `Codec::base64EncodeBytes(bytes)`, and URL-safe Base64 (`Codec::base64UrlEncode`).
