#!/usr/bin/env bash
# Runs the Devil Exam server test twice on one world: a fresh run, then a restart that checks persistence.
#   tools/exam-qa.sh [seed]
# Reports land in runs/examqa/<seed>/examqa/report-{fresh,restart}.json.
set -u
seed="${1:-12345}"
dir="runs/examqa/$seed"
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
  ./gradlew --no-daemon runExamQaServer -Pqa_dir="$dir" -Pexamqa_phase="$phase" > "$dir/gradle-$phase.log" 2>&1
  report="$dir/examqa/report-$phase.json"
  if [ ! -f "$report" ]; then
    echo "$phase: NO REPORT. See $dir/gradle-$phase.log"
    status=1
    continue
  fi
  node -e "
const r=JSON.parse(require('fs').readFileSync('$report','utf8'));
console.log('$phase: checks='+r.checks_total+' failures='+r.failures);
for (const c of r.checks) if(!c.passed) console.log('  FAIL '+c.name+': '+c.detail);
"
done
exit $status
