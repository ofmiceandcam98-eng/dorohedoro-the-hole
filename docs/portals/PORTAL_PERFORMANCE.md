# Portal performance

## Measured

### Server (dedicated-server test, this container's CPU)

| Operation | Time on server thread |
| --- | --- |
| First attune into an unvisited Nether area (chunk generation + safe-spot search + exit placement) | **997 ms** |
| Attune from the Nether into the Hole (unvisited area) | 666 ms |
| Re-attune that reuses an orphaned exit | 0.4 ms |
| Open / close / tick of a pair | not separately measured; no tick-time spike was logged |

**The first attune is a known problem: it stalls the server for about a second.** On a busy server that's a visible lag spike for everyone. The cost is generating destination chunks (`DoorPlacement.loadArea`). Options, in order of preference:
1. Load the destination chunks asynchronously with a chunk ticket, and finish the attune a few ticks later ("the door hums while it finds its other side"). This needs a pending-attune state in `DoorService`.
2. Lower the search radius from 12 blocks, which shrinks the area to generate.
3. Leave as is for single-player and small servers, since it happens once per door pair.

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
- **Closed doors cost nothing.** A portal entity exists only while a pair is open, and IP loads and renders nothing for a closed door.
- **One portal per side**, 13/16 × 2 blocks.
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
- Teach players that doors are meant to be closed. An open door is a live window that keeps the far side loaded for anyone nearby.
