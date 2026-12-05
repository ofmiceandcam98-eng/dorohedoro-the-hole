#!/usr/bin/env bash
# Two-player door test: one dedicated server and two real clients on this machine, joined as two players.
# Needs the world left by `tools/door-qa.sh <seed>` (an attuned Nether Door near 24, 24), and the launch files Gradle
# writes when the door QA runs have run once (build/moddev/doorQa*RunVmArgs.txt).
#   tools/mp-qa.sh [seed]
# Reports: runs/mpqa/server/mpqa/report.json and runs/mpqa/<player>/mpqa-client/report.json, screenshots per player.
set -u
cd "$(dirname "$0")/.."
root="$(pwd)"
seed="${1:-12345}"
src="runs/doorqa/$seed/world"
dir="$root/runs/mpqa"
moddev="$root/build/moddev"
[ -d "$src" ] || { echo "Run tools/door-qa.sh $seed first" >&2; exit 1; }
[ -f "$moddev/doorQaClientRunVmArgs.txt" ] || { echo "Run tools/door-qa-client.sh once first" >&2; exit 1; }

rm -rf "$dir"
mkdir -p "$dir/server" "$dir/MpqaOne" "$dir/MpqaTwo"
cp -r "$src" "$dir/server/world"
rm -f "$dir/server/world/session.lock"
echo "eula=true" > "$dir/server/eula.txt"
printf 'online-mode=false\nenforce-secure-profile=false\nspawn-protection=0\nview-distance=6\nsimulation-distance=4\nlevel-name=world\nserver-port=25565\n' \
  > "$dir/server/server.properties"

# Compile once and write the runtime classpath; the launch files point at build/classes and build/resources.
./gradlew --no-daemon -q classes writeQaClasspath > "$dir/gradle.log" 2>&1 || { echo "build failed, see $dir/gradle.log"; exit 1; }
cp="$(paste -sd: "$moddev/qaRuntimeClasspath.txt")"
mods="-Dfml.modFolders=dorohedoro%%$root/build/classes/java/main:dorohedoro%%$root/build/resources/main"
# The same launch Gradle uses: DevLaunch reads the real main class from the program-arguments file.
launch() { java "$mods" @"$1" -cp "$cp" net.neoforged.devlaunch.Main @"$2"; }

# The launch files carry the last QA run's own -Ddorohedoro.* switches: drop them and add this test's.
sed '/^-Ddorohedoro\./d' "$moddev/doorQaServerRunVmArgs.txt" > "$dir/server.vm"
# The file has no trailing newline, so start a new line before adding to it.
printf '\n-Ddorohedoro.mpqa=1\n' >> "$dir/server.vm"

(cd "$dir/server" && launch "$dir/server.vm" "$moddev/doorQaServerRunProgramArgs.txt" > server.log 2>&1) &
server_pid=$!
for i in $(seq 1 240); do
  grep -q "Done (" "$dir/server/server.log" 2>/dev/null && break
  kill -0 $server_pid 2>/dev/null || { echo "server exited early, see $dir/server/server.log"; exit 1; }
  sleep 1
done
grep -q "Done (" "$dir/server/server.log" || { echo "server did not start"; kill $server_pid; exit 1; }

client_pids=()
for name in MpqaOne MpqaTwo; do
  cdir="$dir/$name"
  mkdir -p "$cdir/config"
  echo '{"initialScreenShown": true}' > "$cdir/config/immersive_portals.json"
  printf 'renderDistance:6\nsimulationDistance:6\npauseOnLostFocus:false\nonboardAccessibility:false\ntutorialStep:none\nskipMultiplayerWarning:true\njoinedFirstServer:true\nnarrator:0\nsoundCategory_master:0.0\nguiScale:2\n' > "$cdir/options.txt"
  sed '/^-Ddorohedoro\./d' "$moddev/doorQaClientRunVmArgs.txt" > "$cdir/client.vm"
  printf '\n-Ddorohedoro.mpqa.client=%s\n' "$name" >> "$cdir/client.vm"
  # Swap single-player quick play for this server, and give each client its own name.
  sed -e '/^--quickPlaySingleplayer$/,+1d' -e 's/^1280$/854/' -e 's/^720$/480/' "$moddev/doorQaClientRunProgramArgs.txt" > "$cdir/client.args"
  printf '\n--quickPlayMultiplayer\n127.0.0.1:25565\n--username\n%s\n' "$name" >> "$cdir/client.args"
  # xvfb-run is a /bin/sh script and drops exported bash functions, so spell the launch out here.
  (cd "$cdir" && exec xvfb-run -a -s "-screen 0 854x480x24" \
     java "$mods" @"$cdir/client.vm" -cp "$cp" net.neoforged.devlaunch.Main @"$cdir/client.args" > client.log 2>&1) &
  client_pids+=($!)
  sleep 20 # Let the first client log in before the second starts loading.
done

# The server stops itself when the script finishes; give up after ten minutes.
for i in $(seq 1 600); do
  kill -0 $server_pid 2>/dev/null || break
  sleep 1
done
kill $server_pid 2>/dev/null
sleep 10
for pid in "${client_pids[@]}"; do kill "$pid" 2>/dev/null; done
pkill -f "dorohedoro.mpqa.client" 2>/dev/null

report="$dir/server/mpqa/report.json"
[ -f "$report" ] || { echo "NO SERVER REPORT. See $dir/server/server.log"; exit 1; }
node -e "
const fs=require('fs');
const r=JSON.parse(fs.readFileSync('$report','utf8'));
console.log('server: players='+r.players+' checks='+r.checks_total+' failures='+r.failures);
for (const c of r.checks) console.log((c.passed?'  PASS ':'  FAIL ')+c.name+(c.detail?' | '+c.detail:''));
for (const n of ['MpqaOne','MpqaTwo']) {
  const f='$dir/'+n+'/mpqa-client/report.json';
  if (!fs.existsSync(f)) { console.log(n+': NO CLIENT REPORT'); continue; }
  const c=JSON.parse(fs.readFileSync(f,'utf8'));
  console.log(n+': screens while walking '+JSON.stringify(c.screens_shown_while_walking));
  for (const e of c.events) console.log('  '+e.kind+' '+e.detail);
}
"
