# Ghost escort and Catfish’s Maw doorway

Java and the original English DX v1.0 ROM reached D5 map $04, room $A1 at ($50,$7C). Both runs used normal movement, item buttons and dialog advances after each of two staged starts.

## Route and staging

1. Start at ($94,$40) on the east side of overworld $F6 with the first four instruments, flippers, level-one bracelet on A, Manbo’s Mambo selected on the ocarina on B, eight hearts, and the ghost pending. Walk east into $F7 to change the pending flag from 2 to 1. Walk back into $F6 to spawn the follower. Approach the house, enter it, advance both dialogs, and let the ghost take Link back outside. Play Manbo’s Mambo to reach $45. Lift the rock west of the pond, cross $44 and $54, and lift the rock on the east side of $64. Descend to $74 and approach the grave from the south. The ghost moves to the grave, delivers its farewell and disappears.
2. Resume at the lakeshore steps in $D8 at ($58,$5E), with the earned house and grave status. Swim east into $D9 and dive with B on the outside of the rocks. Swim down and right through $11:$C0, cross into $C1, and surface inside the enclosure. Swim to the mouth and enter the doorway. The overland walk from the grave to $D8 was outside these runs.

Java keeps the same session for the second start. PyBoy redirects the opening-house exit for each setup and carries the earned $E3 status into the second one. The probe writes no Link positions, entity state or progression during either playable section.

## Checkpoints

Frames are PyBoy observations counted from the first staged start, including setup time for the second start. Java checks corresponding rooms, ROM dialog text and persistent bits with independently timed controls.

| PyBoy frame | Observation |
| ---: | --- |
| 78 / 156 | Pending becomes following in $F7. Ghost actor $D4 is present on returning to $F6. |
| 228 | Dialog $213 on approaching the house. |
| 477 / 1069 / 1270 | In $1E:$E3, Link remains at ($50,$7C) during the house sequence and dialogs $214 and $215. |
| 1535 | Outside at ($58,$42). Following and seeking grave are both 1. Indoor A status $E3 is $A1. |
| 2051 / 3411 | Arrive at Manbo’s pond, then return north from $74 into the grave side of $64. |
| 3482 / 3758 | Dialog $216, followed by both ghost flags clearing. Indoor A status $E3 is $E1. |
| 4438 / 4888 | Dive into $11:$C0 at ($30,$14), then cross into $C1. |
| 5317 / 5449 | Surface in $D9 using the $C1 exit record ($48,$60). Enter $04:$A1 at ($50,$7C). |

The D4 reward handler at $03:5E19 arms the follower. The room loader at $01:6014 preserves the pending flag in the northern overworld, activates it on the qualifying load and spawns the actor on a subsequent load. Bank $19’s ghost handler at $5E18 drives the house tour and grave sequence. The house writes $DB7A and bit 5 of indoor A room $E3. The grave clears $DB79 and $DB7A and adds bit 6 to that same indoor status. The Java save test covers the separate $DB7A byte. Additional Java checks collect the Surf Harp and return to $2B with the ghost pending, and approach the D5 door with the ghost still following to confirm refusal dialog $212.

The dive uses bank $19’s divable-water warp data. The lateral and surface transitions use bank $02 at $6CD1–$6D55 and the two tunnel room streams. Verification covers inputs, dialogs, quest state, warp records and destinations. Frame-aligned graphics, audio and D5 interior play were outside the comparison.

## Reproduction

Run from the repository root with the user-supplied ROM in `LA_ROM`.

```sh
python tools/ghost-escort/checkpoints.py "$LA_ROM"
(cd java && ./gradlew test --tests '*GhostEscortTest' --tests '*DiveEntranceTest' --tests '*SaveRamStoreTest' --tests '*RoomBoundaryControllerTest' --tests '*FollowingNpcEntitySpawnerTest')
(cd java && ./gradlew captureOpeningRoute)
```

ROM SHA-256 was `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`. The PyBoy route SHA-256 was `48af8a7962ea9ffad96de04414a9e4b925d817635ed4bb50a6b47c83da3bfaa1`. The Java opening replay completed all 22 checkpoints of `house-route.tsv`, SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`. Link exited into $A2 at (88,82) with shield level 1 and health 24.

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
