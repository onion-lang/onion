### Added

- **`Event.Added` names a case of `enum Event`.** `new Event.Added(1)`, `case Event.Added(id) =>` and
  `e is Event.Added` work beside the short name. Before: E0003.
- **E0091 for a case without fields says how to make one:** `val e: Event = Closed` is answered with `new Closed()`.
