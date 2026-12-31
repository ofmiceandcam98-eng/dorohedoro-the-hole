#!/usr/bin/env bash
# Runs the headless world check on a real dedicated server for one seed.
#   tools/qa-world.sh <seed> [radius_chunks] [forward|reverse]
# Two runs at once need their own checkout and their own QA_PORT each (default 25565).
# Output lands in runs/qa/<seed>/<order>/qa/. The order is a separate world folder so the two runs can be compared.
set -u
seed="${1:?seed required}"
radius="${2:-16}"
order="${3:-forward}"
dir="runs/qa/$seed/$order"
mkdir -p "$dir"
rm -rf "$dir/world" "$dir/qa"
# QA_DETAIL=62 generates the test world at that world_detail_version instead of the preset's.
[ -n "${QA_DETAIL:-}" ] && bash tools/qa-detail-pack.sh "$dir/world" "$QA_DETAIL"
echo "eula=true" > "$dir/eula.txt"
cat > "$dir/server.properties" <<EOF
level-seed=$seed
online-mode=false
server-port=${QA_PORT:-25565}
spawn-protection=0
view-distance=6
simulation-distance=4
max-tick-time=-1
EOF
./gradlew --no-daemon runQaServer -Pqa_dir="$dir" -Pqa_radius="$radius" -Pqa_order="$order" -Pqa_dump="${QA_DUMP:-}" -Pqa_structures="${QA_STRUCTURES:-false}" > "$dir/gradle.log" 2>&1
rc=$?
report="$dir/qa/report-$order.json"
if [ ! -f "$report" ]; then
  echo "seed=$seed order=$order: NO REPORT (gradle exit $rc). See $dir/gradle.log"
  exit 1
fi
node -e "
const r=JSON.parse(require('fs').readFileSync('$report','utf8'));
console.log('seed='+r.seed+' order='+r.order+' failures='+r.failures+' chunks='+r.chunks+' ms/chunk='+(r.ms_per_chunk||0).toFixed(1));
for (const c of r.checks) if(!c.passed) console.log('  FAIL '+c.name+': '+c.detail);
"
