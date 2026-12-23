#!/usr/bin/env bash
# Installs an Onion release for the rest of a GitHub Actions job. action.yml runs it.
#
#   ONION_VERSION   a release (0.171.0 or v0.171.0), or latest
#   ONION_RELEASES  where releases are; only the test sets it
set -euo pipefail

releases="${ONION_RELEASES:-https://github.com/onion-lang/onion/releases}"
version="${ONION_VERSION:-latest}"

fail() {
  echo "::error title=setup-onion::$1"
  exit 1
}

fetch() { curl -fsSL --retry 3 "$@"; }

if [ "$version" = latest ]; then
  # The page redirects to the newest release. The API would count against a rate limit.
  page=$(fetch -o /dev/null -w '%{url_effective}' "$releases/latest") || fail "Cannot reach $releases"
  version="${page##*/}"
fi
version="${version#v}"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+[0-9A-Za-z.+-]*$ ]] || fail "Not an Onion version: $version"

command -v java >/dev/null || fail "Java not found. Leave java-version set, or install Java 17 or later first."

work=$(mktemp -d "$RUNNER_TEMP/onion-XXXXXX")
zip="onion-dist-$version.zip"
fetch -o "$work/$zip" "$releases/download/v$version/$zip" || fail "There is no Onion release $version"
fetch -o "$work/checksums.txt" "$releases/download/v$version/checksums.txt" || fail "Release $version has no checksums.txt"

expected=$(awk -v name="$zip" '$2 == name { print $1 }' "$work/checksums.txt")
if command -v sha256sum >/dev/null; then
  actual=$(sha256sum < "$work/$zip")
else
  actual=$(shasum -a 256 < "$work/$zip")   # macOS
fi
[ -n "$expected" ] && [ "${actual%% *}" = "$expected" ] || fail "The checksum of $zip does not match checksums.txt"

home="$work/dist"
mkdir "$home"
if command -v unzip >/dev/null; then
  unzip -q "$work/$zip" -d "$home"
elif command -v jar >/dev/null; then   # Git Bash on Windows has no unzip
  (cd "$home" && jar -xf "../$zip")
else
  fail "Neither unzip nor jar found. Install unzip, or a JDK in place of the Java runtime."
fi
chmod +x "$home"/bin/*

if command -v cygpath >/dev/null; then home=$(cygpath -w "$home"); fi
echo "$home/bin" >> "$GITHUB_PATH"
echo "ONION_HOME=$home" >> "$GITHUB_ENV"
echo "version=$version" >> "$GITHUB_OUTPUT"
echo "Installed Onion $version"
