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
# Only errors in the code are for the model: not a crash, nor an Onion too old for --hook.
case "$said" in
  *"onion check: "*) ;;
  *) exit 0 ;;
esac
# The JVM announces JAVA_TOOL_OPTIONS, which would only cost tokens.
printf '%s\n' "$said" | grep -v '^Picked up .*JAVA' >&2
exit 2
