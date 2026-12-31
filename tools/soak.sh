#!/usr/bin/env bash
# Phase 8 profiling harness on a real dedicated server (no client window). See qa/SoakQa and docs/PERFORMANCE_PHASE8.md.
#   tools/soak.sh <gen|tick> <seed> <label> [extra gradle -P args...]
# gen:  generates the same chunks in the Hole, the Sorcerers' World and Hell, one flight recording per realm, and hashes
#       every block, biome and block entity (soak/gen-report.json) so two builds can be compared chunk by chunk.
# tick: three mock players (Hole, Sorcerers' World, Hell), staged militia, Cross-Eyes and cast fights, then a recorded
#       steady state (soak/tick.jfr, soak/tick-report.json).
# Output lands in runs/soak/<mode>/<seed>/<label>/. The world folder is deleted afterwards; the reports stay.
set -u
mode="${1:?gen or tick}"
seed="${2:?seed required}"
label="${3:?label required}"
shift 3
dir="runs/soak/$mode/$seed/$label"
mkdir -p "$dir"
rm -rf "$dir/world" "$dir/soak"
echo "eula=true" > "$dir/eula.txt"
cat > "$dir/server.properties" <<EOF
level-seed=$seed
online-mode=false
spawn-protection=0
view-distance=8
simulation-distance=8
max-tick-time=-1
server-port=${SOAK_PORT:-25917}
enable-query=false
enable-rcon=false
EOF
./gradlew --no-daemon --priority low --max-workers=2 runQaSoak -Pqa_dir="$dir" -Pqa_mode="$mode" "$@" > "$dir/gradle.log" 2>&1
rc=$?
rm -rf "$dir/world" "$dir/logs" "$dir/crash-reports/"*.txt.gz 2>/dev/null
report="$dir/soak/$mode-report.json"
if [ ! -f "$report" ]; then
  echo "mode=$mode seed=$seed label=$label: NO REPORT (gradle exit $rc). See $dir/gradle.log"
  exit 1
fi
echo "mode=$mode seed=$seed label=$label: $report"
