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

## Fresh Ballad route on develop `820607a0`

The [fresh controller suffix](../../tools/key-cavern/fresh-ballad-ghost-d5-java.tsv)
starts at the settled [Manbo’s Pond handoff](fresh-ballad-manbos-mambo.md).
Link equips the earned level-one Bracelet and heads south. Ghost actor
`$D4` appears on the first crossing into `$55`, then follows Link through
Ukuku Prairie and Toronbo Shores. Link approaches the abandoned house from
`$E6`, enters, advances the tour and uses Mambo to reach the grave from
the south. The farewell plays and the actor disappears.

After burial, the recording follows the eastern route through `$25–$29`
and `$3B–$9B`. The first attempt to take the Java water route via `$AB`
is knocked back into `$9B`. The westbound alternative reaches dry ground
using the stairs, where enemy damage leads to Game Over. Continue returns
Link to Manbo’s Pond. A second eastern attempt ends in Game Over in
`$25`. The recording uses Continue again, crosses Ukuku Prairie and joins
the verified `$99–$D8` approach. Link reaches the dry `$D8` steps, swims
out to `$D9`, dives through both tunnel rooms and enters Catfish’s Maw
with 28 health. The ghost stays absent through both Continues and the
doorway opens. No gameplay code change was required.

| Zero-based Java frame | Observation |
| ---: | --- |
| 487,534 | Settled pond handoff in `$45` at (56,96). |
| 487,932 | First `$55` frame at (89,15). The ghost actor is present at the settled checkpoint. |
| 503,457 | The ghost asks Link to enter its house in `$F6`. |
| 503,959 / 504,983 | House entry at (80,124), then return to `$F6` after the grave request. |
| 507,896 / 508,143 | Grave farewell opens and closes in `$64` at (56,121). The ghost is gone at the settled checkpoint. |
| 515,588 | First arrival at the `$9B` landing on the eastern route. |
| 517,436 / 520,826 | Continue returns Link to Manbo’s Pond after each Game Over. |
| 529,918 | Dry `$D8` steps at (88,94). |
| 530,395 / 530,883 | First frames in `$11:$C0` and `$11:$C1`. |
| 531,341 | Surface inside the `$D9` enclosure at (72,96). |
| 531,580 / 531,671 | D5 entry at (80,124), then the dungeon title dialog. |

The existing staged PyBoy house-to-D5 comparison reproduced the checkpoint
output hash above. A separate extension of the staged
[Manbo probe](../../tools/anglers-tunnel/manbo.py) read `$DB79 = 1` at the
pond and observed actor `$D4` after crossing south into `$55`. It used
the staged Surf Harp starting room and prior inventory from that probe,
while the staged escort comparison starts outside the house at `$F6`.
Together they check the activation seam, house and grave state changes,
and the D5 entrance. The Java route starts from a fresh file, with normal
input throughout. Its capture verifies the ghost’s appearance and
departure, dialog and room checkpoints, and the accessible D5 doorway.
The direct checks of indoor status bits and quest bytes are from the
staged ROM reference. D5 interior play and audiovisual parity were outside
scope.

Append the suffix to the same full pond input used for the preceding
capture. Use a local ROM and output directory.

```sh
cat "$pond_route" tools/key-cavern/fresh-ballad-ghost-d5-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stock")
/tmp/ladx-dungeon-py312/bin/python tools/ghost-escort/checkpoints.py "$ROM"
```

Stock `OpeningRouteCapture` completed 6,178 checkpoints across 531,689
frames. Its first 487,535 trace rows match the prior pond capture byte
for byte. The entire trace also matches the exploratory controller
recording after the timed attempts were converted to fixed input holds.

| Recording | SHA-256 |
| --- | --- |
| Pond stock trace prefix | `1d86e1a303cd4b3bd2e223c6948d7c6c3323fc89f277f92f25e14b6760d002ad` |
| Ghost escort and D5 input suffix | `94b6e68f5db25fb106c018d449b5d1f277bac60777d1e81b543354aed7e6e9d9` |
| Full controller input | `c82509fcfe79dc823fb5f09841f54e8bf8327c0447f408c359d8bccc55b480c3` |
| Full stock Java frame trace | `6f7ce8048403c7b57d006c7a833e696d536927b03b2e8178b48e1200ccd12a14` |
