# Security Policy

## Report a vulnerability

**Do not open a public issue.** Report it privately:

1. Open [Report a vulnerability](https://github.com/onion-lang/onion/security/advisories/new).
   You need a GitHub account.
2. Say what an attacker can do, with the shortest program or request that shows it.
3. Add the output of `onion --version` and `java -version`, and your operating system.

Only the maintainers see the report. The discussion, the fix and the credit to you stay on that
page until the advisory is published.

## Supported versions

Fixes go into the next release. Older releases get no patches, so upgrade to the
[latest one](https://github.com/onion-lang/onion/releases/latest).

## What counts

| Part | Examples of a vulnerability |
|---|---|
| `Server`, `WebApi`, `Sessions` | Reading a file outside the served directory, taking over a session, stopping the server with a few requests |
| The standard library | SQL that `Db` builds from a bound value, a weak password hash, an archive entry written outside its target |
| Project tools | `onion.lock` accepting a changed jar, a dependency running code while it is resolved |
| Releases | A published file that does not match its `checksums.txt` |

These are not vulnerabilities by themselves:

- **A program does what its author wrote.** `onion script.on` runs with your rights, like any
  other program. Run only scripts you trust.
- **`tool ... requires { ... }` is a check at compile time**, not a sandbox.
- **A compiler crash** on odd source is a bug. Open a normal
  [issue](https://github.com/onion-lang/onion/issues/new/choose).

A flaw in a library Onion ships, such as ASM or JLine, belongs to that project. Tell us too if it
can be reached through Onion.
