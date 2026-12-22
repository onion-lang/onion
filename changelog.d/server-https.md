### Added

- **`Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))` serves HTTPS.** A renewed certificate is used without a restart.
- **`server.redirectHttp(80)` sends plain HTTP to HTTPS**, and `server.strictTransport(seconds)` tells browsers to use nothing else.
- **`req.isSecure()` tells whether the client used HTTPS.** `Sessions` then marks its cookie `Secure`.
