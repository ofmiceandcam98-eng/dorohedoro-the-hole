# Portal QA report

> **Update (2026-12-18).** Frame gates are gone. The Artificial Door and Devil Gate are now the Sorcerers' World Door and the Hell Gate Door, seamless two-block doors on this same backend, and saved gates turn into doors. This branch's own Smoke Door is replaced by the magic system's. Where this page speaks of gates, leaves or the Smoke Door bottle, it describes the earlier build. Current state: `DOOR_TYPES_PLAN.md`.

Date: 2026-12-03, server tables and client gate run updated 2026-12-05.
Build: NeoForge 21.1.265, Immersive Portals 6.0.7, Cloth Config 15.0.140, Java 21.
Everything below was run in this repository's headless container. Nothing listed as passed is inferred: each row comes from a test that ran.

## How to reproduce

```bash
tools/door-qa.sh 12345          # dedicated server: fresh phase, then restart phase on the same world
tools/door-qa-client.sh 12345   # graphical client (xvfb + Mesa), on the world the server test left
tools/mp-qa.sh 12345            # dedicated server + two graphical clients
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
| 4 | Live destination in the doorway, correct perspective | Done. The first-open blank fill is fixed by warm portals (2026-12-05) | Shots 03, 05, 09, 14b. See [PORTAL_RENDERING.md](PORTAL_RENDERING.md). |
| 5 | Walk through, no loading screen, no teleport jump | Done (single player) | Eye step 0.06 blocks at both crossings, no screen shown ([PORTAL_CROSSING.md](PORTAL_CROSSING.md)). |
| 6 | Partial-body rendering / others see the crossing | **Partly**: IP's cross-portal entity rendering is on, and shot 07 shows the player through the portal from the far side. Two real clients each crossed and saw each other in the Nether afterwards; nobody has filmed another player mid-crossing. | Shots 06, 07; `docs/evidence/portals/mp/` |
| 7 | Cross-portal collision, bidirectional, server-authoritative | Done for what's tested | Server checks below; walk back in the client test. |
| 8 | Performance limits and benchmark | **Partly**: limits documented; server timings measured; client numbers are software-rendered only | [PORTAL_PERFORMANCE.md](PORTAL_PERFORMANCE.md) |
| 9 | Shader / Create compatibility | **Not tested** | [PORTAL_COMPATIBILITY.md](PORTAL_COMPATIBILITY.md) |
| 10 | Five doors on one backend; Nether Door complete | All five built on one backend and tested on a dedicated server; the Artificial Door also in a client (2026-12-05). | [SEAMLESS_DOORS_ARCHITECTURE.md](SEAMLESS_DOORS_ARCHITECTURE.md), [NETHER_DOOR.md](NETHER_DOOR.md), [DOOR_TYPES_PLAN.md](DOOR_TYPES_PLAN.md) |

## Not yet run

- **Three or more real clients**, and players watching each other cross in third person. Two real clients on a dedicated server passed 8/8 with the Nether Door (`tools/mp-qa.sh`, `docs/TEST_RESULTS.md`).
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
| Artificial Door: portal present while the gate is shut | yes (`gate_warm_portal_while_shut`) |
| Artificial Door: dimension after walking through | `dorohedoro:sorcerers_world` |
| Frame rate (llvmpipe, door closed / door open view) | 7.9 / 11.9 FPS average |

Gate shots: `13_gate_shut`, `14a`–`14c` (leaves swinging outward, far side drawn by t8), `15_gate_arrived` (Sorcerers' World grassland after walking through, an En Family gatehouse in the distance), `16_gate_look_back` (turned round: the exit gate on its stone-brick landing, with the Hole's olive sky and street visible through it).

**2026-12-05 driver change:** the client now answers vanilla's "Experimental Settings" prompt (`BackupConfirmScreen`) by pressing its skip button. That prompt appears once per world because of the mod's data-driven dimensions; it is not a door issue.

**Earlier runs and the fixes they prompted.** All the fixes were to the test driver; no door code changed between runs.
- **IP's welcome screen** blocked quick play. Fixed by presetting `initialScreenShown`.
- **The "wait until halfway" step** fired at once, so the player walked straight through. Fixed.
- **Eye-jump measurement:** the first measurement read the render camera, which lags the dimension switch by a frame. It reported a bogus 31-block jump on one crossing. The tracker now reads the player's own eye position, whose position and world change together.
- **Side views** were placed off the test pad. Fixed with a viewing floor.

## Dedicated-server test

Run 2026-12-05, seed 12345, from `docs/evidence/portals/server-report-{fresh,restart}.json`. Generated from those files; details are the test's own strings.

#### fresh — 149/149 passed

| Check | Result | Detail |
| --- | --- | --- |
| door placed in the Hole | pass | at BlockPos{x=24, y=69, z=24} |
| unattuned door does not open | pass |  |
| attuning in the End is refused | pass |  |
| flint-and-steel attune is accepted | pass | PENDING |
| first attune links the door | pass | 2991.393528 ms wall, 47 ticks |
| first attune does not stall the server (longest tick gap under 250 ms) | pass | 83.457201 ms |
| link saved with both anchors | pass | Link[id=3ad2d518-b670-4b5d-bbc2-e81db891f767, type=NETHER_DOOR, owner=00000000-0000-0000-0000-00000000a001, a=ResourceKe |
| exit is in the Nether | pass | ResourceKey[minecraft:dimension / minecraft:the_nether] BlockPos{x=1, y=65, z=4} |
| exit within search radius of the 8:1 target | pass | target 3.0,3.0 exit BlockPos{x=1, y=65, z=4} |
| exit door faces back toward the traveller | pass | Block{dorohedoro:nether_door}[exit=true,facing=north,half=lower,hinge=right,open=false,powered=false] |
| exit door hinge mirrors the source | pass | Block{dorohedoro:nether_door}[exit=true,facing=north,half=lower,hinge=right,open=false,powered=false] |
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
| an entity moving through arrives in the Nether | pass | arrived at (1.4502495313997592, 65.0, 4.263455819309987) |
| it arrives on the far side of the exit door | pass | (1.4502495313997592, 65.0, 4.263455819309987) exit BlockPos{x=1, y=65, z=4} |
| exactly one copy exists after crossing | pass | 1 / 0 |
| breaking the source drops its link | pass |  |
| partner closed and unlinked | pass |  |
| partner portal removed | pass |  |
| re-attuning reuses the orphaned exit | pass | Link[id=4a24fb17-1d4a-49eb-82c7-1ba00eca13e0, type=NETHER_DOOR, owner=00000000-0000-0000-0000-00000000a001, a=ResourceKe |
| no extra exit doors created | pass | 1 -> 1 |
| exit door drops nothing | pass | [] |
| crafted door drops itself | pass | [1 dorohedoro:nether_door] |
| a door built in the Nether pairs with the Hole | pass | ResourceKey[minecraft:dimension / minecraft:overworld] BlockPos{x=328, y=65, z=352} |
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
| gate test sites load with their entities | pass | [] |
| Sorcerers' World is loaded | pass |  |
| artificial: core placed with its frame | pass | BlockPos{x=64, y=65, z=24} |
| artificial: a frame with a gap does not form | pass |  |
| artificial: the Ritual Dagger is not its tool | pass |  |
| artificial: activation forms leaves in the opening | pass |  |
| artificial: linking does not stall the server (longest tick gap under 250 ms) | pass | 55.419351 ms |
| artificial: links to the Sorcerers' World | pass |  |
| artificial: exit is in sorcerers_world | pass | dorohedoro:sorcerers_world |
| artificial: exit is one-to-one with the source | pass | 64, 65, 24 -> 64, 72, 24 |
| artificial: exit gate is formed, with frame and leaves | pass |  |
| artificial: exit faces back toward the traveller | pass | north |
| artificial: exit core and frame are marked generated | pass |  |
| artificial: landing is solid block.minecraft.stone_bricks | pass | Block{minecraft:stone_bricks} |
| artificial: nothing that looks like a Nether portal | pass |  |
| artificial: opens | pass | OPENING |
| artificial: leaves stop colliding once open | pass |  |
| artificial: one portal on each side | pass | 1 / 1 ids 78042509-d83f-4566-bff6-278f4b5ec3db / b89075b9-9bdd-42e3-bef6-b0afbe535870 found (64.0, 67.5, 25.0) AABB[63.0 |
| artificial: portal sits in the opening's far face | pass | (64.0, 67.5, 25.0) vs (64.0, 67.5, 25.0) |
| artificial: portal size matches the opening | pass | 2.0 x 3.0 |
| artificial: portals map opening to opening and back | pass |  |
| artificial: walking in continues out of the exit | pass | (0.0, 0.0, 1.0) |
| artificial: no block interaction through the portal | pass |  |
| artificial: open door lets entities through | pass |  |
| artificial: far side loads for the crossing | pass |  |
| artificial: an entity walking in arrives at the far gate | pass | 1 arrived / 0 left start (64.5, 66.0, 23.0) aperture (64.0, 67.5, 25.0) phase OPEN portals 1 open [true, true, true, tru |
| artificial: it arrives on the far gate's landing side | pass | (0.4783579617212297, -1.5, 0.2634558193099892) |
| artificial: both ends shut | pass | CLOSED / CLOSED |
| artificial: leaves collide again | pass |  |
| artificial: no players near, so no portals left | pass | 0 / 0 |
| artificial: breaking the frame collapses the gate | pass |  |
| artificial: the far gate is shut and unlinked | pass | null CLOSED |
| artificial: re-activating reuses the orphaned exit gate | pass | BlockPos{x=64, y=72, z=24} vs BlockPos{x=64, y=72, z=24} |
| artificial: generated exit frame drops nothing | pass | Block{dorohedoro:reinforced_door_frame}[generated=true] [] |
| artificial: a frame the player built drops itself | pass | [1 dorohedoro:reinforced_door_frame] |
| Hell is loaded | pass |  |
| devil: no gate forms without a Devil Sigil | pass |  |
| devil: with a sigil the 3 by 3 opening fills with leaves | pass |  |
| devil: linking does not stall the server (longest tick gap under 250 ms) | pass | 71.270053 ms |
| devil: links to Hell | pass |  |
| devil: exit is in hell | pass | dorohedoro:hell |
| devil: exit is one-to-one with the source | pass | -60, 65, 40 -> -67, 106, 43 |
| devil: exit gate is formed, with frame and leaves | pass |  |
| devil: exit faces back toward the traveller | pass | west |
| devil: exit core and frame are marked generated | pass |  |
| devil: landing is solid block.minecraft.polished_deepslate | pass | Block{minecraft:polished_deepslate} |
| devil: nothing that looks like a Nether portal | pass |  |
| devil: the sigil stays in the core after use | pass |  |
| devil: opens | pass | OPENING |
| devil: leaves stop colliding once open | pass |  |
| devil: one portal on each side | pass | 1 / 1 ids b05c3492-b22a-4cdf-99f8-c06d346729b6 / 40729cbd-c1bc-4f67-9ae5-007dab99e5e4 found (-59.0, 67.5, 40.5) AABB[-59 |
| devil: portal sits in the opening's far face | pass | (-59.0, 67.5, 40.5) vs (-59.0, 67.5, 40.5) |
| devil: portal size matches the opening | pass | 3.0 x 3.0 |
| devil: portals map opening to opening and back | pass |  |
| devil: walking in continues out of the exit | pass | (1.0, 0.0, 0.0) |
| devil: no block interaction through the portal | pass |  |
| devil: open door lets entities through | pass |  |
| devil: far side loads for the crossing | pass |  |
| devil: an entity walking in arrives at the far gate | pass | 1 arrived / 0 left start (-61.0, 66.0, 39.5) aperture (-59.0, 67.5, 40.5) phase OPEN portals 1 open [true, true, true, t |
| devil: it arrives on the far gate's landing side | pass | (0.2634558193099963, -1.5, -0.9899393683885549) |
| devil: both ends shut | pass | CLOSED / CLOSED |
| devil: leaves collide again | pass |  |
| devil: no players near, so no portals left | pass | 0 / 0 |
| devil: breaking the core gives the sigil back | pass | 1 |
| devil: breaking the core removes its leaves and link | pass | null |
| smoke: the door has a lifetime once formed | pass |  |
| smoke: links and opens by itself | pass | OPENING |
| smoke: exit is in the Sorcerers' World | pass |  |
| smoke: exit is one-to-one with the source | pass | 20, 66, -60 -> 18, 63, -57 |
| smoke: exit has the same look | pass | Block{dorohedoro:smoke_door}[exit=true,facing=east,half=lower,hinge=right,open=true,powered=false,style=noi] |
| smoke: both ends share the expiry | pass |  |
| smoke: the door drops nothing | pass |  |
| smoke: both ends dissolve when time is up | pass | Block{minecraft:air} / Block{minecraft:air} |
| smoke: nothing is dropped | pass | [] |
| smoke: no portals remain | pass |  |
| en: a generated En Family Door has no owner | pass |  |
| en: nobody can lock an ownerless door | pass |  |
| en: first use links to the Hole and opens | pass | OPENING |
| en: the exit is in the Hole, one-to-one | pass | 200, 72, 118 |
| en: one portal on each side | pass | 1 / 1 ids 7709261b-baea-40da-add4-eec2c89a6848 / 245c34a1-2822-4754-b920-22d27e189e96 found (200.40625, 73.0, 120.0) AAB |
| en: portal sits in the opening's far face | pass | (200.40625, 73.0, 120.0) vs (200.40625, 73.0, 120.0) |
| en: portal size matches the opening | pass | 0.8125 x 2.0 |
| en: portals map opening to opening and back | pass |  |
| en: walking in continues out of the exit | pass | (0.0, 0.0, -1.0) |
| en: no block interaction through the portal | pass |  |
| en: open door lets entities through | pass |  |
| en: a generated door drops nothing | pass |  |
| en: closes | pass | CLOSED same object true now CLOSED link 1c769297-4278-4162-ae4a-d9e77f7067a4 Block{dorohedoro:en_family_door}[exit=true, |
| en: stays linked for repeat trips | pass |  |

#### restart — 18/18 passed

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
| artificial: core still present after restart | pass |  |
| artificial: still formed and linked after restart | pass |  |
| artificial: shut after restart | pass | CLOSED |
| en: still linked after restart | pass |  |
