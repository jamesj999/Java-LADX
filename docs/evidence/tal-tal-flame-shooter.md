# Tal Tal mountain cave Flame Shooter

The production room stream `IndoorsAEEEntities` places one nozzle at ROM entity coordinates (136, 16) in map $1F. Bank $15 emits a downward child every 16 interactive ticks. The child starts four pixels below the nozzle, travels one pixel per tick and expires after $30 ticks. The upward Mirror Shield contact in bank $03 at $6EBA sets Link's Y speed to $04 and collision-ignore timer to $08. On its next update the child splits into two harmless fragments. The sword branch at $6FEA leaves the child intact. Java reads the three sprite-pair tables, fragment X offsets and speeds, and entity properties from the supplied ROM.

## Staged approach

Both runs start the approach in the southern corridor of room $FE at (135, 57) with 24 health units. Java starts a headless new game, equips the shield on B and teleports to the corridor. PyBoy starts an English DX v1.0 new game (ROM MD5 `07c211479386825042efb4ad31bb525f`), redirects the house exit to the corridor, clears the house actors and stages Link at the house exit with the shield equipped. It restores the resulting corridor state for each case.

From the corridor, held Up takes Link across the ordinary north seam into $EE. B is held for the two raised-shield cases. With the Mirror Shield, the driver walks up the stream until a block near Y=38, then turns left across the upper passage. Position, damage, and projectile state in $EE come from gameplay. The approach stages equipment and cave access. The D8 interior is outside this check.

| Checkpoint | Java | Original ROM |
| --- | --- | --- |
| First raised Mirror Shield block | f135, (135, 72), recoil active | f148, (135, 72), speed Y=$04, ignore=$08 |
| First two fragments | f136, (135, 72) | f149, (135, 72) |
| Across the upper passage | f387, (96, 39), HP 24 | f400, (96, 39), HP 24 |
| Shield down, first damaging contact | f138, (135, 69), 20 pending damage, invincibility=$1F | f151, (135, 69), speed Y=$30, ignore=$10, invincibility=$1F |
| Level-one shield raised, first damaging contact | f138, (135, 69), same response as shield down | f151, (135, 69), same response as shield down |
| Health after first hit settles, both damage cases | f178, (133, 93), HP 4 | f191, (133, 93), HP 4 |

Frames are zero-based from the first movement input in each staged run. The 13-frame difference is visible at first contact. These checkpoints cover gameplay outcomes and relative timing between the listed events. They do not establish frame-by-frame or pixel parity.

## Reproduction

With the user ROM configured and JDK 21, run from `java/`:

```sh
./gradlew test --tests '*FlameShooterCaveTest' --tests '*EnemyProjectileEventConsumerTest' captureOpeningRoute
```

All three cave runs and nine projectile-consumer tests passed. The opening house replay produced 22 checkpoints and exited to overworld $A2 at (88, 82) with the shield and HP 24. Route SHA-256 was `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.

From the project root with PyBoy 2.8.1, run `python tools/flame-shooter/cave.py /path/to/azle.gbc` for the original-ROM checkpoints.

## From the flame stream to the Turtle Rock head

Both controller runs now continue from (96,39) in the shooter room. Left 100,
Down 32, Left 100 and Up 24, with one released frame after each hold, lead
to the staircase. The room object at tile $31 in `IndoorsAEE` has an overworld
warp to room $03 at (72,80). Both engines reached that destination with
24 health. The approach stages the Mirror Shield on B and the Ocarina on A
with the Frog's Song selected before entering the shooter room.

From $03, the routes go west to $02, south into $12, and west through $11
to Turtle Rock in $10. The outdoor input durations differ, particularly at
the Like Like in $12, where Java uses B to get free. PyBoy arrived in $10 at
(148,64) with 16 health. Pressing A played the song, and the head was in
state 3 with 16 HP at the end of the 352-tick ROM observation. Java reached
(149,64) with 12 health and observed the awakened 16-HP head after playing
the song. Neither run changes player position, inventory or actor state after
the initial staging. The ROM path was explored using emulator snapshots,
then replayed continuously from the cave. The connected route ends during
awakening. The earlier defeat check uses assisted positioning.

The extended PyBoy driver SHA-256 was
`1ef65308b4e019511c6705f84fff862ea944d4cb11f6df6be81682af9bc1fc6c`.
The separate Java house replay passed all 22 checkpoints with state-trace
SHA-256 `58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

## Stone head defeat and D8 entry

A separate approach begins at (88,80) in overworld room $10 with the level-one
sword on A and Frog's Song on B. From the song onward, both engines used only
buttons. Both pulsed A for four frames every 16 frames and approached again
with Up when Link was displaced south of Y=76. In both
engines the head lost 16 single HP, room $10 acquired bit $20, and Link
walked north into $07:$5D with all 24 health. The ROM head disappeared on
tick 1768 after the song input. The Java test also reopened the save and
verified the cleared approach. The comparison covers fight outcomes and
entry. The cave and head recordings still start separately.

The disassembly initializes the awakened HP at bank $18:$735C and addresses
the overworld clear flag at $18:$7374. Run the Java case with
`./gradlew test --tests '*TurtleRockEntranceTest'` from `java/` with the ROM
configured. From the project root, run `python tools/flame-shooter/head.py ROM`
with PyBoy installed. The original-ROM controller driver's SHA-256 is
`9ab6a47b0f656cccb97e23b73b63ed27c697c46bbf7676b5ddc952670b0d9374`.
The 22-checkpoint opening replay reproduced the state-trace hash above.

### Sword deflection during awakening

In the original-ROM run, execution hooks at $03:$70E9 and $03:$6DE4 both
fired on frames 793 and 811 (zero-based after B). The active actor was $7F
in state 5 both times. Its options byte was $C4. Link moved south with
Y speed $14 and a 16-frame collision countdown while the head retained all
16 HP. The shared clink routine at $03:$70FF jumps to the same recoil
routine used for body contact. At $18:$74AC the head clears the clink flag
and becomes vulnerable.

Previously Java skipped weapon contact while the head was harmless. Link
could stand at Y=75 throughout the fight. After enabling sword deflection,
five Up frames followed by repeated attacks left him at Y=96 by frame 1000
with the head still at full health. The connected fight test now checks
for displacement before the first damaging hit and uses the ROM approach
controls to return to sword range. Both engines enter D8 with 24 health.

## Connected attempt from Eagle’s Tower

The joined D7 replay at `a6d172c9` lands in overworld `$0E` at (88,50)
on frame 62509 with the earned Mirror Shield, Organ of Evening Calm and
72 health. The inventory has an Ocarina, but its song flags are zero.

This replay stages Link inside D7 and leaves the overworld tower layout
bit ($10) clear. The Organ exit in `IndoorsB2C` warps to (88,50), which
puts Link against the closed facade. The room loader selects
`Overworld0EAlt` when the layout bit is set, matching the original loader
at bank $00:$31BF–$31CF. The alternate layout exposes the doorway at
$25 and the ladder at $35 and $45. On the joined save, $35 is still tower wall $74. Held
inputs in each cardinal direction and both southward diagonals left Link
at (88,50). Equipping the already owned Roc’s Feather via the inventory
allowed a jump, but a southward jump also ended at (88,50). The shield
and Organ were retained through these attempts. After initial staging,
the replay uses only controller inputs.

The ROM route records give the remaining western landmarks. The exposed
entrance at cell $05 in overworld $13 warps to map $1F room $FE
at (112,124). From there the path bends east toward X=135 and then
north across the seam to the Flame Shooter in $EE. The upper staircase
at cell $31 leads to overworld $03 at (72,80), followed by the already
staged route through $02, $12, $11 and $10. The joined save never cleared
the $0E landing, so it establishes no overland connection from $0E to
$13 or to the western cave exit.

The independent ROM D7 recording reaches the same instrument landing
with shield level 1 and ends there. In the separately staged original-ROM
flame recording, raised level 2 causes recoil and two fragments at
(135,72), then reaches (96,39) at full health. The separately staged
Java route reproduces those landmarks. This evidence leaves post-Organ
movement on the ROM and the connected shield passage unverified.

Run from `java/` with the ROM configured:

```sh
./gradlew test --tests '*EaglesTowerRouteTest.collapsedTowerRouteKeepsMirrorShieldThroughInstrumentExit' \
  --tests '*FlameShooterCaveTest.mirrorShieldCrossesTheStream'
```
