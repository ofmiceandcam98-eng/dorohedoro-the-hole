#!/usr/bin/env bash
# Shares of worldgen CPU samples by cost group, for every realm of one soak generation run.
#   tools/perf/gen-shares.sh runs/soak/gen/<seed>/<label>
# Prints a table: realm, then each group's percent of worker-thread samples (a sample counts once per group).
# A group "a&&b" counts samples whose stack has both a frame matching a and one matching b.
set -u
run="${1:?run directory}"
climate='HoleRegions42\.regionInCell|District\.ofCell$|ColdDistricts17\.isCold$'
ocean='CoastalShelf66\.distanceAt$|OceanRegions65\.depthAt$'
groups='mod_code=^com\.dorohedoro\.hole\.(?!qa\.)(?!worldgen\.HoleChunkGenerator\.buildSurface$)'
groups+=';city_painter=CityPainter\.paint$'
groups+=';biome_source=(HoleBiomeSource|HellBiomeSource|SorcererVanillaBiomeSource)\.getNoiseBiome$'
groups+=";climate_cells=$climate"
# The same costs split by caller: the city plan (the world's own sampler) or vanilla's biome fill (a per-chunk sampler).
groups+=";climate_plan=$climate&&CityPlan\\."
groups+=";climate_fill=$climate&&fillBiomesFromNoise\$"
groups+=";ocean_coast=$ocean"
groups+=";ocean_plan=$ocean&&CityPlan\\."
groups+=";ocean_fill=$ocean&&fillBiomesFromNoise\$"
groups+=';biome_fill=fillBiomesFromNoise$'
groups+=';vanilla_noise=NoiseBasedChunkGenerator\.doFill$'
groups+=';vanilla_surface=SurfaceSystem\.buildSurface$'
groups+=';vanilla_features=ChunkGenerator\.applyBiomeDecoration$'
groups+=';beardifier=Beardifier\.compute$'
for jfr in "$run"/soak/gen-*.jfr; do
  realm=$(basename "$jfr" .jfr); realm=${realm#gen-}
  java tools/perf/JfrHotspots.java "$jfr" "Worker" 0 groups "$groups" 2>/dev/null | awk -v r="$realm" '{printf "%s\t%s\t%s\t%s/%s\n", r, $1, $2, $3, $4}'
done
