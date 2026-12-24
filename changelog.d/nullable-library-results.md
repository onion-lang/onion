### Breaking

- **A library call that can return null has a nullable type.**
  - Before: `req.header("X").trim()` compiled, and threw when the header was absent.
  - Now: it is E0070. Write `req.header("X") ?: ""`, `?.trim()`, a null check, or `!!` where the value must exist.
  - This covers `header` of a server request and a response, `Json`'s getters, `Config::get`, `Args`' `option(name)`, `Net`'s `readLine`, a channel's `receive`, `orNull()` and others: see the [null safety guide](docs/guide/null-safety.md#library-calls-that-can-return-null).
