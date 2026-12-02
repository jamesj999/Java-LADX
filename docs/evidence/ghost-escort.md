# Ghost escort and Catfish’s Maw doorway

Java and the original English DX v1.0 ROM reached D5 map $04, room $A1 at ($50,$7C). Each run used one staged start, followed by movement, item buttons and dialog advances through burial, the overworld and the dungeon entrance.

## Route and staging

1. Start at ($94,$40) on the east side of overworld $F6 with the first four instruments, flippers, level-one bracelet on A, Manbo’s Mambo selected on the ocarina on B, eight hearts, and the ghost pending. Walk east into $F7 to change the pending flag from 2 to 1. Walk back into $F6 to spawn the follower. Approach the house, enter it, advance both dialogs, and let the ghost take Link back outside. Play Manbo’s Mambo to reach $45. Lift the rock west of the pond, cross $44 and $54, and lift the rock on the east side of $64. Descend to $74 and approach the grave from the south. The ghost moves to the grave, delivers its farewell and disappears.
2. Leave the grave via $74, climb back through the east side of $64 and pass the pond in $45. Travel around the mountains through $25–$29 and swim down the eastern waterways from $3B to $9B. Return to land at the $9B stairs, cross west to $99 and south through $A9 and $B9, then continue through $B8, $C8 and $C9. Approach the $D8 steps from the lake via $D9 and climb to ($58,$5E), the location used for the second start in the earlier replay.
3. Re-enter the water at the steps, swim east into $D9 and dive with B outside the rocks. Swim down and right through $11:$C0, cross into $C1, and surface inside the enclosure. Swim to the mouth and enter the doorway.

Java retains the original $F6 setup. PyBoy redirects the opening-house exit once for its $F6 setup. Both routes retain the earned ghost state and equipment across the whole trip to D5.

## Checkpoints

PyBoy frames are counted from the first staged start. The earlier frames come from the two-start replay at `e146518d`. Java checks the corresponding rooms, ROM dialog text, persistent bits and entrance destination with independently timed controls.

| Connected frame | Earlier frame | Observation |
| ---: | ---: | --- |
| 78 / 156 | 78 / 156 | Pending becomes following in $F7. Ghost actor $D4 spawns on returning to $F6. |
| 228 | 228 | Dialog $213 on approaching the house. |
| 477 / 1069 / 1270 | 477 / 1069 / 1270 | In $1E:$E3, Link remains at ($50,$7C) during the house sequence and dialogs $214 and $215. |
| 1535 | 1535 | Outside at ($58,$42). Following and seeking grave are both 1. Indoor A status $E3 is $A1. |
| 2051 / 3411 | 2051 / 3411 | Arrive at Manbo’s pond, then return north from $74 to the grave side of $64. |
| 3482 / 3758 | 3482 / 3758 | Dialog $216, then both ghost flags clear. Indoor A status $E3 is $E1. |
| 12412 | Staged | Reach the $D8 steps at ($58,$5E) with both ghost flags clear and $E3 still $E1. |
| 12927 / 13377 | 4438 / 4888 | Dive into $11:$C0 at ($30,$14), then cross into $11:$C1. |
| 13806 / 13938 | 5317 / 5449 | Surface in $D9 via the $C1 exit record ($48,$60). Enter $04:$A1 at ($50,$7C) with $E3 still $E1. |

The D4 reward handler at $03:5E19 arms the follower. The room loader at $01:6014 preserves the pending flag in the northern overworld, activates it on the qualifying load and spawns the actor on a subsequent load. Bank $19’s ghost handler at $5E18 drives the house tour and grave sequence. The house writes $DB7A and bit 5 of indoor A room $E3. The grave clears $DB79 and $DB7A and adds bit 6 to that same indoor status. The Java save test covers the separate $DB7A byte. Additional Java checks collect the Surf Harp and return to $2B with the ghost pending, and approach the D5 door with the ghost still following to confirm refusal dialog $212.

The dive uses bank $19’s divable-water warp data. The lateral and surface transitions use bank $02 at $6CD1–$6D55 and the two tunnel room streams. Verification covers inputs, dialogs, quest state, warp records and destinations. Frame-aligned graphics, audio and D5 interior play were outside the comparison.

## Reproduction

Run from the repository root with the user-supplied ROM in `LA_ROM`.

```sh
python tools/ghost-escort/checkpoints.py "$LA_ROM"
(cd java && ./gradlew test --tests '*GhostEscortTest' --tests '*DiveEntranceTest')
```

All six focused Java tests passed on JDK 21. The connected test reached dry ground at the $D8 steps and verified both side-view room loads, the surface exit and D5 entry with the burial state preserved.

ROM SHA-256 was `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`. The connected PyBoy script SHA-256 was `a567173670806cf87395d3e9f43bd30538aee9f774dc9942f4e3bded1f924066`. The connected checkpoint output SHA-256 was `fcb1216891d2a2b149e868da1361dbcc9f34fd8330756f81e375e8c469af8909`. The earlier two-start script SHA-256 was `48af8a7962ea9ffad96de04414a9e4b925d817635ed4bb50a6b47c83da3bfaa1`. The historical Java opening replay completed all 22 checkpoints of `house-route.tsv`, SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`. Link exited into $A2 at (88,82) with shield level 1 and health 24.

### Integrated fresh-file regression

Applying the ghost's warp placement to every follower changed BowWow's
position on leaving Bottle Grotto. The established Java recording then
lost Link in overworld room $24 on frame 120094. Updating the destination
coordinates for the active ghost alone preserves BowWow's established exit.
The unchanged fresh recording completed all 2,229 checkpoints and 185,864
frames through Key Cavern's title at (80,124) with 8/40 health. Its trace
SHA-256 was `c0a3c03fc61c60d6413072df0bd618eabc3589041ca9512eeff20fbdf834bed0`.
Against the previous full capture, only the small-key counter differed, for
56 frames. The integrated bank 03 pickup change checks that dropped keys
are on the ground before collection. The route controls and reproduction
commands are in [the Slime Key record](pothole-field-slime-key.md).
