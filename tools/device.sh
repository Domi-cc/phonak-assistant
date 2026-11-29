#!/usr/bin/env bash
# Runs the checks on the phone from the computer, so that a sitting with the hearing aid in the
# ear is spent listening and not typing: connect, install an APK, ask the app for its state,
# take pictures of every place of the screen, play a reminder at a given loudness and fetch the
# journal.
#
# Why a script: every one of these steps is a few adb lines that are easy to get slightly wrong
# (the receiver's name, the double quoting, the journal's path), and a series is only worth
# something if it is run the same way each time.
#
# Everything it fetches goes below .local/device/ in the repository, which git ignores: the
# journal holds Bluetooth addresses and device names, and a picture of the screen can show the
# title of an appointment. Never copy these files into a commit, an issue or a pull request.
#
# It only dumps logcat (-d), it never streams it. It does not start a session, change a setting
# or make the phone speak unless the command says so (first-check writes a marker, rehearse
# plays a reminder and changes the stored step, shots taps through the app's menu).
#
# Usage: tools/device.sh <command> [arguments]     (tools/device.sh help lists the commands)
# Environment: ADB (path of adb), LARA_SERIAL (ip:port, if more than one device is connected),
#              LARA_OUT (where fetched files go).

set -euo pipefail

PACKAGE=io.github.domicc.lara
RECEIVER=$PACKAGE/.control.AdbReceiver
ROOT=$(cd "$(dirname "$0")/.." && pwd)
OUT=${LARA_OUT:-$ROOT/.local/device}
ADB=${ADB:-$HOME/Android/Sdk/platform-tools/adb}
[ -x "$ADB" ] || ADB=$(command -v adb) || { echo "adb not found; set ADB" >&2; exit 2; }

adb() { if [ -n "${LARA_SERIAL:-}" ]; then "$ADB" -s "$LARA_SERIAL" "$@"; else "$ADB" "$@"; fi; }
die() { echo "error: $*" >&2; exit 1; }

# Sends one command to the app and prints its answer (the text after data=).
lara() {
    local reply
    reply=$(adb shell am broadcast -n "$RECEIVER" "$@" | tr -d '\r')
    case $reply in
        *data=\"*) reply=${reply#*data=\"}; echo "${reply%\"*}" ;;
        *) echo "$reply" >&2
           die "the app did not answer. Open it once on the phone (a freshly installed or force-stopped app gets no broadcasts)." ;;
    esac
}

# The journal lines the app has written to logcat, oldest first. A dump, not a stream.
journal_log() { adb logcat -d -v time -s LaraJournal | tr -d '\r'; }

cmd_connect() {
    # ADB_USB=0: the server leaves the USB ports alone; this script is for wireless debugging.
    ADB_USB=0 "$ADB" start-server
    if [ $# -ge 1 ]; then
        "$ADB" connect "$1"
    else
        echo "Phones that offer wireless debugging on this network:"
        "$ADB" mdns services || true
        echo "Connect with: tools/device.sh connect <ip:port>   (the port of the line _adb-tls-connect)"
    fi
    "$ADB" devices -l
}

cmd_install() {
    local apk=${1:-}
    [ -n "$apk" ] || apk=$(ls -v "$ROOT"/.local/lara-im-ohr-*.apk 2>/dev/null | tail -1)
    [ -f "$apk" ] || die "no APK given and none found as .local/lara-im-ohr-<n>.apk"
    echo "Installing $apk"
    adb install -r "$apk"
    adb shell dumpsys package "$PACKAGE" | tr -d '\r' | grep -E 'versionCode|versionName|lastUpdateTime' | sed 's/^ */  /'
}

cmd_status() { lara -a lara.STATUS | tr ' ' '\n'; }

# The three checks of docs/adb-control.md, "First check", as far as they need no ear.
cmd_first_check() {
    local text="device-check-$(adb shell date +%H%M%S | tr -d '\r')"
    local status marked
    status=$(lara -a lara.STATUS)
    marked=$(lara -a lara.MARK --es text "$text")
    echo "STATUS: ${status:0:60} ..."
    echo "MARK:   $marked"
    sleep 1
    local log; log=$(journal_log)
    grep -q "adb_command" <<<"$log" && echo "ok: adb_command is in the journal" || echo "MISSING: no adb_command line"
    grep -q "$text" <<<"$log" && echo "ok: the marker is in the journal" || echo "MISSING: no marker line with $text"
}

# Taps what the screen calls <word>. where=low takes the lowest match (the menu at the foot),
# where=high the highest (a tab under the heading). Fails rather than tapping somewhere else.
tap_word() {
    local word=$1 where=$2 xy
    xy=$(adb exec-out uiautomator dump /dev/tty | python3 -c '
import re, sys
word, where = sys.argv[1].lower(), sys.argv[2]
found = []
for node in re.findall(r"<node [^>]*>", sys.stdin.read()):
    said = " ".join(re.findall(r"(?:text|content-desc)=\"([^\"]*)\"", node)).lower()
    box = re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", node)
    if box and word in re.split(r"[^a-zäöüß-]+", said):
        x1, y1, x2, y2 = map(int, box.groups())
        found.append(((y1 + y2) // 2, (x1 + x2) // 2, (x2 - x1) * (y2 - y1)))
if found:
    edge = max(f[0] for f in found) if where == "low" else min(f[0] for f in found)
    y, x, _ = min((f for f in found if f[0] == edge), key=lambda f: f[2])
    print(x, y)
' "$word" "$where")
    [ -n "$xy" ] || die "\"$word\" is not on the screen. Is the phone unlocked and the app in front?"
    adb shell input tap $xy
    sleep 1
}

shot() { adb exec-out screencap -p > "$1"; echo "  $(basename "$1")"; }

# One picture of each place and of each tab of Debug. The phone has to be unlocked.
cmd_shots() {
    local dir; dir=$OUT/$(date +%Y-%m-%d-%H%M%S)-shots
    mkdir -p "$dir"
    adb shell am start -n "$PACKAGE/.MainActivity" >/dev/null
    sleep 2
    { adb shell wm size; adb shell wm density; adb shell settings get system font_scale; } | tr -d '\r' > "$dir/display.txt"
    echo "Pictures in $dir"
    tap_word lara low;          shot "$dir/01-lara.png"
    tap_word ansagen low;       shot "$dir/02-ansagen.png"
    tap_word einstellungen low; shot "$dir/03-einstellungen.png"
    tap_word debug low;         shot "$dir/04-debug.png"
    tap_word zähler high;       shot "$dir/04-debug-zaehler.png"
    tap_word live-test high;    shot "$dir/04-debug-live-test.png"
    tap_word protokoll high;    shot "$dir/04-debug-protokoll.png"
    tap_word starten high
    tap_word lara low
}

# Plays the reminder once at the given step of the media volume (or "off": at the phone's own
# volume) and prints what the journal says about it. One step per call, so that whoever listens
# can say how loud it was before the next one. The step stays stored until the next call.
cmd_rehearse() {
    local step=${1:-off} mark
    mark="rehearse-$step-$(adb shell date +%H%M%S | tr -d '\r')"
    lara -a lara.SET --es level "$step" >/dev/null
    lara -a lara.MARK --es text "$mark" >/dev/null
    lara -a lara.REHEARSE
    sleep "${LARA_WAIT:-9}"
    journal_log | sed -n "/$mark/,\$p" | grep -E 'calendar_test|announce_(start|end|skipped|volume)|volume_state' || true
}

cmd_lines() {
    local pattern=${1:-.} count=${2:-40}
    journal_log | grep -E "$pattern" | tail -n "$count" || true
}

# Fetches the journal files of the last days (the app's own files; needs a debug build) and a
# dump of the journal lines in logcat, which also has the shelly_packet lines.
cmd_journal() {
    local dir file; dir=$OUT/$(date +%Y-%m-%d-%H%M%S)-journal
    mkdir -p "$dir"
    journal_log > "$dir/logcat-LaraJournal.txt"
    for file in $(adb shell run-as "$PACKAGE" ls files/journal 2>/dev/null | tr -d '\r' | sort | tail -n "${1:-2}"); do
        adb exec-out run-as "$PACKAGE" cat "files/journal/$file" > "$dir/$file"
    done
    ls -l "$dir" | sed 1d
    echo "In $dir (private: addresses and device names; keep it out of the repository)"
}

case ${1:-help} in
    connect) shift; cmd_connect "$@" ;;
    install) shift; cmd_install "$@" ;;
    status) cmd_status ;;
    first-check) cmd_first_check ;;
    shots) cmd_shots ;;
    rehearse) shift; cmd_rehearse "$@" ;;
    lines) shift; cmd_lines "$@" ;;
    journal) shift; cmd_journal "$@" ;;
    *) cat <<'TEXT'
tools/device.sh connect [ip:port]   list phones with wireless debugging, or connect to one
tools/device.sh install [apk]       install an APK (default: the newest .local/lara-im-ohr-<n>.apk)
tools/device.sh status              the app's settings and state, one per line
tools/device.sh first-check         does the app answer over adb, and does the journal show it?
tools/device.sh shots               a picture of every place and Debug tab (phone unlocked)
tools/device.sh rehearse [step|off] play the reminder at this media step, print its journal lines
tools/device.sh lines [regex] [n]   the last n journal lines that match (from logcat)
tools/device.sh journal [days]      fetch the journal files and the logcat dump into .local/device/
TEXT
    ;;
esac
