### Fixed

- **Threads that share one `Db.Conn` no longer lose updates.**
  - Before: a rollback on one thread also undid what another thread had just written.
  - Now: a call waits until another thread's transaction has ended, and fails after 30 seconds. `Db::pool` is still the way to work in parallel.
