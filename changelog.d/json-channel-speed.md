### Changed

- **Reading a record through a `shape doc = json` takes about half the time.** 300,000 records to JSON and back now take about as long as in Go.
- **A small channel passes items about 10 times as fast.** 200,000 items one by one, through `Concurrent::channel(1)`: 4.4s before, 0.3s now.
