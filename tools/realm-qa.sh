#!/usr/bin/env bash
# Generates and surveys the Sorcerers' World and Hell on a dedicated server.
#   tools/realm-qa.sh [seed] [radius-in-chunks]
# Report: runs/realmqa/<seed>/realmqa/report.json
set -u
seed="${1:-12345}"
radius="${2:-4}"
dir="runs/realmqa/$seed"
rm -rf "$dir"
mkdir -p "$dir"
echo "eula=true" > "$dir/eula.txt"
printf 'level-seed=%s\nonline-mode=false\nview-distance=4\nsimulation-distance=4\n' "$seed" > "$dir/server.properties"
./gradlew --no-daemon runDoorQaServer -Pqa_dir="$dir" -Pdoorqa_phase=none -Prealmqa="$radius" > "$dir/gradle.log" 2>&1
report="$dir/realmqa/report.json"
[ -f "$report" ] || { echo "NO REPORT. See $dir/gradle.log"; grep -E "ERROR|Exception" "$dir/gradle.log" | head -20; exit 1; }
node -e "
const r=JSON.parse(require('fs').readFileSync('$report','utf8'));
for (const c of r.checks) console.log((c.passed?'PASS ':'FAIL ')+c.name+(c.detail?' | '+c.detail:''));
for (const k of ['sorcerers_world','hell']) if (r[k]) for (const a of ['origin','far']) { const s=r[k][a]; console.log(k,a,'ms/chunk',s.ms_per_chunk,'y',s.surface_min_y+'..'+s.surface_max_y,JSON.stringify(s.surface_biomes)); }
console.log('failures',r.failures,'/',r.checks_total);
"
