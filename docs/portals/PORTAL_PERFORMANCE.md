# Portal performance

> **Update (2026-12-18).** Frame gates are gone. The Artificial Door and Devil Gate are now the Sorcerers' World Door and the Hell Gate Door, seamless two-block doors on this same backend, and saved gates turn into doors. This branch's own Smoke Door is replaced by the magic system's. Where this page speaks of gates, leaves or the Smoke Door bottle, it describes the earlier build. Current state: `DOOR_TYPES_PLAN.md`.

## Measured

### Server (dedicated-server test, this container's CPU, 2026-12-05)

Linking no longer generates the destination on the server thread. The attune adds a chunk ticket around the target and finishes on a later tick, once `ServerChunkCache.getChunkNow` returns every chunk it needs. The measure that matters is the **longest gap between the starts of two server ticks** while a link is pending (50 ms is a normal tick).

| Link | Longest tick gap | Wall time until linked | Final step on the server thread |
| --- | --- | --- | --- |
| Nether Door, first attune into an unvisited area | **83 ms** | 2.99 s over 47 ticks | 1.6 to 10 ms |
| Nether Door, from the Nether into the Hole | not separately gapped | 2.15 s | |
| Artificial Door into the Sorcerers' World | **55 ms** | 2.17 s | |
| Devil Gate into Hell | **71 ms** | | |
| Re-attune reusing an orphaned exit | | 0.5 ms | |

**Correction.** Earlier runs reported a "stall check" that read `MinecraftServer.tickTimesNanos`. That value is recorded before `ServerTickEvent.Post`, where the door work runs, so it could not see the stall. Measuring tick-start gaps exposed it: the first async version still stalled 0.5 to 1.6 s, because `ServerChunkCache.hasChunk` only checks the ticket level and said "ready" before the chunk had generated, so the final step generated it synchronously. Using `getChunkNow` fixed that. The original synchronous attune measured 997 ms (666 ms from the Nether).

### Client (graphical test, Mesa llvmpipe software rendering, 1280×720, render distance 6)

| Sample | Frames | Avg FPS | 1% low FPS |
| --- | --- | --- | --- |
| Door closed (sampled right after world load) | 116 | 11.7 | 6.9 |
| Door open, looking through it | 163 | 16.3 | 7.2 |

**These numbers say nothing about real hardware**, for two reasons:
- **Software rendering:** llvmpipe runs on the CPU of a shared container.
- **Unfair order:** the "closed" sample ran first, while the client was still building chunk meshes after joining. That's why it's slower than the "open" sample. It doesn't mean an open portal is free.

What they do show: an open door renders, and doesn't crash or collapse the frame rate under a software rasteriser.

A proper benchmark has to:
- run on a real GPU;
- sample closed and open in random order after a warm-up;
- include several open doors in view at once.

## Built-in limits

**Ours:**
- **Warm portals.** A linked door gets its portal when a player comes within 20 blocks, open or shut, so the far side is already loaded and drawn the moment it opens (no blank flash). The portal is removed once the door is shut and nobody is within 36 blocks. So **a shut, linked door costs the same as an open one while a player is near it**: IP keeps the far side's chunks loaded for that player and the shut leaves hide the view. A linked door nobody is near costs nothing. A door that has never been linked never has a portal.
- **One portal per side**: 13/16 × 2 blocks for the two-block doors, 2 × 3 for the Artificial Door, 3 × 3 for the Devil Gate.
- **Doorway check:** a pair's close-pending check runs every 4 ticks and is a single AABB query per door.
- **Self-check:** each `DoorPortal` checks its door every 10 ticks.

**From Immersive Portals** (`IPGlobal`, set in `config/immersive_portals.json`):

| Setting | Default | Effect |
| --- | --- | --- |
| `maxPortalLayer` | 5 | Portal-in-portal recursion depth |
| `portalRenderLimit` | 200 | Maximum portals rendered per frame |
| `indirectLoadingRadiusCap` | 8 | Chunk radius loaded through portals |
| `reducedPortalRendering` | false | Server owners can turn on to cut cost |
| `cullSectionsBehind`, `offsetOcclusionQuery`, `cacheGlBuffer` | true | Culling and buffer reuse |

## Recommendations for the modpack

- Keep IP's defaults until real-GPU numbers exist.
- If FPS drops near doors on low-end machines, turn on `reducedPortalRendering` or lower `maxPortalLayer` to 2. Two facing open doors are the case that recurses.
- A linked door is a live window that keeps the far side loaded for anyone within 20 to 36 blocks, open or shut. Many linked doors clustered in one base multiply that. If this proves costly, the warm radius in `DoorService` (`WARM_IN`, `WARM_OUT`) is the knob.
