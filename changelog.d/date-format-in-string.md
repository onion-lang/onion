### Added

- **`"#{day:yyyy-MM-dd}"` and `"#{at:HH:mm}"` format a date or a time inside a string.**
  - Before: an error that said to write `#{day.format("yyyy-MM-dd")}`, which still works.
  - `yyyy-mm-dd`, where `mm` means minutes, is an error when it compiles.
