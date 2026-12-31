# Rules for every worker session

Read this first, then `docs/ROADMAP.md`. These are the owner's standing decisions (as of 2026-12-30) and the ways of
working that have cost a session when missed.

## The owner's rules

- **Quality over all.** Tensura Neo Otherworld is the bar for polish. The UI is original and Dorohedoro-themed; copy no
  assets, code or layouts.
- **Art starts from the matching vanilla texture** and should look as if Mojang added it, at 16 px. Show the owner a
  preview sheet and wait for a yes before committing or replacing any texture. Hell's art is the one pre-approved
  exception, still with screenshots. Never put a vanilla PNG in the jar.
- **Every character walks right, legs above all.** Any new or changed mob, NPC, model or renderer needs a mid-stride look
  in the real client (`-Pqa_mode=walk`) before it counts as done.
- **Every weapon and tool comes in five tiers** (wooden, stone, iron, diamond, netherite; netherite by smithing). The
  rusted pipe is the one exception.
- **Doors only, no portals.** Travel between realms is the seamless doors on Immersive Portals. The "Seamless
  dimensional doors" session owns them; do not change `door/` without being asked to.
- **No original characters.** Do not invent new named characters. The one addition the owner has approved (2026-12-30) is
  **unnamed hostile sorcerers** in the world: generic enemies like the Cross-Eyes gang, with no names or stories.
- **The Sorcerers' World stays unpolluted:** no smog, ash, toxin or Hole hazards there.
- **No clutter.** Every item has a real use and every menu tab a reason. Keep vanilla progression intact and emeralds useful.
- American spelling in everything a player reads.
- **Old saves keep loading.** Item, block and entity IDs stay; a generation change goes behind a new
  `world_detail_version` and never alters what an older version builds.
- Never claim a result you did not see. Say what was not tested.

## Working

- Work in your own worktree and branch, cut from `hell-integration`. Commit there. Do not push, open a pull request or
  merge; the coordinating session does that.
- Stay inside the files your brief names. If you must touch a shared file (`ModItems`, `ModModels`, `ModDataGen`,
  `Dorohedoro.java`, `en_us.json`), add your lines and leave the rest alone.
- **Never two Gradle runs in one checkout.** Never bare `git stash` or `git stash pop`: worktrees share the stack.
- `python` is not installed: use `py` (3.14, with Pillow) or Node. Git Bash paths (`/c/...`) work as arguments, not
  inside scripts.
- Files mix CRLF and LF. Keep each file's own endings, so a small edit stays a small diff.
- dorohedoro.fandom.com refuses automated reading. Use the canon notes in `docs/` and other sources.

## Testing

- `./gradlew compileJava`, then `runData` if you touched datagen (commit `src/generated`), then `build`.
- Server world check: `QA_PORT=<your own port> bash tools/qa-world.sh <seed> 6`, seeds 12345 and 8675309. Since
  world_detail_version 62 (2026-12-30) both pass with 0 failures, so any failure is new.
- Doors: `bash tools/door-qa.sh`. Two of its checks fail on a busy PC without anything being wrong: "does not stall the
  server" (2026-12-30 with the owner's game running: 183 to 748 ms in four runs before the Devil Exam and city wall merge, 169
  to 878 ms in six runs after it, 102 ms before it on a quiet PC; the quiet run after it is still owed) and "open pair restored after restart" (it looks after 40 ticks; the far side's portals were seen loading at tick
  37). Run it again on a quiet PC before calling either one a bug, or before calling it harmless.
- Client: `./gradlew runQaClient -Pqa_mode=<mode>` opens a game window. **First check whether the owner is playing** (a
  running game such as Cyberpunk2077 or Minecraft). If so, do the headless work and leave the client check for later,
  saying so. Run heavy work at low priority (`nice -n 19`).
- **Run every heavy command through `bash tools/heavy.sh <command>`, in the background:** `build`, `runData`, server tests
  and clients. It makes all workers take turns, runs at low priority, and refuses to open a game window while the owner is
  playing. `compileJava --max-workers=2` may run without it. On 2026-12-30 the PC froze with two test servers running
  beside a game.

## Reporting

End with: what is done, what was tested and how it came out, what was not tested, files another worker might also touch,
and any question only the owner can answer.
