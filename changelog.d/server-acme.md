### Added

- **`Server::letsEncrypt(email, names, directory)` gets the server's certificate and renews it**, with `server.redirectHttp(80)` for the proof. `Server::acme` does the same with another authority.
- **One HTTPS port can serve several names:** `Server::certificate(...) + Server::certificate(...)`.
