### Fixed

- **`Server` no longer keeps some requests waiting for seconds when hundreds of clients send without a pause.** With more than 64 connections, each lets the others go first after every answer.
  - With JDK 21, two processors and 400 such connections: 1 in 100 answers took about a second, now about 20 ms.
  - It answers at least as many requests per second as before.
