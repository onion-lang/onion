### Changed

- **`Server` sends files with about 1.8 times as many answers per second over plain HTTP.** The system copies the file to the connection itself.
  - With JDK 21, two processors and files of 100 KiB: 19,000 a second before, 35,000 now.
  - A client that takes less than 64 KiB of a longer answer in a minute is cut off. Before, the limit was 16 KiB.
