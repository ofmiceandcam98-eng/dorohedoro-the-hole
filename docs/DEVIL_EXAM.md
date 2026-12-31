# The Devil Exam

How a high-rank sorcerer becomes a Devil, and how a Devil stops being one. Code: `com.dorohedoro.hole.devil` (rules),
`client.devil` (what players see), `worldgen/hell/HellExamGrounds.java` (the place).

## In short

| Part | What the player does | About how long |
|---|---|---|
| Entry | Meets the requirements, then sneaks and right-clicks Duston in the Devils' Hall | |
| 1. The suit | Wears all four pieces of Devil Training Armor for two in-game days of play and covers 2,000 blocks on foot in it | 40 minutes |
| 2. The bats | Five times: feeds a giant bat, carries it up the Devil Church, feeds it at the top, carries it down again | 30 to 45 minutes |
| 3. The meat | Eats five portions of Devil Meat, two minutes apart | 10 minutes |
| 4. The ten days | Ten in-game days (3 h 20 min of play) without magic. Horns and a tail grow in | 3 h 20 min |
| The end | Collects the certificate from Duston and takes the devil form | |

- **Talking and agreeing are separate.** A right-click on Duston explains the current part, says how far along it is and
  gives the way to the nearest grounds or Store. Only a sneaking right-click starts or accepts anything.
- `/devilexam` tells any player where they stand.

## Entry

All of these, checked when the player agrees:

| Requirement | Number | Already tracked by |
|---|---|---|
| A sorcerer, not a human | | the character profile |
| Smoke rank | 20 | `SmokeState.level` |
| Mastery in any one technique | 500 of 1,000 | `SmokeState` mastery |
| Has opened a Smoke Door of their own | | the hidden advancement |
| Has seen Hell's horns and come back from Hell alive | | two realm advancements |
| Creatures killed | 200 | vanilla's mob kills statistic |

Humans hear why not from Duston and can never enter.

## The four parts

**1. The suit.** Duston lends it once. Each piece slows its wearer by 6% and their swing by 5%, and every block covered on
foot costs food: 0.06 exhaustion for the whole suit, against 0.1 for vanilla's sprint. The time counts only with all four
pieces on. The suit may come off for two minutes; after that the time already worn slips away as fast as it was earned. A
lost piece is made at a smithing table: a Devil Sigil, the iron piece and a netherite scrap.

**2. The bats.** Four hang from low beams in the roost, and a hungry one attacks. A Church Fruit keeps one quiet for three
minutes. An empty hand lifts a calm bat onto the back of a player in the whole suit. It slows them by a further 15%. When it
gets hungry it bites every three seconds and tears loose after twenty. At the terrace it is fed again, and then carried
down. A bat that has made the climb sleeps for five minutes. Sneaking for a moment lets a bat go. The roost and the
fruit stalks fill up again by themselves, so one group cannot empty them for the next.

**3. The meat.** It is in the Store's chests, and can be cut with an empty hand from the hooks and slabs (two portions a
Store each attempt). The display stays up. The character Store is not in the mod.

**4. The ten days.** 240,000 ticks, counted by the server.

| Event | What happens to the ten days |
|---|---|
| Beds, `/time set`, a frozen game | Nothing. Only the player's own ticks count |
| Logging out, a server restart | Stops, and goes on where it was |
| Death, a change of dimension | Nothing is lost |
| Five minutes without looking around, clicking or typing | Stops until the player moves |
| A technique, or a Smoke Door | The exam is failed |
| A smoke flask | Blocked with a message, not a failure: a flask in the hand is too easy to use by mistake |
| Practice in the Smoke Ledger | Allowed. It is study, and makes no smoke |

Horns and tail grow one step every two days, and every player nearby sees them.

**Failing.** The message names the day. The horns crumble and the tail drops off. After one in-game day of play Duston takes the
player back at the meat; the suit and the bats stay done.

## The devil form

| Gives | In Hell and the Sorcerers' World | In the Hole |
|---|---|---|
| Health | +10 (five hearts) | +4 |
| Attack | +3 | +1 |
| Knockback resistance | half | half |
| Safe fall | 3 blocks further | the same |
| Fire and lava | half damage | the same |
| Giant bats | leave Devils alone | |

It costs:

- a body a tenth larger, so easier to hit;
- 1.5 points of food a minute just for being a Devil;
- 2.5 extra damage per level of Smite, as the undead take;
- no protection from death, and no new magic: a Devil keeps their own.

The certificate puts the form on and off (ten seconds between uses). With it off, the player looks and fights like any
sorcerer. Duston replaces a lost certificate.

**Losing it.** Chidaruma takes it back for good in two ways:

- the player asks: a sneaking right-click on him, and another within ten seconds;
- the player lands a third blow on him. The first two get a warning, and he forgets one blow a day.

Then it is the whole exam again, after three in-game days of play.

## Canon and invention

| [CANON] | [GAME], decided for the mod |
|---|---|
| Devils are sorcerers who passed the exam; a Devil tutors them; Duston was Noi's tutor | Humans are refused in so many words |
| Heavy training armor, worn almost constantly | Two days, 2,000 blocks, the lending and the smithing recipe |
| Giant, violent bats, fed fruit from the trees at the top of Devil Churches and carried up and down | Five climbs, the calm and sleep times, the look of the bat and the fruit |
| Devil meat speeds the change; it comes from the Store | Five portions, the wait between them |
| Using magic during training disqualifies, as it did Noi | Ten days instead of canon's year without smoke (the owner's decision); horns and tail growing in five steps |
| Graduates get a certificate | It switches the form on and off |
| Devils are invulnerable and enormously strong | They are neither here: it would not be fair on a server |
| Chidaruma made the first Devils and can take devilhood away [the second part UNVERIFIED: one wiki mention, of Asu] | The two ways it happens |
| Groups of about ten; most fail or die | The dormitory with ten beds, the ten desks, the graves without names |

The exam grounds are [RECON]: the manga shows no plan. The church there follows its canon description: patched, mostly
black, a steel wall in front with inverted crosses, tall, trees at the top.

## The place

`hell_exam` generates in the wastes, horns and soul flats, about every 44 chunks, in new chunks only. It yields to every older
Hell landmark, so nothing that already generated moves. It is 56 blocks square: a yard with a track and weights, a notice
board with the rules, a dormitory, graves, the roost, and a Devil Church with a 40-block climb to the terrace.

Its floor is level with the ground in front of the gate, and it stands only where that ground can be walked. Vanilla's terrain
blending (`beard_box`) shapes the land round the walls to meet it. Hell's other landmarks do not blend, and are unchanged.

## Numbers to tune

All in `devil/DevilRules.java`.

| Number | Now | Change it if |
|---|---|---|
| `ENTRY_RANK`, `ENTRY_MASTERY`, `ENTRY_KILLS` | 20, 500, 200 | the exam opens too early or too late |
| `ARMOR_TICKS`, `MARCH_BLOCKS` | 48,000, 2,000 | the suit drags, or is over before it is felt |
| `ARMOR_SLOW`, `ARMOR_SWING`, `ARMOR_TIRE` | −0.06, −0.05, 0.015 a piece | the suit is too light or unbearable |
| `BAT_ROUNDS`, `BAT_CALM`, `BAT_SLEEP` | 5, 3,600, 6,000 | the climbs repeat too often, or one fruit lasts a whole climb |
| `MEAT_PORTIONS`, `CUTS_PER_STORE` | 5, 2 | one Store is always enough, or never |
| `CLEAN_TICKS` | 240,000 | the owner changes the ten days |
| `RETRY_WAIT`, `STRIPPED_WAIT` | 24,000, 72,000 | failing stings too little or too much |
| `HEALTH`, `ATTACK` and their Hole versions | 10 and 3; 4 and 1 | Devils win too many fights between players |
| `HUNGER_A_SECOND`, `SMITE_PER_LEVEL` | 0.1, 2.5 | the drawbacks are not noticed |

## Commands

| Command | Who | What |
|---|---|---|
| `/devilexam` | anyone | where you stand |
| `/devilexam stage <player> <stage>` | operators | `none`, `armor`, `bats`, `meat`, `oath`, `clean`, `passed`, `devil`, `failed` |
| `/devilexam days <player> <0-10>` | operators | sets the days behind them |

## Saved data and hooks

- One player attachment, `dorohedoro:devil_record`. A player from an older save has none and reads as "never sat it". A
  damaged field falls back to its default by itself.
- One call each in shared code: `SmokeEngine.cast`, `SmokeDoors`, `CastEntity.mobInteract`, `Dorohedoro` (two).
- `Painter.Sink` has a new default method, `bat`, which hangs a bat from a beam.
- Hidden advancements, for quests: `dorohedoro:devil/` + `exam_begun`, `armor_done`, `bats_done`, `meat_done`, `ten_days`
  (the ten days have started), `ten_days_done`, `passed` (the certificate), `failed`, `stripped`.

## Art

- **In the mod:** the giant bat and the church fruit block (Hell's own art, approved in advance).
- **Waiting for the owner's yes:** the suit's four icons and its worn look, the certificate, the Church Fruit and Devil Meat
  icons, and the horns and tail. Until then the game shows vanilla's netherite armor, paper, chorus fruit, raw rabbit and goat
  horn. `py tools/art/author_devil_exam.py <vanilla textures> <out> --proposals <folder> --sheet <file>` draws them all and
  a preview sheet.
- **Once approved:** copy the PNGs into `assets/dorohedoro/textures`; in `ModModels`, turn the `standIn` lines into
  `basicItem` and run `runData`; point the armor material in `DevilContent` at `devil_training_armor`; point
  `DevilLookLayer.STAND_IN` at `textures/entity/devil_look.png`.

## The origin screen

The line "Devilhood is an earned path." is still true but gives no lead. Suggested text for whoever owns
`CharacterCreationScreen`:

> DEVIL (locked). Nobody starts as one. A sorcerer of rank 20 can sit the Devil Exam with Duston, in Hell.

## Ideas for quests

The quest book must not gate anything; these only point the way and reward.

1. **A Word with Duston:** find the Devils' Hall and ask about the exam. One checkbox for each entry requirement.
2. **The Weight of It:** `armor_done`. Reward: food for the road.
3. **Bat Duty:** pick a Church Fruit, then `bats_done`.
4. **Don't Ask Who:** find the Store, then `meat_done`.
5. **Ten Quiet Days:** `ten_days`, then `ten_days_done`. Text: what counts, what fails it, and that beds do not help.
6. **Certified:** `passed`.
7. **Noi's Mistake:** a hidden quest on `failed`, with a kind word and the way back.
8. **What Chidaruma Gives:** a hidden quest on `stripped`.

## Tests

- `bash tools/heavy.sh bash tools/exam-qa.sh <seed>`: the whole exam on a real dedicated server with simulated players, then
  the same world after a restart (`devil/DevilExamQa.java`).
- `./gradlew runQaClient -Pqa_mode=exam`: photographs of the grounds, the bat, the suit and each step of the horns.
- `./gradlew runQaClient -Pqa_mode=walk -Pqa_walk=giant_bat`: the bat's flight.

Results, 2026-12-30: exam test on seed 8675309, 112 of 112 and 3 of 3 after the restart (and 110 of 110 and 3 of 3 on seed
12345, before the grounds were leveled to their gate). The world check on 12345 and 8675309 shows only the two known
failures (`no_ore_in_city`, `no_replaceable_rock_in_city`). Bat flight: nothing flagged. The photographs were checked by eye;
**still owed:** new ones of the gate, the signs and the blended land, which were changed because of the first set.
