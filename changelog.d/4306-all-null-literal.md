### Fixed

- **`take([null])` and `m(["x": null])` compile when the parameter is generic.**
  - Before: E0000, "type List[Object] is expected, but type List[null] is used".
  - Now: the type parameter is inferred as `Object?`, as `[null, "a"]` already gives `String?`.
