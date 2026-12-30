### Fixed

- **`Toml::parse` names a lone carriage return instead of contradicting itself.**
  - Before: `Expected the end of the line but found the end of the line`.
  - Now: `... found a carriage return (\r) without a line feed after it; TOML lines end in LF or CRLF`.
