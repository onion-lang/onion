### Fixed

- **`take([null])` and `m(["x": null])` compile when the parameter is generic.**
  - Before: E0000, "type List[Object] is expected, but type List[null] is used".
  - Now: a literal of only nulls holds `Object?`, as `[null, "a"]` already holds `String?`.
