#!/usr/bin/env bash
set -eu
set -o pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SOURCES_DIR="$ROOT/Sources"
TESTS_DIR="$ROOT/Tests"
RESOURCES_DIR="$ROOT/Resources"
TOOLS_DIR="$ROOT/Tools"
CACHE_DIR="$ROOT/Cache"
DIST_DIR="$ROOT/Dist"

: "${MIDLET_NAME:=Flasks}"
: "${MIDLET_VENDOR:=fuckyouryan}"
: "${MIDLET_VERSION:=1.0.0}"
: "${MIDLET_CLASS:=flasks.FlasksMidlet}"
: "${JAR_NAME:=flasks}"
: "${SOURCE_LEVEL:=1.3}"
: "${TARGET_LEVEL:=1.3}"
: "${TEST_LEVEL:=8}"
: "${OBFUSCATE:=0}"
: "${CLDC_STUB:=$TOOLS_DIR/cldcapi11.jar}"
: "${MIDP_STUB:=$TOOLS_DIR/midpapi20.jar}"
: "${PROGUARD_JAR:=$TOOLS_DIR/proguard.jar}"

if [ -z "${JOBS:-}" ]; then
    JOBS="$(getconf _NPROCESSORS_ONLN 2>/dev/null || sysctl -n hw.ncpu 2>/dev/null || echo 1)"
fi

QUIET=0
LOG_FILE=""
STAGE=""
command=""

exec 3>&1

out() {
    echo "$@"
    if [ "$QUIET" = 1 ]; then
        echo "$@" >&3
    fi
}

stage_close() {
    if [ -n "$STAGE" ] && [ "$QUIET" = 1 ]; then
        echo "ok" >&3
    fi
    STAGE=""
}

step() {
    stage_close
    STAGE="$1"
    echo
    echo "==> $1"
    if [ "$QUIET" = 1 ]; then
        printf '%s ... ' "$1" >&3
    fi
}

die() {
    if [ "$QUIET" = 1 ]; then
        if [ -n "$STAGE" ]; then
            echo "FAILED" >&3
            STAGE=""
        fi
        echo "ERROR: $*" >&3
    fi
    echo "ERROR: $*" >&2
    exit 1
}

on_exit() {
    local status=$?
    if [ "$QUIET" = 1 ]; then
        if [ "$status" -ne 0 ]; then
            if [ -n "$STAGE" ]; then
                echo "FAILED" >&3
            fi
            echo "$command failed" >&3
        fi
        echo "log: $LOG_FILE" >&3
    fi
    return 0
}

trap on_exit EXIT

start_quiet() {
    QUIET=1
    mkdir -p "$CACHE_DIR"
    LOG_FILE="$CACHE_DIR/$1_$(date +%H_%M_%d_%m_%Y).log"
    exec >"$LOG_FILE" 2>&1
}

run() {
    printf '+'
    printf ' %q' "$@"
    printf '\n'
    "$@"
}

write_crlf() {
    local file="$1"
    shift
    : > "$file"
    local line
    for line in "$@"; do
        printf '%s\r\n' "$line" >> "$file"
    done
}

usage() {
    cat <<'EOF'
Usage: ./build.sh <command> [quietly]

  build    build Dist/<jar>.jar and Dist/<jar>.jad
  test     run the host tests (arguments after the command go to HostTests)
  clean    delete Cache/ and Dist/
  help     show this text

quietly: print only the stages and their result. The full output goes
to Cache/build_HH_MM_DD_MM_YYYY.log (Cache/test_... for test).

The JDK is taken from JAVA_HOME, then Tools/jdk8, then the system one.
build needs JDK 8. The environment is passed to every tool:
  JAVA_HOME=/path/to/jdk8 ./build.sh build

Overridable: MIDLET_NAME MIDLET_VENDOR MIDLET_VERSION MIDLET_CLASS JAR_NAME
SOURCE_LEVEL TARGET_LEVEL TEST_LEVEL OBFUSCATE JOBS
CLDC_STUB MIDP_STUB PROGUARD_JAR
EOF
}

find_jdk() {
    local java_bin=""
    local jh=""
    if [ -n "${JAVA_HOME:-}" ]; then
        java_bin="$JAVA_HOME/bin/"
    elif [ -x "$TOOLS_DIR/jdk8/bin/java" ]; then
        java_bin="$TOOLS_DIR/jdk8/bin/"
    elif [ -x /usr/libexec/java_home ] && jh="$(/usr/libexec/java_home -v 1.8 2>/dev/null)" && [ -n "$jh" ]; then
        java_bin="$jh/bin/"
    fi
    JAVAC_CMD="${java_bin}javac"
    JAVA_CMD="${java_bin}java"
    JAR_CMD="${java_bin}jar"
    command -v "$JAVAC_CMD" >/dev/null 2>&1 || die "javac not found ($JAVAC_CMD). Set JAVA_HOME or put a JDK 8 into Tools/jdk8"
    command -v "$JAVA_CMD" >/dev/null 2>&1 || die "java not found ($JAVA_CMD)"
    command -v "$JAR_CMD" >/dev/null 2>&1 || die "jar not found ($JAR_CMD)"
    JAVAC_VERSION="$("$JAVAC_CMD" -version 2>&1 | head -n 1 || true)"
    echo "javac: $JAVAC_CMD ($JAVAC_VERSION)"
    echo "jobs:  $JOBS"
}

require_jdk8() {
    case "$JAVAC_VERSION" in
        *" 1."[3-8]*) ;;
        *) die "build needs JDK 8 (javac 1.8), found: '$JAVAC_VERSION'. Set JAVA_HOME or put a JDK 8 into Tools/jdk8" ;;
    esac
}

require_file() {
    [ -f "$1" ] || die "file not found: $1 (see Tools/README.md)"
}

prepare_tmp() {
    TMP_DIR="$CACHE_DIR/tmp"
    mkdir -p "$TMP_DIR"
    export TMPDIR="$TMP_DIR"
}

write_source_list() {
    local list="$1"
    shift
    find "$@" -name '*.java' | LC_ALL=C sort | sed 's/.*/"&"/' > "$list"
    [ -s "$list" ] || die "no .java files in: $*"
    echo "sources: $(wc -l < "$list" | tr -d ' ')"
}

cmd_build() {
    step "jdk"
    find_jdk
    require_jdk8
    require_file "$CLDC_STUB"
    require_file "$MIDP_STUB"
    require_file "$PROGUARD_JAR"
    prepare_tmp

    local classes="$CACHE_DIR/classes"
    local work="$CACHE_DIR/work"
    local verify="$CACHE_DIR/verify"
    local out_jar="$DIST_DIR/$JAR_NAME.jar"
    local out_jad="$DIST_DIR/$JAR_NAME.jad"

    rm -rf "$classes" "$work" "$verify"
    mkdir -p "$classes" "$work" "$verify" "$DIST_DIR"

    step "javac"
    write_source_list "$work/sources.lst" "$SOURCES_DIR"
    run "$JAVAC_CMD" "-J-Djava.io.tmpdir=$TMP_DIR" \
        -source "$SOURCE_LEVEL" -target "$TARGET_LEVEL" \
        -bootclasspath "$CLDC_STUB:$MIDP_STUB" -extdirs "" \
        -encoding UTF-8 -g -d "$classes" "@$work/sources.lst"

    local icon_line=""
    if [ -d "$RESOURCES_DIR" ]; then
        step "resources"
        run cp -R "$RESOURCES_DIR/." "$classes/"
        if [ -f "$RESOURCES_DIR/icon.png" ]; then
            icon_line="MIDlet-Icon: /icon.png"
        fi
    fi

    step "manifest and jar"
    local manifest=(
        "Manifest-Version: 1.0"
        "MIDlet-Name: $MIDLET_NAME"
        "MIDlet-Version: $MIDLET_VERSION"
        "MIDlet-Vendor: $MIDLET_VENDOR"
        "MIDlet-1: $MIDLET_NAME,,$MIDLET_CLASS"
    )
    if [ -n "$icon_line" ]; then
        manifest+=("$icon_line")
    fi
    manifest+=("MicroEdition-Configuration: CLDC-1.1" "MicroEdition-Profile: MIDP-2.1" "")
    write_crlf "$work/MANIFEST.MF" "${manifest[@]}"
    cat "$work/MANIFEST.MF"
    run "$JAR_CMD" cfm "$work/in.jar" "$work/MANIFEST.MF" -C "$classes" .

    step "ProGuard"
    {
        echo "-injars '$work/in.jar'"
        echo "-outjars '$out_jar'"
        echo "-libraryjars '$CLDC_STUB'"
        echo "-libraryjars '$MIDP_STUB'"
        echo "-microedition"
        echo "-overloadaggressively"
        echo "-allowaccessmodification"
        echo "-dontusemixedcaseclassnames"
        echo "-dontwarn"
        echo "-keep public class * extends javax.microedition.midlet.MIDlet"
        if [ "$OBFUSCATE" = "1" ]; then
            echo "-repackageclasses ''"
        else
            echo "-dontobfuscate"
        fi
    } > "$work/proguard.pro"
    cat "$work/proguard.pro"
    run "$JAVA_CMD" "-Djava.io.tmpdir=$TMP_DIR" -jar "$PROGUARD_JAR" "@$work/proguard.pro"
    [ -f "$out_jar" ] || die "ProGuard did not produce $out_jar"

    step "verify StackMap ($JOBS jobs)"
    (cd "$verify" && run "$JAR_CMD" xf "$out_jar")
    [ -f "$verify/META-INF/MANIFEST.MF" ] || die "no META-INF/MANIFEST.MF in $out_jar"
    local bad
    bad="$(find "$verify" -name '*.class' -print0 | xargs -0 -n 8 -P "$JOBS" grep -la StackMapTable || true)"
    if [ -n "$bad" ]; then
        echo "$bad" >&2
        die "classes with StackMapTable found (CLDC needs StackMap)"
    fi
    grep -rqa StackMap "$verify" || die "no StackMap attribute found: preverify did not run"
    echo "StackMap: OK"

    step "jad"
    local size
    size="$(wc -c < "$out_jar" | tr -d ' ')"
    local jad=(
        "MIDlet-Name: $MIDLET_NAME"
        "MIDlet-Version: $MIDLET_VERSION"
        "MIDlet-Vendor: $MIDLET_VENDOR"
        "MIDlet-1: $MIDLET_NAME,,$MIDLET_CLASS"
        "MIDlet-Jar-URL: $JAR_NAME.jar"
        "MIDlet-Jar-Size: $size"
    )
    if [ -n "$icon_line" ]; then
        jad+=("$icon_line")
    fi
    jad+=("MicroEdition-Configuration: CLDC-1.1" "MicroEdition-Profile: MIDP-2.1" "")
    write_crlf "$out_jad" "${jad[@]}"
    cat "$out_jad"

    stage_close
    echo
    out "BUILD OK"
    out "$out_jar ($size bytes)"
    out "$out_jad"
}

cmd_test() {
    step "jdk"
    find_jdk
    prepare_tmp

    local classes="$CACHE_DIR/test-classes"
    rm -rf "$classes"
    mkdir -p "$classes"

    step "javac (core + tests)"
    write_source_list "$CACHE_DIR/test-sources.lst" "$SOURCES_DIR/core" "$TESTS_DIR"
    run "$JAVAC_CMD" "-J-Djava.io.tmpdir=$TMP_DIR" \
        -source "$TEST_LEVEL" -target "$TEST_LEVEL" \
        -encoding UTF-8 -g -d "$classes" "@$CACHE_DIR/test-sources.lst"

    step "HostTests"
    run "$JAVA_CMD" "-Djava.io.tmpdir=$TMP_DIR" -cp "$classes" HostTests "$@"

    stage_close
    echo
    out "TESTS OK"
}

cmd_clean() {
    run rm -rf "$CACHE_DIR" "$DIST_DIR"
}

command="${1:-help}"
if [ "$#" -gt 0 ]; then
    shift
fi

case "$command" in
    build|test)
        if [ "${1:-}" = "quietly" ]; then
            shift
            start_quiet "$command"
        fi
        ;;
esac

case "$command" in
    build) cmd_build "$@" ;;
    test) cmd_test "$@" ;;
    clean) cmd_clean ;;
    help|-h|--help) usage ;;
    *)
        echo "Unknown command: $command" >&2
        echo >&2
        usage >&2
        exit 2
        ;;
esac
