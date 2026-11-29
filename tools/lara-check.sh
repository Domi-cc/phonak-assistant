#!/usr/bin/env bash
# Asks a running Hermes Agent ("Lara") the few things the app's connection will rest on: is the
# API server reachable from here, which version and capabilities does it report, and does one
# short turn come back as the research says it should (docs/research/verify-hermes-api.md,
# "Claim 3": that report read the source and sent no request to a running server).
#
# It reads the address and the key from .local/lara.env, which git ignores:
#     LARA_BASE=http://<address>:8642
#     LARA_KEY=<API_SERVER_KEY of the Hermes host>
# The key is handed to curl in a file only this user can read; it is never printed and never
# part of a command line. The answers are printed and not stored: an answer of the agent can
# hold private things.
#
# The API server gives the agent's whole toolset to whoever holds the key. The turn this script
# sends asks for one word and nothing else.
#
# Usage: tools/lara-check.sh            health, capabilities, one turn
#        tools/lara-check.sh health     only the check that needs no key
#
# Written without a server at hand: its first run is its test.

set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
ENV_FILE=${LARA_ENV:-$ROOT/.local/lara.env}
[ -f "$ENV_FILE" ] || { echo "error: $ENV_FILE is missing (two lines: LARA_BASE=..., LARA_KEY=...)" >&2; exit 2; }
LARA_BASE=$(sed -n 's/^LARA_BASE=//p' "$ENV_FILE" | tail -1)
LARA_KEY=$(sed -n 's/^LARA_KEY=//p' "$ENV_FILE" | tail -1)
[ -n "$LARA_BASE" ] || { echo "error: no LARA_BASE in $ENV_FILE" >&2; exit 2; }
SESSION=${LARA_SESSION:-ear-check}

header=$(mktemp)
chmod 600 "$header"
trap 'rm -f "$header"' EXIT
printf 'Authorization: Bearer %s\n' "$LARA_KEY" > "$header"

# Prints the body, then the status and the time the request took.
ask() { curl -sS --max-time "${LARA_TIMEOUT:-120}" -w '\n  -> HTTP %{http_code} in %{time_total} s\n' "$@" || echo "  -> no answer (curl exit $?)"; }

echo "== health (no key)"
ask "$LARA_BASE/health" | tee /dev/stderr | grep -q 'HTTP 200' 2>/dev/null \
    || { echo "error: the API server does not answer at LARA_BASE. Is it enabled, and is this machine in its network?" >&2; exit 1; }
[ "${1:-}" = health ] && exit 0
[ -n "$LARA_KEY" ] || { echo "error: no LARA_KEY in $ENV_FILE" >&2; exit 2; }

echo "== capabilities"
ask -H @"$header" "$LARA_BASE/v1/capabilities"

echo "== session \"$SESSION\" (201 created, or 409 if it is there already)"
ask -H @"$header" -H 'Content-Type: application/json' -X POST "$LARA_BASE/api/sessions" \
    -d "{\"id\":\"$SESSION\",\"title\":\"Lara im Ohr: Verbindungstest\"}"

echo "== one turn"
ask -H @"$header" -H 'Content-Type: application/json' -X POST "$LARA_BASE/api/sessions/$SESSION/chat" \
    -d '{"message":"Verbindungstest der Ohr-App. Antworte mit genau einem Wort: bereit.","instructions":"Antworte mit genau einem Wort und benutze keine Werkzeuge."}'
