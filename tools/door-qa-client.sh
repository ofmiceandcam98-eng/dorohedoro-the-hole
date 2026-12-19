#!/usr/bin/env bash
# Graphical door test. Needs the world left by `tools/door-qa.sh <seed>` (an attuned Nether Door near 24,24 and a linked Sorcerers' Door at 64,24).
# Usage: tools/door-qa-client.sh [seed]   — screenshots and report land in runs/doorqa-client/.
set -euo pipefail
cd "$(dirname "$0")/.."
seed="${1:-12345}"
src="runs/doorqa/$seed/world"
dir="runs/doorqa-client"
[ -d "$src" ] || { echo "Run tools/door-qa.sh $seed first" >&2; exit 1; }
rm -rf "$dir/saves/doorqa" "$dir/screenshots" "$dir/doorqa-client"
mkdir -p "$dir/saves"
cp -r "$src" "$dir/saves/doorqa"
rm -f "$dir/saves/doorqa/session.lock"
tools/qa-client-dir.sh "$dir"
# The Nether Door the server test left open; its height depends on the terrain the seed made.
door=$(node -e "const r=require('./runs/doorqa/$seed/doorqa/report-fresh.json');console.log(r.open_pair_a.replace(/ /g,''))")
xvfb-run -a -s "-screen 0 1280x720x24" \
  ./gradlew --no-daemon runDoorQaClient -Pqa_client_dir="$dir" -Pdoorqa_door="$door" 2>&1 | tee "$dir/gradle.log" | grep -E "DOORQA|ERROR|Exception|BUILD" || true
ls "$dir/screenshots" 2>/dev/null || true
