### Added

- **`Text::table(["Item", "Qty"], rows)` prints a table with a header.** Cells may be of any type, and numbers line up on the right.
- **`date.format("yyyy-MM-dd")` works on a `java.time` value.** Before: E0005, and a `DateTimeFormatter` was needed.
