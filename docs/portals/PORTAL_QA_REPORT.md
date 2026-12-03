# Portal QA report

Date: 2026-12-03.
Build: NeoForge 21.1.265, Immersive Portals 6.0.7, Cloth Config 15.0.140, Java 21.
Everything below was run in this repository's headless container. Nothing listed as passed is inferred: each row comes from a test that ran.

## How to reproduce

```bash
tools/door-qa.sh 12345          # dedicated server: fresh phase, then restart phase on the same world
tools/door-qa-client.sh 12345   # graphical client (xvfb + Mesa), on the world the server test left
```

- **Server reports:** `runs/doorqa/<seed>/doorqa/report-{fresh,restart}.json`
- **Client output:** `runs/doorqa-client/doorqa-client/report.json` and `runs/doorqa-client/screenshots/`
- **Committed copies:** [`docs/evidence/portals/`](../evidence/portals/)

## Directive milestones

| # | Milestone | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Audit sources, record commits and licenses | Done | [PORTAL_ENGINE_RESEARCH.md](PORTAL_ENGINE_RESEARCH.md), [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) |
| 2 | One verified backend loads in dev (client + server) | Done | IP 6.0.7 loads on dedicated server and client. `immersive_portals_loaded: true` in both server reports. |
| 3 | Physical door with open/close animation | Done (single player) | Client-measured openness 0.11 → 0.50 → 0.89 → 1.0 while opening, 0.81 → 0 while closing. Shots 02a–c, 11b, 12. |
| 4 | Live destination in the doorway, correct perspective | Done, with a known first-open flash | Shots 03, 05, 09. The blank fill during the first ~10 ticks is in [PORTAL_RENDERING.md](PORTAL_RENDERING.md). |
| 5 | Walk through, no loading screen, no teleport jump | Done (single player) | Eye step 0.06 blocks at both crossings, no screen shown ([PORTAL_CROSSING.md](PORTAL_CROSSING.md)). |
| 6 | Partial-body rendering / others see the crossing | **Partly**: IP's cross-portal entity rendering is on, and shot 07 shows the player through the portal from the far side. No multi-client test. | Shots 06, 07 |
| 7 | Cross-portal collision, bidirectional, server-authoritative | Done for what's tested | Server checks below; walk back in the client test. |
| 8 | Performance limits and benchmark | **Partly**: limits documented; server timings measured; client numbers are software-rendered only | [PORTAL_PERFORMANCE.md](PORTAL_PERFORMANCE.md) |
| 9 | Shader / Create compatibility | **Not tested** | [PORTAL_COMPATIBILITY.md](PORTAL_COMPATIBILITY.md) |
| 10 | Five doors on one backend; Nether Door complete | Nether Door complete. The other four are defined in `DoorType` and blocked on their dimensions (Phase 3). | [SEAMLESS_DOORS_ARCHITECTURE.md](SEAMLESS_DOORS_ARCHITECTURE.md), [NETHER_DOOR.md](NETHER_DOOR.md) |

## Not yet run

- **Multiplayer with a dedicated server and 3 real clients**, first and third person, each watching the others cross. The server test uses fake players. The client test is one player on an integrated server.
- **Real GPU** frame times.
- **Shader packs, Create, Distant Horizons, claim mods.**
- **Vanilla obsidian Nether portal** lit and used with IP installed (expected to work in IP's `adaptive` mode; not exercised).
- **Fast movement, riding and projectiles** through a door.

## Graphical client test (final run)

Renderer: llvmpipe (LLVM 20.1.2, 256 bits), OpenGL 4.5 core, Mesa 25.2.8, 1280×720, render distance 6.

| Measure | Value |
| --- | --- |
| Crossings observed | 2 (Hole → Nether, Nether → Hole) |
| Eye step at crossing (door-local) | 0.065 blocks max |
| Largest eye step anywhere in the walk | 0.363 blocks (sneak ↔ stand eye height, not a crossing) |
| Screens shown while walking | none |
| Dimension after walking forward / back | `minecraft:the_nether` / `minecraft:overworld` |

**Earlier runs and the fixes they prompted.** All the fixes were to the test driver; no door code changed between runs.
- **IP's welcome screen** blocked quick play. Fixed by presetting `initialScreenShown`.
- **The "wait until halfway" step** fired at once, so the player walked straight through. Fixed.
- **Eye-jump measurement:** the first measurement read the render camera, which lags the dimension switch by a frame. It reported a bogus 31-block jump on one crossing. The tracker now reads the player's own eye position, whose position and world change together.
- **Side views** were placed off the test pad. Fixed with a viewing floor.

## Dedicated-server test

#### fresh — 58/58 passed

| Check | Result | Detail |
| --- | --- | --- |
| door placed in the Hole | pass | at BlockPos{x=24, y=69, z=24} |
| unattuned door does not open | pass |  |
| attuning in the End is refused | pass |  |
| flint-and-steel attune pairs the door | pass | 997.525507 ms |
| link saved with both anchors | pass | Link[id=17bc53f3-f9a0-4f97-991a-6e4f4774cda5, type=NETHER_DOOR, owner=00000000-0 |
| exit is in the Nether | pass | ResourceKey[minecraft:dimension / minecraft:the_nether] BlockPos{x=1, y=65, z=4} |
| exit within search radius of the 8:1 target | pass | target 3.0,3.0 exit BlockPos{x=1, y=65, z=4} |
| exit door faces back toward the traveller | pass | Block{dorohedoro:nether_door}[exit=true,facing=north,half=lower,hinge=right,open |
| exit door hinge mirrors the source | pass | Block{dorohedoro:nether_door}[exit=true,facing=north,half=lower,hinge=right,open |
| exit door is marked as an exit | pass |  |
| exit door stands on a safe spot | pass |  |
| second attune is refused | pass |  |
| owner sneak-use locks | pass |  |
| stranger cannot open a locked door | pass |  |
| stranger cannot unlock | pass |  |
| owner sneak-use unlocks | pass |  |
| opened by a stranger once unlocked: both ends passable | pass | OPENING / OPENING |
| opened by a stranger once unlocked: one portal on each side | pass | 1 / 1 |
| opened by a stranger once unlocked: portal sits in the door's far face | pass | (24.40625, 70.0, 25.0) vs (24.40625, 70.0, 25.0) |
| opened by a stranger once unlocked: portal maps aperture to aperture | pass | (1.40625, 66.0, 4.0) vs (1.40625, 66.0, 4.0) |
| opened by a stranger once unlocked: portal faces the approaching player | pass | (0.0, 0.0, -1.0) |
| opened by a stranger once unlocked: walking in continues out of the exit | pass | (0.0, 0.0, 1.0) vs (0.0, 0.0, 1.0) |
| opened by a stranger once unlocked: round trip returns to the start | pass |  |
| opened by a stranger once unlocked: portals lead to each other's dimension | pass |  |
| opened by a stranger once unlocked: no cross-door block interaction | pass |  |
| opened by a stranger once unlocked: open door lets players through | pass |  |
| opened by a stranger once unlocked: aperture is 13/16 by 2 blocks | pass | 0.8125 x 2.0 |
| source door is OPEN | pass |  |
| exit door is OPEN | pass |  |
| door stays open with an entity in the threshold | pass | OPEN |
| both doors closing once the doorway is clear | pass | CLOSING / CLOSING |
| a closing door lets nobody through | pass |  |
| collision is shut while closing | pass |  |
| both doors CLOSED | pass |  |
| no door portals remain on either side | pass | 0 / 0 |
| an entity moving through arrives in the Nether | pass | arrived at (1.328706074181678, 65.0, 4.263455819309987) |
| it arrives on the far side of the exit door | pass | (1.328706074181678, 65.0, 4.263455819309987) exit BlockPos{x=1, y=65, z=4} |
| exactly one copy exists after crossing | pass | 1 / 0 |
| breaking the source drops its link | pass |  |
| partner closed and unlinked | pass |  |
| partner portal removed | pass |  |
| re-attuning reuses the orphaned exit | pass | Link[id=203d4fe2-5890-489b-a4b2-ca02c99852f5, type=NETHER_DOOR, owner=00000000-0 |
| no extra exit doors created | pass | 1 -> 1 |
| exit door drops nothing | pass | [] |
| crafted door drops itself | pass | [1 dorohedoro:nether_door] |
| a door built in the Nether pairs with the Hole | pass | ResourceKey[minecraft:dimension / minecraft:overworld] BlockPos{x=328, y=65, z=3 |
| Hole exit near the 8:1 target | pass | target 328,352 exit BlockPos{x=328, y=65, z=352} |
| pair open before shutdown: both ends passable | pass | OPEN / OPEN |
| pair open before shutdown: one portal on each side | pass | 1 / 1 |
| pair open before shutdown: portal sits in the door's far face | pass | (24.40625, 70.0, 25.0) vs (24.40625, 70.0, 25.0) |
| pair open before shutdown: portal maps aperture to aperture | pass | (1.40625, 66.0, 4.0) vs (1.40625, 66.0, 4.0) |
| pair open before shutdown: portal faces the approaching player | pass | (0.0, 0.0, -1.0) |
| pair open before shutdown: walking in continues out of the exit | pass | (0.0, 0.0, 1.0) vs (0.0, 0.0, 1.0) |
| pair open before shutdown: round trip returns to the start | pass |  |
| pair open before shutdown: portals lead to each other's dimension | pass |  |
| pair open before shutdown: no cross-door block interaction | pass |  |
| pair open before shutdown: open door lets players through | pass |  |
| pair open before shutdown: aperture is 13/16 by 2 blocks | pass | 0.8125 x 2.0 |

#### restart — 14/14 passed

| Check | Result | Detail |
| --- | --- | --- |
| door still present after restart | pass | BlockPos{x=24, y=69, z=24} |
| link survives restart | pass |  |
| open pair restored after restart: both ends passable | pass | OPEN / OPEN |
| open pair restored after restart: one portal on each side | pass | 1 / 1 |
| open pair restored after restart: portal sits in the door's far face | pass | (24.40625, 70.0, 25.0) vs (24.40625, 70.0, 25.0) |
| open pair restored after restart: portal maps aperture to aperture | pass | (1.40625, 66.0, 4.0) vs (1.40625, 66.0, 4.0) |
| open pair restored after restart: portal faces the approaching player | pass | (0.0, 0.0, -1.0) |
| open pair restored after restart: walking in continues out of the exit | pass | (0.0, 0.0, 1.0) vs (0.0, 0.0, 1.0) |
| open pair restored after restart: round trip returns to the start | pass |  |
| open pair restored after restart: portals lead to each other's dimension | pass |  |
| open pair restored after restart: no cross-door block interaction | pass |  |
| open pair restored after restart: open door lets players through | pass |  |
| open pair restored after restart: aperture is 13/16 by 2 blocks | pass | 0.8125 x 2.0 |
| restored pair closes cleanly | pass |  |
