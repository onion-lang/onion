#!/usr/bin/env bash
# Installs an Onion release for the rest of a GitHub Actions job. action.yml runs it on Linux
# and macOS. ONION_VERSION names the release (0.171.0 or v0.171.0), or latest.
set -euo pipefail

fail() {
  echo "::error title=setup-onion::$1"
  exit 1
}

command -v java >/dev/null || fail "Java not found. Leave java-version set, or install Java 17 or later first."

work=$(mktemp -d "$RUNNER_TEMP/onion-XXXXXX")
export ONION_INSTALL_DIR="$work"
sh "$(dirname "$0")/../install.sh" --no-jdk --no-modify-path 2>&1 | tee "$work/log" ||
  fail "$(sed -n 's/^Error: //p' "$work/log" | tail -n 1)"

echo "$work/bin" >> "$GITHUB_PATH"
echo "ONION_HOME=$work/lib/onion" >> "$GITHUB_ENV"
echo "version=$(sed -n 's/^Installed Onion \([^ ]*\) .*/\1/p' "$work/log")" >> "$GITHUB_OUTPUT"
