# Angler’s Tunnel entrance to the Nightmare Key passage

The continuous Java replay reaches room `$03:$1E` with earned Flippers. The Thwomp in that passage stays at its spawn height when Link walks underneath. The original drops and rises, providing the moving platform for the ladder. The replay stops here with 10 health units. The Nightmare Key, Angler Fish and Surf Harp remain unverified from this entrance.

## Starting state and assistance

The English DX v1.0 overworld room `$2B` entrance warp is `E1 03 7A 50 7C`. Java loads its indoor destination and sets Link’s entry pose to (80,124), facing up. Desert Lanmola, the Angler Key and the waterfall approach precede the stage. The staged inventory includes the first three instruments and miniboss flags, level-one sword, shield and Bracelet, Boots on A, Feather on B, ten bombs and an empty powder pouch. Eight full hearts, the optional blue tunic and one medicine provide a margin for combat. D4 starts with empty dungeon flags and no Flippers.

The Java replay uses a deterministic ROM random-byte source seeded with `$A2`. During route construction, read-only actor positions and glint targets helped select movement and combat timings. The saved replay uses only held buttons and durations, including Start-menu equipment swaps. All room changes, keys, kills, chest rewards, damage and medicine use after the entrance come from gameplay.

## Continuous Java checkpoints

Frames count from the first input after staging. Remaining key counts and checkpoint labels are recorded in the [Java input file](../../tools/anglers-tunnel/entrance-java.tsv).

| Frame | Room | Observation |
|---:|:---:|---|
| 170 / 1,392 | 77 / 6A | First scroll, then dungeon map |
| 2,660 / 3,774 / 9,470 | 71 / 65 / 7B | First three chest keys. In 71, a bomb and a push into deep water open the approach |
| 10,778 / 12,575 / 14,247 | 79 / 75 / 6A | Two doors and a key block consume the three keys |
| 15,367 / 16,671 | 69 / 7C | Room event triggers. The basement key settles at (56,117). Link leaves it there |
| 21,266 / 24,258 | 68 / 64 | Fourth chest key acquired and spent at the miniboss door |
| 26,773 | 64 | Cue Ball defeated, D4 miniboss flag set |
| 27,923 / 28,106 | 61 / 60 | B-slot Bracelet pulls the handle and Link crosses the moving blocks |
| 29,170 | 60 | Flippers acquired from the chest |
| 31,689 / 33,890 | 63 / 67 | Visible and hidden glint sequences completed. Stair object `$BE` is visible by frame 34,132 at location `$18` in 67 |
| 34,772 / 36,035 | 1F / 1E | Link descends the revealed stairs and reaches the Thwomp passage |

## Original-ROM comparisons

PyBoy 2.8.1 used English DX v1.0 (SHA-256 `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`). Each scenario boots fresh SRAM, redirects the opening-house exit, clears the house actors and sets the starting inventory before taking the exit. After the warp the comparison script only sends buttons and reads memory. The independent ROM entrance recording and the Java recording have different movement and combat timings.

| Checkpoint | Original | Java |
|---|---|---|
| Entrance, map, first key | One continuous entrance run. Room 77 at frame 170, map in 6A at 1,277, opened chest and one key in 71 at 3,403. Link (120,74), health 60 | Same rooms and rewards. First key at (121,74), health 58 |
| Basement key | Isolated 7C warp with room 69 event bit pre-set. Key at (56,117) | Same position after triggering the event in the continuous route |
| Flippers | Isolated 60 warp near the chest. Up then A sets the Flippers flag, Link (76,58) | Earned after crossing from 61, Link (72,58) |
| Thwomp | Isolated 1E warp, Link (56,112), Right for 33 frames. Actor X stays 88. Y goes from 48 to 70 at frame 32, 99 at 40, 93 at 100, 63 at 160 and 48 at 194 | Link reaches (89,112) beneath the actor at frame 35,875 and waits 160 frames. The actor remains at (88,48) |

## Runtime changes and remaining blocker

The original pushed-block handler checks the destination background before settling (`$03:5295`). Java now allows a block to enter deep water, removes the submerged block and preserves the water tile. The room 69 drop event sets the completed bit used by the basement loader (`DropKeyEffectHandler`, `$02:5E06`). Room-authored side-view keys now use the existing bouncing-item physics (`$03:5CE7`). The held-button mask passed to room entities now includes A/B/Select/Start, allowing the moving-block handle to see the equipped Bracelet button.

In the disassembly at commit `b68a5de13ac68f68adbd16a585e531a7b00707f5`, `ThwompEntityHandler` dispatches proximity, drop and rise states. The drop updates Y at `$19:5837`, the return starts at `$19:5881`, and the contact path checks Link’s vertical speed at `$19:58C0` to support landing on top. Java loads the correct `$D8` actor in 1E and has a combat rule for it, but lacks that motion and platform contact. This blocks the intended ascent on the recorded route. The [earlier staged boss evidence](d4-d5-bosses.md) covers a different start.

## Reproduction

From the repository root, supply a local ROM and run the Java test and PyBoy comparison.

```sh
(cd java && ./gradlew -Pla.rom="$ROM" test --tests '*AnglersTunnelRouteTest')
python tools/anglers-tunnel/compare.py --rom "$ROM"
```

Input-file SHA-256 digests, including the checkpoint annotations:

- Java, 36,035 frames: `fb0d182cbb5967809b2add70807639baff45a99f2a5915067d1c1a531dbde896`
- Original entrance, 3,403 frames: `553a68b857e79f3a9440d2d5e18c452a9e8223d5385ae01629d3dc146bdf99eb`

All 37 selected ROM-backed tests passed (D4 entrance route, dungeon puzzle entities, room reward lifecycle and D3 entrance controls), with zero skips. Spotless passed. The opening regression completed all 22 checkpoints of `tools/opening/house-route.tsv` (SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`), ending in overworld A2 at (88,82) with the shield and 24 health. The original comparisons cover room state, rewards and actor motion. Frame captures stayed outside the repository.

The D4 recording passed on integrated develop `560c7a51`. The shared button
and key changes also preserved all 2,229 checkpoints of the existing fresh
Java recording to the D3 doorway. Its 185,864-frame state trace SHA-256
remained `c0a3c03fc61c60d6413072df0bd618eabc3589041ca9512eeff20fbdf834bed0`.
