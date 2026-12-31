#!/usr/bin/env bash
# Makes one test world generate at another world_detail_version than the preset's, without touching the source: writes a
# data pack holding the mod's own world preset with that version into the world's folder, before the world is created.
#   tools/qa-detail-pack.sh <world folder> <version>
# e.g. for a client run:  bash tools/qa-detail-pack.sh runs/qaclient/saves/clientqa-12345 62
set -eu
world="${1:?world folder}"; version="${2:?world_detail_version}"
pack="$world/datapacks/qa-detail"
preset="data/minecraft/worldgen/world_preset/normal.json"
mkdir -p "$pack/$(dirname "$preset")"
echo '{"pack":{"pack_format":48,"description":"QA: world_detail_version override"}}' > "$pack/pack.mcmeta"
sed -E "s/(\"world_detail_version\": *)[0-9]+/\1$version/" "src/main/resources/$preset" > "$pack/$preset"
grep -q "\"world_detail_version\": *$version" "$pack/$preset" || { echo "qa-detail-pack: no world_detail_version in the preset"; exit 1; }
