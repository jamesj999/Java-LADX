# Eagle’s Tower encounters

Map 06 loads Grim Creeper and the dungeon warp in indoor B room 28. The rooftop encounter in side-view E8 loads the rider, then creates two escort bats and the bird. The bat formations, bat and feather speed selections, and sprite display lists used by the handlers come from the supplied ROM.

## Original-ROM checkpoints

English DX v1.0, SHA-256 `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`. Disassembly revision `b68a5de13ac68f68adbd16a585e531a7b00707f5`. Bank 18 supplies the bat encounter, bank 05 the bird, bank 03 the heart award and bank 02 the side-view exit and room event.

PyBoy ran in CGB mode from fresh SRAM. The driver redirected the house exit warp to each encounter, supplied a level-one sword on B, advanced dialogs, set the common boss-intro flag, replenished Link’s health and positioned Link. During the defeat captures a hook at 03:6E2B aimed existing B-button sword rectangles at the active enemy hitbox. The ROM handled attack eligibility, damage, death, room flags and rewards. Frame zero is the destination arrival checkpoint. Coordinates below use ROM entity origins.

| Checkpoint | Original ROM |
| --- | --- |
| Bat formation | Parent at (80,24). The six one-HP bats entered from X 120, 104, 88, 72, 56 and 40, Y 0, Z 28. In the first formation they spawned at frames 202–362, 32 frames apart. The first dive started at 521 and the last at 681. |
| Miniboss defeat | A missed wave in the separate positioning-only capture produced another set of bats. In the aimed capture the warp entered state 2 at frame 725, room 28 had status A6 and dungeon progress bit 0 was set. |
| Bird | Slot 13 spawned at (208,24) with 12 HP and transition timer 128. The opening passes preceded the horizontal attack. The captures observed hit recovery, a hovering feather attack and the diagonal dive. |
| Boss defeat and heart | Twelve level-one hits. In the aimed capture the last HP disappeared at frame 5608, the heart spawned at (72,16) at 6294 and the award completed at 6436 with bit 5 set in both E8 and 2E. Link received the falling heart on the platform at X 72. |
| Instrument access | From the award, Down at the rooftop ladder reached F8 after 55 frames. Up at the doorway reached 2E after 201. Room event 2A resolved and walking north reached 2C after 310. Assisted instrument pickup set dungeon progress to 02 after 515 frames. |

## Java comparison

`EaglesTowerEncounterTest` enters the production ROM rooms using debug teleport. It aims Link, supplies health, advances dialogs and sends B-button edges through the headless game session. Both fights use the normal sword, collision, entity and reward paths. The bat session withholds attacks through the first wave, observes all six spawn sites, then defeats the next wave. The shutters reopened at driver frame 1864 and the cleared room suppressed the miniboss on re-entry.

The rooftop session observed feather slots and every HP value from 12 through 0. The falling heart raised maximum health from three hearts to four at driver frame 6055. The test checks both room flags and sends Down and Up from positioned checkpoints through E8 → F8 → 2E → 2C. It verifies that the shutter opens and the Organ of Evening Calm sets dungeon instrument bit 1. These frame counts describe different input scripts and entry timing.

The opening-house regression completed 22 checkpoints, ending in overworld A2 at (88,82) with shield level 1 and 24 health. Route SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.

## Measured limits

The captures cover positioned encounters and the exit route. Full dungeon traversal, a hands-off comparison of input timing, and save/relaunch after these fights were outside the runs. The Java bird repeats the opening choreography after leaving and re-entering an unfinished fight. The ROM can skip ahead on re-entry. Wind uses grounded displacement throughout, including while airborne. Feather deflection, the rider’s two mid-fight VRAM tile replacements, late death effects, and frame-exact OAM and audio remain fidelity limits. Sword damage and rewards were compared directly. Other weapon paths and all eight bat formations were not individually compared.

## Bird Key and the rotating entrance

Mountain cave `$0A:$7A` contains the Bird Key pickup (`$30`). On
English DX v1.0 a PyBoy run redirected the house exit to (72,99).
Holding Up for 90 frames and waiting 110 moved Link to (72,58), raised
the Bird Key count from zero to one and changed the cave status from
`$80` to `$90`. The original item handler at `$03:5CCD` unloads the
held key at countdown 1 after the reward dialog.

A second staged entrance at (56,100) in overworld room `$0E` supplied
the bracelet on A. Link walked left, pulled the rock off cell `$51`,
threw it, then walked up to the keyhole. Without the key the ROM
opened dialog `$233`. Repeating contact with the acquired key set bit
`$10` and retained the key. The bank `$19:61F8` animation rotates
the tower and opens its door at cell `$25`. Cells `$35` and `$45` become
`$77`. Down for 10 frames, Right for 68, then Up for 100 reached the
tower entrance room at (80,124).

The Java game-loop test performs the pickup and rock/keyhole actions
using buttons, enters dungeon 6 room `$0E`, saves there, then reopens
the slot and checks the cave pickup and open doorway. It stages the
two approaches separately.

### Rooster flight to the Bird Key

In English DX v1.0, bank `$02:446C–447F` selects a movement mask of one
when Link carries an airborne rooster. The frame check at `$02:44A2`
applies motion on alternate frames. The airborne routine at
`$02:4523–4561` still steers Link, and the rooster handler writes Link's
height at `$19:5AF2`. In PyBoy, holding Up at speed `$F0` moved Link
one pixel every two frames.

The Java and PyBoy runs entered cave `$0A:$7B` at (104,112) with the
rooster following and the level-two bracelet on A. The emulator used
an opening-house warp redirected to the cave. From entry, both runs
used the same buttons, with one released frame after each hold.

| Input and duration in frames | Java | Original ROM |
| --- | --- | --- |
| A 110, Up 76 | Flying at (104,77) | Flying at (104,77) |
| Left 85, Down 46, Left 95 | (15,87) | (12,89) |
| A 2, Left 34, idle 64 | West into `$7A`, Link at (149,88) | West into `$7A`, Link at (148,96) |
| Down 8, A 60, Left 156 | Lifted rooster again, reached (74,96) | Lifted rooster again, reached (73,96) |
| A 2, Up 100, idle 110 | Bird Key awarded, collection bit set | Bird Key awarded, collection bit set |

Previously the Java indoor scroll placed the rooster on the far side
of the room, out of reach for the second flight. The ROM placed it at
(149,96), beside Link. After the fix both crossings and the pickup work
without repositioning. Link reached (74,26) after the last Up input in
Java and (68,58) in the ROM. Exact pickup timing and the uninterrupted mountain route from cave to tower remain unverified.

The opening replay matched the prior Java baseline at all 22 checkpoints,
including the frame trace (SHA-256
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`).

### Mabe Village rooster grave

Overworld room `$92` places entity `$DC` at the weathervane. The
outdoor handler at `$19:51D2–5369` checks bracelet level, Link's
position, upward facing and contact. After 24 consecutive push frames
it exposes the staircase, plays the rumble and moves the vane up
16 pixels over 64 frames. The completion jingle and room status bit
`$20` follow the movement. On a later visit the object loader at
`$00:330F–3330` restores the shifted vane. Reading its base uses
dialog `$18E` at `$00:2013`.

In PyBoy on English DX v1.0, the opening-house exit was redirected to
room `$92` at (88,104). Holding Up for 75 frames with bracelet level
one stopped Link at (88,90), with the base still closed. After one
released frame the run set bracelet level two and held Up again.
The stairs appeared on frame 24, the three cells held
`$91/$5E/$C6` and the status changed from `$80` to `$A0` on frame
88, and the map changed to `$1F:$F4` on frame 114.

The Java test stages the same approach and bracelet levels, then uses
Up to push the vane and enter the grave. It checks the exposed stairs
while the status bit is still clear, the final vane base 64 frames
later, the destination map and room, and the three restored cells on
return to the village. Frame-aligned rendering and audio comparison remain open.

The inscription also opened through a normal A press in Java. All
22 opening replay checkpoints and the Java trace matched the preceding
Bird Key build (trace SHA-256
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`).

### Frog’s Song and the rooster's revival

The skeleton is entity `$DC` in indoor room `$1F:$E4`. Bank
`$19:4DBC–4DFC` checks the learned song bit, selected song index two,
and playback countdown one. It starts the revival music and spawns
the spirit at (148,216). The child handler at `$19:4F30–4FDA` moves it
along the ROM velocity tables and leaves a fading trail every eight
frames. On path step `$49` it flashes the skeleton and starts a
128-frame timer. The parent then spawns a bomb with a 32-frame fuse,
changes to the revived sprite and requests the item music. Dialog
`$16D` opens after the 160-frame award timer. Its dismissal spawns
entity `$D5` at (80,64), writes the follower flag and sets room bit
`$20` (`$19:4E09–4EA7`).

The Java and PyBoy routes started at (88,104) in village room `$92`
with a level-two bracelet and the ocarina. Holding Up opened the vane,
entered `$F4`, and continued north to `$E4`. Both released Up there,
waited 100 frames and used B to play the song. Java first played the
Ballad and waited for it to finish, then set the song selection to two.
PyBoy started with the Frog's Song selected and its learned bit set.

| Milestone, measured from the Frog's Song button press | Java | English DX v1.0 in PyBoy |
| --- | --- | --- |
| Spirit appears | Frame 187 | Frame 186 |
| Bomb appears at the skeleton | Frame 898 | Frame 898 |
| Award dialog | Open before the follower flag is set | Opens on frame 1058, follower byte still zero |
| Dismiss the dialog | Rooster appears, follower flag set | Frame 1230, rooster appears, grave status changes from `$80` to `$A0` |
| Idle 45, Up 28, A 110 | Carrying the revived rooster | Carry flag one, entity type `$D5`, Link height 21 |

The Java run saved with the earned follower, reopened the file in a
new game session and re-entered the grave. The rooster was present and
the skeleton was gone. Both runs used normal movement and item inputs
after staging the village approach and inventory. The comparison
covers progression and selected state timings. Frame-aligned sprite
and audio output and uninterrupted travel onward to Bird Key cave
remain unverified.

All 22 opening replay checkpoints and the frame trace matched the prior
Java build (trace SHA-256
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`).

### Learning the Frog’s Song from Mamu

Room `$11:$FB` loads Mamu and both singers as entity `$C3`. The bank
`$18:4000–42B7` handler starts the offer when Link crosses Y = 76.
It searches both equipped buttons and the ten inventory slots for the
ocarina. Accepting with at least 300 rupees queues a debit of 300.
After a 255-frame wait, track `$35` accompanies the 1,568-frame
performance. The learned flag and selected index change after the
award dialog. The singers read their poses from `Data_018_411E`,
`Data_018_4158` and `Data_018_4192`.

The PyBoy runs redirected the opening-house warp into the production
lesson room at (80,96), initialized inventory and rupees, then used Up
and dialog buttons. The Java test also staged room entries at (80,96).
Both produced these outcomes on English DX v1.0.

| Starting state and choice | Observed result |
| --- | --- |
| Missing ocarina (299 rupees in Java, 300 in PyBoy) | Dialog `$DB`, no charge |
| Ocarina, 299 rupees, accept | Offer `$DC`, reply `$DE`, retained 299 |
| Ocarina, 300 rupees, decline | Offer `$DC`, reply `$DE`, retained 300 |
| Ocarina, 300 rupees, accept | Balance reached zero, dialogs `$DD`, `$DF`, `$E0`; song flags changed from 4 to 5 and selection from 0 to 2 |

Counting from the first Up frame, PyBoy queued the payment on frame
794, began singing on 1049, opened `$DD` on 2617 and `$DF` on 2850.
The song bit was still clear during `$DF`. On frame 3200 PyBoy wrote
the song bit and selected the song. Java also retained the earlier
Ballad bit during the award. With the same player state, the Java run
then entered the grave via a staged warp and played B. The revival
dialog opened and closing it awarded the playable follower.

The Java and PyBoy concert tile IDs after all four spotlight commands
matched across the 20 × 16 playfield (SHA-256
`94993d8e4e4b2459c92b093dd147865b618b2f03a38f21bfacfde913f4567c2d`).
The original ROM retained offscreen palette attributes zero and five
from before the performance. Java initializes the alternate attribute
map to zero. Full-frame rendering, audio timing, the Signpost Maze
approach, and uninterrupted travel between Mamu and the grave remain
unverified.

All 22 opening replay checkpoints and the Java trace matched the
preceding revival build (trace SHA-256
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`).

### Signpost Maze entrance to Mamu

The table-one dialog selector at `$00:2049–207D` sends the cell of
a maze sign to the controller in bank `$18`. That controller compares
both the room and the packed cell against `MazeSignpostEntityRoom` and
`MazeSignpostEntityPosition`, then reads `MazeSignpostDialogs`.
Repeating the first sign gives `$1AD` and resets the sequence.
Entering the starting room `$B4` also clears progress. After Link
learns the Frog’s Song, the signs instead show `$1AF`.

The Java game-loop test carried one sequence through all fourteen
reads. Each sign was read with A. Most approaches staged Link at the
sign facing up. PyBoy separately checked each read with its room, Link
position, facing, and preceding goal index set. These isolated checks
removed other actors. Both engines produced the following results,
listed as room/cell → low dialog byte in table one.

| Signs | Room/cell → dialog |
| --- | --- |
| 1–4 | C4/65 → AB, C5/64 → A9, D5/54 → AC, D4/52 → AA |
| 5–8 | C4/22 → AB, C5/22 → A9, D5/32 → AB, D5/37 → AA |
| 9–11 | C5/37 → AC, C4/37 → A9, C4/57 → AB |
| 12–14 | C5/56 → A9, D5/26 → AC, D4/21 → AE |

Two connected segments used normal movement after reading the first
sign of the segment. Between signs five and six, both engines followed
Right 40, Up 30, Right 113, idle 80, Right 59, Down 33, Left 15 and Up 4,
with one released frame after each direction. The next A press read the
sixth sign in `$C5`. From the fourteenth sign, Right 24, Up 29, Right
99 and Down 30 entered `$11:$FB` via the new stairs, arriving at
(136,112) in PyBoy. Moving Up 25 and Down 55 took Link back outside in
both engines.

The completion routine at `$18:62F5–637C` writes stairs `$C6` into cell
`$28`, sets the first warp to that cell, initializes its trigger and
sets overworld status bit `$10`. Returning from Mamu’s room restored
shallow water `$1B` there while retaining the bit. A separate PyBoy load
with the bit already set confirmed the same terrain. The Java test
checks the live stairs, warp, status, entry and return.

A further PyBoy run reached the first three signs continuously from
the first sign's staged position. The full fourteen-sign movement
route, framebuffer output and sound timing remain unverified.

The 22 opening replay frames and the trace matched the previous Java
baseline byte for byte. The trace SHA-256 was
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

### Paid lesson to the Tal Tal Mountain crystal

The connected [Signpost replay](../../java/src/test/java/linksawakening/app/SignpostMamuRouteTest.java)
now leaves Mamu by the south stairs, landing in overworld `$D4 (136,48)`.
Link takes the north maze exit, jumps the pits in `$B4`, lifts the obstacles
on the road through `$94` and `$93`, and joins the existing
[Ballad-to-D4 approach](angler-key-waterfall.md#fresh-java-route-from-marins-ballad-to-d4)
through the forest and Tal Tal Heights. He takes the cave door in `$17`
to `$0A:$B6` and walks east into `$B7`. The paid lesson leaves zero rupees,
song mask `$05` and selection 2 through the final checkpoint. The starting
inventory is the Hookshot, Feather, Bracelet and Ocarina.

PyBoy reproduced the paid exit from a staged lesson and the same `$B4`
jump from (111,85) to (124,46). `IndoorsBFB` defines the exit to `$D4`.
In a separate probe, walking into the `$17` door reached `$0A:$B6 (80,124)`.
A stationary jump followed by Right and a moving Feather jump both left
Link west of the crystal at cell `$25` in `$B7`. From the same ROM
checkpoint, supplying a sword and pressing A changed the cell from `$DD`
to `$0D` and let Link walk east to X=92. The indoor sword branch at
`$00:161A–163A` explicitly handles object `$DD`. The Java replay ends at
this crystal with the Feather and Bracelet equipped.

The warp alternative also requires prior travel. In a fresh ROM probe
where only `$95` had been visited, stepping into its warp returned Link to
`$95 (104,112)`. The destination lookup at `$19:5DC1–5DCD` skips
unvisited rooms, including `$01` at Turtle Rock. The joined replay stops
at the mountain crystal. The sleeping entrance and the paid reload remain
covered by the separate [entrance checks](tal-tal-flame-shooter.md#paid-frogs-song-and-turtle-rock-across-sessions).

| SHA-256 scope | Digest |
| --- | --- |
| Minimal Java executable route source at `c802678f` | `dd894f6b417a7780c74de7fe3985bb8e469abced0a1f6205976585f043ab6f51` |
| PyBoy probe transcript | `aec8daf1ee30d89fa74033d4b6600bc622c91e8791dd8e7f1b2231877e010848` |
| English DX v1.0 ROM | `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60` |

From `java/` with the ROM configured, run the focused checks.

```sh
./gradlew test --tests '*SignpostMamuRouteTest' --tests '*MamuLessonTest' \
  --tests '*TurtleRockEntranceTest' \
  --tests '*EaglesTowerRouteTest.exteriorUnlockThroughEarnedRewardsAndLadderDescent'
```

### Post-D7 equipment branch through the mountain caves

The expanded Signpost replay shares the fourteen clues, the 300-rupee
lesson, and the route to the B7 crystal with the minimal branch. Its
initial setup adds the level-one sword, ten Bombs, Pegasus Boots, and
the Mirror Shield to the four maze items. The Bracelet and Ocarina
keep their original menu slots. The fixture starts with nine full hearts,
the existing debug-start Flippers, 300 rupees and Marin’s Ballad. Mamu’s
lesson still debits all 300 rupees and changes the song mask from $04
to $05, with Frog’s Song selected. The route retains that selection
through the last checkpoint.

After the initial placement at the first sign, the Java branches advance
by controller inputs. The expanded branch equips the sword in the
inventory, cuts B7 cell $25 from $DD to $0D, pushes the east and south
blocks and takes the stairs into $B8. It crosses into $B9, takes the
stairs into $BA, and continues east to $BB. Link re-equips the Feather,
jumps diagonally onto the far lip of the pit and walks out to overworld
$18 at (104,18). The minimal branch keeps its intact-crystal and
blocked-jump checks.

The BB exit lands on an enclosed eastern shelf. From Y=58, held Right
ends at X=108 beside the $C8 column and held Left ends at X=68 against
the cliff. Held Down stops at Y=64. The ROM probe reproduced these limits.
A Feather jump from the shelf and a staged ROM Boots-and-Feather attempt
also stayed on the shelf. A bounded ROM search from BB's west entrance
using directions and Feather jumps did not reach BC, whose alternate
exit would land east of the $C8 column. Backtracking via the B6 door
and the $26 ladder reached $16, where the west seam stopped Link at
(20,104) against $C8. PyBoy reproduced that stop, including after a bomb
and a Feather jump. The $17 north seam also reached $07's lower ledge,
where upward travel at X=104 and X=120 stopped at Y=106, below the
entrance to the proven westbound cave.

The connected Signpost replay therefore ends on the $18 shelf. The
existing Eagle’s Tower exterior route still reaches the western approach
and sleeping head. The paid-song entrance test and separate ROM head
probe still reach $07:$5D. A continuous Signpost-to-western-mountains
and D8 connection remains open.

The [PyBoy cave driver](../../tools/flame-shooter/post-d7-cave.py)
stages $17 at (56,64) with a level-one sword and Feather, then runs
continuously by controller. It compares the crystal mutation, cave room
order, BB pit exit, and $18 shelf limits. The B9 alignment and the BB jump
setup use engine-specific inputs. The staged ROM flame driver reproduced
the shield block, crossing to (96,39), and exit to $03 at (72,80).
The separate ROM head driver cleared the head on tick 1768 with 24 health
and entered D8. The separate staged $13 driver opened the bombable
entrance and reached $1F:$FE, then stopped at its exact X=135 assertion
with X=134 and Y=90. The staged runs do not measure continuous route or
frame parity.

| SHA-256 scope | Digest |
| --- | --- |
| Java Signpost replay source | `023ef605e933702b13cd11037dc64bfe6fa3ad5011cdf1f6b28877e158f12351` |
| PyBoy $17 through $18 driver | `550afb6fff919853cdc18a07dd881a8ae58e878d2ee625762e34ad58aedfda3a` |
| PyBoy staged flame driver | `51dfa82a7fe1cffe83d32658e03549a47e776357bbedf46f6ac350987a5b27b2` |
| PyBoy staged head driver | `9ab6a47b0f656cccb97e23b73b63ed27c697c46bbf7676b5ddc952670b0d9374` |
| English DX v1.0 ROM | `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60` |

With the ROM configured, the focused Java suite ran nine checks.

```sh
# From java/
./gradlew test --tests '*SignpostMamuRouteTest' --tests '*MamuLessonTest' \
  --tests '*TurtleRockEntranceTest' --tests '*FlameShooterCaveTest' \
  --tests '*EaglesTowerRouteTest.exteriorUnlockThroughEarnedRewardsAndLadderDescent'

# From the project root
/tmp/ladx-dungeon-py312/bin/python tools/flame-shooter/post-d7-cave.py /path/to/azle.gbc
```

### Controller replay from revival to Tal Tal Heights

The [Java input recording](../../java/src/test/resources/rooster/mabe-flight.tsv)
starts immediately after dismissing the revival dialog in `$1F:$E4`.
The setup uses the Mabe revival equipment, a level-two bracelet on A
and the ocarina on B with Frog’s Song already learned and selected.
The recording uses controller input through the endpoint. Its SHA-256 is
`b49ec498feb6133b62ad803a48e90cef1af6efb35c94c1748865a4b6609c9f2e`.

The replay checks the follower flag and exactly one loaded `$D5` at each
arrival. There were 23 room transitions after revival. Frames are
relative to dismissal of the award dialog.

| Frame | Room | Observation |
| --- | --- | --- |
| 4, 149 | `$1F:$F4`, `$00:$92` | Follower survived the underground scroll and return warp to Mabe. |
| 3034 | `$00:$63` | Follower survived the raccoon's forest redirect from `$51`. |
| 4858–5183 | `$00:$44` | Link lifted the rooster at (10,89) and flew across the `$E8` pit field to (155,42). |
| 5822–6268 | `$00:$46` | Link released the rooster, pulled the `$20` rock at cell `$41`, then lifted the same rooster again. |
| 6945, 7238 | `$00:$36`, `$00:$26` | Link left the palm room and reached Tal Tal Heights with the active follower. |
| 7570, 8280 | `$00:$25`, `$00:$24` | Link lifted at the `$25` arrival, flew west through the foothill room and released before scrolling into `$24`. |
| 8754 | `$00:$24` | Link lifted again at (148,74). Holding Up for 180 frames left Link at (148,74) with the rooster still carried. The room data places solid tree and cliff tiles to the north of that approach. |

The [staged PyBoy check](../../tools/rooster/checkpoints.py) loads
production rooms via the house exit with the follower and bracelet supplied.
It reproduces the pit crossing and the blocked northbound approach in
`$24` on English DX v1.0. In `$46`, the first bracelet press near
the rock selects the rooster in both engines. In the original ROM,
releasing it switches entity status to active on the release frame and
the rooster is back at (30,72) after the recorded wait and movement.
On `bf85bad6`, Java put it in generic throw motion and left it stunned at
(119,73) at the corresponding checkpoint. Bank `$14:53BE–53F4` selects
active handler state two, and bank `$19:5A0D–5A9D` controls its release
arc and return to following. With that branch corrected, Java reaches the
same (30,72) checkpoint and the connected replay lifts the rooster again.

The room `$24` obstruction is specific to the tested approach. The connected
recording ends there. The existing cave replay still verifies both
flights and pickup in `$0A:$7A` from the staged `$7B` entrance.

### Foothills branch through the Tal Tal cave door

The [mountain cave inputs](../../java/src/test/resources/rooster/tal-tal-cave.tsv)
branch after action 121 of the revival recording, with Link carrying the
rooster in overworld $25. Link flies west along the lower edge, releases the
rooster, and clears the rocks with the Bracelet. He follows the cliff-side
route back through $26 and east into $27, then climbs to $17. The $E1 door
at cell $23 in `Overworld17` warps to $0A:$B6 at (80,124). He reaches
(80,83) alive at controller frame 9132 after revival, with the follower
flag and one loaded rooster throughout the recorded room arrivals. The
original Bracelet-and-Ocarina setup and the separate $24 recording are
both exercised by `RoosterRouteTest`.

The connected replay ends at the first cave encounter. It enters $B6
with four health units. Continuing straight north through the encounter
was fatal at (74,90). Turning east from (80,83) was also fatal, at (80,91).
These are bounded attempts with the original equipment. The representative
probe staged a level-one sword at the same Mabe start. That enabled the
introductory owl in $80, and the existing input recording diverged in the
forest even when the owl dialog was cleared by controller. A separate
probe staging the prior owl completion also diverged, so neither sword
probe establishes a connected cave result.

The verified Signpost route uses the same $17 door and crosses east from
$B6 into $B7. In $B7 the $DD crystal at cell $25 requires a sword slash
on the documented passage. The earlier sword-equipped cave recording
takes $B8, $B9, $BA and $BB, then exits onto the enclosed $18 shelf. The
room tables also place an alternate $BC exit at (136,18), east of the
shelf obstruction. The link was unverified in the Mabe recording. The Bird Key
cave entrance itself is $0A's cell $67 door,
which warps to $0A:$7E at (96,124). `MapLayout10` places $7D west of
$7E, $7B north of $7D, and the key room $7A west of $7B. The staged
flight reference above covers the last crossing and award.

The joined Java input SHA-256, for the first 121 lines of `mabe-flight.tsv`
followed by `tal-tal-cave.tsv`, is
`0e18cd38c14650627c3e27d23f6c33a50cf9ca749add433e7beacd289e31f9a6`.
The replay used English DX v1.0 with SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.

The staged [PyBoy cave driver](../../tools/flame-shooter/post-d7-cave.py)
again cleared the $B7 crystal with the sword and returned from $BB to
(104,18) in $18. Its east, west and south shelf limits were X=108, X=68
and Y=64. It starts at the $17 door with sword and Feather and supplies
an independent cave reference for the route beyond the connected checkpoint.

### Staged room $17 approach to Bird Key pickup

The [Java case](../../java/src/test/java/linksawakening/app/SignpostMamuRouteTest.java)
and [original-ROM controller driver](../../tools/rooster/bird-key-from-room-17.py)
each start once in overworld $17 at (56,64). The setup supplies an active
rooster, level-one sword on A, Roc's Feather on B, Pegasus Boots and the
level-two Power Bracelet in the subscreen, and Flippers. The Angler's
Tunnel waterfall is already drained (overworld $2B status bit $10, which
selects `Overworld1BAlt`). Java starts at 112 health and PyBoy at 72.
PyBoy redirects the house exit during bootstrap to load the production
$17 room. All movement, equipment swaps, damage, room transitions,
flights and the pickup after that setup come from controller inputs.
The Mabe revival branches still run with their original equipment and
recordings. They are separate from this $17-to-pickup run.

| Checkpoint | Observed in Java and PyBoy |
| --- | --- |
| $17 cell $23 → $0A:$B6 | The real $E1 entrance lands at (80,124). |
| $B7 cell $25 | The sword changes the crystal from $DD to $0D. The block passage leads to $B8, then $B9, $BA and $BB. |
| $BB → $18 → $BB → $BC | The Feather jump takes the shelf exit at (104,18). Up re-enters $BB. A charged Boots dash crosses east and a second dash clears the obstacle inside $BC. |
| $BC → $18 | The room exit lands at (136,18), east of the shelf's $C8 barrier. `IndoorsBBC` supplies that warp. |
| $18 → $19 → $1A → $1B → $1C → $0C → $0B → $0A | Swim east, climb the $E0 ladder in $1C through the south seam of $0C, then cross west by the bridges. |
| $0A cell $67 → $0A:$7E | Approach the eastern cave door from below and enter at (96,124). |
| $7E → $7D → $7B → $7A | Walk around the $7E walls, equip the Bracelet through the subscreen, and fly around the $7D block field to the north passage. Release before scrolling into $7B. Lift again for the two final crossings. |
| $7A | Bird Key count becomes one and indoor-B room status gains bit $10. PyBoy ends at (68,58) with status $90. |

The cave adjacency follows `MapLayout10`. Both runs use the Signpost
approach to the $B7 crystal. Enemy movement and input timing differ
between engines. In Java, after entering $7B and lining up at (104,112),
the rooster is near (107,128). Link steps back toward it before lifting
and holds Up longer on the resulting flight. PyBoy lifts from (104,112)
after aligning from its (108,127) arrival. These are gameplay checkpoints
with independent controller inputs.

The pickup-only driver at `22593dde` had SHA-256
`118f5d67b412581e2ddabf753a0f79aec3890c9af864072a1c5b984513c321f8`.
The English DX v1.0 ROM SHA-256 is
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.

### Bird Key cave exit through Eagle’s Tower entry

The [Java case](../../java/src/test/java/linksawakening/app/SignpostMamuRouteTest.java)
continues from the same room $17 setup above. The
[return recording](../../java/src/test/resources/rooster/bird-key-return.tsv)
starts at the $7A pickup, flies back through $7B and $7D, and exits through
$7E. Link goes east over the bridges, descends the $0C waterfall ladder,
swims through $1C, and crosses $F9 and $FA to the eastern shelf of $1D.
The [original-ROM driver](../../tools/rooster/bird-key-from-room-17.py)
continues from its own $17 run through the same shelf with independent
controller timings in PyBoy 2.8.1. Both runs retain the Bird Key and have
an active rooster at the shelf. Each engine uses its existing $17 setup once.

| Shared checkpoint | Java | Original ROM |
| --- | --- | --- |
| $7A key awarded | (74,59), 76 HP | (68,58), 36 HP |
| $7E exit to overworld $0A | (120,112), 76 HP | (120,112), 36 HP |
| $FA exit to overworld $1D | (120,80), 56 HP | (120,80), 24 HP |

Java continues through $1E and caves $80–$82 to the upper $1F shelf,
then takes the other $1E cave through $83–$87. It takes a pit hit at the
$86→$87 seam and lifts the rooster as Link returns to the room’s arrival
point. From the $87 exit in $1F, the northeast cave leads through $8C,
$8D, $9A, and $8E to overworld $0F. Link reaches the tower in $0E from the east with
4 HP and retains that health through entry.

| Java tower checkpoint | Observation |
| --- | --- |
| Closed tower approach | At (36,97) beside rock $20 in cell $51, with layout bit $10 clear. |
| Real Bird Keyhole | Pull the rock away with the Bracelet and push Up from (24,97) into $54 at cell $41. Link stops at (24,90) and room status gains $10. |
| Opening settled | Cell $25 becomes door $E1 and cells $35 and $45 become ladder $77, as defined by [Overworld0EAlt](../../LADX-Disassembly/src/data/rooms/overworld_a.asm#L697). The Bird Key and the following rooster are present. |
| D7 entry | Walk east, climb the ladder and dismiss the dungeon title. Link is indoors in map $06, room $0E, at (80,124), with the opened layout, Bird Key and follower flag retained. |

The rooster flag stays set at entry while entity $D5 is absent from the
dungeon. The original [follower loader](../../LADX-Disassembly/src/code/bank1.asm#L2052)
skips indoor maps below $0A. The original
[D7 instrument completion handler](../../LADX-Disassembly/src/code/entities/bank3.asm#L3504)
clears `wIsRoosterFollowingLink` after the Organ pickup sequence. The Java
recording stops at entry. The PyBoy comparison covers gameplay checkpoints
through the $1D shelf. The
[separate D7 follower check](eagles-tower-entrance-route.md#rooster-departure-at-the-organ)
stages that follower flag at the D7 approach and follows it through the Organ,
the overworld return and re-entry, and a Java save and reload.

All 11 focused Java tests passed with the English DX v1.0 ROM. Run this
command from `java/` with the ROM configured.

```sh
./gradlew test --tests '*SignpostMamuRouteTest' --tests '*RoosterRouteTest' \
  --tests '*BirdKeyEntranceTest'
```

Run the original-ROM comparison from the repository root.

```sh
python tools/rooster/bird-key-from-room-17.py /path/to/azle.gbc
```

| File | SHA-256 |
| --- | --- |
| Java post-pickup mountain recording, 197 actions | `ffd18161e0e536006da3268344e70f253743624eda9a4702906bee89dc554cbe` |
| Integrated Java test source, including $17 approach and tower inputs | `76484a8e5117a1e3299825f5bdcb0fb56216525aab7d56579ac1386c68d63f9a` |
| Original-ROM driver through the $1D shelf | `abc9e091317f3ef58ccd9b2b953e0d6269f64768cbd5633feb494e0a1302158a` |
| English DX v1.0 ROM | `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60` |
