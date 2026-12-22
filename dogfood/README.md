# Dogfood scenarios

Real recurring tasks written in Onion, kept building and passing as the language
changes. They are the evolution loop's main fitness signal
([docs/evolution](../docs/evolution/README.md)): a scenario that breaks, or needs a
workaround, becomes a `kind:friction` or `kind:bug` issue labelled `source:dogfood`.

| Project | Task | Exercises |
|---|---|---|
| `meeting-summary` | Meeting notes to a typed summary through Claude | `onion-llm`, json shapes with lists and nested records, `LlmError` select, `tool` + `requires` |
| `gh-digest` | A day of a repository's PRs and issues as Markdown, posted to Slack | `Http::request`, json shapes over a real API's response, `Result`, `tool` with `clock`/`env`/`net` |
| `sdk-probe` | The Anthropic Java SDK called directly | Interop with a large Kotlin-built SDK: builders, overloads, `Optional`, a caught SDK exception |
| `xlsx-report` | A sales spreadsheet to a slide deck of regional totals | Apache POI through plain interop, try-with-resources, `groupBy`/`sumBy`, auto-CLI flags |
| `notes-service` | A JSON API for notes, kept in a SQL database | `Server` on several threads, `Db::pool`, `queryAs`, `insert`, json shapes, routes with path parameters, modules, HTTP tests |
| `todo-spa` | A single-page app with live updates, page and API from one server | `WebApi`, `Server.spa`, the generated client, events, a record's own check, HTTP tests |
| `sheet` | A spreadsheet many people edit at once: formulas, rows put in and taken out, one's own undo, others' cursors | `WebApi` feeds with rooms (over WebSockets), a `case` enum as JSON, typed query parameters, records as map keys, `synchronized`, randomized tests |

## Run them

```bash
dogfood/run.sh                 # build and test the compiler, battery and projects
dogfood/run.sh gh-digest       # select a project
dogfood/run.sh --prebuilt      # reuse the standalone compiler and battery
```

The default run uses `./build.on test-llm` and stages the battery under
`target/standalone/repository` as `0.0.0-dogfood`. The script adds this repository
to a temporary copy of the project. On Windows run
`java -jar bootstrap/seed/onion-seed.jar build.on test-llm` in PowerShell, then
`dogfood/run.sh --prebuilt` in Git Bash.

Set `ONION_JAR` to select another compiler and `LLM_VERSION=x.y.z` to select a
published battery. Without a staged battery the script uses the version in the
compiler jar name, falling back to the latest release on Maven Central.

## Rules for a scenario

- **Offline.** No API keys and no network beyond Maven downloads. Tests start a local
  fake (`onion.Server`) and pass its URL in; `run.sh` also unsets credentials and points
  `ANTHROPIC_BASE_URL` and `GITHUB_API_URL` at a closed port.
- **Fixtures say what they are.** A response that was not captured from the real service
  is marked synthetic in a README next to it.
- **A workaround is a finding.** Comment it in the code with the issue it waits on.
- **Real tasks, not invented ones.** Add a scenario when it is something someone does.
