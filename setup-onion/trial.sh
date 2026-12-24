#!/usr/bin/env bash
# Temporary: the installers on machines without Java.
set -euxo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
flow='set -e; . "$1" 2>/dev/null || true; command -v onion; onion --version; echo "println(\"héllo\")" > /tmp/x.on; onion /tmp/x.on; time onion /tmp/x.on; cd /tmp; rm -rf hello; onion new hello; cd hello; onion test; "$HOME/.local/lib/onion-jdk/bin/java" --list-modules | grep jdk.jdi'
if [ "$(uname -s)" = Linux ]; then
  for image in ubuntu:24.04 alpine:3 fedora:latest debian:12-slim; do
    case $image in
      ubuntu*|debian*) prep='apt-get update -qq && apt-get install -yqq curl ca-certificates >/dev/null' ;;
      alpine*) prep='apk add -q curl' ;;
      *) prep=true ;;
    esac
    docker run --rm -v "$root:/src:ro" $image sh -c "$prep; export SHELL=/bin/sh; cat /src/install.sh | sh && cat ~/.profile && sh -c '$(printf %s "$flow" | sed "s/'/'\\\\''/g")' x ~/.profile && sh /src/install.sh && sh /src/install.sh --uninstall && find ~/.local ; cat ~/.profile" 2>&1
  done
else
  export HOME=$RUNNER_TEMP/home SHELL=/bin/zsh JAVA_HOME=/none; mkdir -p "$HOME"
  sh "$root/install.sh"; cat "$HOME/.zshrc"
  unset JAVA_HOME
  J="$HOME/.local/lib/onion-jdk/bin/java"; L="$HOME/.local/lib/onion"; echo 'println("ok")' > /tmp/y.on
  ls -la "$HOME/.local/lib/onion-jdk/lib/server"
  ONION_GENERATE_CDS=1 "$HOME/.local/bin/onion" /tmp/y.on || true
  ls "$L/lib" | grep jsa || true
  "$J" -XX:ArchiveClassesAtExit=/tmp/a.jsa -Xlog:cds -Xlog:cds+dynamic=info -cp "$L/onion.jar:$(ls "$L"/lib/*.jar | tr '\n' :)" onion.tools.OnionCli /tmp/y.on | tail -20 || true
  ls -la /tmp/a.jsa || true
  zsh -c "$flow" x "$HOME/.zshrc"
  sh "$root/install.sh" --uninstall; find "$HOME/.local"
fi
