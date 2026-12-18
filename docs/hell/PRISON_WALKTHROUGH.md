# Hell's Prison: the first landmark raised to the architecture directive

**Tour run:** 2026-12-02, real client, fresh world, muted. Screenshots are in `docs/evidence/hell/qa-hell-prison-*.png`.

## Changes for the directive

| Area | Change |
|---|---|
| Exterior | The tower's white floor bands are replaced by dark plate seams. The gallows frame now has thick posts and beams of dark riveted tile, two blocks proud of the tower, with rivet heads; it reads as the panel's frame. The tower is squatter (roof at 46, not 52). The doorway is recessed, with double iron doors and pressure plates. |
| Terrain | No square blackstone pad. Natural Hell ash and rock lie at random, and foundations reach the ground. |
| Circulation | A stair runs between every floor: hall, three galleries, control room. Each drum has a hatch and ladder from the deck, plus its ground door. The ladder is kept as a second route. |
| Signature interior | The cell galleries ring an open shaft under a glass skylight. The control room rings the shaft too, instead of capping it. |
| Life | Six prisoners: villager stand-ins in the cells and the holding pen, until Devil and prisoner NPCs exist ([RECON]). Bunks are in the bare cells. |

**Placement [INTERPRETATION]:** canon puts the prison *near* Hell. It generates only in Hell's outer biomes (the
Wastes and the Soul Flats), never in the Horns.

## Proof

All 19 checks passed. The prison checks were:

- `hell_prison_built`: 564 iron bars, 8 vents, 5 store containers, 9 skulls, and the entrance door.
- `hell_prison_occupied`: 6 prisoners.
- `hell_prison_walkable`: all 9 rooms were reached from the ramp's foot, covering 5,361 standing spots. The rooms are
  the entry hall, three galleries, the control room and four drums.
  - This is a block-level model of survival movement: walking, a one-block step or jump, falls of up to four blocks,
    ladders, and doors and trapdoors. It is not a recorded survival playthrough.
- **Walkthrough shots:** approach, street, entry hall, cells, stairs, shaft, control room, stores drum, holding pen and
  gallows frame.

**Not yet done against the directive:**
- No real survival walk by a person.
- Tested on one seed only.
- No multiplayer or performance check.
- No named NPCs: the Warden and the Devil guards.
