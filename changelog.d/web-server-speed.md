### Fixed

- **The web server answers about a fifth more short requests per second, measured on Java 21.**
  - A request without a body no longer takes a 16 KB buffer.
  - The checks of its headers no longer compile their patterns each time.
