### Added

- **A plugin teaches Claude Code, Codex and Antigravity to write Onion.**
  - It brings the language on one page as a skill, and the tools of `onion mcp`.
  - In Claude Code and Codex, `onion check` runs after each edit and hands the errors to the agent.
  - Setup: [Onion with an AI Agent](docs/tools/ai-agents.md).
- **`onion check --hook` checks the files that an agent just edited.** It reads the agent's event as JSON on standard input.

### Fixed

- **`onion mcp` asks for `directory` when an agent started it outside the project.** Before, it looked for the project in the plugin's folder.
- **The `run`, `test` and `debug` tools of `onion mcp` leave out the JVM's "Picked up JAVA_TOOL_OPTIONS" lines.**
