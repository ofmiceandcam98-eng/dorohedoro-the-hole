#!/usr/bin/env bash
# One heavy run at a time on this PC, at low priority, across every checkout and worker session.
#   bash tools/heavy.sh <command...>     e.g. bash tools/heavy.sh ./gradlew build --max-workers=2
# Waits its turn (HEAVY_WAIT seconds, default 7200), so start it in the background. Refuses to open a game window while the owner is
# playing (exit 3): leave that check for later and say so. A lock whose holder died is taken over after two minutes.
set -u
[ $# -gt 0 ] || { echo "usage: tools/heavy.sh <command...>"; exit 2; }
lock="${HEAVY_LOCK:-/c/dev/.dorohedoro-heavy}"
playing() { tasklist 2>/dev/null | grep -iE '^(Cyberpunk2077|javaw|Minecraft\.Windows)\.exe' | awk '{print $1; exit}'; }
client() { case "$*" in *runQaClient*|*runClient*|*ftb-client*|*door-qa-client*) return 0;; esac; return 1; }
refuse() { local g; g=$(playing); if client "$@" && [ -n "$g" ]; then echo "heavy: $g is running, the owner is playing. No game window now."; return 0; fi; return 1; }
refuse "$@" && exit 3
waited=0
until mkdir "$lock" 2>/dev/null; do
  beat=$(stat -c %Y "$lock/beat" 2>/dev/null || stat -c %Y "$lock" 2>/dev/null || date +%s)
  if [ $(( $(date +%s) - beat )) -gt 120 ]; then
    mv "$lock" "$lock.stale.$$" 2>/dev/null && rm -rf "$lock.stale.$$" && echo "heavy: took over a dead lock"
    continue
  fi
  [ "$waited" -eq 0 ] && echo "heavy: waiting for $(cat "$lock/who" 2>/dev/null)"
  sleep 5; waited=$((waited + 5))
  [ "$waited" -ge "${HEAVY_WAIT:-7200}" ] && { echo "heavy: gave up waiting"; exit 4; }
done
echo "$(basename "$PWD"): $*" > "$lock/who"; touch "$lock/beat"
( while [ -d "$lock" ] && kill -0 $$ 2>/dev/null; do touch "$lock/beat" 2>/dev/null; sleep 20; done ) >/dev/null 2>&1 &
beater=$!
trap 'kill $beater 2>/dev/null; rm -rf "$lock"' EXIT
trap 'exit 130' INT TERM
refuse "$@" && exit 3
nice -n 19 "$@"
