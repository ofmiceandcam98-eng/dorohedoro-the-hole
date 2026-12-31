# Canon magic and smoke: what the mod has

Written 2026-12-19. This is the audit for the "every canon smoke and magic" request. It has one row for each canon magic
type and each canon smoke mechanic, and says what the mod had **before this work** and what is planned. Rows change to
"present", with evidence, as each piece lands.

## Sources

The Dorohedoro fandom wiki, read on 2026-12-18 in a real browser (the site refuses automated fetches):
- Types of Magic: the full list, in order of first appearance;
- Magic and Magic Users: biology, smoke, masks, partners, rain;
- Devils: the chapter 153 cover list of every living Devil, their old names and powers;
- Devil Tumor, Masks, Black Powder, Magic User Door, Devil Exam, Magic Broom and Curse;
- the character pages of Chota, Asu/Kawajiri, Natsuki, Shou, Baku, Yaku, Fuu, Yakumo, Fukuyama, the Acupuncturist,
  Haru, Turkey, Kikurage, Risu, Nikaido, Fujita, Ebisu, En, Shin, Noi, Kai, Kaiman, Maitake, Tetsujo and Chaker;
- the List of Unnamed Characters, and chapters 18, 30, 66 and 78.

The manga outranks the wiki. Where the wiki only gives a name, the effect is ours and is tagged as such.

The tags are the ones `CAST_COMBAT_AND_MAGIC.md` uses:
- **[CANON]**: in the manga or the anime, as the wiki reports it;
- **[RECON]**: a reconstruction in the spirit of the canon;
- **[INTERPRETATION]**: the canon gives a name or nothing, so the effect is our reading.

Status before this work:
- **player**: a player can use it, through the smoke engine (`SmokeSkill`, the Smoke Ledger, loadouts);
- **cast**: only a cast character uses it (`entity/CastMagic.java`);
- **item**: it exists only as an item;
- **partial**: some of it is there;
- **missing**: nothing.

## 1. Sorcerers' magic

Every named type on the wiki's Types of Magic page. Entries with no known type are left out; they are listed at the end.

| # | Magic | Who has it | Canon, as the sources tell it | In the mod before this work | Plan |
|---|---|---|---|---|---|
| S1 | Destruction | Fujita; En's demolition crew | [CANON] Fujita's "bullet" smoke: concentrated shots, barely concussive at his low output; on Black Powder strong enough to wreck a target, and his arm with it | **player** (Destruction, 8 techniques); **cast** (Fujita's weak shots) | Black Powder (C9) amplifies it |
| S2 | Curse | Risu; the Devil Kurou | [CANON] Risu makes no smoke at all: his curse wakes only when he is killed, becomes "Curse" and hunts his killer, sensing killing intent. Only a Devil's song destroys it | **player** (Curse, 8 techniques), but as repeatable debuffs [INTERPRETATION]. The death curse is **missing** | Add the death curse to the Curse family |
| S3 | Time | Nikaido; the Devil Meishii | [CANON] the rarest magic: a smoke box with a five-shot cylinder; each shot sends her (and whoever she holds) back in time | **player** (Time: speed, slow fields, shelter) [INTERPRETATION]. Travel back in time is **missing** | Add a personal rewind (place and health only; the world is never rolled back, as `MAGIC_SYSTEM_DIRECTIVE.md` requires) |
| S4 | Mushroom | En | [CANON] smoke from mouth or fingers turns what it touches into mushrooms, whole or a body part at a time; he goes berserk when touched; the Death Mushroom swallowed a city | **player** (Mushroom, 8 techniques, real mushroom growth); **cast** (En; what his smoke kills becomes mushrooms) | Player spore casts mark the target, so what they kill becomes mushrooms too |
| S5 | Bug | the "bug boy" sorcerer (chapter 1) | [CANON] turned people into insect hybrids; Nikaido was partly changed before Caiman killed him | **missing** | New family |
| S6 | Reptile transformation | Ebisu | [CANON] a common transformation type, made rare and strong by Black Powder from childhood; she sold her smoke | **player** (Reptile, 8 techniques, real morph); **cast** (Ebisu) | none |
| S7 | Dismemberment (slicing) | Shin | [CANON] slices anything; the living stay alive while cut; his smoke stops bullets | **player** (Dismemberment, real limb loss and reattachment); **cast** (Shin) | none |
| S8 | Healing | Noi; Shaitan (uncertain) | [CANON] one of the rarest types; heals others with smoke from her mouth and herself without trying | **player** (Healing, 8 techniques); **cast** (Noi) | none |
| S9 | Metamorphosis | the Aitake and Maitake impostors | [CANON] become anybody or anything | **missing** | New family, with the Devil Naraku's Shapeshifting (D11) |
| S10 | Face transformation | the Acupuncturist | [CANON] claims to change faces; never shown, since Caiman is immune | **missing** | New family [INTERPRETATION] |
| S11 | Puppet / cooking (living dolls) | Turkey | [CANON] cooks a living doll of a person, which finds them; a doll of a missing tumor led the family to it | **cast** (Turkey's tracking dolls) | New player family, on the existing doll |
| S12 | Muscle augmentation | Red Brake's partner | [CANON] name only | **missing** | New Strength family, with Augmentation, Strengthening and Superhuman Strength (D2, D4, D6) |
| S13 | Power control | a woman who held Kikurage captive | [CANON] name only | **missing** | New family [INTERPRETATION]: control over others' smoke output |
| S14 | Dissolving | a man who held Kikurage captive | [CANON] name only | **missing** | New family [INTERPRETATION] |
| S15 | Revival (resurrection) | Kikurage | [CANON] white smoke, the only white smoke; raises the dead if enough body is left (a sorcerer's tumor must be whole); heals nothing; she revives cockroaches to play with them | **cast** (Kikurage raises the family's dead) | New player family, white smoke |
| S16 | Revitalization (aging, age-reverting) | Haru, later a Devil | [CANON] ages and un-ages | **cast** (Haru) | New player family, with the Devil Nagaiki's Life (D26) |
| S17 | Carpet | a taxi sorcerer | [CANON] flying carpets carry passengers (the family flew one to the Department Store) | **missing** | New family |
| S18 | Teleportation, with clairvoyance | Kawajiri / Asu | [CANON] teleports anywhere, carrying whoever holds on; also clairvoyant | **missing** (only doors) | New family, with the Devil Enbun's Clairvoyance (D21) |
| S19 | Dispelling | Chota | [CANON] cancels any sorcerer's magic, whatever its strength, through a long ritual with rare ingredients. It is the only way to undo magic short of its caster dying | **missing** | New family, with ritual ingredients |
| S20 | Surgery time | Doctor Omori | [CANON] name only | **missing** | New family [INTERPRETATION]: time held still for surgery, which works with the existing limb reattachment |
| S21 | Meat pie transformation | Fukuyama | [CANON] anything his smoke touches becomes a meat pie of about its size; as strong as En's, with little stamina | **missing** | New family |
| S22 | Invisibility (really dematerialization) | Shou | [CANON] makes people and things invisible, and memories too; his true magic makes things intangible, so they fall through solid matter | **partial**: the Reptile family's Chameleon Hunt gives invisibility | New family |
| S23 | Explosive | Baku; the Devil Toga (Explosion) | [CANON] fist-sized smoke shots that burst on contact or after a moment | **missing** (Destruction's blasts are pressure, not charges) | New family |
| S24 | Tranquilizer | Yaku | [CANON] "might be" his type, says the wiki; he drugged Shin | **missing** | New family [RECON] |
| S25 | Giant growth | an unnamed sorcerer | [CANON] name only | **missing** | In the Enlargement family |
| S26 | Protection (barrier) | Natsuki; the Devil Gari | [CANON] a rubbery gray suit that wraps her and shrugs off lethal blows | **player** (Protection: buffs and condensed-smoke walls) | none |
| S27 | Gyoza wand | Caiman, in the finale | [CANON] the elite's combined magic makes Caiman a sorcerer for one battle | not in the mod | **Not built**: it belongs to Caiman alone, who is not in the mod, and lasts one battle |
| S28 | Erasal | Risu's teacher | [CANON] name only | **missing** | New Erasure family, with the Devil Shirai's Elimination (D24) |
| S29 | Elongation | an unnamed sorcerer | [CANON] name only | **missing** | New family [INTERPRETATION]: reach |
| S30 | Flight | Yakumo; the Devil Rakka | [CANON] Yakumo flew as a baby, the first time she was frightened | **missing** | New family |
| S31 | Rot | Fuu | [CANON] makes things rot away; Fujita's arm rotted in a "handshake" with him | **missing** | New family |
| S32 | Broken clone | the "squeeze head" sorcerers | [CANON] name only | **missing** | New family [INTERPRETATION]: decoys |
| S33 | Heavy ball | Shaitan's bodyguards | [CANON] name only | **missing** | New family [INTERPRETATION] |
| S34 | Shrink | a spoiled sorcerer | [CANON] name only | **missing** | In the Reduction family (D3) |
| S35 | Gender bending | an unnamed sorcerer; a "smoke shower" disguised Kawajiri and Nikaido (chapter 78) | [CANON] | **missing** | **Not built**: a player's body is their own skin, which the mod does not own, and Minecraft has no second body to change into |
| S36 | Inside-out | one of En's henchmen; Chaker, a Hole man, is a victim | [CANON] organs worn outside, like a coat | **missing** | New family |
| S37 | Enlargement | En's building crew; the Devil Mayonaka | [CANON] the crew make buildings bigger | **missing** | New family, with Giant growth (S25) |

## 2. Devils' magic

The chapter 153 cover lists every living Devil, their old names and their powers. Devils were all sorcerers once, so each
power was a sorcerer's type first. The mod's Devils are Chidaruma, Haru, Duston, Moroku, GuraGura, Beelzebub, Jonson and
Hell's lesser Devils. The others are not in the mod, and adding them would mean new characters, so their powers come
in as player families.

| # | Devil (old name) | Power | In the mod before this work | Plan |
|---|---|---|---|---|
| D0 | Chidaruma | [CANON] the only born Devil; made the sorcerers and their world; near-omnipotent | **cast**: flicks whoever bothers him | none: his power is not for players, as `DOROHEDORO_SPECIES_MAGIC_DEVILHOOD_PASS19_1.md` says |
| D1 | Beelzebub | [CANON] "master of any art", the best mask maker (Shin's and Noi's masks); his own magic is never named | **cast**: a mask of smoke over the eyes [INTERPRETATION] | Devil-made masks strengthen a player's magic (C7) |
| D2 | Cheap (Yasumura) | Augmentation | **missing** | Strength family |
| D3 | Yamamori (Moriyama) | Reduction | **missing** | New Reduction family, with Shrink (S34) |
| D4 | Top (Saijou) | Strengthening | **missing** | Strength family |
| D5 | Rakka (Ochiai) | Flight | **missing** | Flight family |
| D6 | Car (Kurumada) | Superhuman strength | **missing** | Strength family |
| D7 | GuraGura (Shin) | Gravity | **cast** (lifts and slams) | New player family |
| D8 | Beach (Hama) | Liquid manipulation | **missing** | New Liquid family, with Evaporation (D19) |
| D9 | Duston (Suteyama) | Transformation | **cast** (turns creatures into critters) | New player family |
| D10 | Gagamimi (Kagami) | Telepathy | **missing** | New family |
| D11 | Naraku (Tani) | Shapeshifting | **missing** | Metamorphosis family |
| D12 | Makipachi (Hachimaki) | Exorcism | **missing** | New family |
| D13 | Moroku (Morokuma) | Speed of light | **cast** (appears behind his target) | New player family |
| D14 | Rojou (Noji) | Precognition | **missing** | New family |
| D15 | Kurou (Kuro) | Curse | as S2 | as S2 |
| D16 | Swamp (Numa) | Restoration | **missing** | New family; it never makes ore or diamonds from nothing, as the directive requires |
| D17 | Gari (Hosoda) | Barrier | as S26 | as S26 |
| D18 | Hakamori (Morita) | Magic absorption | **missing** | New Absorption family, with Life absorption (D19b) |
| D19b | Gaki (Kaki) | Life absorption | **missing** | Absorption family |
| D19 | Tarara (Tatara) | Evaporation | **missing** | Liquid family |
| D20 | Meishii (Handa) | Time | as S3 | as S3 |
| D21 | Enbun (Enden) | Clairvoyance | **missing** | Teleportation family (Asu has both) |
| D22 | Toga (Togawa) | Explosion | **missing** | Explosive family (S23) |
| D23 | Fang (Kiba) | Sabotage | **missing** | New family [INTERPRETATION] |
| D24 | Shirai | Elimination | **missing** | Erasure family (S28) |
| D25 | Otoire (Mitarashi) | Beauty | **missing** | New family [INTERPRETATION] |
| D26 | Nagaiki (Ikinaga) | Life | **missing** | Revitalization family (S16) |
| D27 | Haru | Aging / rejuvenation | **cast** | Revitalization family |
| D28 | Asu (Kawajiri), demoted | Teleportation, clairvoyance | as S18 | as S18 |
| D29 | Rumormonger Alice | dead; no power given | not in the mod | nothing to build |
| D30 | "A Devil can use any magic" | [CANON, the Magic page] | **cast**: Hell's lesser Devils shoot destruction smoke [INTERPRETATION] | Belongs to the fight session; suggested to it, not done here |

## 3. Canon smoke mechanics and smoke goods

| # | Mechanic | Canon | In the mod before this work | Plan |
|---|---|---|---|---|
| C1 | One innate type, from birth | [CANON] a sorcerer can't use another type directly | **player**: one family, by quiz or Fate | New families join Fate, weighted by canon rarity |
| C2 | Smoke veins end at the fingertips, or the mouth | [CANON] En and Noi breathe theirs | **cast** and **player** (casts leave the hand) | none |
| C3 | Volume of smoke, separate from type | [CANON] Fujita makes almost none; En can swallow a city | **player** (capacity and rank grow apart from type) | none |
| C4 | Smoke is black; Kikurage's alone is white | [CANON] | **player** and **cast** | Revival casts in white |
| C5 | Stored in jars and spray cans, and sold | [CANON] Ebisu was a smoke dealer; Fujita used a heal spray; Kasukabe's spray opened a door | **item**: eight smoke flasks; the four-charge smoke canister on the crafting branch | Flasks for every new family |
| C6 | Hole rain harms sorcerers; half-sorcerers less | [CANON] | **player** (`ToxinExposure`) | none |
| C7 | Masks strengthen magic: home-made do nothing, store-bought a little, Devil-made most | [CANON] | **missing** (the cast's masks are wearable, but do nothing for magic) | Worn masks change smoke cost and power, by item tag |
| C8 | Doors made of smoke | [CANON] | **player** (Smoke Doors) and the built doors | Belongs to the doors session |
| C9 | Black Powder | [CANON] drawn from Devil Tumors by the Cross-Eyes' Boss; strengthens smoke, lets the smokeless cast, is addictive, and wrecks the user (Fujita's arm); coal dust is sold as fakes | **missing** | New: Black Powder and fake powder |
| C10 | Smoke residue | [CANON] spent smoke leaves dust; in victims it sets into small black stones that keep the body from rotting | **item**: smoke residue (from filters) | Creatures killed by magic sometimes leave smoke residue |
| C11 | Devil Tumor | [CANON] in every sorcerer's brain; their soul; revival needs it whole; the source of Black Powder | **missing** | Named in Black Powder's lore. No tumor item: harvesting players' brains is not a mechanic to build |
| C12 | A device that tells a person's magic type | [CANON] Risu learned his type from one | **missing** | New: a smoke assay item |
| C13 | Weak point: damaged smoke veins stop the smoke | [CANON] Kai's knives aim at the ducts | **missing** | Stated as not built: it belongs to the Cross-Eyes' fighting, which is the fight session's |
| C14 | Partners and the Blue Night | [CANON] two sorcerers swap contracts every four years at En's festival; a forced contract changes the other's mind | **missing** | **Not built**: it needs the Blue Night festival and a Devil to open hearts; a mind-changing contract between players is not something to build |
| C15 | Devils and the Devil Exam | [CANON] armor, giant bats, a year without smoke | **player** (sorcerers of rank 20: armor, bats, Devil meat, ten in-game days without magic, then a Devil form) | **Built** (`docs/DEVIL_EXAM.md`); ten days instead of the year is the owner's decision |
| C16 | Remedies for magic's harm | [AU, the crafting seed's smoke suppressant] | **missing** | New: smoke suppressant |
| C17 | Smoke-powered machines (Magic Brooms) | [CANON] junk or motorbike-like brooms that fly on smoke | **missing** | Stated as not built: needs a vehicle model, which is new art |
| C18 | Curse is undone only by a Devil's song | [CANON] | **missing** | Part of S2 |
| C19 | A magic-suppressing cage | [CANON] Baku held Noi in one | **missing** | Covered by Power Control (S13) |
| C20 | Smoke detector | [AU, crafting branch] | on the crafting branch | none |

## Not magic types

The wiki's list also names people whose magic is unknown: Caiman (immune to magic), Matsumura, Tanabe, Aikawa, Kai,
Tanba, Kirion, Shimizu, Tenjin, Tetsujo, Dokuga (poison, speculated), Saji, Ton, Ushishimada, Kento, Hiratsuka,
Maki, the Landlady, Shinta, Mizuno and Yasaka. There is nothing to build for them.

## How new families are built

Each new family goes through the existing engine:
- one innate type per sorcerer, with techniques learned by rank and practice;
- three loadout slots;
- smoke cost, cooldowns, mastery and focus;
- the same black smoke visuals: launch, trail, contact, then the family's own material at the target;
- its own smoke flask.

New families start with three techniques (ranks 1, 3 and 6), as the first 24 did. Each has at least one use outside
combat. Technique icons and flask sprites wear existing art until the owner approves new art.

## 4. What landed

Built on `claude/swarm-canon-magic-3e27d2`. Each new family is a `MagicType` a sorcerer can be born with (Fate weights 1
or 2, against 3 to 12 for the first eight), learned and cast through the same engine, Smoke Ledger and loadouts. A new
family borrows one of the first eight (its "kin") for its smoke meshes, sounds, cast pattern and, for now, its icons, and
adds its own particle material at the target (`magic/canon/CanonVisuals`).

**Evidence.** `./gradlew runQaClient -Pqa_mode=canonmagic` (`client/qa/CanonMagicClientQa`) makes the player a sorcerer of
each type in turn, equips the technique and casts it through `SmokeEngine.cast`, as the cast key does, at a target set up
for it, then checks the effect. The log line for row X is `CLIENTQA PASS canon_<technique>`. Screenshots are in
`docs/evidence/magic/`. Server QA: `bash tools/qa-world.sh`.

| Row | Status now | Techniques (rank 1, 3, 6) | Evidence |
|---|---|---|---|
