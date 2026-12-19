### Fixed

- **Printing a server or listener shows where it is listening.**
  - Before: `println(Server::start(8080))` printed `onion.Server$Instance@1e8b7643`.
  - Now: `Server on port 8080` (or `Server on 127.0.0.1:8080`); `Net::listen` prints `Listener on port 8080`.
