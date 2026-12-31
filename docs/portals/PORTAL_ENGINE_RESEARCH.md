# Portal engine research

Audit date: 2026-12-03. Every source below was cloned and read at the commit given; nothing here comes from memory alone.

## Sources audited

| Source | Commit (date) | Version | Loader / MC | License | Notes |
| --- | --- | --- | --- | --- | --- |
| iPortalTeam/ImmersivePortalsModForNeo, branch `1.21` | `aede93a4865fe4aab5dd2781fb38ab3e5cecd63b` (2025-06-18, tag "v6.0.7") | 6.0.7 | NeoForge 1.21.1 | Apache-2.0 (`LICENSE` in repo) | The official NeoForge port. **This is the build we depend on.** It matches the jar on Modrinth. |
| Modrinth `immersive-portals-neoforge` 6.0.7 | sha256 `a7ec4e0f…8b403d` | 6.0.7 | NeoForge 1.21.1 | Apache-2.0 (declared; the jar ships no LICENSE file) | Mod ids: `immersive_portals_core`, `q_misc_util`, `imm_ptl`. Needs Cloth Config 15.0.140+neoforge at runtime. |
| UpperMoon0/ImmersivePortals ("CE"), `main` | `ad2e7ee5d73e4ff78bd0befade4f797265e65939` (2026-10-18) | 6.1.4 (changelog: "Unreleased") | NeoForge 21.1.228 | Apache-2.0 + `NOTICE` | Community fork. Most of its recent work is Sable/Create Aeronautics ship crossings and UDP snapshot sync. Not on Modrinth, so there's no reproducible artifact to depend on. |
| arthoou/immersive-portals-neoforge, `main` | `008e62c086c2e8f7f5634a1edbdfd4af0d425eb0` (2026-11-16) | 6.0.7 (NeoForge folder) / 6.0.7-arthous.1 (Fabric 1.21.11) | NeoForge 1.21.1, Fabric 1.21.11 | Apache-2.0 (`LICENSE` per variant folder) | Repackaging of the 6.0.7 source with build guides in Portuguese. Nothing it adds is needed for 1.21.1 NeoForge. |
| Voidlighter/SeamlessPortals, branch `1.21` | `b21ea71c9f5070976ab8c00db0da571483f0ca83` (2026-07-09) | 6.0.10 | NeoForge 1.21.1 | Apache-2.0 | Fork with Gravity API work. No published artifact. |
| Original iPortalTeam/ImmersivePortalsMod (Fabric) | not cloned | — | Fabric | Apache-2.0 | The NeoForge port is the same code base (`qouteall.imm_ptl.*`). Not needed for a NeoForge build. |

**Choice:** the official NeoForge 6.0.7 from Modrinth. It's the only one of these with a published, hash-pinned artifact for our exact loader and MC version. The forks are references, not dependencies. Only one portal engine is ever loaded.

## How Immersive Portals works (as read in `aede93a`)

Paths below are relative to `src/main/java/qouteall/imm_ptl/core/`.

### Portal entity — `portal/Portal.java`

- A portal is an `Entity`: origin, two unit axes `axisW` / `axisH`, `width`, `height`, and a destination (dimension, point, `rotation` quaternion, scale).
- Its normal is `axisW × axisH`. Entities on the front side (positive normal side) can enter.
- `canTeleportEntity(Entity)` is the per-portal server hook. **We override it to make the server refuse any crossing unless both doors are physically open.**
- `isInteractable` controls cross-portal block interaction. We turn it off, so nobody can mine or place blocks through a door.
- `Portal.createPortalEntityType(factory)` builds an entity type with the client-side settings IP needs.
- `PortalManipulation.createReversePortal` negates `axisW`. That is the same relation our two doors have, which is why a pair of doors needs no rotation when they face opposite ways.

### Rendering — `render/`

- `renderer/RendererUsingStencil` (default) and `renderer/RendererUsingFrameBuffer`: draw the destination world through the portal's shape. The far side is a real second render of the destination level from a transformed camera. It is not a texture or a fake view.
- `FrontClipping` clips the destination geometry at the portal plane, so nothing between the far camera and the far portal leaks into view.
- `CrossPortalEntityRenderer`: when an entity straddles the plane, it renders the entity in both worlds, each copy clipped at the plane. This is how partial-body rendering works for any player, including other players seen in third person.
- `IPGlobal.maxPortalLayer = 5` (recursion depth), `portalRenderLimit = 200`, `reducedPortalRendering`, `cullSectionsBehind`, `offsetOcclusionQuery` are the performance knobs.
- `PortalEntityRenderer` is the entity renderer the portal type registers. The real drawing happens in IP's own pipeline.

### Crossing — `teleportation/`

- Client: `ClientTeleportationManager.tryTeleport` compares the camera position at the start and end of a frame. If the segment crosses a portal's rectangle, the client switches world and position in the same frame, with no screen and no fade.
- Server: `ServerTeleportationManager.validatePlayerTeleportationAndGetReason` checks the client's request: the portal exists, `canTeleportEntity`, distance and movement limits (`lagAttackProof`, `looseMovementCheck`). A bad request is refused, and the player is pulled back.
- Non-player entities: the server checks every entity each tick (`shouldEntityTeleport`, eye position at tick start vs end). Our server test pushes an item through a door and sees exactly one copy arrive.

### Collision — `collision/CollisionHelper.java`

- `IPGlobal.crossPortalCollision = true`. While an entity straddles a portal, its movement is collided against both worlds. Shapes behind the plane on the near side are clipped away, and the far side's blocks apply past the plane. That's why you can stand in a doorway half in each world without falling or getting stuck in the door frame.

### Chunk loading — `chunk_loading/ChunkVisibility.java`

- Players near a portal get the destination's chunks sent to them. `indirectLoadingRadiusCap = 8` chunks. Portal loading range is scaled by distance to the portal. This is why the far side can render without the player having been there.

### Vanilla Nether portals — `portal/nether_portal/`

- `IPConfig.netherPortalMode` defaults to `adaptive`: vanilla obsidian portals keep working and keep their vanilla linking, but become see-through and seamless when IP can do it. A server can set `vanilla` to keep them exactly vanilla. Either way, **conventional Nether portals still work**, as the directive requires.

### Animation — `portal/animation/DefaultPortalAnimation.java`

- IP can animate a portal's own shape (sine ease, 10 ticks). We don't use it: our doorway is a fixed rectangle, and the physical door panel swinging in front of it does the reveal. That's simpler and looks like a door.

## Stage 2: can we be standalone?

- **License:** Apache-2.0 allows copying or adapting the code into our mod. The conditions: ship the license, keep the copyright and attribution notices, carry the CE `NOTICE` if we take CE code, and mark modified files.
- **Practice:** IP is about 100k lines, with hundreds of mixins into the renderer, chunk loading, networking and the player controller. Copying it in means owning all of that and its compatibility work, and means our jar would collide with anyone who also installs IP. Two engines at once is exactly what the directive forbids.
- **Decision:** we depend on IP as a **required external mod**. We do not claim to be standalone. Our code uses its public API (`Portal`, `PortalEntityRenderer`) and the documented `canTeleportEntity` hook, and it vendors no IP source. See [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
- **Revisit:** a narrow standalone renderer (one portal, no recursion, no cross-portal collision) is possible later. It would be a new engine that would have to pass the same tests, and it can't be loaded alongside IP.

## Things IP does that we rely on but did not write

- Rendering of the far side, recursion and clipping.
- Client crossing and server validation.
- Cross-portal collision.
- Cross-portal entity rendering (partial bodies).
- Destination chunk loading.

## Known IP limits that affect us

- The datagen run has no `Minecraft` instance, and IP's client init crashes there. `build.gradle` takes IP off the data run's classpath, and `tools/datagen-fml.toml` overrides the required dependency for that run only.
- IP shows a one-time welcome screen on the first client launch. The client test pre-sets `initialScreenShown` in `config/immersive_portals.json`.
- IP warns that it is incompatible with some mods. See [PORTAL_COMPATIBILITY.md](PORTAL_COMPATIBILITY.md).
