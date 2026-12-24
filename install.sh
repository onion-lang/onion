#!/bin/sh
# Installs Onion on Linux and macOS. On Windows, use install.ps1.
#
#   curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
#
# Nothing has to be there first: without a JDK 17 or later, it installs one for Onion alone.
# Run it again to update. Options go after `sh -s --`; --help lists them.
set -eu

RELEASES="${ONION_RELEASES:-https://github.com/onion-lang/onion/releases}"   # only the tests set these two
JDK_API="${ONION_JDK_API:-https://api.adoptium.net}"
JDK_FEATURE=25
MARK="# added by the Onion installer"

fail() {
  echo "Error: $1" >&2
  exit 1
}

usage() {
  cat <<'USAGE'
usage: install.sh [--vscode] [--version=X.Y.Z] [--no-jdk] [--no-modify-path] [--from-source] [--uninstall]

  --vscode            add the extension to VS Code, and to the editors built on it
  --version=X.Y.Z     a release other than the latest
  --no-jdk            never download a JDK
  --no-modify-path    leave the shell's startup file alone
  --from-source       build the checkout this script is in, in place of a download
  --uninstall         remove what this script installed

Environment variables:
  ONION_INSTALL_DIR   where to install (default: ~/.local)
  ONION_VERSION       the same as --version
USAGE
}

# fetch URL FILE
fetch() {
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL --retry 3 -o "$2" "$1"
  elif command -v wget >/dev/null 2>&1; then
    wget -q -O "$2" "$1"
  else
    fail "curl or wget is required."
  fi
}

# verify FILE SHA256
verify() {
  if command -v sha256sum >/dev/null 2>&1; then
    actual=$(sha256sum < "$1")
  else
    actual=$(shasum -a 256 < "$1")   # macOS
  fi
  [ -n "$2" ] && [ "${actual%% *}" = "$2" ] || fail "The checksum of $(basename "$1") does not match. Nothing was changed; try again."
}

# A word that the shell reads back as it is.
quoted() { printf "'%s'" "$(printf '%s' "$1" | sed "s/'/'\\\\''/g")"; }

# ---- Java ----

# What the Java that the launchers would start is: a `jdk`, only a `runtime` (without the module
# jdk.jdi, Onion runs but its debugger does not), or `none` that is new enough. On macOS,
# /usr/bin/java exists without any Java, so ask it.
java_kind() {
  java="java"
  [ -z "${JAVA_HOME:-}" ] || java="$JAVA_HOME/bin/java"
  major=$("$java" -version 2>&1 | sed -n 's/.* version "\(1\.\)\{0,1\}\([0-9]*\).*/\2/p' | head -n 1) || true
  if [ -z "$major" ] || [ "$major" -lt 17 ]; then
    echo none
  elif "$java" --list-modules 2>/dev/null | grep '^jdk\.jdi' >/dev/null; then
    echo jdk
  else
    echo runtime
  fi
}

install_jdk() {
  case "$(uname -s)" in
    Darwin) os=mac ;;
    Linux) if ls /lib/ld-musl-* >/dev/null 2>&1; then os=alpine-linux; else os=linux; fi ;;
    *) fail "There is no JDK to download for $(uname -s). Install a JDK 17 or later first." ;;
  esac
  case "$(uname -m)" in
    x86_64|amd64) arch=x64 ;;
    arm64|aarch64) arch=aarch64 ;;
    *) fail "There is no JDK to download for $(uname -m). Install a JDK 17 or later first." ;;
  esac
  fetch "$JDK_API/v3/assets/latest/$JDK_FEATURE/hotspot?architecture=$arch&image_type=jdk&os=$os&vendor=eclipse" "$work/jdk.json" ||
    fail "Cannot reach $JDK_API. Install a JDK 17 or later yourself, then run this again."
  # The answer has an installer too on some systems; the archive is the one called "package".
  tr ',{}' '\n\n\n' < "$work/jdk.json" | awk '/"package"/ { on = 1 } on' > "$work/package"
  url=$(sed -n 's/^ *"link" *: *"\([^"]*\)".*/\1/p' "$work/package" | head -n 1)
  sum=$(sed -n 's/^ *"checksum" *: *"\([^"]*\)".*/\1/p' "$work/package" | head -n 1)
  [ -n "$url" ] && [ -n "$sum" ] || fail "There is no JDK $JDK_FEATURE for $os $arch. Install a JDK 17 or later yourself, then run this again."
  if [ "$(cat "$JDK_DIR/onion-checksum" 2>/dev/null)" = "$sum" ]; then return; fi

  echo "Downloading a JDK for Onion (Eclipse Temurin $JDK_FEATURE, about 140 MB)..."
  fetch "$url" "$work/jdk.tar.gz" || fail "Cannot download $url"
  verify "$work/jdk.tar.gz" "$sum"
  mkdir "$work/jdk"
  tar -xzf "$work/jdk.tar.gz" -C "$work/jdk"
  for root in "$work"/jdk/*/Contents/Home "$work"/jdk/*; do   # the first one is macOS
    if [ -x "$root/bin/java" ]; then
      echo "$sum" > "$root/onion-checksum"
      # The JDK for macOS comes without its own class archive, which Onion's builds on.
      [ -f "$root/lib/server/classes.jsa" ] || "$root/bin/java" -Xshare:dump >/dev/null 2>&1 || true
      rm -rf "${JDK_DIR:?}"
      mv "$root" "$JDK_DIR"
      return
    fi
  done
  fail "The JDK archive has no bin/java."
}

# ---- Onion ----

download_onion() {
  VERSION="${VERSION#v}"
  if [ "$VERSION" = latest ]; then
    from="$RELEASES/latest/download"
  else
    case "$VERSION" in
      *[!0-9A-Za-z.+-]*) fail "Not an Onion version: $VERSION" ;;
      [0-9]*.[0-9]*.[0-9]*) ;;
      *) fail "Not an Onion version: $VERSION" ;;
    esac
    from="$RELEASES/download/v$VERSION"
  fi
  fetch "$from/checksums.txt" "$work/checksums.txt" || fail "Cannot download Onion $VERSION from $RELEASES"
  zip=$(awk '$2 ~ /^onion-dist-.*\.zip$/ { print $2; exit }' "$work/checksums.txt")
  sum=$(awk '$2 ~ /^onion-dist-.*\.zip$/ { print $1; exit }' "$work/checksums.txt")
  [ -n "$zip" ] || fail "Release $VERSION has no onion-dist ZIP."
  VERSION="${zip#onion-dist-}"
  VERSION="${VERSION%.zip}"
  echo "Downloading Onion $VERSION..."
  fetch "$RELEASES/download/v$VERSION/$zip" "$work/$zip" || fail "Cannot download $zip"
  verify "$work/$zip" "$sum"
  mkdir "$work/dist"
  if command -v unzip >/dev/null 2>&1; then
    unzip -q "$work/$zip" -d "$work/dist"
  else
    # Many servers and containers have no unzip. A JDK has jar.
    jar=jar
    [ -z "${JAVA_HOME:-}" ] || jar="$JAVA_HOME/bin/jar"
    [ ! -x "$JDK_DIR/bin/jar" ] || jar="$JDK_DIR/bin/jar"
    (cd "$work/dist" && "$jar" -xf "$work/$zip") || fail "Cannot unpack $zip. Install unzip."
  fi
}

build_onion() {
  source=$(CDPATH= cd -- "$(dirname "$0")" 2>/dev/null && pwd) || source=.
  [ -f "$source/build.on" ] || source=$(pwd)
  [ -f "$source/build.on" ] || fail "--from-source needs a checkout: git clone https://github.com/onion-lang/onion"
  java="java"
  [ -z "${JAVA_HOME:-}" ] || java="$JAVA_HOME/bin/java"
  [ ! -x "$JDK_DIR/bin/java" ] || java="$JDK_DIR/bin/java"
  echo "Building Onion in $source..."
  (cd "$source" && "$java" -jar bootstrap/seed/onion-seed.jar build.on build)
  cp -R "$source/target/standalone/dist" "$work/dist"
}

# A command in $BIN_DIR starts the one of the distribution, with the JDK that was installed for it.
write_command() {
  cat > "$work/command" <<COMMAND
#!/bin/sh
$MARK
unset ONION_HOME
if [ -x $(quoted "$JDK_DIR/bin/java") ]; then
    JAVA_HOME=$(quoted "$JDK_DIR")
    export JAVA_HOME
fi
exec $(quoted "$HOME_DIR/bin/$1") "\$@"
COMMAND
  chmod +x "$work/command"
  mv -f "$work/command" "$BIN_DIR/$1"
}

install_onion() {
  if [ -d "$HOME_DIR" ] && [ ! -f "$HOME_DIR/onion.jar" ] && [ -n "$(ls -A "$HOME_DIR")" ]; then
    fail "$HOME_DIR holds something other than Onion. Set ONION_INSTALL_DIR to another directory."
  fi
  chmod +x "$work"/dist/bin/*
  rm -rf "${HOME_DIR:?}"
  mv "$work/dist" "$HOME_DIR"
  for file in "$HOME_DIR"/bin/*; do
    case "$file" in *.bat|*.sh) ;; *) write_command "$(basename "$file")" ;; esac
  done
  echo 'println("ok")' > "$work/check.on"
  # This first run also writes the class archive that halves the time later runs take to start.
  # A JVM that cannot write one still runs the program.
  # The JVM writes its remarks on the archive between the program's lines.
  ONION_GENERATE_CDS=1 "$BIN_DIR/onion" "$work/check.on" > "$work/log" 2>&1 || true
  grep -x ok "$work/log" >/dev/null || { cat "$work/log" >&2; fail "Onion is installed in $HOME_DIR, but does not run."; }
}

# ---- PATH ----

startup_file() {
  case "$(basename "${SHELL:-sh}")" in
    zsh) echo "${ZDOTDIR:-$HOME}/.zshrc" ;;
    bash) if [ "$(uname -s)" = Darwin ]; then echo "$HOME/.bash_profile"; else echo "$HOME/.bashrc"; fi ;;
    fish) echo "${XDG_CONFIG_HOME:-$HOME/.config}/fish/conf.d/onion.fish" ;;
    *) echo "$HOME/.profile" ;;
  esac
}

modify_path() {
  case ":$PATH:" in *":$BIN_DIR:"*) return ;; esac
  file=$(startup_file)
  case "$file" in
    *.fish) line="set -gx PATH $(quoted "$BIN_DIR") \$PATH" ;;
    *) line="export PATH=$(quoted "$BIN_DIR"):\"\$PATH\"" ;;
  esac
  if [ "$MODIFY_PATH" = 0 ]; then
    printf '\nTo use the commands, add this to %s:\n\n  %s\n' "$file" "$line"
    return
  fi
  if ! grep -F "$line" "$file" >/dev/null 2>&1; then
    mkdir -p "$(dirname "$file")"
    printf '\n%s  %s\n' "$line" "$MARK" >> "$file"
    echo "Added $BIN_DIR to the PATH in $file."
  fi
  printf '\nOpen a new terminal, or run this in the current one:\n\n  %s\n' "$line"
}

# ---- Editors ----

# The command lines of VS Code and the editors built on it. On macOS they are often not on the PATH.
editors() {
  for name in code code-insiders codium cursor windsurf; do command -v "$name" || true; done
  for app in "/Applications" "$HOME/Applications"; do
    for file in "$app"/*.app/Contents/Resources/app/bin/code; do
      if [ -x "$file" ] && ! command -v code >/dev/null 2>&1; then echo "$file"; fi
    done
  done
}

add_extension() {
  extension="$HOME_DIR/editors/onion-lang.vsix"
  editors > "$work/editors"
  if [ "$VSCODE" = 0 ]; then
    if [ -s "$work/editors" ] && [ -f "$extension" ]; then
      printf '\nFor VS Code: run this installer with --vscode, or\n\n  code --install-extension %s\n' "$(quoted "$extension")"
    fi
    return
  fi
  [ -f "$extension" ] || fail "Onion is installed, but this release has no VS Code extension. The first one is 0.171.0."
  [ -s "$work/editors" ] || fail "Onion is installed, but VS Code was not found. Start it, run \"Shell Command: Install 'code' command in PATH\", then run this again."
  while IFS= read -r editor; do
    "$editor" --install-extension "$extension" --force </dev/null >"$work/log" 2>&1 ||
      { cat "$work/log" >&2; fail "Onion is installed, but $editor did not take the extension."; }
    echo "Added the Onion extension to $editor."
  done < "$work/editors"
}

uninstall() {
  [ -f "$HOME_DIR/onion.jar" ] || fail "There is no Onion in $HOME_DIR."
  for file in "$BIN_DIR"/onion*; do
    if grep -F -e "$MARK" -e "$HOME_DIR/onion.jar" "$file" >/dev/null 2>&1; then rm -f "${file:?}"; fi
  done
  rm -rf "${HOME_DIR:?}" "${JDK_DIR:?}"
  file=$(startup_file)
  if grep -F "$MARK" "$file" >/dev/null 2>&1; then
    grep -v -F "$MARK" "$file" > "$work/startup" || true
    cat "$work/startup" > "$file"   # not mv: the file may be a link
  fi
  echo "Onion is removed."
}

# Everything runs from here, so that a download cut in the middle runs nothing.
main() {
  VERSION="${ONION_VERSION:-latest}"
  FROM_SOURCE=0
  JDK=1
  VSCODE=0
  MODIFY_PATH=1
  UNINSTALL=0
  for arg in "$@"; do
    case "$arg" in
      --version=*) VERSION="${arg#--version=}" ;;
      --no-jdk) JDK=0 ;;
      --vscode) VSCODE=1 ;;
      --no-modify-path) MODIFY_PATH=0 ;;
      --from-source) FROM_SOURCE=1 ;;
      --uninstall) UNINSTALL=1 ;;
      -h|--help) usage; exit 0 ;;
      *) echo "Unknown option: $arg" >&2; usage >&2; exit 2 ;;
    esac
  done
  case "$(uname -s)" in
    MINGW*|MSYS*|CYGWIN*) fail "On Windows, run this in PowerShell: irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex" ;;
  esac

  prefix="${ONION_INSTALL_DIR:-$HOME/.local}"
  mkdir -p "$prefix/bin" "$prefix/lib"
  prefix=$(CDPATH= cd -- "$prefix" && pwd)
  BIN_DIR="$prefix/bin"
  HOME_DIR="$prefix/lib/onion"
  JDK_DIR="$prefix/lib/onion-jdk"
  # On the same disk as the target, so that putting a finished download in place is one step.
  work=$(mktemp -d "$prefix/lib/onion-install-XXXXXX")
  trap 'rm -rf "${work:?}"' EXIT
  trap 'exit 1' HUP INT TERM

  if [ "$UNINSTALL" = 1 ]; then uninstall; return; fi

  if [ "$JDK" = 0 ]; then
    [ -d "$JDK_DIR" ] || [ "$(java_kind)" != none ] || fail "Onion needs Java 17 or later. Install it, or leave out --no-jdk."
  elif [ -d "$JDK_DIR" ] || [ "$(java_kind)" != jdk ]; then
    install_jdk   # or update it
  fi
  if [ "$FROM_SOURCE" = 1 ]; then build_onion; else download_onion; fi
  install_onion
  version=$("$BIN_DIR/onion" --version 2>/dev/null | sed -n 's/.*version //p')
  echo "Installed Onion $version in $HOME_DIR"
  modify_path
  add_extension
  printf '\nThen try it:\n\n  onion repl          # type Onion, see the result\n  onion new hello     # start a project\n'
}

main "$@"
