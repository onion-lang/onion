### Changed

- **Building Onion from source needs only a JDK.**
  - Before: `python3 build.py dist`, with Python 3.10 or later.
  - Now: `./build.on dist`. On Windows, `java -jar bootstrap/seed/onion-seed.jar build.on dist`.
- **The documentation site is built by Onion itself.** Page addresses and heading links stay the same.
