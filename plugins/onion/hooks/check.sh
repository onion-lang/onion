#!/bin/sh
# After an edit: hands the event to `onion check --hook` when it is about a .on file.
# Starts nothing for other files, or where Onion is not installed.
event=$(cat)
case "$event" in
  *.on\"* | *.on\\n* | *.on\\r*) ;;
  *) exit 0 ;;
esac
command -v onion >/dev/null 2>&1 || exit 0
said=$(printf '%s' "$event" | onion check --hook 2>&1)
code=$?
# The JVM announces JAVA_TOOL_OPTIONS, which would only cost the model tokens.
[ -z "$said" ] || printf '%s\n' "$said" | grep -v '^Picked up .*JAVA' >&2
exit $code
