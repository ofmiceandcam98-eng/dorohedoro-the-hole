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
| The Devils' Hall [RECON] | Hell | `HellPartyHall` | the Devils' parties and dancing [CANON] |

The three Hell landmarks keep clear of each other in code (`HellLandmarkStructure.crowded`: a structure set allows
only one exclusion zone), in the order Prison, Store, Hall.

The Devil Church will move into En's mansion; see `../sorcerers-world/EN_MANSION_PLAN.md`. `LandmarkGuard` keeps spires
and craters off landmark chunks.

**Terrain.** Spires and craters (`HornSpireFeature`, `HellCraterFeature`), the rain of the dead (`client/hell/HellRain`),
and the haze (`client/HoleAtmosphere.HellHaze`).

**Blood.** `fluid/ModFluids` and `client/hell/BloodClient`. It behaves like water and fills an empty bucket to give a
Blood Bucket. Blood lakes generate in Hell.

**Doors.** Realm travel uses the realm doors (`portal/RealmDoors`: the Sorcerers' Door and the Hell Door), never the
old gate frames. A Hell Door joins the Hole with Hell, and a Hell Door in the Sorcerers' World leads to Hell too
(`PortalKind.target`). The Hell Door you come out of from the Sorcerers' World is recorded in `portal/HellDoorLinks`
and leads back there. The Devil Church's basement has a Hell Door [AU]. The En Family Door behind the church is a
Sorcerers' Door to the Hole [CANON door, RECON look].

**The cast** (`entity/CastEntity`). En's family (En, Shin, Noi, Ebisu, Fujita, Turkey and Kikurage) live in En's
Mansion. The named Devils (Chidaruma, Haru, Duston, Moroku, GuraGura and Beelzebub) and six lesser Devils are at home
in the Devils' Hall. The landmarks place them and spawn eggs make more; none spawn naturally. Devils are invulnerable
[CANON]. Struck, they answer with their own magic, and Chidaruma just flicks you away. Jonson, Kasukabe's giant cockroach
[CANON], is one of the cast too, with his own life-size model; he belongs in the Hole. The family turn on whoever
strikes one of them. Their looks, the model parts and the masks all come from one generator:
`node tools/ui/gen-cast.mjs` writes the skins, `CastParts.java` and `MaskParts.java`. Run it again after any change.

**The masks** (`ModWearables.CAST_MASKS`, `client/entity/CastMaskModel`). The nine canon masks are wearable helmets:
En, Shin, Noi, Ebisu, Fujita, Turkey, Moroku, Beelzebub and Duston.
- Each is its own 3D model: the character's mask parts on a head cube, painted by the same strokes as the skin.
- The family wear theirs in the helmet slot and drop it when they fall.
- The Devils' three come from the Hall's party chests, since Beelzebub makes masks [CANON].
- Look-check: `./gradlew runQaClient -Pqa_mode=masks` (stands at four turns, a zombie, En, the icons, a player).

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
- **En's Mansion**, in the Sorcerers' World (`worldgen/sorcerer/EnMansion`, `EnPalaceTop`, `EnCity`):
  - a census of the inner ward (windows, spire finials, gold crosses, beds, lanterns, the En Family Door and the
    church's Hell Door) and of the city (doors in the rings, soul lanterns, tent wool, Black House chests, terrace
    houses, the great spire's stair);
  - the goons at their posts, by role;
  - shots: distant, avenue, atrium, reception room, film room, a city street, the Blue Night ground, the Black House,
    the view from the great spire, the En Family Door;
  - **walkability**: the same survival-movement search, from under the great gate, must reach 36 places, the great
    spire's gallery included;
  - the timetable: at 10:00 the En Family Door must stay shut; at noon a walk through it must arrive at a Sorcerers'
    Door in the Hole;
  - the census generates the whole city and stalls the server, so every later stage waits for it (`mansionWait`).
- **Church**, inside En's Mansion:
  - front, nave and corner;
  - the basement and its Hell Door (and no gate stone left anywhere in the church);
  - a **walk through the Hell Door** with the door's own code, which must arrive in Hell at a door that leads back;
  - **the walk back**, which must arrive at the church door;
- **Limbs:** a leg is cut off a player in iron armour. The leg must stay on the ground (its owner cannot pick it up
  for five seconds), the client must know it is gone, and a third-person shot must show one leg with no legging or
  boot standing in for it. The kit then sews it back on, using up the kit and the leg.
- **Blood:** a lake is found, the bucket fills, it pours, and blood flows.
- **The cast** (`CastClientQa`):
  - En's family at home, with a portrait of each, and the family rallying on whoever strikes one;
  - the Devils' Hall built, with its fryers, masks and chests;
  - the Devils at their places;
  - Devils taking no harm, and Chidaruma flicking the striker away.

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
2. **Done:** the named Devils and En's family (see The cast). **Still to do:** the Store in his shop, Chidaruma as an
   event. Prisoners are still villager stand-ins.
3. **The rest of Hell:** the Black House (moving), the Exam grounds, Devil social areas.
4. The FTB "Hell" chapters.
5. Raise the remaining landmarks to the directive, in the order in `../LANDMARK_AUDIT.md`. Hungry Bug is first in the
   Hole.
