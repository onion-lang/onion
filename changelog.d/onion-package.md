### Added

- **`onion package` writes a project as one jar that runs with `java -jar`.**
  - It holds the project, its dependencies and Onion's runtime library, so the machine that
    runs it needs only Java 17.
  - The file is `target/<name>-<version>.jar`; `-o <file.jar>` changes that.
