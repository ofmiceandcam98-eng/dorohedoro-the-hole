#!/usr/bin/env bash
# Proves the world-creation seed drives the Sorcerers' World and Hell: compares the realm fingerprints that the
# headless QA wrote for two seeds (run tools/qa-sorcerers.sh or tools/qa-world.sh for each first).
#   bash tools/qa-seed-compare.sh <seedA> <seedB>
set -u
a="${1:?seed A}"; b="${2:?seed B}"
node -e "
const fs=require('fs');
const read=s=>JSON.parse(fs.readFileSync('runs/qa/'+s+'/forward/qa/report-forward.json','utf8')).sorcerer_settlements.seed_fingerprints;
const A=read('$a'), B=read('$b'); let bad=0;
for (const realm of ['sorcerers_world','hell']) {
  const x=A[realm], y=B[realm];
  if (!x||!y) { console.log('MISSING '+realm); bad++; continue; }
  const differ = x.fingerprint!==y.fingerprint;
  console.log((differ?'PASS ':'FAIL ')+realm+': seed '+x.seed+' -> '+x.fingerprint+' ['+x.sample+']  |  seed '+y.seed+' -> '+y.fingerprint+' ['+y.sample+']');
  if (!differ) bad++;
}
process.exit(bad?1:0);
"
