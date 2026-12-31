# Hell: master plan and status

This file shows what's finished and what's planned. The brief is `HELL_MASTER_SPEC.md`, the research is
`HELL_CANON_AUDIT.md`, and the handoff is `CLAUDE_HANDOFF.md`. Branch: `hell-integration`, worktree
`C:\dev\dorohedoro-hell`. All Hell art was pre-approved by the owner on 2026-12-02, with screenshots kept in
`docs/evidence/hell/`.

## Status

| # | Item | Status |
|---|---|---|
| 1 | Canon and source audit | **Done** (`HELL_CANON_AUDIT.md`) |
| 2 | Access | **Done before this branch:** the Hell Gate Door, crafted and Nether-style, plus the Devil Gate frame |
| 2 | Horn spires, Hell's signature mountains | **Done, client-tested** |
| 2 | Hell's haze: no sun, moon or stars; fog; readable light | **Done, client-tested** |
| 2 | The rain of the dead | **Done, client-tested** |
| 2 | Craters, the dead's remains and En's mushrooms | **Done, client-tested** (floors retuned once) |
| 3 | Hell's Prison, the first landmark | **Done, client-tested** |
| 3 | The Store facility (butchery near Hell's gates) | Planned, next landmark |
| 3 | Devil Church (tall, with bat roosts and fruit trees at the top) | Planned |
| 4 | Named Devils as rare, important NPCs | Planned (see `HELL_NPCS_AND_DEVILS.md` when written) |
| 5 | FTB Quests "Hell" chapters | Planned (the existing book builder is `tools/ftbquests/gen-quests.mjs`) |
| 6 | Black House, Exam Grounds, Chidaruma's landmark, new biomes | Planned |
| 7 | Polish, balance, performance on several seeds | Planned |

## Biomes today and planned

- **Today:** hell_wastes, hell_horns, hell_soul_flats and hell_caverns, from `HellBiomeSource`.
- **Planned:** the spec's proposed regions (Iron Prison Fields, Butcher District, Church Grounds, Chidaruma's Domain,
  Black House Influence Zone, Exam Grounds, Forgotten Devil Quarter) can be added as new biomes in `HellBiomeSource`
  and `RealmBiomeData`. Each needs its own surface materials, props and structure tags.
- **Until then:** landmarks use the biome tags (the prison stands in the wastes and soul flats).

## Landmarks

| Landmark | Status | Source |
|---|---|---|
| Hell's Prison | Done | `worldgen/hell/HellPrison.java`; structure, set, tag and loot data |
| The Store | Planned | Canon: a butchery near the gates of Hell, run by Store, whom only Devils can see |
| Devil Church | Planned | Canon: patched, black, a steel front of inverted crosses; trainees carry bats up Devil Churches to fruit trees at the top |
| Black House | Planned | Canon: a living house with warped rooms that serves tea. Approach: a structure whose doors teleport between rooms |
| Chidaruma's landmark | Planned | AU: a seat of power, never a casual boss |
| Exam Grounds | Built, with a tall Devil Church, its bat roost and fruit trees | `worldgen/hell/HellExamGrounds.java`, `docs/DEVIL_EXAM.md`. Canon: training armour, bat-keeping, Devil meat |
