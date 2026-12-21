#!/bin/bash
# SessionStart hook for Claude Code on the web.
#
# Sets a UTF-8 locale, which test and sample names need, and builds the compiler once so
# that the first build of the session does not start cold.
set -euo pipefail

if [ "${CLAUDE_CODE_REMOTE:-}" != "true" ]; then
  exit 0
fi

if locale -a 2>/dev/null | grep -qi '^C\.utf8$'; then
  echo 'export LC_ALL=C.utf8' >> "$CLAUDE_ENV_FILE"
  echo 'export LANG=C.utf8' >> "$CLAUDE_ENV_FILE"
elif locale -a 2>/dev/null | grep -qi '^C\.UTF-8$'; then
  echo 'export LC_ALL=C.UTF-8' >> "$CLAUDE_ENV_FILE"
  echo 'export LANG=C.UTF-8' >> "$CLAUDE_ENV_FILE"
fi

cd "$CLAUDE_PROJECT_DIR"
LC_ALL=C.utf8 LANG=C.utf8 python3 build.py build
