### Added

- **An enum with `case`s can have a JSON shape: `enum Event { shape doc = json; case Renamed(title: String); case Closed }`.**
  - The key `type` holds the name of the case: `{"type":"Renamed","title":"Plan"}`.
  - It works wherever a record's JSON shape does. `api.typescript()` writes a union, and `jsonSchema()` an `anyOf`.
- **A record without components can have a JSON shape, which reads and writes `{}`.** Before: E0005 at the call.
