#!/usr/bin/env bash
# Prepares a game directory for a scripted test client: skips Immersive Portals' one-time welcome screen (it blocks
# quick play) and writes options that keep the client quiet, unpaused and small. Used by door-qa-client.sh and mp-qa.sh.
#   tools/qa-client-dir.sh <game dir>
set -euo pipefail
dir="$1"
mkdir -p "$dir/config"
cfg="$dir/config/immersive_portals.json"
[ -f "$cfg" ] || echo '{}' > "$cfg"
node -e 'const f=process.argv[1],fs=require("fs"),c=JSON.parse(fs.readFileSync(f));c.initialScreenShown=true;fs.writeFileSync(f,JSON.stringify(c,null,2))' "$cfg"
cat > "$dir/options.txt" <<'OPT'
renderDistance:6
simulationDistance:6
pauseOnLostFocus:false
onboardAccessibility:false
tutorialStep:none
skipMultiplayerWarning:true
joinedFirstServer:true
narrator:0
soundCategory_master:0.0
fov:0.0
guiScale:2
OPT
