### Breaking

- **`case Paint(RED, n) =>` matches only a red one, and `case Ok(None) =>` only a `None`.** Before, the capitalised name was a new variable, so the case took every value. Migration: to bind, use a name that starts with a small letter.
