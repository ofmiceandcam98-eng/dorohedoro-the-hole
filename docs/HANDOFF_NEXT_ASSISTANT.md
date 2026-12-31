# Dorohedoro: The Hole — handoff for the next assistant (2026-11-27)

This file is for whoever picks up the mod next: Claude, ChatGPT, or the owner. Read it first.

## The project
- **What it is:** a NeoForge **1.21.1** mod (Java 21, NeoForge 21.1.265, ModDevGradle, Gradle 9.2.1) set in the world of
  the manga *Dorohedoro*.
  - **The Hole:** the Overworld, a huge procedural city.
  - **The Sorcerers' World:** vanilla Overworld terrain plus the mod's own cities, towns and hamlets, which replace
    vanilla villages.
  - **Hell:** a separate dimension.
- **Repository:** `C:\dev\dorohedoro-the-hole`, branch `pass-70-neoforge-build`. Development happens in the worktree
  `C:\dev\dorohedoro-sorcerers`, branch `sorcerers-world/towns`; fast-forward main from it with
  `git -C C:/dev/dorohedoro-the-hole merge --ff-only sorcerers-world/towns`. Nothing has ever been pushed. Ask the owner
  before pushing.
- **Releases** go in `C:\dev\curseforge-upload\BETA0.x\`: the jar, `CHANGELOG`, `UPLOAD STEPS.md`, an installer and
  screenshots. CurseForge project id is 1777423. The version is set in `gradle.properties` (`mod_version`,
  `release_number`).
- **Build:** `./gradlew --no-daemon build -x test`. The jar lands at `build/libs/Dorohedoro The Hole-BETA<n>.jar`.

## The owner's standing rules
1. **Mute the game** before any client run: `soundCategory_master:0.0` in `runs/qaclient/options.txt`. The owner
   watches TV while you work.
2. **New visible art needs the owner's approval before it is committed.** Show real-client screenshots first. Art must
   look like vanilla Minecraft (16×16, short palettes; see `docs/art/ART_DIRECTION_MOJANG_STANDARD.md`).
3. **Keep the Sorcerers' World clean.** No Hole blocks, smog or hazards there.
4. **When usage is nearly used up** (at 98% of a plan window), stop and hand over a ready CurseForge package and a
   handoff like this one.
5. **Don't bundle community builds** without the builder's permission. See
   `docs/sorcerers-world/SORCERERS_WORLD_ASSET_MANIFEST.md`.
6. **Don't push** without asking.

## How to test
- **Headless server QA:** `bash tools/qa-world.sh <seed> 4 forward` (seed 12345 is the usual one). It writes
  `runs/qa/<seed>/forward/qa/report-forward.json`; its `checks` array has pass/fail entries.
  - Militia checks come from `qa/MilitiaQa.java`, 24 checks.
  - Settlement checks come from `qa/SorcererTownQa.java`.
  - Two checks have always failed on the small test map: `multiple_districts` and `resource_sugar_cane`.
- **Real-client checks:** `rm -rf runs/qaclient/saves/* runs/qaclient/screenshots && ./gradlew --no-daemon runQaClient -Pqa_mode=<mode>`.
  - Results are the `CLIENTQA PASS/FAIL` lines in the output; screenshots land in `runs/qaclient/screenshots/`.
  - Modes: `realmdoors`, `doors`, `militia`, `militiapost`, `patrol`, `wearables`, `crosseyes`, `feud`, `realms`,
    `hazards`, `art`, `ftb`, `fights` (or `fights:shin,en_goon` for some fighters only).
  - `cleric_has_hole_trades` in `crosseyes` is random and fails about one run in three.

## Latest (2026-12-05, branch `hell-integration`): how everyone fights, and the cast's magic
- **What:** every fighter fights like a player: guard up, wind-up, a blow that lands when the arm arrives, combos,
  circling, and a walk of their own. The cast use their canon magic and smoke. Full reference, with canon tags, is
  `docs/CAST_COMBAT_AND_MAGIC.md`.
- **Code:** `entity/fight/` (FightGoal, FightAnim, Move, FightStyle, Gait), `entity/CastMagic.java`,
  `entity/TurkeyDollEntity.java`, `client/entity/FightPoses.java`, `client/entity/FighterPlayerModel.java`,
  `client/entity/TurkeyDollRenderer.java`. NPC smoke goes through the same `SmokeVisuals` as the player's.
- **Test:** `-Pqa_mode=fights` puts each of 18 fighters in a sky arena against a rooted 1000 HP husk and checks
  each one's blows and magic.

## What was done in BETA 0.5.1
- **Craftable realm doors:**
  - Code: `portal/RealmDoorBlock.java` and `portal/RealmDoors.java`.
  - Data: `assets/.../blockstates/{sorcerers,hell}_door.json` and models, loot tables, recipes, and points of interest
    `dorohedoro:sorcerers_door` / `hell_door`.
  - Behaves like a Nether portal: walking through an open door goes to the same coordinates in the other world. It uses
    the nearest door of that kind within 16 blocks, found through the point-of-interest manager, or builds one there.
  - Art: `tools/ui/gen-realm-doors.mjs`, approved by the owner.
- **Factions tab:** `client/magic/SmokeLedgerScreen` (Tab.FACTIONS) with `FactionStanding.Sync`, which also carries the world's militia state. Check it with `-Pqa_mode=factions`.
- **Varied trades:** `entity/MilitiaTrades.java` by rank, and `CrossEyesEntity.getOffers` by `dealerRole()`
  (0 smoke dealer, 1 fence, 2 armourer, chosen from the UUID).
- **Earlier the same day:**
  - The militia and Cross-Eyes headquarters: `worldgen/city/MilitiaPost57`, v57, and `CrossEyeHideout58`, v58. World
    detail versions are gated, so older worlds keep their old generation.
  - Faction clothing drops: `registry/ModWearables`.
  - Patrols and world state: `militia/`.
  - Faction standing for residents, the Cross-Eyes and the militia, with opposed gains: `faction/FactionStanding`.
- **Full notes:** `docs/PASS71_HANDOFF.md` §18–20 and `docs/sorcerers-world/CLAUDE_HANDOFF.md`.

## Open ideas (not started)
- FTB Quests chapters for the militia restoration (`tools/ftbquests/gen-quests.mjs`).
- Historical militia records, and a ruined original headquarters.
- Recruitment.
- The En Family's door.
