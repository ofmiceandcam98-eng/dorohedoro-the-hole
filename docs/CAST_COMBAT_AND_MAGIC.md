# How the cast fight, and the magic each one uses

Written 2026-12-05 for BETA 0.8. The code is in `entity/fight/` (the fight system), `entity/CastMagic.java` (each character's magic), `entity/TurkeyDollEntity.java` and `client/entity/FightPoses.java` (the walking and fighting poses). Run `./gradlew runQaClient -Pqa_mode=fights` to test it.

Each entry is tagged:
- **[CANON]**: it is in the manga or the anime.
- **[RECON]**: a reconstruction in the spirit of the canon.
- **[INTERPRETATION]**: the canon is silent, so this is our reading.

The sources are the Dorohedoro fandom wiki character pages (Shin, Noi, En, Fujita, Ebisu, Turkey, Kikurage, Chidaruma, Haru, Duston, Moroku, GuraGura, Beelzebub, Jonson, Magic), read 2026-12-05, together with the chapter 153 cover list of the Devils' magic.

## Fighting, for everyone

The fight system replaces Minecraft's melee goal for:
- the cast;
- the En Family goons;
- the Cross-Eyes;
- the Hole Militia;
- Turkey's dolls.

**Moves.** Every blow has a wind-up, then lands on the tick the arm arrives, then recovers. Casts work the same way: smoke gathers through the wind-up and leaves on the impact tick.

**Combinations.** Each fighter throws a combination of blows, with the heaviest blow last. Between combinations they circle the target in their guard.

**Guards.** Each fighting style has its own guard:
- fists up, with the lead shoulder forward;
- a weapon held ready;
- twin scythes crossed;
- a Devil's claws spread;
- the Militia's spear levelled.

**The body.** The body turns into each blow and the lead foot steps in.

**Walking.** Everyone also walks in their own way: the shoulders turn against the hips, the body drops at each stride, and they lean into a run. Each character has their own gait. The legs swing as Minecraft's do on a slow walk, but ease toward about 80 degrees apart on a brisk one, so it never reads as a lunge. The torso turns about the hips, so the legs stay attached under every lean, turn and rock. The drop moves the legs with the body and is never more than the spread legs allow, so the feet stay on the ground. Robes (Haru, Duston, Moroku) hang straight from the hips. Under them the steps are shorter and quicker, so the legs stay inside and the feet don't slide. `-Pqa_mode=fights` takes a mid-stride picture of every fighter, and `-Pqa_mode=walk` films every character walking a runway.

**Where the smoke leaves** [CANON, the Magic page]. Most sorcerers' smoke veins end at the fingertips, so they point the arm and cast. En's and Noi's veins end at the mouth, so they breathe theirs out. All smoke is black except Kikurage's, which is white.

## The family

| Who | Fights with | Magic and when they use it |
|---|---|---|
| En | Nothing in hand [CANON]. He keeps about 6 blocks off and casts. He hits by hand only when cornered | Mushroom smoke breathed out [CANON]. It hurts, slows and marks the target. Small mushrooms grow around it if mobGriefing is on, and they go away later. Anything that dies while marked turns into mushrooms: it drops mushrooms and leaves one where it fell. If someone strikes En up close, his next cast is a cloud of it all around him [CANON: he goes berserk when touched] |
| Shin | Claw hammer [CANON]: swing, backhand, overhead, then his open palm | The palm is his magic [CANON: smoke from his hands; he cuts, and the victims live]. Against a player there is a 35% chance to take a limb; against a mob it does extra damage. In a fight his smoke stops 60% of arrows and other shots [CANON: he halts bullets] |
| Noi | Fists [CANON: superhuman strength, she no longer dodges]: jab, cross, then a chop that knocks the target well back | Her own wounds close without smoke [CANON]. She heals wounded family members and goons with smoke from her mouth [CANON] |
| Ebisu | Twin short scythes [CANON]: right, left, both across | Reptile smoke [CANON]. A creature it hits goes berserk and attacks whatever is nearest. A player it hits gets nausea and hunger. She fights only when struck herself |
| Fujita | Weak fists. He keeps about 8 blocks off | Destruction smoke in weak little shots from his finger [CANON: barely concussive]: 2 damage and a nudge |
| Turkey | Knife [CANON: a cooking knife; the mod's combat knife stands in for it]: stab, slash, stab | Living dolls [CANON]. She makes a doll of her target, which hunts the real one for a minute and cannot be called off. If its quarry is gone, it attacks whatever is nearest [CANON: the Risu doll went berserk]. It looks like its quarry, cooked brown: a player's own skin, or the very creature it was made from [RECON] |
| Kikurage | Never fights | White smoke [CANON]. It heals the family's wounds [INTERPRETATION] and raises their dead [CANON]: a member who dies within 16 blocks gets up again 3 seconds later, once every 2 minutes. When struck, its blade collar fires razor blades all around it [CANON] |

## The Devils

Devils stay invulnerable [CANON].

| Who | Fights with | Magic |
|---|---|---|
| Chidaruma | Never fights [CANON: he can't be bothered] | Flicks whoever bothers him into the air with a lazy hand, and lets them float down |
| Haru | Kitchen knife [CANON: the Store's] | Aging and age-reverting [CANON]. Young animals grow up and grown ones become young again. Zombies swap between baby and adult. Players get weakness, slowness and mining fatigue ("decades older"). Other creatures also take a little damage |
| Duston | Huge fists [CANON: he doesn't know his own strength]: hook, uppercut, both fists down | Transformation, top level [CANON]. He turns a creature into a chicken, rabbit, pig, frog or sheep. Named creatures, bosses and the cast are spared. Players get nausea, slowness and hunger |
| Moroku | Fists, at more than twice normal speed | Speed of light [CANON]: he appears behind his target |
| GuraGura | Claws | Gravity [CANON]. He raises both hands and the target goes up, then he brings them down and the target is thrown to the ground |
| Beelzebub | Fists | A mask of smoke over the eyes: blindness and darkness [INTERPRETATION: the mask-maker, "master of any art"; his magic is never named] |
| Hell's lesser Devils | Claws | A shot of destruction smoke [INTERPRETATION: a Devil can use any magic] |
| Jonson | His bite, then a leap with his wings open [CANON: he has wings under his shell] | No magic [CANON] |

## Everyone else

| Who | How they fight |
|---|---|
| En Family goons | A sword (guards) or fists |
| Cross-Eyes | A sword or an axe, which has its own combination: overhead, swing, overhead |
| Hole Militia | The spear: stab, stab, lunge, from the spear's length; reformists fight with fists |

## Not done yet

- **En's Mushroom Dolls and mushroom armour [CANON].** These are En's trump cards, and he doesn't use them yet.
- **Characters not in the mod.** Caiman, Nikaido, Kasukabe, Risu, Asu and others aren't in the mod at all.
