### Added

- **`Log` writes lines with a time and a level to standard error.**
  - `Log::info("listening", ["port": 8080])`, `Log::error("could not save", e)`
  - `ONION_LOG=debug` sets the level, and `ONION_LOG_FORMAT=json` writes one JSON object per line.
