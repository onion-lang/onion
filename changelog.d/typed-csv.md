### Added

- **`Csv::parse(text, Order::doc())` reads CSV rows as records.** Every cell that does not fit is reported with its line.
  - `Csv::stringify(orders, Order::doc())` writes them back, and `file"orders.csv".csv(Order::doc())` reads a file.
  - A column `order_date` or `Order Date` fits the component `orderDate`.

### Fixed

- **`shape row = csv` gives one error with a hint.** Before, each component was also reported as unreadable.
