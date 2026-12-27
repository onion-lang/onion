### Added

- **`Csv::parseEach(text, Order::doc())` reads each row on its own**, so the good rows of a file with bad ones can be used.
  `Csv::withRecords(path, Order::doc()) { orders -> ... }` does it for a file too large to hold.
