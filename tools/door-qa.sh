#!/usr/bin/env bash
# Runs the dimensional door server test twice on one world: a fresh run, then a restart that checks persistence.
#   tools/door-qa.sh [seed]
# Reports land in runs/doorqa/<seed>/doorqa/report-{fresh,restart}.json.
set -u
seed="${1:-12345}"
dir="runs/doorqa/$seed"
rm -rf "$dir"
mkdir -p "$dir"
echo "eula=true" > "$dir/eula.txt"
cat > "$dir/server.properties" <<PROPS
level-seed=$seed
online-mode=false
spawn-protection=0
view-distance=6
simulation-distance=4
PROPS
status=0
for phase in fresh restart; do
  ./gradlew --no-daemon runDoorQaServer -Pqa_dir="$dir" -Pdoorqa_phase="$phase" > "$dir/gradle-$phase.log" 2>&1
  report="$dir/doorqa/report-$phase.json"
  if [ ! -f "$report" ]; then
    echo "$phase: NO REPORT. See $dir/gradle-$phase.log"
    status=1
    continue
  fi
  node -e "
const r=JSON.parse(require('fs').readFileSync('$report','utf8'));
console.log('$phase: checks='+r.checks_total+' failures='+r.failures+(r.attune_ms_first!==undefined?' attune_ms='+r.attune_ms_first.toFixed(1):''));
for (const c of r.checks) if(!c.passed) console.log('  FAIL '+c.name+': '+c.detail);
"
done
exit $status
