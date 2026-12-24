### Changed

- **Scripts that read or build a lot of data run up to a quarter faster.** `onion` and `onionc` start with a larger heap, 4% of the memory, so Java collects garbage less often at first.
  - `map`, `filter` and `fold` over a list of a million numbers, 10 times: 656 ms before, 480 ms now.
  - Small scripts take as much time and memory as before. `-Xms` and `-Xmx` in `ONION_JAVA_OPTS` still win.
