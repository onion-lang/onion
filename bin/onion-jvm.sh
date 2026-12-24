# Shared JVM setup for the Onion launchers. Sourced, never executed.
#
# Expects ONION_HOME to be set. Leaves the flags to pass before -classpath in
# ONION_JVM_ARGS; the user's own flags stay in ONION_JAVA_OPTS.
#
# This file exists because `install.sh` once wrote launchers of its own, and the two sets had
# silently diverged: the same program started in half the time depending on how you got Onion.
# The installers now start these launchers, and `LauncherParitySpec` keeps it that way.
#
# Environment:
#   ONION_JAVA_OPTS     extra JVM flags (heap, an agent, -XX:TieredStopAtLevel=1, …).
#                       There was previously no way to set any of these short of
#                       hand-writing a `java -cp` command.
#   ONION_CDS_ARCHIVE   override the archive location; `off` turns it off.
#   ONION_DEBUG_STARTUP show what the JVM makes of the archive rather than silencing it.

ONION_JVM_ARGS=""

# Without a locale, as in a container, under cron or in a service, Java takes the system's text
# for ASCII: arguments, file names and output lose every other character (`é.txt` becomes
# `?.txt`). That is settled before any Onion code runs, so it is set here. A locale that
# someone did set is left alone, `C` included.
if [ -z "$LC_ALL$LC_CTYPE$LANG" ] && [ "$ONION_CONSOLE_ENCODING" != native ]; then
    export LC_CTYPE=C.UTF-8
fi

# JDK 24 turned the `sun.misc.Unsafe` memory-access methods into a terminal deprecation
# warning, and Scala 3.3's `LazyVals` calls one — so every single run printed four lines
# of warnings to stderr, which lands in anything capturing a tool's output. The option
# does not exist before JDK 23, and an unknown `--` option makes the JVM refuse to start,
# so the version is read from the JDK's own `release` file rather than probed by running
# java (which would cost a process launch on every invocation).
onion_java_home() {
    if [ -n "$JAVA_HOME" ]; then
        printf '%s' "$JAVA_HOME"
        return
    fi
    _onion_java=$(command -v java 2>/dev/null) || return
    # `readlink -f` is not POSIX, but every platform that has these launchers has it.
    _onion_real=$(readlink -f "$_onion_java" 2>/dev/null) || return
    printf '%s' "$(dirname "$(dirname "$_onion_real")")"
}

_onion_release="$(onion_java_home)/release"
if [ -r "$_onion_release" ]; then
    _onion_major=$(sed -n 's/^JAVA_VERSION="\([0-9]*\).*/\1/p' "$_onion_release" 2>/dev/null)
    if [ -n "$_onion_major" ] && [ "$_onion_major" -ge 23 ] 2>/dev/null; then
        ONION_JVM_ARGS="--sun-misc-unsafe-memory-access=allow"
    fi
fi

# The parallel collector. A compile is one short-lived burst of allocation; G1's write
# barriers and concurrent machinery buy it nothing and cost about 10% of both CPU and wall
# time (whole example corpus, warm: ~720 ms -> ~650 ms per pass). The serial collector
# spends even less CPU but its single-threaded pauses make the wall time worse, and a cold
# single-file run is the same under all three. A collector named in ONION_JAVA_OPTS wins
# -- the JVM refuses two.
case "$ONION_JAVA_OPTS" in
    *GC*) ;;
    *) ONION_JVM_ARGS="$ONION_JVM_ARGS -XX:+UseParallelGC" ;;
esac

# The heap starts at 4% of the memory, not at Java's 1.6%. A script that reads a lot of data
# spent up to half of its processor time on collections while the heap grew. Memory that is not
# used is not taken from the system, so a small script stays small. A share, unlike -Xms, never
# contradicts the user's own -Xmx, and -Xms in ONION_JAVA_OPTS wins.
ONION_JVM_ARGS="$ONION_JVM_ARGS -XX:InitialRAMPercentage=4"

# The startup archive (class-data sharing): the classes `onion` loads, kept ready to map into
# memory. It cuts the time to run a small script to about a third. `onion.tools.StartupArchive`
# makes it in the background on the first run, and again after an upgrade of Onion or the JDK;
# `onion.startup.archive` tells it where. An install that this user cannot write to keeps the
# archive in the user's cache directory instead.
if [ -z "$ONION_CDS_ARCHIVE" ]; then
    ONION_CDS_ARCHIVE="$ONION_HOME/lib/onion.jsa"
    if [ ! -w "$ONION_HOME/lib" ]; then
        if [ -n "$ONION_CACHE_DIR" ]; then
            _onion_cache="$ONION_CACHE_DIR"
        elif [ -d "$HOME/Library/Caches" ]; then
            _onion_cache="$HOME/Library/Caches/onion"
        else
            _onion_cache="${XDG_CACHE_HOME:-$HOME/.cache}/onion"
        fi
        _onion_id=$(printf '%s' "$ONION_HOME" | cksum | cut -d' ' -f1)
        [ -d "$_onion_cache" ] || mkdir -p "$_onion_cache" 2>/dev/null
        ONION_CDS_ARCHIVE="$_onion_cache/startup-$_onion_id.jsa"
    fi
fi

case "$ONION_CDS_ARCHIVE" in
    # ONION_JVM_ARGS is split at spaces, so such a path cannot be passed.
    off | *[[:space:]]*) ;;
    *)
        ONION_JVM_ARGS="$ONION_JVM_ARGS -Donion.startup.archive=$ONION_CDS_ARCHIVE"
        if [ -f "$ONION_CDS_ARCHIVE" ]; then
            # With -Xshare:auto, an archive from another JDK or for an install that has since
            # moved is refused and the JVM carries on normally. Correct, but it narrates the
            # refusal on stderr every run. Silence that unless someone is deliberately looking.
            ONION_JVM_ARGS="$ONION_JVM_ARGS -XX:SharedArchiveFile=$ONION_CDS_ARCHIVE -Xshare:auto"
            if [ -z "$ONION_DEBUG_STARTUP" ]; then
                ONION_JVM_ARGS="$ONION_JVM_ARGS -Xlog:cds=off -Xlog:cds+dynamic=off"
            fi
        fi
        ;;
esac
