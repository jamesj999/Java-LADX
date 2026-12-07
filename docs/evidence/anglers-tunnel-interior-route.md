# Angler’s Tunnel entrance to the Surf Harp

The Java entrance replay rides the Thwomp in room `$03:$1E`, earns the Nightmare Key, defeats Angler Fish and collects the Surf Harp. The recorded route uses Continue twice and preserves the rewards earned before each Continue.

## Starting state and assistance

The English DX v1.0 overworld room `$2B` entrance warp is `E1 03 7A 50 7C`. Java loads its indoor destination and sets Link’s entry pose to (80,124), facing up. Desert Lanmola, the Angler Key and the waterfall approach precede the stage. The staged inventory includes the first three instruments and miniboss flags, level-one sword, shield and Bracelet, Boots on A, Feather on B, ten bombs and an empty powder pouch. Eight full hearts, the optional blue tunic and one medicine provide a margin for combat. D4 starts with empty dungeon flags and no Flippers.

The Java replay uses a deterministic ROM random-byte source seeded with `$A2`. During route construction, read-only actor positions and glint targets helped select movement and combat timings. The saved replay uses only held buttons and durations, including Start-menu equipment swaps. All room changes, keys, kills, chest rewards, damage and medicine use after the entrance come from gameplay.

## Continuous Java checkpoints

Frames count from the first input after staging. Remaining key counts and checkpoint labels are recorded in the [Java input file](../../tools/anglers-tunnel/entrance-java.tsv).

| Frame | Room | Observation |
|---:|:---:|---|
| 170 / 1,392 | 77 / 6A | First scroll, then dungeon map |
| 2,659 / 3,774 / 9,470 | 71 / 65 / 7B | First three chest keys. In 71, a bomb and a push into deep water open the approach |
| 10,778 / 12,575 / 14,247 | 79 / 75 / 6A | Two doors and a key block consume the three keys |
| 15,367 / 16,671 | 69 / 7C | Room event triggers. The basement key settles at (56,117). Link leaves it there |
| 21,266 / 24,258 | 68 / 64 | Fourth chest key acquired and spent at the miniboss door |
| 26,773 | 64 | Cue Ball defeated, D4 miniboss flag set |
| 27,923 / 28,106 | 61 / 60 | B-slot Bracelet pulls the handle and Link crosses the moving blocks |
| 29,170 | 60 | Flippers acquired from the chest |
| 31,689 / 33,890 | 63 / 67 | Visible and hidden glint sequences completed. Stair object `$BE` is visible by frame 34,132 at location `$18` in 67 |
| 34,772 / 35,094 | 1F / 1E | Link descends the revealed stairs and reaches the Thwomp passage |
| 35,508 / 35,538 | 1E | Thwomp falls through Y71 and settles at Y100 |
| 35,569 / 35,669 | 1E | Link boards at (82,81) and rides to (82,32) as the Thwomp returns to Y48 |
| 35,791 / 36,646 | 72 / 76 | Link jumps left to the ladder, exits the basement and earns the Nightmare Key |
| 42,143 / 48,400 | 7A | Continue returns Link to the entrance with the Nightmare Key |
| 47,223 / 50,591 | 7C / 6E | Link retrieves the submerged small key and spends it at the key block |
| 52,782 / 53,237 | 66 / FF | Nightmare door opens and Link swims down into Angler Fish’s arena |
| 55,035 / 55,603 | FF | The defeated boss drops its heart container. Link collects it and reaches nine full hearts |
| 56,651 | 62 | Surf Harp recorded in the dungeon instrument flags |

## Original-ROM comparisons

PyBoy 2.8.1 used English DX v1.0 (SHA-256 `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`). Each scenario boots fresh SRAM, redirects the opening-house exit, clears the house actors and sets the starting inventory before taking the exit. After the warp the comparison script only sends buttons and reads memory. The independent ROM entrance recording and the Java recording have different movement and combat timings.

| Checkpoint | Original | Java |
|---|---|---|
| Entrance, map, first key | One continuous entrance run. Room 77 at frame 170, map in 6A at 1,277, opened chest and one key in 71 at 3,403. Link (120,74), health 60 | Same rooms and rewards. First key at (121,74), health 58 |
| Basement key | Isolated 7C warp with room 69 event bit pre-set. Key at (56,117) | Same position after triggering the event in the continuous route |
| Flippers | Isolated 60 warp near the chest. Up then A sets the Flippers flag, Link (76,58) | Earned after crossing from 61, Link (72,58) |
| Thwomp | At X88, the actor drops from Y48 to Y99. The ladder and jump route boards at (82,81), rides to (83,32), and reaches room 72 at (40,112) | Actor bottoms at Y100. Link boards at (82,81), rides to (82,32), then reaches the same room and arrival position |
| Nightmare Key | Isolated 76 warp near the chest. Up and A award the Nightmare Key at (40,42) | Earned at (40,42) in the entrance replay |
| Surf Harp | Isolated 62 warp south of the instrument. Up reaches (80,58) and sets bit 1 of `wHasInstrument4` | Collected at (80,58) after the fight and return through EF and 66 |

## Runtime changes

The original pushed-block handler checks the destination background before settling (`$03:5295`). Java now allows a block to enter deep water, removes the submerged block and preserves the water tile. The room 69 drop event sets the completed bit used by the basement loader (`DropKeyEffectHandler`, `$02:5E06`). Room-authored side-view keys now use the existing bouncing-item physics (`$03:5CE7`). The held-button mask passed to room entities now includes A/B/Select/Start, allowing the moving-block handle to see the equipped Bracelet button.

The `ThwompEntityHandler` at `$19:57B4` is for actor `$D8`. The fall integrates speed before adding gravity (`$5837`), probes the background 16 pixels below the actor and restores the previous integer Y on impact. After a 48-frame impact pause it rises at half a pixel per frame (`$5881`). The contact path uses the side-view hitbox and checks Link’s vertical speed before writing the standing position (`$58A2–58D8`). The body draws the eight-sprite ROM rectangle at `$19:5768`. Java routes the standing write through the platform contact path and excludes `$D8` from the generic position restore that previously overrode it. The rammable `$D9` actor uses its existing path. This comparison covers motion and contact. The Thwomp eye tracking and pixel parity were outside the verification scope.

An early fight attempt scrolled from `$FF` into `$00` after Link crossed the horizontal threshold. The source restores Link’s position in both `$EF` and `$FF` at `$02:6D3A–6D41`. Java now applies that boundary rule in Angler’s Tunnel. The final route uses the ordinary sword input and collects the heart dropped after the `$05:55BC` death sequence. The [boss evidence](d4-d5-bosses.md) records isolated ROM swim and dash observations. The original ROM comparisons here use staged milestones and an independent entrance prefix.

## Reproduction

From the repository root, supply a local ROM and run the Java test and PyBoy comparison.

```sh
(cd java && ./gradlew -Pla.rom="$ROM" test --tests '*AnglersTunnelRouteTest')
python tools/anglers-tunnel/compare.py --rom "$ROM"
```

Input-file SHA-256 digests, including the checkpoint annotations:

- Java, 56,651 frames: `ef285142940763b7e3c3a6fd13ae944ca28e7e6d6ef5580816b94d3bf7a07590`
- Prior Java recording, 56,395 frames: `8b41f8f362e46a0c4fb42b4ea104ec76eae1f75f24655b6299ba3202af53dc5b`
- Prior Java recording at integrated develop, 36,035 frames: `fb0d182cbb5967809b2add70807639baff45a99f2a5915067d1c1a531dbde896`
- Original entrance, 3,403 frames: `553a68b857e79f3a9440d2d5e18c452a9e8223d5385ae01629d3dc146bdf99eb`

Before the Thwomp change, all 37 selected ROM-backed tests passed (D4 entrance route, dungeon puzzle entities, room reward lifecycle and D3 entrance controls), with zero skips. Spotless passed. The opening regression completed all 22 checkpoints of `tools/opening/house-route.tsv` (SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`), ending in overworld A2 at (88,82) with the shield and 24 health. The original comparisons cover room state, rewards and actor motion. Frame captures stayed outside the repository.

The 56,395-frame replay passed from integrated develop `f48c1b3f` plus the changes described here. All 31 focused Java tests passed with zero skips, including the side-view, boss, reward, boundary and entrance replay cases. Spotless and all 22 opening replay checkpoints passed. The ROM comparisons reproduced Thwomp boarding, the ladder exit, the Nightmare Key and the Surf Harp. The arena comparison did not replay the full Java fight in PyBoy. Some Java recoil trajectories exceeded the top edge during the fight, where the ROM specifies a Y restore at `$02:6D00`. The successful replay recovered and completed the fight.

The earlier D4 recording passed on integrated develop `560c7a51`. The shared button
and key changes also preserved all 2,229 checkpoints of the existing fresh
Java recording to the D3 doorway. Its 185,864-frame state trace SHA-256
remained `c0a3c03fc61c60d6413072df0bd618eabc3589041ca9512eeff20fbdf834bed0`.

After the Face Shrine chest fix, opening the first key chest with Bombs equipped no longer laid a bomb. The former input stopped in $6B before the third key. The revised 56,395-frame Java route opens the first chest with B on frame 2659 and explicitly presses A for the bomb on frame 2660. The integrated replay again reached the Surf Harp.

The ROM-backed Pegasus Boots and Feather change in `73e702ca` shifted the first jump’s ending X in room `$70` from 117 to 110 after 28 jump frames. The old recording then reached the second-key checkpoint in `$6B`. Reverting just the top-down jump change in a local diagnostic replay restored all checkpoints in the prior recording. The new Java recording retimes the gap approaches and subsequent encounters and re-records the end of the hidden glint sequence and the approach to the stairs. It allows 256 additional frames before the first Continue and reaches the Surf Harp in room `$62` at (80,58) with 72 health. All 37 checkpoint labels, expected rooms and key counts carry over.
