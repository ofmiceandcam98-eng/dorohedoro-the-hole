#!/usr/bin/env bash
# Shares of the server thread's CPU samples by tick phase, for one soak tick run.
#   tools/perf/tick-shares.sh runs/soak/tick/<seed>/<label>
# A sample counts once per group. The mod's own code excludes the soak harness (qa), which is reported apart.
set -u
run="${1:?run directory}"
groups='mod_code=^com\.dorohedoro\.hole\.(?!qa\.)'
groups+=';soak_harness=^com\.dorohedoro\.hole\.qa\.'
groups+=';entity_ticking=ServerLevel\.tickNonPassenger$'
groups+=';villager_brains=Villager\.customServerAiStep$'
groups+=';entity_move=Entity\.move$'
groups+=';chunk_ticking=ServerChunkCache\.tickChunks$'
groups+=';natural_spawning=NaturalSpawner\.spawnForChunk$'
groups+=';random_and_weather_ticks=ServerLevel\.tickChunk$'
groups+=';block_entities=Level\.tickBlockEntities$'
groups+=';chunk_map_unload_save=ChunkMap\.tick$'
groups+=';glow_moth=GlowMothEntity\.tick$'
groups+=';cast=CastEntity\.aiStep$'
groups+=';militia=MilitiaMemberEntity\.aiStep$'
groups+=';rust_eater_beetle=RustEaterBeetleEntity\.tick$'
java tools/perf/JfrHotspots.java "$run/soak/tick.jfr" '^Server thread$' 0 groups "$groups" 2>/dev/null | awk '{printf "tick\t%s\t%s\t%s/%s\n", $1, $2, $3, $4}'
