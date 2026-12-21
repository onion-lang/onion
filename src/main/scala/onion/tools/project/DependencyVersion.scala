package onion.tools.project

/**
 * The one rule for what a declared dependency version may look like, shared by
 * `onion.toml`'s `[dependencies]` ([[ProjectManifest]]) and a script's `//> using dep`
 * directives (`onion.tools.ScriptDirectives`), so the two can never disagree about it.
 *
 * A declared version must be *exact*: it names one artifact, not a rule for picking one.
 * Refused: Maven ranges (`[1.0,2.0)`), Ivy/Gradle dynamic revisions (`1.+`), moving aliases
 * (`LATEST`, `RELEASE`, `latest.*`), and anything empty or containing whitespace. Kept: SemVer
 * build metadata (`1.0.0+build.5`) and `-SNAPSHOT` versions.
 *
 * Written in Onion: `OnionProjectFiles.isExactVersion` (src/main/onion-late/onion/tools/project).
 */
object DependencyVersion:
  def isExact(version: String): Boolean = ProjectInOnion.files.isExactVersion(version)
