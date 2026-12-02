# Hell: handoff

Start here. Then read:
- `HELL_MASTER_SPEC.md`: the brief;
- `HELL_CANON_AUDIT.md`: the research;
- `HELL_MASTER_PLAN.md`: the status;
- `../ARCHITECTURE_QUALITY_DIRECTIVE.md`: the owner's quality bar, which binds everything;
- `../HAKICRAFT_BENCHMARK.md`: what the owner's showcase video sets as the bar;
- `../LANDMARK_AUDIT.md`: where every landmark stands.

## Where

**Branch and worktree.** `hell-integration`, in the worktree `C:\dev\dorohedoro-hell`. It was branched from
`sorcerers-world/towns`. It is not merged into main, and nothing has been pushed. Ask before doing either.

**Landmarks** (`worldgen/hell/`). All share `HellLandmarkStructure`: one piece, one painter, clipped per chunk, and
guarded per realm.

| Landmark | Realm | Painter | Reference |
|---|---|---|---|
| Hell's Prison | Hell's outer biomes | `HellPrison` | `reference/prison_manga_panel.png` |
| The Store | Hell | `HellStore` | `reference/store_manga_panel.webp` |
| Devil Church | Sorcerers' World | `HellChurch` | `reference/devil_church_manga_panel.jpg` |

The Devil Church will move into En's mansion; see `../sorcerers-world/EN_MANSION_PLAN.md`. `LandmarkGuard` keeps spires
and craters off landmark chunks.

**Terrain.** Spires and craters (`HornSpireFeature`, `HellCraterFeature`), the rain of the dead (`client/hell/HellRain`),
and the haze (`client/HoleAtmosphere.HellHaze`).

**Blood.** `fluid/ModFluids` and `client/hell/BloodClient`. It behaves like water and fills an empty bucket to give a
Blood Bucket. Blood lakes generate in Hell.

**Gates.** `portal/PortalKind.links`. A Devil gate joins the Hole with Hell, and also the Sorcerers' World with Hell.
The Devil Church's basement gate uses that second link [AU].

**Generated biome data.** `src/generated/.../worldgen/*` is edited by hand to match `datagen/RealmBiomeData.java`. If
you change one, change the other.

## Test

**The Hell tour.** Delete the old test world first. It is reused otherwise, and landmarks then keep their *old* shape:

```
rm -r runs/qaclient/saves/clientqa-8675309; ./gradlew runQaClient -Pqa_mode=hell
```

**Mute first.** `runs/qaclient/options.txt` must contain `soundCategory_master:0.0`. The owner insists.

**What the tour covers:**
- **Biomes:** the Horns, Wastes and Soul Flats.
- **Prison:**
  - the build;
  - prisoners;
  - **walkability**: a block-level search from the ramp's foot that must reach all nine rooms;
  - a walkthrough of shots: approach, street, entry hall, cells, stairs, shaft, control room, stores drum, holding pen,
    gallows frame.
- **Store:** front, shop floor and roof.
- **Church**, in the Sorcerers' World:
  - front, nave and corner;
  - the basement and gate;
  - **the gate is activated with the real code and must link to Hell**;
  - a **walk through it**, which must arrive in Hell.
- **Blood:** a lake is found, the bucket fills, it pours, and blood flows.

The results go in `PRISON_WALKTHROUGH.md` and `docs/evidence/hell/`.

## Rules

- Hell art is pre-approved. Still take screenshots of everything new, and look at every one of them.
- Never call alternate-universe content canon. Tag it [CANON], [RECON], [AU] or [INTERPRETATION].
- Old worlds: the features apply only to newly generated chunks.
- No mob spam. Devils are rare, named NPCs.
- **Quality bar** (from the owner): everything at the level of the HakiCraft and Block Clover showcase.
  - Interiors must be reachable and furnished.
  - The terrain must be integrated.
  - Landmarks need settings around them.
  - Never sign anything off from aerial shots.

## Next

1. **En's mansion** (`../sorcerers-world/EN_MANSION_PLAN.md`): more reference research first, then the palace-city
   with the church in its grounds.
2. **Named Devils as NPCs:** Haru, Duston, Moroku and GuraGura; the Store in his shop; Chidaruma as an event. Prisoners
   are villager stand-ins until then.
3. **The rest of Hell:** the Black House (moving), the Exam grounds, Devil social areas.
4. The FTB "Hell" chapters.
5. Raise the remaining landmarks to the directive, in the order in `../LANDMARK_AUDIT.md`. Hungry Bug is first in the
   Hole.
