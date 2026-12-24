### Added

- **`Yaml::parse` reads nested YAML: compose files, GitHub workflows, Kubernetes manifests.**
  - Before: only flat `key: value` lines; anything nested was an error.
  - Now also: `[a, b]` and `{x: 1}`, block texts (`|`, `>`), anchors, aliases and `<<` merges.
- **`Yaml::stringify` writes nested maps and lists.** Before: `IllegalArgumentException`.
- **`Yaml::parseAll(text)` reads every document of a stream; `file"a.yaml".yaml()` reads a file.**
