### Added

- **`Jwt` signs and checks JSON Web Tokens.** `Jwt::secret(key).sign(["sub": "42"], 3600L)` makes one, and `verify(text)` gives its claims or the reason it is refused. RSA and P-256 keys and published key sets (JWKS) work too.
