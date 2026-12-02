# Hell: canon audit (2026-12-02)

Research for the Hell master spec (`HELL_MASTER_SPEC.md`). Every finding is labelled:
- **[CANON]**: stated on the Dorohedoro wiki, which summarises the manga.
- **[RECON]**: canon-inspired reconstruction; canon gives the idea, we decide the details.
- **[AU]**: an alternate-universe addition.
- **[GAME]**: an original gameplay expansion.
- **[UNVERIFIED]**: needs checking against the manga itself.

The wiki is a fan source that summarises the manga. Nothing was checked against the volumes themselves, so treat specific
numbers and chapter references as **[UNVERIFIED]** until someone looks them up.

Sources (read 2026-12-02 in the built-in browser; the wiki refuses automated fetches):
- Wiki pages: [Hell](https://dorohedoro.fandom.com/wiki/Hell), [Devils](https://dorohedoro.fandom.com/wiki/Devils),
  [Chidaruma](https://dorohedoro.fandom.com/wiki/Chidaruma), [Store](https://dorohedoro.fandom.com/wiki/Store),
  [Hell's Prison](https://dorohedoro.fandom.com/wiki/Hell's_Prison),
  [Devil Exam](https://dorohedoro.fandom.com/wiki/Devil_Exam),
  [Black House](https://dorohedoro.fandom.com/wiki/Black_House),
  [Devil Church](https://dorohedoro.fandom.com/wiki/Devil_Church),
  [Beelzebub](https://dorohedoro.fandom.com/wiki/Beelzebub), [GuraGura](https://dorohedoro.fandom.com/wiki/GuraGura),
  [Haru](https://dorohedoro.fandom.com/wiki/Haru), [Duston](https://dorohedoro.fandom.com/wiki/Duston) and
  [Moroku](https://dorohedoro.fandom.com/wiki/Moroku).
- Elsewhere: [Wikipedia: Dorohedoro](https://en.wikipedia.org/wiki/Dorohedoro).
- Anime reviews from both seasons describe nothing of Hell's look, so the manga is the visual reference.

## Hell itself
- **[CANON]** One of three dimensions. It is the home of the Devils and the final resting place of dead sorcerers.
  Chidaruma created it at the dawn of time.
- **[CANON]** "A barren wasteland" with "horn-like mountains" and "a constant rain of dead sorcerers". The dead are
  ant-sized, and Devils loom over them as giants, tormenting and supervising them so they can't form groups.
- **[CANON]** The illustration shows tall, ringed, drill- or horn-shaped spires, lumpy cratered ground, swirling clouds
  and a slanting downpour of specks.
- **[CANON]** Chidaruma's gold coins carry symbols of the Hole, the Magic User World and Hell. Hell's coin shows three
  horn-like mountains.
- **[CANON]** En was dumped in Hell as a child and survived by turning dead sorcerers into mushrooms to eat.
- **[CANON]** The Devils throw parties in Hell. The End of the Year party is attended by GuraGura, Haru, Duston and
  Moroku.
- **[RECON]** Colours: the manga is black and white. We use the anime's grimy palette: ash, bone, rust and dried blood
  under a charcoal sky.

## Devils
- **[CANON]** Devils are sorcerers who passed the Devil Exam and gave up mortal life for power and freedom. Chidaruma made
  the first ones. They dominate Hell, maintain its world and infrastructure, torment the dead, and train exam
  candidates.
- **[CANON]** They are invulnerable and enormously strong. The named Devils are about 2.5 m tall and 300 to 550 kg
  (Chidaruma 260 cm and 545 kg; Duston 260 cm; GuraGura 255 cm; Moroku 250 cm; Haru 240 cm in Devil form).
- **[CANON]** Their temperament: playful, cruel and absurd. They prank each other, torment sorcerers "for no reason",
  grant wishes only to the mean or stupid, eat salty, greasy food, and dance "just for the hell of it".
- **[CANON]** Hierarchy: Chidaruma rules, and Devils who fall from his grace are handed to Store to be butchered.
- **[GAME]** In the mod, Devils are rare, named or semi-named, socially placed NPCs, never spawning trash mobs. They
  are hostile only when provoked or when the player's standing with Hell is very low.

## Named Devils (for appearance and role)
- **[CANON] Chidaruma:** the Devil Lord, ruler of Hell and the Magic User Realm. Skull head with large eye sockets,
  curly horns, a long tongue and sharp teeth, a heavily muscled build, big arms, large wings and red eyes. Lately a
  blue hoodie and spiked, chained arm guards, no trousers, hooves. He's bored, sleepy and prank-loving, and also
  merciless, brutal and a perfectionist. His height and look have changed over the centuries.
  - **[GAME]** An event-level presence, never a casual boss.
- **[CANON] Store:** neither Devil nor sorcerer, about 3.3 m tall and 1 tonne. A black, bird-like monster with a halo,
  huge feet and no arms, with wing-like growths on its back where rare knives grow every 10,000 years. It only shouts
  "NANANANA".
  - It runs "the Store", a butchery near the gates of Hell, and butchers disgraced Devils with its Kitchen Knife. The
    parts are sold to Devils, who feed them to exam candidates.
  - Only Devils can see it; trainees see a shadow. The Devils fear it.
- **[CANON] Duston:** cone-shaped hood, a smoke mask over the mouth, and a pope-like robe stained with blood and dirt,
  with jewels and a stole of upside-down crosses. Friendly and patient but reckless, he ends sentences with "Nyaa". He
  was Noi's exam tutor.
- **[CANON] Haru:** in Devil form an antlered figure in winter jackets, hood up, a scarf, and glowing eyes in the dark
  of the hood, with a skull-like face. Wife of Kasukabe. Sings in a band with Devils and Chidaruma.
- **[CANON] GuraGura:** a diseased, bloodstained dog head (jackal crossed with Doberman) with white eyes, a white
  T-shirt, an open black vest, baggy trousers and sneakers. Gravity magic. Spent years as Shin's dog.
- **[CANON] Moroku:** luchador mask, fedora, scarf, long trench coat and small straight horns. Never speaks. Torments
  the dead by chewing them up and spitting them out.
- **[CANON] Beelzebub:** makes special masks for sorcerers. Stitched luchador mask with horns and a long tongue, denim
  sleeves, a black shirt, knee-length pinstriped trousers, hairy hooved legs and a tail. Quiet, master of any art.
- **[GAME]** All six are in the mod as `CastEntity` characters, living in the Devils' Hall [RECON]. Their masks follow
  the notes above. Moroku's, Beelzebub's and Duston's are also wearable items, from the Hall's party chests.
- **[UNVERIFIED]** Asu (named in the spec) was not researched this pass. The wiki mentions him losing his Devilhood to
  Chidaruma.

## Places
- **[CANON] The Store:** a butchery near the gates of Hell (see Store above).
- **[CANON] Hell's Prison:** "a gigantic steel fortress" with "constant vapor coming from Hell" that makes breathing
  hard. It is "located near Hell itself" (the wiki files it under the Magic User World). Sorcerers condemned for
  offending Devils go there, and few return. In canon one was jailed for selling Devil-shaped sweets. Shown in chapter
  34 **[UNVERIFIED]**.
- **[CANON] The Black House:** a sentient living creature serving the Devils. Enormous inside, it can warp reality,
  holds a pocket dimension with many rooms, and can move or teleport the people in it. Only Devils talk to it, through
  its core. It is polite and serves guests tea. Devils use it for Blue Night partnership contracts.
- **[CANON] Devil Church:** in canon, a building inside En's mansion in the Sorcerers' World: a patched-up, eclectic,
  mostly black building with a steel front covered in inverted crosses.
  - **[CANON]** Exam trainees carry giant bats up and down Devil Churches and feed them the fruit of trees at the top,
    which implies Devil Churches are tall and that there are many.
  - **[RECON]** The mod puts the tall Devil Churches in Hell.
- **[CANON] Devil Exam:** an arduous training process under a Devil tutor, in groups of about ten, most of whom fail
  or die. Trainees wear heavy Devil Training Armour almost constantly, keep giant, violent bats, and eat Devil meat to
  speed the change. Graduates get a certificate. Using magic during training disqualifies (Noi).

## Mapping the spec's biome proposals
| Biome (spec name) | Basis |
|---|---|
| Devil Wastes | **[CANON]** barren wasteland, horns, rain of the dead |
| Iron Prison Fields | **[RECON]** from Hell's Prison |
| Butcher District | **[RECON]** from the Store |
| Church Grounds | **[RECON]** from Devil Churches and the bat-keeping |
| Chidaruma's Domain | **[AU]** |
| Black House Influence Zone | **[RECON]** from the Black House's warping |
| Exam Grounds | **[RECON]** from the Devil Exam |
| Forgotten Devil Quarter | **[AU]** |

All names are design proposals, not canon.

## The existing source (audit, 2026-12-02)
- **Dimension:** `dorohedoro:hell`, from the dimension JSON, `worldgen/noise_settings/hell.json` and
  `worldgen/HellBiomeSource.java`.
- **Biomes** (`datagen/RealmBiomeData.java`): hell_wastes, hell_horns, hell_soul_flats and hell_caverns. They have only
  Hell ores and lava springs, white-ash particles, dark skies, no spawns, no surface features and no structures.
- **Access:** the Hell Gate Door (`portal/RealmDoorBlock`, a Nether-style door) and the older Devil Gate frame
  (`PortalKind.DEVIL`, built from Etched Gate Stone and the Infernal Door Core).
- **Blocks:** `hell_rock` and Hell ores.
- **Tests:** the realms client check confirms the biomes, the ores and that Hell Rock mines and drops.
