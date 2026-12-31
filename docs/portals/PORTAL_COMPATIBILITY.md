# Portal compatibility

Immersive Portals changes the renderer, chunk loading and player movement deeply. IP's own welcome screen says so plainly: it is incompatible with some mods, and it isn't recommended in large modpacks without careful checking. Everything below is marked tested or untested.

## Tested together (in this repository's runs)

| Combination | Result |
| --- | --- |
| NeoForge 21.1.265 + IP 6.0.7 + Cloth Config 15.0.140 + Dorohedoro | Dedicated server starts. The server door test passes (72/72 checks over fresh and restart). |
| Same, client (Mesa llvmpipe, GL 4.5 core) | Client starts, quick-plays a world, renders the door portal, walks through both ways. |
| Vanilla Nether portals with IP `netherPortalMode = adaptive` (default) | Not exercised by our tests. IP's documented behaviour keeps them working. Needs a manual check. |

## Not tested — must be checked before shipping a modpack

| Mod / feature | Why it matters | What to check |
| --- | --- | --- |
| **Iris / Oculus shader packs** | Shaders replace the render pipeline IP hooks into. IP has historically supported Iris only partially. | Open a door with a shader pack on. If the doorway is black or wrong, IP's `compatibilityRenderMode` is the fallback. |
| **Create** (contraptions, trains) | Contraptions near or through a door. Create's renderer and moving block entities. | A train or contraption moving near an open door, and a player riding one into the doorway. The CE fork's changelog shows work on Create/Sable ship crossings, which suggests upstream 6.0.7 may not handle them. |
| **Sodium-like renderers** (Embeddium etc.) | IP replaces chunk rendering paths. | Startup and door rendering. |
| **Distant Horizons** | LOD rendering beyond the far plane. | Whether the far side shows LODs or holes. |
| **FTB Chunks / claim mods** | Exit placement in claimed land. | Our `DimensionalDoorEvent` (ATTUNE, BUILD_EXIT, OPEN) is the hook. A claim mod, or a small bridge, must cancel it. We have not written that bridge. |
| **Other portal mods** (Dimensional Doors, etc.) | Two portal engines is exactly what the directive forbids. | Don't ship them together. |

## Rules we follow so compatibility stays fixable

- **One engine.** IP is the only portal engine, and we don't vendor or shade it.
- **Public API only:** we use `Portal`'s public API and the `canTeleportEntity` override. We add no mixins into IP or the renderer.
- **Datagen without IP.** The data run excludes IP from the classpath, so data generation never depends on a client.
- **Off switch.** If a pack must ship without seamless rendering, server owners can set IP's `compatibilityRenderMode` (client) or `reducedPortalRendering`. Crossing still works and is still validated by the server.
