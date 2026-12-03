# Third-party licenses for the portal system

## Runtime dependencies (not bundled)

These are separate mods the player installs. Our jar does not contain them or any of their code.

| Mod | Version | Source | License | How we use it |
| --- | --- | --- | --- | --- |
| Immersive Portals (NeoForge) | 6.0.7 | Modrinth `immersive-portals-neoforge`, source iPortalTeam/ImmersivePortalsModForNeo `aede93a` | Apache License 2.0 | Required dependency (`immersive_portals_core`). We extend its public `Portal` class and register its `PortalEntityRenderer`. |
| Cloth Config API (NeoForge) | 15.0.140+neoforge | Modrinth `cloth-config` | LGPL-3.0 | Needed by Immersive Portals for its config screen. Only on our dev runtime classpath; players install it themselves. |

Copyright notice for Immersive Portals: "Copyright 2020 qouteall and contributors" (from the CE fork's `NOTICE`; the upstream repo has the Apache-2.0 `LICENSE` and no `NOTICE`).

## Source studied, not copied

We read these to understand the engine. No file, class or method body from them is in this repository. If code is ever adapted from them, the Apache-2.0 conditions apply:
- add the license text;
- keep their notices (including the CE `NOTICE`);
- mark changed files;
- add a row to this table.

| Repository | Commit | License |
| --- | --- | --- |
| iPortalTeam/ImmersivePortalsModForNeo (`1.21`) | `aede93a4865fe4aab5dd2781fb38ab3e5cecd63b` | Apache-2.0 |
| UpperMoon0/ImmersivePortals (`main`) | `ad2e7ee5d73e4ff78bd0befade4f797265e65939` | Apache-2.0 + NOTICE |
| arthoou/immersive-portals-neoforge (`main`) | `008e62c086c2e8f7f5634a1edbdfd4af0d425eb0` | Apache-2.0 |
| Voidlighter/SeamlessPortals (`1.21`) | `b21ea71c9f5070976ab8c00db0da571483f0ca83` | Apache-2.0 |

## Our own assets

The Nether Door's textures (`nether_door_top.png`, `nether_door_bottom.png`, `item/nether_door.png`) are generated procedurally by `tools/make-textures.mjs`. They are original and use no Minecraft, Dorohedoro or Immersive Portals art.
