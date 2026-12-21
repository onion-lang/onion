#!/usr/bin/env bash
# Build and test every dogfood project with the compiler and battery from this checkout.
#
# Pass project names to limit the run. Pass --prebuilt first to reuse local artifacts.
# ONION_JAR overrides the standalone compiler. LLM_VERSION selects a published battery.
set -u

here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/.." && pwd)
battery_version=0.0.0-dogfood

prebuilt=0
if [ "${1:-}" = "--prebuilt" ]; then
  prebuilt=1
  shift
fi

# Nothing here may reach a real service. Drop credentials, and point every API base URL
# at a port that refuses connections, so even a mistaken live call fails at once.
unset ANTHROPIC_API_KEY ANTHROPIC_AUTH_TOKEN GITHUB_TOKEN GH_TOKEN SLACK_WEBHOOK_URL
export ANTHROPIC_BASE_URL=http://127.0.0.1:9
export GITHUB_API_URL=http://127.0.0.1:9

if [ "$prebuilt" = 0 ]; then
  (cd "$root" && java -jar bootstrap/seed/onion-seed.jar build.on test-llm) || exit 1
fi

jar=${ONION_JAR:-"$root/target/standalone/dist/onion.jar"}
if [ ! -f "$jar" ]; then
  echo "dogfood: run ./build.on test-llm or set ONION_JAR" >&2
  exit 1
fi
jar=$(cd "$(dirname "$jar")" && pwd)/$(basename "$jar")
echo "dogfood: using $jar"

# A file: URL for a directory, percent-encoded and right on Windows too.
file_url() {
  echo 'println(java.nio.file.Path::of(args[0]).toAbsolutePath().toUri().toString())' > "$workdir/url.on"
  onion "$workdir/url.on" "$1"
}

onion() { java -cp "$jar" onion.tools.OnionCli "$@"; }

if [ "$#" -gt 0 ]; then
  projects="$*"
else
  projects=$(cd "$here" && for d in */onion.toml; do dirname "$d"; done)
fi

failed=""
repo="$root/target/standalone/repository"
battery="$repo/org/onion-lang/onion-llm/$battery_version/onion-llm-$battery_version.jar"
workdir=""
trap '[ -n "$workdir" ] && rm -rf "$workdir"' EXIT

for p in $projects; do
  echo "== dogfood/$p"
  dir="$here/$p"
  copy=""
  if grep -q "$battery_version" "$dir/onion.toml"; then
    if [ -z "$workdir" ]; then workdir=$(mktemp -d) || exit 1; fi
    copy=$(mktemp -d "$workdir/project-XXXXXX") || exit 1
    cp -R "$dir/." "$copy/" || exit 1
    dir="$copy"
    if [ -f "$battery" ] && [ -z "${LLM_VERSION:-}" ]; then
      url=$(file_url "$repo") || exit 1
      printf '\n[[repositories]]\nurl = "%s"\n' "$url" >> "$dir/onion.toml"
    else
      version=${LLM_VERSION:-$(basename "$jar" .jar | sed 's/^onion-//')}
      if ! printf '%s' "$version" | grep -Eq '^[0-9]+\.[0-9]+\.[0-9]+$'; then
        version=$(curl -fsS https://repo.maven.apache.org/maven2/org/onion-lang/onion-llm/maven-metadata.xml |
          sed -n 's|.*<release>\(.*\)</release>.*|\1|p')
      fi
      [ -n "$version" ] || exit 1
      sed -i "s/$battery_version/$version/" "$dir/onion.toml" || exit 1
      echo "dogfood: $p uses onion-llm $version from Maven Central"
    fi
    rm -f "$dir/onion.lock"
  fi
  (
    cd "$dir" || exit 1
    onion build && onion test --report-xml target/test-reports/junit.xml
  ) || failed="$failed $p"
  if [ -n "$workdir" ] && [ -d "$dir/target/test-reports" ] && [ "$dir" = "$copy" ]; then
    mkdir -p "$here/$p/target"
    cp -R "$dir/target/test-reports" "$here/$p/target/"
  fi
done

if [ -n "$failed" ]; then
  echo "dogfood: FAILED:$failed" >&2
  exit 1
fi
echo "dogfood: all passed"
