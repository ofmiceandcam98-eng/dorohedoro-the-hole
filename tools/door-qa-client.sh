#!/usr/bin/env bash
# Graphical door test. Needs the world left by `tools/door-qa.sh <seed>` (an attuned Nether Door at 24,69,24).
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
xvfb-run -a -s "-screen 0 1280x720x24" \
  ./gradlew --no-daemon runDoorQaClient -Pqa_client_dir="$dir" 2>&1 | tee "$dir/gradle.log" | grep -E "DOORQA|ERROR|Exception|BUILD" || true
ls "$dir/screenshots" 2>/dev/null || true
