#!/usr/bin/env bash
# Runs the unattended client test with the real FTB mods installed.
#   tools/ftb-client.sh <folder with the FTB jars>
# The folder is a CurseForge instance's mods folder (or any folder) holding at least Architectury, FTB Library, FTB Teams
# and FTB Quests; FTB Chunks, Ultimine, XMod Compat, Essentials, Filter System and PlayerNBT Quests are used when
# present, and the checks that need a missing mod are skipped. The jars are copied into runs/qaclient-ftb/mods (ignored
# by git; FTB jars are never committed). Screenshots land in runs/qaclient-ftb/screenshots/ and the log in
# runs/qaclient-ftb/client.log.
set -u
src="${1:?folder with FTB jars required}"
dir="runs/qaclient-ftb"
mkdir -p "$dir/mods"
rm -f "$dir/mods/"*.jar
rm -rf "$dir/saves" "$dir/config/ftbquests" "$dir/screenshots"
found=0
for pattern in 'architectury-*neoforge*.jar' 'ftb-library-neoforge-*.jar' 'ftb-teams-neoforge-*.jar' 'ftb-quests-neoforge-*.jar' \
    'ftb-chunks-neoforge-*.jar' 'ftb-ultimine-neoforge-*.jar' 'ftb-xmod-compat-neoforge-*.jar' 'ftb-filter-system-neoforge-*.jar' \
    'ftb-essentials-neoforge-*.jar*' 'playernbtftb-*.jar'; do
  for f in "$src"/$pattern; do
    [ -f "$f" ] || continue
    name=$(basename "$f")
    cp "$f" "$dir/mods/${name%.disabled}"
    echo "installed ${name%.disabled}"
    found=$((found + 1))
  done
done
for need in architectury ftb-library ftb-teams ftb-quests; do
  ls "$dir/mods/$need"*.jar > /dev/null 2>&1 || { echo "missing $need jar in $src"; exit 1; }
done
echo "$found jars installed"
./gradlew --no-daemon runQaClientFtb > "$dir/client.log" 2>&1
rc=$?
echo "gradle exit $rc"
grep -a "CLIENTQA" "$dir/client.log" | sed 's/.*CLIENTQA /  /'
echo "errors: $(grep -ac '/ERROR\]' "$dir/client.log")  exceptions: $(grep -acE 'Exception|Caused by' "$dir/client.log")"
# FTB writes team progress when the world is saved on exit, so quest completion is checked here, after the game closes.
# Expected: origin, scrap, salt and sulfur, the whole door chapter up to the Sorcerers' World (the last two earned before
# their prerequisites, so they must complete once those are done), Scrap Wood, Ash-Snow and a numbered Militia Record. Not:
# Hydra Forest (never visited), safe return from Hell, the Rusted Pipe and the Militia Spear (never held).
# Also expected: a sorcerers' town, the Hell Wastes and the Store (stood in), Scrap Rat Fur and Bitumen (given). Not: En's
# Mansion (never visited), Sewer Sealant (never held). Limestone (given) but not Lime Powder.
# Into Hell, the Hell Wastes and the Store are checked by task (c:q:t): the test reaches Hell by teleport, never opening
# a Devil Gate (4:30-4:32), so those quests keep their task progress and wait for their prerequisites, as in play.
# Also by task, for the same reason: Leech Mucus and Sludge Glands (given), the Awkward Potion (given) and the Hole
# Snowfields (stood on). Not: the Strength, Slowness and Splash Harming tasks, which are the same potion item as the
# Awkward one with another potion_contents, and Leech Suckers (never held).
# Also: the Sorcerers' World Plains (stood on; its prerequisite, the Sorcerers' World, is done), and by task a
# Volunteer's Suit Helmet, Fujita's mask and a Pipe Wrench (given). Not: Ebisu's mask or the Volunteer's Suit.
# Also: Hungry Bug (stood on; LandmarkVisits grants its hidden marker). Not: the Central Hospital (never visited).
# Also: the mineshaft and ancient city tasks (stood inside each under the Hole), and the Lush Caves and Deep Dark biome
# tasks (seed 8675309's mineshaft under the plaza runs through Lush Caves; the test then finds the Deep Dark), and
# Bottled Smoke (an Empty Smoke Flask, given), Amethyst (4 shards, given) and Longer Brews (a Long Potion of Strength,
# given), Emeralds (5, given), Weakness (a Potion of Weakness, given), Slime (4 balls, given), Ender Pearls (2,
# given) and the Hunter's Suit (helmet and suit, given). Not: the Old Guard Suit, the Monster Room's name tag, the
# trial chambers, the Dripstone Caves, the Spyglass, Stronger Brews or the zombie villager cure.
node tools/ftbquests/check-progress.mjs "$dir/saves/clientqa-8675309" "1:1,1:2,1:4,3:20,3:21,3:22,3:23,3:24,3:25,3:26,5:40,5:46,6:50,7:60,4:33:0,7:63:0,7:66:0,8:70,8:75,10:94,12:110:0,13:120:0,13:122:0,14:130:0,16:160,6:140:0,15:150:0,17:197:0,18:200,19:220:0,19:229:0,2:172:0,2:174:0,1:9,2:244:0,14:138:0,1:3,14:250:0,2:213:0,17:214:0,6:55" "3:27,4:36,5:41,6:51,7:62,8:76,10:95,13:121:0,14:131:0,14:132:0,14:137:0,15:151:0,6:141:0,18:201:0,19:221:0,2:173:0,2:245:0,14:139:0,14:251:0,2:212:0,6:56:0"
