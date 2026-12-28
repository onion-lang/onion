### Added

- **`onion audit` lets another AI model look for holes in your contracts.**
  - `onion audit --with codex cart.on` shows it the specification without the bodies. It must return an implementation that is plainly wrong and still proved; the compiler judges.
  - The result names the model, and warns when author and auditor come from one maker. Nothing is sent without `--with`.
  - A body that prints or reads a file where yours does not is refused.
  - Codex and Claude Code run without your configuration, MCP servers and shell. Other agents keep their tools, and the command warns about it.
