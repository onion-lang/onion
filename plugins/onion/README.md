# Onion for coding agents

Teaches Claude Code, Codex and Antigravity to write [Onion](https://github.com/onion-lang/onion),
a statically typed language for the JVM. Needs `onion`, newer than 0.170.0, on the `PATH`.

- **Skill `onion`:** the language on one page, the usual mistakes, and which tool answers what.
- **Skill `audit`:** lets a model of another maker look for holes in a file's contracts.
- **MCP server:** `check`, `run`, `test`, `debug`, `members`, `docs` and `explain`.
- **After each edit** of a `.on` file, `onion check` hands its errors to the agent (Claude Code, Codex).
- **Language server** for go-to-definition and references (Claude Code).

Setup: [Onion with an AI Agent](https://github.com/onion-lang/onion/blob/main/docs/tools/ai-agents.md).
