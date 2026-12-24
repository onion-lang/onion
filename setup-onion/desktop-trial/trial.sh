#!/usr/bin/env bash
# Temporary: installs Onion and its extension into the desktop VS Code, and debugs a script.
set -euxo pipefail
here=$(cd "$(dirname "$0")" && pwd); repo=$(cd "$here/../.." && pwd)
export TRIAL="$RUNNER_TEMP/trial" ONION_RELEASES=http://localhost:8123
mkdir -p "$TRIAL/my work"
printf 'def total(xs: List[Int]): Int {\n  var sum = 0\n  foreach x in xs {\n    sum += x\n  }\n  return sum\n}\n\nprintln("total: #{total([1, 2, 3])}")\n' > "$TRIAL/my work/hello.on"
cd "$repo"; java -jar bootstrap/seed/onion-seed.jar build.on dist 2>&1 | tail -4
cd "$here"; npm init -y >/dev/null; npm install --no-audit --no-fund @vscode/test-electron 2>&1 | tail -1
node serve.js "$repo/target/standalone/onion-dist.zip" & server=$!
if command -v cygpath >/dev/null; then export REPO=$(cygpath -w "$repo") TRIAL=$(cygpath -w "$TRIAL"); else export REPO=$repo; fi
sleep 1
if [ "$(uname -s)" = Linux ]; then xvfb-run -a node run.js; else node run.js; fi
kill $server || true
