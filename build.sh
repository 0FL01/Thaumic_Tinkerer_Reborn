#!/usr/bin/env bash
# One-command build for Thaumic Tinkerer Reborn.
#
# Why this script exists — plain `gradle build` is unreliable on this machine:
#   1. JAVA_HOME points at a JRE 8 (jre1.8.0_511, no javac) while `javac` on
#      PATH is 25, so neither can compile 1.8 sources for ForgeGradle 3.
#   2. ~/.gradle/gradle.properties used to pin org.gradle.java.home to a JDK 17
#      path that no longer exists. Every build that had to START a daemon died
#      with "Could not dispatch a message to the daemon" — --no-daemon simply
#      made it visible because it always starts a fresh one.
#   3. The project path contains CJK characters and gradle.properties is
#      decoded as ISO-8859-1, so the JDK path cannot be stored there.
#
# This script pins the JDK on the command line (where the path survives
# unmangled) and always builds offline against the local ForgeGradle cache.
#
# Usage:
#   ./build.sh                      full build, jar lands in build/libs/
#   ./build.sh clean build          extra arguments are passed to Gradle
#   ./build.sh compileJava          compile only, fast feedback
#   RESET=1 ./build.sh              stop daemons + purge stale registry (use if it hangs)
#   DAEMON=0 ./build.sh             run without any daemon
#   WARM=0 ./build.sh               disable automatic daemon pre-warming

set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT" || exit 1

ZULU="$ROOT/../build-tools/zulu8.78.0.19-ca-jdk8.0.412-win_x64"
GRADLE_BIN="${GRADLE_BIN:-$HOME/.gradle/wrapper/dists/gradle-4.10.3-bin/31t79e2qsceia4mkbojplrgx/gradle-4.10.3/bin/gradle}"

die() {
    printf '\n[build] ERROR: %s\n' "$*" >&2
    exit 1
}

[ -d "$ZULU" ] || die "JDK 8 not found at $ZULU (was build-tools moved?)"
[ -f "$ZULU/bin/javac.exe" ] || die "$ZULU is not a JDK (no bin/javac.exe); point it at a full JDK 8"
[ -f "$GRADLE_BIN" ] || die "Gradle 4.10.3 launcher not found: $GRADLE_BIN (override with GRADLE_BIN=...)"

export JAVA_HOME="$ZULU"
export PATH="$JAVA_HOME/bin:$PATH"

JVMARGS="-Xmx2G -XX:MaxMetaspaceSize=512m -Dfile.encoding=UTF-8 -Duser.language=en -Duser.country=US \
-Dsun.net.client.defaultConnectTimeout=5000 \
-Dsun.net.client.defaultReadTimeout=20000"

if [ "$#" -gt 0 ]; then
    TASKS=("$@")
else
    TASKS=(build)
fi

if [ "${RESET:-0}" = "1" ]; then
    printf '[build] stopping existing daemons\n'
    "$GRADLE_BIN" --stop >/dev/null 2>&1
    # Orphaned gradle JVMs (left behind by an interrupted build) hold the
    # ~/.gradle cache locks and make the next run hang silently at configure.
    printf '[build] killing orphan gradle JVMs\n'
    powershell -NoProfile -Command \
        "Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | \
         Where-Object { \$_.CommandLine -match 'org.gradle' } | \
         ForEach-Object { Stop-Process -Id \$_.ProcessId -Force }" >/dev/null 2>&1 || true
    # Daemon JVMs killed outright (agent shells, TaskStop, crashes) stay marked
    # "busy" in the registry forever; the next run then refuses every daemon
    # and forks a fresh JVM. Purge the registry so it rebuilds from scratch.
    printf '[build] purging stale daemon registry\n'
    rm -f "$HOME/.gradle/daemon/4.10.3/registry.bin" \
          "$HOME/.gradle/daemon/4.10.3/registry.bin.lock" 2>/dev/null
fi

printf '[build] jdk    : %s\n' "$JAVA_HOME"
printf '[build] gradle : %s\n' "$GRADLE_BIN"
printf '[build] tasks  : %s\n\n' "${TASKS[*]}"

# A persistent daemon is the default: with --no-daemon every build paid
# ~15-20 s just for JVM startup + ForgeGradle plugin loading. The old daemon
# hangs were traced to unbounded network probing and orphan-JVM cache locks,
# both capped/removed below, so keeping a warm daemon is now safe. DAEMON=0
# falls back to a fresh JVM per build.
GRADLE_MODE=()
[ "${DAEMON:-1}" = "0" ] && GRADLE_MODE=(--no-daemon)

# Cap ForgeGradle's network probing: even with --offline it still touches the
# maven metadata once, and an unreachable network used to stall configure for
# minutes on TCP timeouts. 5s connect / 15s read keeps the worst case at ~20s.
GRADLE_PROPS=(-Dorg.gradle.internal.http.connectionTimeout=5000 \
              -Dorg.gradle.internal.http.socketTimeout=15000)

# ---------------------------------------------------------------- warm daemon
# Agent shells kill their whole process tree on exit (including detached
# Start-Process children), so a pre-warmed daemon cannot outlive the session
# here, and spawning one mid-build only makes two daemons race for CPU
# (measured: 160 s vs 84 s). WARM defaults to 0; set WARM=1 manually when
# running build.sh from a real terminal, where a daemon does survive and the
# pre-warm guarantees the next build finds one.
if [ "${WARM:-0}" = "1" ] && [ "${DAEMON:-1}" = "1" ]; then
    if "$GRADLE_BIN" --status 2>/dev/null | grep -qE '^ *[0-9]+ +IDLE'; then
        printf '[build] daemon   : warm daemon already alive\n'
    else
        printf '[build] daemon   : none alive, pre-warming one (detached)\n'
        WARM_CMD="$ROOT/.warm_daemon.cmd"
        {
            printf '@echo off\r\n'
            printf 'cd /d "%s"\r\n' "$(cygpath -w "$ROOT")"
            # Identical identity flags (java home + jvmargs) so real builds
            # judge this daemon compatible and connect to it. Single line: cmd
            # files have no backslash continuations.
            printf 'call "%s" tasks --offline --console=plain -Dorg.gradle.java.home="%s" -Dorg.gradle.jvmargs="%s"\r\n' \
                "$(cygpath -w "${GRADLE_BIN}.bat")" "$(cygpath -w "$ZULU")" "$JVMARGS"
            printf 'del "%%~f0"\r\n'
        } > "$WARM_CMD"
        powershell -NoProfile -Command \
            "Start-Process -FilePath '$(cygpath -w "$WARM_CMD")' -WindowStyle Hidden" \
            >/dev/null 2>&1 || true
    fi
fi

"$GRADLE_BIN" "${TASKS[@]}" "${GRADLE_MODE[@]}" "${GRADLE_PROPS[@]}" --offline --console=plain \
    -Dorg.gradle.java.home="$JAVA_HOME" \
    -Dorg.gradle.jvmargs="$JVMARGS"
STATUS=$?

if [ "$STATUS" -ne 0 ]; then
    printf '\n[build] FAILED (exit %s)\n' "$STATUS" >&2
    printf '[build] If the log ends with "Could not dispatch a message to the daemon",\n' >&2
    printf '        the cached daemon is stale: run  RESET=1 ./build.sh\n' >&2
    exit "$STATUS"
fi

JAR="$(ls -t build/libs/*.jar 2>/dev/null | head -1)"
if [ -z "${JAR:-}" ]; then
    printf '\n[build] no jar produced\n' >&2
    exit 1
fi

printf '[build] OK     %s\n' "$JAR"
printf '[build]        %s bytes   sha256:%s\n' "$(stat -c %s "$JAR")" "$(sha256sum "$JAR" | cut -c1-16)"

# ---------------------------------------------------------------- distribution
# The jar is deployed to every install that runs this mod. Only the newest build
# is kept: stale jars carrying the same prefix are deleted first, so no backups
# accumulate. Set DEPLOY=0 to build without copying.

SRC="$(cd "$(dirname "$JAR")" && pwd)/$(basename "$JAR")"
JAR_NAME="$(basename "$JAR")"
PREFIX="${JAR_NAME%%-*}"          # ThaumicTinkererReborn

DESKTOP="${HOME}/Desktop"
[ -d "$DESKTOP" ] || DESKTOP="$(dirname "$(dirname "$ROOT")")"
DEPLOY_DIRS=(
    "$DESKTOP/梦世界客户端V1.0.0/.minecraft/versions/测试版/mods"
    "$DESKTOP/server/mods"
)

if [ "${DEPLOY:-1}" = "0" ]; then
    printf '[build] DEPLOY=0, skipping distribution\n'
    exit 0
fi

# Nothing artifact-producing (the daemon warm-up runs `tasks`) has nothing to
# distribute.
case " ${TASKS[*]} " in
    *build*|*jar*|*assemble*) ;;
    *) printf '[build] no artifact tasks, skipping distribution\n'
       exit 0 ;;
esac

# build/libs itself must hold a single jar as well.
for old in build/libs/*.jar; do
    [ -e "$old" ] || continue
    [ "$old" = "$JAR" ] && continue
    rm -f "$old" && printf '[build] pruned  %s\n' "$old"
done

for dir in "${DEPLOY_DIRS[@]}"; do
    if [ ! -d "$dir" ]; then
        printf '[build] SKIP    %s (not found)\n' "$dir" >&2
        continue
    fi
    # drop every older copy of this mod, then place the fresh jar
    for old in "$dir/$PREFIX"-*.jar; do
        [ -e "$old" ] || continue
        [ "$(cd "$dir" && pwd)/$(basename "$old")" = "$SRC" ] && continue
        rm -f "$old" && printf '[build] removed %s\n' "$old"
    done
    if cp -f "$SRC" "$dir/$JAR_NAME"; then
        printf '[build] copied  %s\n' "$dir/$JAR_NAME"
    else
        printf '[build] ERROR: copy to %s failed\n' "$dir" >&2
    fi
done
