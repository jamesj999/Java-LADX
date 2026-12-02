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

## Connected crossing from the opened Eagle’s Tower ladder

The Java [exterior replay](eagles-tower-entrance-route.md#bird-key-through-the-exterior-ladder-descent)
now continues in the same session from overworld $0E at (88,88), after the
Bird Key opened the tower and the dungeon replay earned the Mirror Shield
and Organ. The recovered controller recording travels through the eastern
caves and west across the mountains. It includes a death and ordinary
Continue in overworld $15. At the cave approach in $13, bombs clear the
entrance. Link walks inside and equips the earned shield on B through the
inventory. The Java replay stops at the upper passage across the flame
stream.

For the original-ROM comparison, the PyBoy driver stages Link at (88,28)
in $13 with bombs on A and the Mirror Shield on B. The inputs from the
first bomb through to the crossing run continuously. Both runs start the
held-shield approach at (135,90) in $1F:$FE.

| Checkpoint | Java | Original ROM |
| --- | --- | --- |
| Open cave approach in overworld $13 | (88,25), controller frame 80413 | (88,25) |
| Settled entrance in $1F:$FE | (112,124), controller frame 80508 | (112,124) |
| Start of held-shield approach | (135,90), controller frame 80735 | (135,90) |
| First observed block in $1F:$EE | Tick 169, (135,72) | Tick 169, (135,72) |
| First two observed fragments | Tick 170, (135,72) | Tick 170, (135,72) |
| Across the upper passage | Tick 421, (96,39), HP 32 | Tick 421, (96,39), HP 72 |

Ticks count from one at the start of held Up+B. The PyBoy driver prints
zero-based frame indices. Both runs retain their starting health during the
crossing. The comparison covers the cave approach and crossing from separate
starting setups. The original-ROM route from $0E through the overland detours
and frame-by-frame state parity remain unverified.

The reported first-block Y speed difference comes from sampling different
phases. The ROM shield branch at $03:6EC5–6ECE writes $04 to `hLinkSpeedY`,
writes $08 to the collision-ignore timer, and advances the projectile state.
On the next movement tick, $02:44C2 decrements the timer and calls
`UpdateFinalLinkPosition`, which integrates the stored speed in sixteenths
of a pixel. The child checks contact before processing its latched state
and splitting ($15:4DD5–4DF8), so the next tick can refresh the timer.

Java's `FlameShooter.checkContact` emits the same $04 and $08.
`LinkWriteApplier.applyProjectileResponses` queues the velocity and sets the
timer. The route's `romSpeedY()` reads `lastRomSpeedY`, which still holds the
$F0 used by Link movement earlier in the block tick. `LinkDamage.tickRecoil`
consumes the queued $04 on the next tick and publishes it as the last
movement speed.

A PyBoy hook at $03:6EC5, immediately before the shield write, read
$F0 at (135,72) on tick 169. The end-of-tick ROM sample read $04.
On tick 170 the hook read $04 and timer $07 before the contact restored
the timer to $08. The ROM Y fraction (`wC11B`) advanced from $00 to $40
on that tick. The Java exterior replay and staged ROM crossing produced
the following end-of-tick observations. X held at 135 throughout.

| Held Up+B tick | Y in both runs | Java last movement speed | ROM stored Y speed | Java recoil active / ROM ignore timer |
| --- | --- | --- | --- | --- |
| 168 | 73 | $F0 | $F0 | No / $00 |
| 169 (block) | 72 | $F0 | $04 | Yes / $08 |
| 170 (split) | 72 | $04 | $04 | Yes / $08 |
| 171–172 | 72 | $04 | $04 | Yes / $07–$06 |
| 173–176 | 73 | $04 | $04 | Yes / $05–$02 |
| 177 | 74 | $04 | $04 | Yes / $01 |
| 178 | 74 | $04 | $04 | No / $00 |

The recoil motion, first shield contact, and split agree in this window.
The Java exterior replay and all three `FlameShooterCaveTest` cases passed.
The staged ROM `cave.py` controls also took damage with the Mirror Shield
lowered or the level-one shield raised.

| File or input | SHA-256 |
| --- | --- |
| English DX v1.0 ROM | `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60` |
| Java controller prefix through ladder descent (normalized inputs) | `058b853447e9f7474bbb2ddeb576900eb6474189daae5ffb1b0ec131a7961b9d` |
| Recovered 360-input overland segment (buttons and durations only) | `ca0c7389e30ef100b18cdd2ea44e310c9e100d97e1048f3fc3fe7db16244a1c0` |
| Committed overland TSV, including checkpoint annotations | `ca84e4d28ae9b592ce708571f4de29b540306e20c78337ad7c42c1fcc747c071` |
| PyBoy `overland-entry.py` | `32945c7ee0f89dfebba501ae87f64b5fe9b8f581206429ea69c66e60175949a4` |
| PyBoy `cave.py` helper | `51dfa82a7fe1cffe83d32658e03549a47e776357bbedf46f6ac350987a5b27b2` |

The Java test drives the final turns from recoil and position, beyond the
hashed input recording. With JDK 21 and the ROM configured, all five
`EaglesTowerRouteTest` cases and all three `FlameShooterCaveTest`
cases passed.

```sh
# From java/
./gradlew test --tests '*EaglesTowerRouteTest' --tests '*FlameShooterCaveTest'

# From the project root with PyBoy
python tools/flame-shooter/overland-entry.py /path/to/azle.gbc
```

## Connected D7 replay to the sleeping Turtle Rock entrance

The exterior-start D7 replay continues by controller from the verified
`$1F:$EE` crossing at (96,39) with 32 health units. The staircase at
cell `$31` in `IndoorsAEE` leads to overworld `$03` at (72,80).
From there the recording goes through `$02 → $12 → $11 → $10`,
using B at the Like Like in `$12`. In `$10`, Link walks west to
(88,64) and pushes north toward the doorway. The Java checkpoint after
the north hold is (68,50) with 22 health.

The route equips the owned Ocarina on A through the inventory and plays it
at the gate. The song flags are still zero, the selected index is preserved,
and the earned Organ and level-two Mirror Shield remain in the save state.
Dialog `$8E` appears after the songless playback. The head remains at 1 HP,
the room clear bit `$20` stays unset, and Link remains outside in `$10`.
This is the endpoint of the connected replay.

The original-ROM check stages the west edge of `$11` at (16,64), with
the Organ bit, Mirror Shield on B, Ocarina on A and zero song flags.
Controller input crosses into `$10` at (148,64), goes west to (88,64),
and pushes north to (72,49). The Ocarina starts the playback countdown,
then opens the same `$8E` dialog. The head stays in state 0 at 1 HP and the
clear bit remains unset. The two approaches end at different coordinates
and agree on the entrance outcome. The ROM check covers the final approach
from staging and the interaction.

`Overworld10` records the entrance warp at cell `$05` to `$07:$5D`.
`UseOcarina` in bank `$02` branches to tone-deaf playback at `$4241`
when the learned-song mask is zero. The head handler in bank `$18` at
`$7344–$7362` checks selected song index 2 and an active Ocarina countdown
before advancing the dormant head and setting its HP to 16.

With the user ROM configured, run from `java/`:

```sh
./gradlew test --tests '*EaglesTowerRouteTest.exteriorUnlockThroughEarnedRewardsAndLadderDescent'
```

From the project root, run the staged check:

```sh
/tmp/ladx-dungeon-py312/bin/python tools/flame-shooter/turtle-rock-entrance.py /path/to/azle.gbc
```

| Input | SHA-256 |
| --- | --- |
| `tools/eagles-tower/turtle-rock-java.tsv` | `aa9c1058449c92155c977b87bd8dfbedcc0ded808121399e1b17255ed65028d5` |
| `tools/flame-shooter/turtle-rock-entrance.py` | `769a3bc1403387b72b821f0fe90a5de304e9b249fe438a6e50cb31554e2c390e` |

## Paid Frog’s Song and Turtle Rock across sessions

The Java integration test stages Link in Mamu’s room (indoor map `$11`,
room `$FB`) at ROM coordinates (80,96). Link starts with a level-one
sword on A, the Ocarina on B, a level-two shield in inventory, the Ballad
as his only song (mask `$04`), and 347 rupees. Up initiates the lesson.
A accepts the offer and advances the dialogs. The test saves through the
gameplay save coordinator to file-backed slot 0 after closing dialog `$E0`.

A fresh session opens that file and selects slot 0 through the file menu.
The loaded wallet has 47 rupees, the song mask is `$05`, and the selected
index is 2. The test stages Link in overworld room `$10` at (88,80).
B plays the restored song and raises the head’s HP from 1 to 16.
A save and reload at this checkpoint restores the sleeping head at 1 HP.
The test plays the song again and defeats the head with sword and movement
inputs. The fight leaves Link’s health unchanged. The first linked run
reached the open-room checkpoint at 112 HP, triggering the old standalone
fixture’s 24 HP assertion. The test compares health with its value before
the fight to retain the no-damage check for the new fixture. It saves after
room status bit `$20` is set. After another reload
and the same exterior staging, the bit is still set and the head is gone.
Holding Up enters dungeon map `$07`, room `$5D`, through the doorway.

The reset of the awake fight follows the original handler, which advances
volatile entity state on playback and sets the persistent room bit at
`$18:7374–$7377` after defeat. The Java test uses staged warps between
checkpoints and covers the slot round trip, fight, and doorway.

```sh
# From java/ with a user-supplied English v1.0 ROM configured
./gradlew test --tests '*MamuLessonTest' --tests '*TurtleRockEntranceTest'
```

## Connected Signpost Maze replay through Turtle Rock entry

The [Signpost replay](../../java/src/test/java/linksawakening/app/SignpostMamuRouteTest.java)
uses the original post-tower equipment fixture at the first sign in $C4.
It pays Mamu 300 rupees, learns Frog’s Song (mask $04 → $05), and keeps
song index 2 selected through D8 entry. From the first sign onward, the
replay uses only controller inputs. It needs neither the Angler’s Tunnel
drain flag nor a rooster.

| Route leg | Java checkpoint |
| --- | --- |
| $0A:$BB → $18 → $BB → $BC | The Feather exit lands at (104,18) inside the shelf. Link re-enters $BB, charges the Boots east, and takes $BC’s separate exit to (136,18). |
| $18 → $19 → $1A → $1B → $1C → $0C → $0B → $0A | Swim below the active waterfall through $1B at Y=92, then climb the $1C ladder to the bridges. |
| $0A → $09 → $08 → $07 | Climb the henhouse-side ladder and use the Hookshot on each $C8 anchor. Slash the growth at the $07 cave entrance. |
| $0A:$EE → $ED → $EC → $EB → $EA | Use the $ED stairs and the $EB Hookshot anchor, then exit into $15 at (136,64). |
| $15 → $14 → $15 → $05 → $04 → $03 → $13 | Use the $14 ladder to reach the upper ridge. Bomb cell $05 in $13 from $BA to $E1 and enter $1F:$FE at (112,124). |
| $1F:$FE → $EE → $03 | Raise the Mirror Shield from (135,90). The flame is blocked at (135,72) and splits. Link reaches (96,39) at unchanged health and exits to (72,80). |
| $03 → $02 → $12 → $11 → $10 → $07:$5D | Equip and play the earned song. The sleeping head goes from 1 to 16 HP. Sixteen sword hits set $10’s clear bit $20. Link enters D8 at (80,124) with eight health units and dismisses the title. |

The [Bird Key recording](eagles-tower-encounters.md#staged-room-17-approach-to-bird-key-pickup)
supplies the shelf exit and the ladder approach. The
[D7 overland recording](../../tools/eagles-tower/tal-tal-overland-java.tsv)
supplies the westbound landmarks. The Signpost replay uses waypoints to
take the $14 ladder without the D7 recording’s death and Continue.
[IndoorsBBC](../../LADX-Disassembly/src/data/rooms/indoors_b.asm#L5140),
[MapLayout10](../../LADX-Disassembly/src/data/maps/layouts.asm#L113),
[Overworld13](../../LADX-Disassembly/src/data/rooms/overworld_a.asm#L872),
and [IndoorsAEE](../../LADX-Disassembly/src/data/rooms/indoors_a.asm#L6463)
define the corresponding warps and cave adjacency.

Three separately staged PyBoy runs compare gameplay landmarks on English
DX v1.0. The $17 start has the Bird Key fixture’s following rooster plus
the Hookshot in inventory, with $2B bit $10 clear. It reproduces both $18
landings, the swim beneath the undrained waterfall, both Hookshot crossings
and arrival in $07. The $13 start reproduces the bomb entrance and the
Mirror Shield block, split and exit from the flame lane at (96,39) without
damage. Its X alignment in $FE takes 24 Right ticks in this bootstrap.
The $10 start reproduces all 16 head hits, the clear bit and entry to
$07:$5D. ROM comparison covers these segments with independent timings.

```sh
# From java/, with the ROM configured
./gradlew test --tests '*SignpostMamuRouteTest' --tests '*MamuLessonTest' \
  --tests '*TurtleRockEntranceTest' --tests '*FlameShooterCaveTest' \
  --tests '*EaglesTowerRouteTest.exteriorUnlockThroughEarnedRewardsAndLadderDescent'

# From the repository root, with PyBoy
python tools/rooster/bird-key-from-room-17.py /path/to/azle.gbc --undrained-bridges
python tools/flame-shooter/overland-entry.py /path/to/azle.gbc
python tools/flame-shooter/head.py /path/to/azle.gbc
```

| Input | SHA-256 |
| --- | --- |
| Signpost Java replay source | `ecd1a66b170887f52787bf67d9336b1577347f15b7f222e0c67c754ff11327bf` |
| Shared Java head fight source | `d77a1a9c3ed6ca3dd2e02ef00381af5257a078a3955d1f7b5b67d9479dd18b86` |
| ROM shelf-to-bridges driver | `48f6b9992b85c227d817f1c4e044af0c61ed886b0dd3caccbed32c8627b91860` |
| ROM cave entrance and flame crossing driver | `7ab5f5ef4d0ba4a53c37a63adafa0a1de1a21c271956cafbd99e4a9223bdc009` |
| ROM head driver | `9ab6a47b0f656cccb97e23b73b63ed27c697c46bbf7676b5ddc952670b0d9374` |
| English DX v1.0 ROM | `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60` |
