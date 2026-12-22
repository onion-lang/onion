# Contributing to Onion

Bug reports, documentation fixes and code are all welcome.

| You want to | Do this |
|---|---|
| Report a bug, or something that got in your way | [Open a "Friction or bug" issue](https://github.com/onion-lang/onion/issues/new?template=friction.md) with the smallest program that shows it |
| Propose syntax, a standard library module or a breaking change | [Open an RFC issue](https://github.com/onion-lang/onion/issues/new?template=rfc.md) before you write code |
| Report a security problem | Follow [SECURITY.md](SECURITY.md). Never open a public issue |
| Fix a bug or the docs | Open a pull request. A small one needs no issue first |
| List your library in `onion search` | Add it to [libraries.toml](libraries.toml) |

## Build and test

You need Git and JDK 17 or later. Nothing else.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build                                  # about 15 seconds
target/standalone/dist/bin/onion run/Hello.on     # the compiler you just built
./build.on test                                   # everything, about 8 minutes
```

On Windows, write `java -jar bootstrap/seed/onion-seed.jar build.on <task>`.

- [Building from Source](docs/contributing/building.md) lists the tasks, and shows how to
  [run one test suite](docs/contributing/building.md#one-suite) in two seconds.
- [Development Guide](docs/contributing/development.md) explains how the source is laid out, how to
  write a test and how to debug the compiler.

## Open a pull request

1. **One change per pull request.** A fix and a refactoring are two.
2. **Add a test** that fails without your change. Check error codes such as `E0002`, not message
   text: CI runs the suite in English and in Japanese.
3. **Update the docs in both languages**, `docs/` and `docs/ja/`. If you do not write one of them,
   say so in the pull request.
4. **Add a changelog file** in [changelog.d](changelog.d/README.md) if users will notice the change.
   Do not edit `CHANGELOG.md`.
5. **Name the commit and the pull request** `type(scope): what changed`, for example
   `fix(server): answer HEAD for a file`. The types are `feat`, `fix`, `docs`, `test`, `build`,
   `refactor` and `samples`.
6. **Describe it briefly:** what changed, why, and how you checked it.

## What happens next

- **CI must be green.** The suite runs in both languages, as `test` and `test-ja`, and `dogfood`
  builds real projects with your compiler.
- **A `risk:` label appears by itself**, computed from the files you changed. `risk:low` needs only
  green checks. Higher ones also need a review.
- **Reviews and many replies here come from AI agents.** Scheduled Claude Code sessions maintain
  Onion within [written limits](docs/evolution/GUARDRAILS.md). The owner, Kota Mizushima, can overrule them.

## License

Onion is under the [BSD 3-Clause license](LICENSE). By contributing, you agree that your work is
published under it.
