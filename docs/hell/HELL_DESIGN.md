# Hell: design to match the manga and anime (2026-12-02)

The owner wants Hell to look just like the world in the manga and anime, and to have what it lacks. This is the plan.
Build in the order of the **Work order** section; each step is testable on its own.

## What canon says

Hell is one of the three dimensions, the home of the Devils and the final resting place of dead sorcerers. It was
created by Chidaruma, the first life form, who made the first sorcerers there out of boredom.

The look, from the Dorohedoro wiki's Hell page:
- **"a barren wasteland empty of lifeforms except for ant-sized dead sorcerers, and the Devils."**
- **The landscape:** "filled with horn-like mountains as well as a constant rain of dead sorcerers."
- **The illustration:** tall, twisted, horn- or drill-shaped spires, banded with rings, rising out of lumpy, cratered
  ground. Swirling clouds hang overhead, and a dense slanting downpour of falling specks comes out of them (the dead
  sorcerers).
- **The Devils:** they "appear as giants to the miniature sorcerers, tormenting and supervising" them, to stop the dead
  from forming groups. Torture chambers exist (chapter 53).
- **Chidaruma's coin for Hell** is "engraved with three horn-like mountains". Hell's emblem is the three horns.
- **En's story:** thrown into Hell as a child, he survived by turning dead sorcerers into mushrooms and eating them.
- **The entrance:** a butcher's shop near the entrance to the realm, run by a shadowy keeper only Devils can see
  (chapter summary).
- **Hell's Prison** is "located near Hell itself": "a gigantic steel fortress", with "constant vapor coming from Hell".
  The wiki files it under the Magic User World, so it stands at Hell's edge.

The anime has no published description of Hell's look. Reviews of both seasons don't show or describe it, so the
manga and wiki are the reference. The manga is black and white, so colours follow the anime's art direction: grimy,
muted, filthy. Hell should read as the dirtiest, most oppressive of the three worlds: ash greys, bone, rust-browns and
dried-blood reds under a heavy charcoal sky.

Sources: [Dorohedoro Wiki: Hell](https://dorohedoro.fandom.com/wiki/Hell),
[Dorohedoro Wiki: Hell's Prison](https://dorohedoro.fandom.com/wiki/Hell's_Prison),
[Wikipedia: Dorohedoro](https://en.wikipedia.org/wiki/Dorohedoro),
[ANN: This Week in Anime, 2020-06-11](https://www.animenewsnetwork.com/this-week-in-anime/2020-06-11/.160481).

## What our Hell has today

Four biomes, set up in `datagen/RealmBiomeData.java` and `data/dorohedoro/worldgen/noise_settings/hell.json`:
hell_wastes, hell_horns, hell_soul_flats and hell_caverns.
- Hell Rock, Hell ores and lava springs.
- No rain, light white-ash particles, dark skies.
- **No surface features at all.** The "horns" biome has no horns.
- No mobs, no structures, no loot, no reason to visit.

## What to add

1. **Horn spires**, the signature landmark. A worldgen feature of tall, twisted, ringed cones:
   - Made of Hell Rock, with a darker band every few blocks, the way the illustration rings them.
   - 20 to 70 blocks tall, leaning and spiralling slightly.
   - Dense in hell_horns, scattered in hell_wastes, rare in the soul flats. Sometimes in groups of three, the coin's
     emblem.
2. **The rain of the dead.** A constant, slanting fall of small dark specks across Hell's open sky: client particles
   driven by the biome, denser than today's ash, so the sky always looks full. Optional: now and then a tiny "dead
   sorcerer" particle lands and fades.
3. **Sky and air:** a heavy charcoal sky, ash-grey fog closing in at mid distance, swirling low cloud.
   - Biome effects for the colours.
   - A dimension-effects hook for low, thick cloud, if vanilla cloud height can be changed per dimension in 1.21.1.
     Check that before building.
4. **Cratered ground:** lumpy, pitted surface (crater carving and rubble mounds) of Hell Rock with patches of ash.
   Small pools of dark liquid in craters (lava, or a "blood" fluid later).
5. **Devils.** Giant humanoid Devils, three to four blocks tall, wandering and "supervising". They ignore players with
   good standing, and they're dangerous to anyone who attacks them.
   - An original design in the vanilla art standard: no copies of named canon Devils.
   - The art needs the owner's approval before it is committed.
   - Chidaruma himself is a possible later boss or event, not part of the first pass.
6. **Places:**
   - **Torture yards:** rings of iron bars, spikes, chains and racks around a pit, where Devils gather.
   - **The butcher's shop near the entrance:** a small shop by where Hell Gate Doors land, with a trader a Devil.
   - **Hell's Prison:** a gigantic steel fortress (iron blocks, iron bars, chains), venting smoke columns, at Hell's
     edge. One per world, near spawn in Hell.
7. **En's mushrooms:** patches of pale mushrooms on the bodies of the dead (mushroom blocks and bone). A hint at En's
   survival story, and food for players.
8. **Hell's coin:** a collectible gold coin engraved with three horns, found in Devil loot and the prison. It could
   later be a currency with Devils.

## Work order

| Step | What | Test |
|---|---|---|
| 1 | Horn spire feature in the three surface biomes | Headless counts plus client screenshots |
| 2 | Rain of the dead, sky and fog | Client screenshots |
| 3 | Cratered ground and rubble | Client screenshots |
| 4 | En's mushroom patches | Client screenshots |
| 5 | Torture yards and the butcher's shop | Headless placement plus client visit |
| 6 | Hell's Prison | Client visit |
| 7 | Devils: art for owner approval, then behaviour | Client look-check, then behaviour checks |
| 8 | Hell's coin and loot | Recipe and loot checks |

**Rules for every step:**
- Every visual piece follows `docs/art/ART_DIRECTION_MOJANG_STANDARD.md` and gets real-client screenshots.
- New art waits for the owner's approval before it is committed.
- Mute the game before every client run.
- Old worlds keep their generation. Hell's terrain changes apply to newly generated Hell chunks, so put new features
  behind the existing realm generator version, or accept the change at the borders of explored land and say so.
