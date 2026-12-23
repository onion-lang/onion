### Breaking

- **A `json`, `yaml` or `config` shape uses a component's default when its key is absent.**
  - Before: `record S(host: String, port: Int = 8080)` refused `{"host": "a"}`, and an absent `String? = "x"` was `null`.
  - Now: `port` is 8080 and the string is `"x"`. The JSON Schema leaves both out of `required`.
