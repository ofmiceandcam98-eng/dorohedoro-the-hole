# Benchmark: HakiCraft-level depth

**Status:** design benchmark, set by the owner on 2026-12-02 ("I want this mod to be on similar levels of depth, design,
and everything that has"). It sits beside `docs/TENSURA_REINCARNATED_DEPTH_STANDARD.md`, which already covers progression
and identity. This file adds what an anime-combat mod of HakiCraft's kind brings that the Tensura memo does not.

## What HakiCraft is (researched 2026-12-02)

- **Who makes it.** HakiCraft is a One Piece Minecraft mod by Iceeman / IceeNetwork, the team behind BleachCraft (Bleach)
  and IceeRamen (Naruto). The team announced it on its TikTok as "releasing very soon", together with Block Clover
  (Black Clover).
- **No public feature list yet.** I found no release page, wiki or version number for HakiCraft itself. Nothing below
  claims a specific HakiCraft feature.
- **What the bar is measured against.** The team's shipped sibling, **BleachCraft: Rebirth** (bleachcraft.net, v1.1.8,
  Minecraft 26.2), shows the standard the same people build to. HakiCraft will very likely follow the same template.
- **Sources:**
  - bleachcraft.net/rebirth and /rebirth/abilities (read in the browser);
  - the BleachCraft: Rebirth CurseForge page;
  - Iceeman's TikTok (@iceeman_).

### What BleachCraft: Rebirth ships (observed)

| System | What it has |
|---|---|
| Race paths | Three playable paths: Shinigami (+ Vizard), Quincy, Hollow (+ Arrancar). Each has its own power tiers: Shikai, Bankai, Resurrección, Schrift, Vollständig. |
| Ability volume | 101 Shinigami, 65 Quincy and 95 Hollow abilities, all browsable on the website. |
| Signature powers | Each canon Zanpakutō (Senbonzakura, Hyōrinmaru, Zangetsu, Sakanade, Hōzukimaru, Shinsō) is a separate kit of 7–18 abilities, split into Shikai, Bankai and Passive. |
| Rarity | Kits have rarity tiers: Common, Uncommon, Rare, Epic. Rolling or earning a rare kit is the progression hook. |
| Categories | Zanpakutō (68), Kidō (23) and Kendō (10) are separate skill families, the way Haki or fighting styles would be. |
| Combat | Fast, anime-style combat. The team's TikTok shows blocking, parrying and a flash step. |
| World | Canon dimensions (Soul Society, Hueco Mundo, Silbern, the Dangai) with canon enemies, bosses and NPC encounters. |
| Presentation | A designed official website with an abilities browser, search and download, plus a Discord and a server-ready modpack. |

## The gap: this mod against that bar

Status as of the `hell-integration` branch, 2026-12-02:

| Area | This mod now | Bar | Gap to close |
|---|---|---|---|
| Paths | Human / Sorcerer; a first-join personality quiz picks the magic | Three or more paths with distinct tiers | Add **Devil** as a late transformation path (canon: sorcerers can become Devils; Chidaruma decides). Add a **Cross-Eye** faction path for Humans. |
| Signature kits | 8 magic types (Mushroom, Reptile, Dismemberment, Healing, Curse, Protection, Time, Destruction) | Every major canon power is its own kit | Research the full canon magic roster (doors, curses, transformations, revival and the rest, owner by owner) and add each confirmed one as a kit. **Nothing gets built or labelled canon until a source is cited in the docs.** |
| Ability volume | 64 smoke skills | 65–100 per path | About 15–25 per magic type, split into Basic, Mastered and Passive, plus Devil-tier versions. |
| Tiers | Mastery inside a type | Shikai/Bankai-style named tiers | **Devil-tier** upgrades to each magic (canon: Devils' magic is vastly stronger), unlocked by Hell's Exam Grounds. |
| Rarity | Fate weights (Time 1 … Healing 4) | Visible rarity | Show rarity on the quiz result and in the Smoke Ledger (Time = Legendary, …). |
| Combat | Vanilla melee plus spells | Block, parry, dash | A **Human martial kit** (Caiman/Nikaidō/Noi-style fighting, knives, smoke-free counters) with block/parry/dash, so Humans stay viable. |
| Bosses | None canon yet | Canon bosses with phases | Hell: Chidaruma (not a fight; the judge), the Exam's trial Devils. Sorcerers' World: En's family duels; Hole: the Smoke boss-arena events. |
| World | Hole, Sorcerers' World, Hell (in progress) | Canon dimensions with canon landmarks and NPCs | Hell's remaining landmarks and named Devils (`docs/hell/HELL_MASTER_PLAN.md`); **En's mansion** with its grounds, church and Hell door. |
| Presentation | FTB Quests guide, docs | A website or wiki with an abilities browser | An in-game Smoke Ledger "codex" first (already started), with every ability, its rarity and its source. A site later if the owner wants one. |

## Rules carried over

- **No copying.** Nothing is taken from HakiCraft or BleachCraft: no code, art, UI, names or animations. They set the
  depth bar only.
- **Canon accuracy comes first** (owner, 2026-12-02: "This whole project requires heavy research"). Every new kit,
  landmark or NPC needs a canon source in the docs, and anything reconstructed is labelled [RECON] or [AU].
- **Mojang art standard** (`docs/art/ART_DIRECTION_MOJANG_STANDARD.md`) still governs every visual.
- **No mob spam.** Named characters stay rare and important, as in the Hell spec.

## The owner's showcase video (watched frame by frame, 2026-12-02)

The video is a 95-second TikTok by Iceeman announcing two new anime mods. The owner's bar is "the same level of details
and quality as the mods in the video", for **everything** in this mod.

### What it shows

- **0–17 s, street level:** a walk down a town's main street.
  - The paving is patterned: a cobbled centre, ochre borders, and inlaid brown patches.
  - Timber shophouses have layered roofs and deep eaves.
  - Market stalls have red awnings and lanterns, and there are crates and barrels.
  - A monumental arch gate closes the end of the view.
- **19–34 s, cities from the air:** every landmark sits inside a dense, finished city.
  - A clock-tower port town of tightly packed orange roofs by the sea.
  - A canyon village with a great tiered pagoda against cliff walls.
  - A walled city across a lake, with domes behind the walls.
  - A desert town with stepped sandstone houses and a smoke plume.
  - A domed castle rising over a gridded town with gardens.
  - A cherry-blossom hill dotted with houses.
- **37–43 s, countryside:** crop fields in rows, a farm village with a silo and windmill, a hedged path between stone
  towers.
- **46–67 s, the signature interior:** a cylindrical, multilevel library.
  - Ring galleries of bookshelves climb the walls to an oculus, with a shaft of light falling through it.
  - Railings, lanterns and stairs on every level.
  - A named NPC on a glowing dais at a draped lectern.
- **61–79 s, an event in the place:** a ceremony.
  - Glowing grimoires float round the hall.
  - Named canon NPCs stand in the crowd.
  - A book flies to the player in a burst of golden light.
- **83–87 s:** wind-magic combat in fields, with trails and slash effects.

### What this mod takes from it

These are principles only. Nothing is copied.

1. **A landmark is never alone.** It needs a finished settlement or setting around it, with streets that lead to it.
2. **Street level is designed.** That means patterned paving with borders, stalls and props that fit their trade, and
   gates and arches that end a view.
3. **Each major landmark gets one signature interior volume:** vertical, galleried and lit from above. For Hell's
   Prison it is the cell shaft under its skylight, and for En's mansion it will be the great hall.
4. **Places host events with canon characters,** for example the Devil Exam, the Blue Night festival in En's mansion,
   and sentencing in the prison.
5. **Interiors are dense and coherent, never empty.**

The video's builds are shown under shaders. This mod must look good without them, so judge every screenshot in plain
vanilla lighting.
