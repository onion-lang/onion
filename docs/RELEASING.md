# Releasing Onion

The release version comes from the Git tag pointing at HEAD in a clean checkout.

## Release checklist

1. **Make sure `main` is green — in both locales.**
   ```bash
   ./build.on test --language en
   ./build.on test --language ja
   ```
   Run the full suite in each locale to catch differences in diagnostic messages.

2. **Decide the next version.**
   Onion follows [Semantic Versioning](https://semver.org/) with milestone and
   RC pre-releases when needed:
   - Patch release: `v0.2.1`
   - Minor release: `v0.3.0`
   - Milestone: `v0.3.0-M1`
   - Release candidate: `v0.3.0-RC1`

3. **Update `CHANGELOG.md`.**
   PRs write their entries as fragments in `changelog.d/` (see its README). After the tag
   exists (step 4), gather them under the new version and open that change as a PR:

   ```bash
   ./scripts/changelog/changelog.on cut 0.2.0
   ```

   The release page takes its text from the repository, so nobody pastes it. Before the release,
   write what matters most in `docs/releases/0.2.0.md`, in a normal PR. The page shows that file,
   then the changelog entries, then the pull requests. Without the file it starts at the entries.
   See the text with `./scripts/changelog/changelog.on notes 0.2.0`.

   To correct a published page, change the file on `main` and write the page again:

   ```bash
   gh workflow run release-notes.yml -f version=v0.2.0 --ref main
   ```

   GitHub shows a long Markdown file as plain text. When the command says that
   `CHANGELOG.md` is over 200 KB, move the oldest releases into a file in `changelog/`.

4. **Start the release.**

   Preferred — trigger the release workflow's `workflow_dispatch` event and let
   it create the tag itself. Pushing a `v*` tag from a client is rejected by the
   repository's tag protection (HTTP 403), which is what left releases stuck for
   months (issue #334), so the workflow creates the tag itself with the Actions
   token instead of relying on a client-side push:

   ```bash
   gh workflow run release.yml -f version=v0.2.0 --ref main
   gh run watch "$(gh run list --workflow=release.yml --limit 1 --json databaseId --jq '.[0].databaseId')"
   ```

   Without the `gh` CLI (e.g. a session with only the GitHub API/MCP tools), the
   same `workflow_dispatch` event is `POST
   /repos/{owner}/{repo}/actions/workflows/release.yml/dispatches` with
   `{"ref": "main", "inputs": {"version": "v0.2.0"}}` — a GitHub MCP server
   typically exposes this as an "run workflow" action taking `workflow_id:
   "release.yml"`, `ref: "main"`, `inputs: {version: "v0.2.0"}`.

   The tag-push path still works for anyone whose credentials are allowed to
   create `v*` refs:

   ```bash
   git checkout main
   git pull
   git tag -a v0.2.0 -m "Release v0.2.0"
   git push origin v0.2.0
   ```

   Do **not** commit a `## [X.Y.Z]` CHANGELOG heading before the tag exists: if
   the release then fails, the heading has to be reverted, which is exactly the
   release-and-revert loop #334 describes. Confirm the release first, then
   finalize the heading.

5. **Let CI do the rest.**
   The [release workflow](https://github.com/onion-lang/onion/blob/main/.github/workflows/release.yml) will:
   - run the test suite,
   - build the fat jar (`./build.on assembly`) and the distribution zip (`./build.on dist`),
   - verify the release tag points at the checked-out commit,
   - smoke-test the fat jar,
   - generate SHA-256 checksums,
   - create a GitHub Release with the artifacts, and write its notes (step 3).
   - then, in a separate job, publish `org.onion-lang:onion` and `org.onion-lang:onion-llm`
     to Maven Central (see [Publishing to Maven Central](#publishing-to-maven-central);
     until its secrets exist this job only leaves a notice).

6. **Verify the release.**
   - Check the GitHub Release page.
   - Download `onion-<version>.jar` and confirm:
     ```bash
     java -cp onion-<version>.jar onion.tools.ScriptRunner run/Hello.on
     ```

## The stage 0 seed

The build compiles `src/main/onion` and `src/main/onion-late` with a compiler checked into
the repository, `bootstrap/seed/onion-seed.jar` ([the bootstrap](design/self-hosting-bootstrap.md)).
A release does not change it.

- Refresh it with `./build.on update-seed`, in an ordinary pull request, when a source in the
  build needs a feature the seed lacks. Drop the workaround in the same pull request.
- Not urgent otherwise: an old seed keeps working as long as the sources compile with it.

## Local artifact inspection

To build the same artifacts locally without creating a release:

```bash
./build.on release
```

- `target/standalone/onion-assembly.jar`
- `target/standalone/onion-dist.zip`

## Publishing to Maven Central

Every release also publishes two artifacts to Maven Central:

| Artifact | What it is |
|---|---|
| `org.onion-lang:onion` | The compiler, runtime library and tools in a library jar. Its POM lists ASM, JLine, LSP4J, tomlj, Ivy and other JVM dependencies |
| `org.onion-lang:onion-llm` | The [LLM battery](batteries/llm.md). Depends on `com.anthropic:anthropic-java`, and on `org.onion-lang:onion` as `provided` |

Each comes with a `-sources.jar`, a `-javadoc.jar`, `.asc` signatures and `.md5`/`.sha1`
checksums. Only the Maven groupId is `org.onion-lang`; the packages stay `onion.*`.

### How it works

The `publish-central` job rebuilds both modules from the tag.
`./project/release.on upload vX.Y.Z` requires a clean checkout with HEAD
at the given release tag and rejects SNAPSHOT versions. It signs each file with
GPG, verifies the signatures, packages `target/standalone/central-bundle.zip`
with `onionjar` and sends it through the [Central Portal API](https://central.sonatype.org/publish/publish-portal-api/).

The default is `USER_MANAGED`. After validation choose **Publish** or **Drop**
in the [Central Portal](https://central.sonatype.com/publishing/deployments).
Publication is permanent. Only the repository variable `CENTRAL_AUTO_RELEASE=true`
enables automatic publication. The job skips publishing when all four secrets
are missing and fails when only some are present. The workflow retains the signed
bundle as an artifact.

### One-time setup

1. **Sign in to the Central Portal.** Open <https://central.sonatype.com> and sign in
   with GitHub, as `kmizu`. No new account is needed. (A legacy OSSRH/Sonatype account
   from earlier Scala releases, if you have one, can be used instead.)
2. **Add the namespace.** Publishing → Namespaces → **Add Namespace**: `org.onion-lang`.
3. **Verify it with DNS.** The Portal shows a verification key for the namespace. Add a
   TXT record on `onion-lang.org` (the apex, `@`) whose value is that key, wait until
   `dig +short TXT onion-lang.org` shows it, and press **Verify Namespace**. The record
   can be removed once the namespace is verified.
4. **Generate a user token.** Account menu → View Account → **Generate User Token**. The
   username and password it shows once are `CENTRAL_USERNAME` and `CENTRAL_PASSWORD`
   (not your login).
5. **Prepare a GPG key.** Your personal key is fine; a dedicated project key is optional.
   To create one: `gpg --full-generate-key` (ed25519 or RSA 4096), then find its id with
   `gpg --list-secret-keys --keyid-format long`. Publish the public key, which Central
   uses to check the signatures:
   ```bash
   gpg --keyserver hkps://keys.openpgp.org --send-keys <KEYID>
   # keys.openpgp.org then mails you a link; confirm it so the key's user id is listed
   ```
   Export the secret key, base64 on one line, for CI:
   ```bash
   gpg --armor --export-secret-keys <KEYID> | base64 | tr -d '\n' > PGP_SECRET.txt
   ```
6. **Add the four repository secrets** (Settings → Secrets and variables → Actions), or
   with `gh`, which prompts for each value:
   ```bash
   gh secret set CENTRAL_USERNAME --repo onion-lang/onion
   gh secret set CENTRAL_PASSWORD --repo onion-lang/onion
   gh secret set PGP_SECRET --repo onion-lang/onion < PGP_SECRET.txt
   gh secret set PGP_PASSPHRASE --repo onion-lang/onion
   rm PGP_SECRET.txt
   ```
7. **Run the first release** the usual way (step 4 above): push the tag `vX.Y.Z`, or,
   where a client tag push is rejected with HTTP 403, start the workflow with
   `gh workflow run release.yml -f version=vX.Y.Z --ref main`. When
   `publish-central` is green, open <https://central.sonatype.com/publishing/deployments>,
   check that the deployment holds `onion` and `onion-llm` (jar, sources, javadoc, pom,
   each signed) and press **Publish**. The files reach `repo1.maven.org` within about
   half an hour; search.maven.org takes longer.

### Local dry run

Run `./build.on maven` to check unsigned artifacts. To test signing,
check out a release tag, configure GPG and `PGP_PASSPHRASE`, and run
`./project/release.on bundle vX.Y.Z` with that tag. The command creates
`target/standalone/central-bundle.zip` locally without uploading it.

### Depending on the artifacts

`org.onion-lang:onion` has no `_3` suffix: use `%`, not `%%`. A program that uses
`onion-llm` from Java or Scala also declares `onion`, because the battery has it as
`provided`.

```scala
// sbt
libraryDependencies ++= Seq(
  "org.onion-lang" % "onion"     % "<version>",
  "org.onion-lang" % "onion-llm" % "<version>"
)
```

```kotlin
// Gradle (Kotlin DSL)
dependencies {
    implementation("org.onion-lang:onion:<version>")
    implementation("org.onion-lang:onion-llm:<version>")
}
```

```xml
<!-- Maven -->
<dependency>
  <groupId>org.onion-lang</groupId>
  <artifactId>onion</artifactId>
  <version>X.Y.Z</version>
</dependency>
<dependency>
  <groupId>org.onion-lang</groupId>
  <artifactId>onion-llm</artifactId>
  <version>X.Y.Z</version>
</dependency>
```

An Onion script or project already runs on Onion, so it names only the battery:

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

```toml
# onion.toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

## Publishing the VS Code extension

Every stable release starts `publish-extension.yml`. It takes `editors/onion-lang.vsix` out of the
released ZIP and publishes it to two stores:

| Store | Editors | Sign-in |
|---|---|---|
| [Visual Studio Marketplace](https://marketplace.visualstudio.com/manage) | VS Code | Trusted Publishing, no token |
| [Open VSX](https://open-vsx.org) | VSCodium, Cursor, Windsurf | the secret `OVSX_PAT` |

A store that already has the version is left alone. To publish a change, raise `version` in
`vscode-onion/package.json`.

### One-time setup

1. Marketplace: create the publisher `onion-lang`. Under **Trusted Publishing**, create a policy with
   the owner `onion-lang`, the repository `onion` and the workflow `publish-extension.yml`.
2. Open VSX: follow steps 1 to 3 of
   [its guide](https://github.com/eclipse/openvsx/wiki/Publishing-Extensions), and save the token as
   the repository secret `OVSX_PAT`. Create the namespace `onion-lang` on
   [its page](https://open-vsx.org/user-settings/namespaces): a token for publishing only cannot.

To publish by hand, run the workflow from a release tag:

```bash
gh workflow run publish-extension.yml --ref v0.171.0
```

## Hotfix releases

For a hotfix against an already-released version, branch from the release tag,
apply the fix, and push a new patch tag (e.g. `v0.2.1`).
