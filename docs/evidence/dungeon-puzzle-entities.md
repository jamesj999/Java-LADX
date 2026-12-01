# Dungeon puzzle entity inventory

The audit followed all 800 room entity pointers in the English DX v1.0 ROM
(MD5 `07c211479386825042efb4ad31bb525f`). The four pointer tables start
at `$16:4000`, `$16:4200`, `$16:4400`, and `$16:4600`.
For each room, the scan read the type byte of each two-byte definition up to
the `$FF` terminator. All 59 definitions for the requested types matched the
[disassembly entity lists](../../LADX-Disassembly/src/data/entities) by type
and room.
Room IDs below refer to the entity pointer tables. A multiplier gives the
number of definitions in that list.

| Type | Handler source | Static room entries |
| --- | --- | --- |
| `$06` Pushed block | `03_pushed_block.asm` | Runtime spawn |
| `$45` Boulders | `15_boulders.asm` | Overworld `$14`, `$15` |
| `$46` Moving block, left top | `15_moving_block.asm` | Indoors A `$61`, Indoors B `$16` |
| `$47` Moving block, left bottom | `15_moving_block.asm` | Indoors A `$61`, Indoors B `$16` |
| `$48` Moving block, bottom left | `15_moving_block.asm` | Indoors A `$61` |
| `$49` Moving block, bottom right | `15_moving_block.asm` | Indoors A `$61` |
| `$64` South Face Shrine door | `18_south_face_shrine_door.asm` | None |
| `$69` Moving block mover | `18_moving_block_mover.asm` | Indoors A `$61`, Indoors B `$16` |
| `$8A` Tile glint shown | `bank36.asm`, shared entry at `$36:6E1F` | Indoors A `$63` |
| `$8B` Tile glint hidden | `bank36.asm`, shared entry at `$36:6E1F` | Indoors A `$67` |
| `$8C`, `$8D` Raisable blocks | `06_raisable_block_unused.asm` | None |
| `$97` Divable water | `19_divable_water.asm` | Overworld `$D9` ×2, `$EA` |
| `$9A` Flying tiles | `07_flying_tiles_spawner.asm` | Indoors A `$C3`, `$D6`, Indoors B `$13` |
| `$9D` Liftable statue | `19_liftable_statue.asm` | Indoors A `$B2` ×2, `$BB`, `$BD` ×2, `$C2`, `$C8`, `$C9`, `$CE` ×2, `$CF`, `$D0` ×2, `$D5` ×2 |
| `$A7` Smashable pillar | `07_smashablepillar.asm` | Indoors B `$14`, `$15`, `$18`, `$19` |
| `$B1` Hole filler | `07_holefiller.asm` | Indoors B `$32`, `$4D`, `$50`, `$5A` |
| `$E7` Kanalet Castle gate switch | `15_kanalet_castle_gate_switch.asm` | Indoors B `$C3` |
| `$EF` Red rotoswitch | `36_rotoswitch.asm` | Color Dungeon `$08`, `$0A` ×4, `$0F` ×2 |
| `$F0` Yellow rotoswitch | `36_rotoswitch.asm` | Color Dungeon `$08` |
| `$F1` Blue rotoswitch | `36_rotoswitch.asm` | Color Dungeon `$08` ×2, `$0A` ×5, `$0F` ×2 |

The [dispatch table](../../LADX-Disassembly/src/code/entities/_handlers.asm)
marks both raisable block entries unused. It maps the two glint types to
consecutive labels at the same address. The Angler’s Tunnel cascade routine
at `$1A:7111` is called from the Master Stalfos handler. Using the keyhole
in Overworld `$2B` spawns type `$5F` and sets the private state that selects
the cascade path in that handler.

## Pushed block runtime path

In the disassembly, the object collision route in bank `$02` reaches the
`$06` spawn at `$02:53FB`. `EntityInitPushedBlock` at `$03:516E`
checks background collision after the initial movement dispatch and queues
the rumble on success. `PushedBlockEntityHandler` at `$03:5249`
handles moving contact and settlement. The native source also has branches
for overworld tombstones, including room `$77`, and for indoor room `$C7`.

The room object streams contain explicit pushable-block entries in the
following indoor rooms. These are candidates for runtime spawns based on
object data. They do not establish that every block can move from its
initial location.

- Indoors A `$04`, `$07`, `$27`, `$2F`, `$46`, `$49`, `$4C`, `$50`, `$68`, `$6A`, `$6C`, `$6E`, `$71`, `$81`, `$87`, `$8C`, `$91`, `$94`, `$B7`, `$CB`, `$EA`, `$F0`.
- Indoors B `$14`, `$15`, `$18`, `$1C`, `$24`, `$29`, `$2E`, `$40`, `$47`, `$48`, `$49`, `$4D`, `$4F`, `$50`, `$7D`, `$95`, `$AB`, `$B7`, `$BD`, `$C7`, `$C8`, `$CD`, `$DF`, `$EB`, `$F2`, `$F4`, `$F7`.
- Color Dungeon `$02`.

Java's existing indoor push enters through `RoomDoorInteractions`, which
allocates a transient entity and replaces the source object after a successful
push. `RoomPuzzleController` advances the entity, uses
`EntityBackgroundMechanics.resolvePushedBlockLinkContact` to request Link
position restoration on collision, and releases the slot after settlement.
The Tail Cave `$04` test now checks release of the same slot that held the
moving block, alongside its existing assertions for settlement, shutter
changes, and sound order. The test supplies position, direction and collision
bits directly to the room interaction API. Bottle Grotto `$2F` already has
production room tests for the two-block staircase trigger.

With `LA_ROM` set to the English DX v1.0 ROM, `./gradlew spotlessApply`
completed and the focused room test class passed all 48 tests.
The full `./gradlew test` gate reported 3,118 passed and one skipped.

This change adds test coverage and source evidence. Gameplay for the other
entities, native tombstone and `$C7` paths, and emulator comparisons remain
outstanding.

## Implementation

| Entity | Production path and verification |
| --- | --- |
| `$06` pushed block | Extended the existing indoor push path for Richard's Villa (map `$10`, room `$C7`). Pushing replaces the source with `$BE`, blocks Link during motion, and uses signed half-pixel movement. The test checks the first leftward step, the rumble, the `$A6` destination, slot release, and Richard's existing warp to `$11:$D8`. |
| `$45` boulders | The room spawner and bouncing child use the descending slot allocator. The three bounce speed tables and sprite pairs come from bank `$15`. The Tal Tal Heights `$14` test checks the highest available slot, spawn position constraints, bounce jingle, altitude, and release. |
| `$46–$49`, `$69` moving blocks and mover | The shared mover state and each block's inertia run in descending slot order. Sprite pairs and mover handle and rod OAM entries come from bank `$15` and bank `$18`. The Angler's Tunnel `$61` test closes both pairs, grabs the handle using the B-slot bracelet, checks the first pixel of motion on the eleventh pull frame and the rumble, then tests retraction and closure. |
| `$EF–$F1` rotoswitches | The combat hit starts the timed rotation. The Color Dungeon room event counts blue switches and routes to the key, shutter, or chest effect for `$08`, `$0A`, or `$0F` respectively. The `$0F` test hits both red switches and checks the solved sound and the chest at `$28`. Two ROM-free tests cover the `$0A` distance rule and the room-specific rotation sequence. |
| `$E7` Kanalet Castle gate switch | The floor switch sets the layout-change flag for Overworld `$79`. The indoor entity locks motion, rumbles, shakes the screen, requests dialog `$039`, persists its indoor completion bit, and releases its slot. The `$14:$C3` test checks the timing and effects, loads the alternate exterior object stream, and confirms that the entity clears on re-entry. |

The five room tests use the production room/session APIs and the ROM opened
through `TestRom.open()`. They supply Link coordinates and input or collision
registers at the room boundary. The rotoswitch test uses the production sword
collision resolver.

## Emulator observations

PyBoy 2.8.1 ran the English DX v1.0 ROM. Each isolated probe used the boot and
house-exit procedure from [the Key Cavern tool](../../tools/key-cavern/live.py).
The house warp records and exit pose were redirected in WRAM, and the house
entity statuses were cleared before departure. Each destination loaded through
the original room loader.

- Richard's Villa `$C7` used six leaves, a Link pose of `($83,$18)`, and
  ordinary left input. The source changed from `$A7` to `$BE` on the spawn
  frame. The first motion frame changed X from `$78` to `$77` and wrote
  motion block `$02`. On motion frame 33 the destination changed from `$0D`
  to `$A6` and slot `$0F` cleared. The next frame released the motion block.
- Angler's Tunnel `$61` used a B-slot bracelet and a settled grab pose of
  `($78,$22)` before ordinary B and Down input. The handle started at
  Y `$1A`, reached `$1B` on pull frame 4, and all four blocks moved inward
  on pull frame 11 in both the native probe and the Java room test. The
  native blocks and handle returned to their resting positions after release.
- Color Dungeon `$0F` used a B-slot sword and two injected Link poses facing up
  before ordinary B presses. The native targeted red switch followed variants
  `1, 6, 7, 8`, its row and column turned, and the diagonal switch waited.
  Two red-switch hits left all four switches blue and resolved the native
  room event. Java checks the same room solution through combat and verifies
  the chest object.
- Kanalet Castle `$C3` fixed Link at `($88,$70)` over the switch. The
  overworld status bit set on switch press frame 24. The native timer went
  from `$20` to `$30` after 32 frames, shake began the following frame at
  `-1`, and 48 frames after the `$30` write the entity cleared and the
  dialog opened. The Java test checks these relative timings and both
  persistence bits.
- Overworld `$14` spawned the first observed child in slot `$0F` at
  `($88,$10)`, then bounced and released the slot. Java reproduces the
  allocation and bounce lifecycle. The probes did not align RNG seeds or
  the emulator's scanline register, so the exact trajectories remain unverified.

The shared [house route](../../tools/opening/house-route.tsv) also completed
in Java and PyBoy through checkpoint 22. Both finished in overworld `$A2` at
`($58,$52)` with the shield and full health. The RGB555 comparison found
8 identical checkpoints and 14 with differences, with a maximum of 358
pixels at checkpoint 22. The final entity snapshots differ in the butterfly's
position. The route SHA-256 is
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
The individual dungeon probes compared state and timing, with no pixel
comparison for their sprite or background output.

## Face Shrine entrance

Overworld `$AC` (Southern Face Shrine) has a fixed `$E3` doorway to map
`$16`, room `$8F`. The Face Key opens the level-six entrance in overworld
`$8C`. Entity `$64` has no static placement. Its handler increments
`wScrollXOffset` every fourth interactive frame. [Room records](../../LADX-Disassembly/src/data/rooms/overworld_b.asm)
and [entity $64 handler](../../LADX-Disassembly/src/code/entities/18_south_face_shrine_door.asm).

In `$8C`, upward contact with keyhole physics checks `wHasFaceKey`.
Zero opens dialog `$234`. A nonzero value starts entity `$28` in door-opening
mode and ORs `$10` into the room status. Link retains the key.
The four rising stages use the bank-$19 tile and attribute draw lists,
then change the collision objects in columns 1–5 of rows 0–3.
[Collision and flag write at $02:6F9D–703B](../../LADX-Disassembly/src/code/bank2.asm)
and [opening sequence at $19:6841–6A39](../../LADX-Disassembly/src/code/entities/19_animate_dungeon_door_opening.asm).

The saved bit selects `Overworld8CAlt` and `RoomGBCOverlay8CAlt`.
The alternate stream supplies the door at `$33` and warp to map `$05`,
room `$D4`. The last live draw gives tile (6, 5) attribute 1. On reload
the lower-left quadrant of object `$E7` uses attribute 0 from the room's
table at `$25:7C00`. [Object loader at $00:31D3](../../LADX-Disassembly/src/code/bank0.asm)
and [overlay loader at $20:6DC6](../../LADX-Disassembly/src/code/bank20.asm).

The headless test walks Link into the keyhole with and without the key.
It positions Link on the doorway approach in the same live room, walks
into level six, saves, and checks the raised entrance in a fresh session.
The debris sprites spawned during the rumble are outside this implementation.
[FaceShrineEntranceTest](../../java/src/test/java/linksawakening/app/FaceShrineEntranceTest.java).

## Gate and remaining work

With `LA_ROM` set to the English DX v1.0 ROM, `spotlessApply` passed and
the focused gate passed all 67 tests. Both rotoswitch unit tests also passed
through `romFreeTest` without a ROM. Full `./gradlew test` passed with
3,125 passed, zero failures or errors, and one skipped OpenAL live pacing
case. The 986 scene comparisons in that suite were identical within their
tested scope. Generated symbols were checked against the local `azle.sym`.

The overworld tombstone and enemy-recoil branches of `$06` remain open.
The full-room tests cover the Angler's Tunnel mover and Color Dungeon
`$0F`; the Eagle's Tower mover and the complete `$08` and `$0A`
rotoswitch solutions remain unverified. Boulder contact damage and exact
sprite timing remain unverified.

The [Face Shrine statue](#face-shrine-statue-and-south-shutter) opens the
south shutter with a bracelet throw. The [flying-tile rooms](#flying-tile-rooms-in-the-original-game) now resolve their Java room events. The [paired glint puzzles](#anglers-tunnel-glint-sequences) now drive both D4 room events. The [Angler Key waterfall route](angler-key-waterfall.md)
now reaches the dungeon and repeats the crossing after reopening the save. The audit found no shipped room definitions for the
raisable blocks `$8C/$8D` and their dispatch entries are marked unused.
They were skipped. The [hole-filler routes](dungeon-traps-enemies.md#turtle-rock-hole-filler)
and [dive entrances](d4-d5-bosses.md#catfishs-maw-dive-approach-and-fishermans-passage)
now have separate gameplay evidence.

## Flying-tile rooms in the original game

The spawner at `$07:7410` waits 128 updates. It then reads the placed
entity’s X to select a row in `Data_007_741F`, spawning a Facade child
for each of 16 coordinates. The child's initial Y-dependent terrain
selection comes from the parent. All three authored rooms use 48 frames
between spawns. Bank `$04:554A` replaces the underlying object when the
tile begins to rise. The kill-all check at `$02:6008` reads each occupied
slot's current options, including overrides written by a spawn handler.

Checking live options also exposed a pickup initialization issue. In PyBoy,
Bottle Grotto room `$34`'s hidden rupee and Key Cavern room `$54`'s hidden
heart both had options `$1B` and private state 3 equal to 2. The original
initializer at `$03:4F24` ORs `$11` into their loaded options `$0A`.
Writing `$11` alone made both items block kill-all events in Java. The
Bottle Grotto key and Key Cavern chest route regressions reproduced this
until the initializer preserved the ROM flags.

A PyBoy run on English DX v1.0 redirected the opening-house exit into
each room, starting with an empty in-memory save. The probe restored
health and held Link at (80,112) after the first tile appeared. It
sampled the new child, its terrain selector, the room object and the
room-event latch after each frame. Frames below start at the redirected
exit input. Each row includes all 16 successful spawns.

| Map and room | First and last spawn frames | First and last raw XY | Last exposed object | Event resolved at frame |
| --- | --- | --- | --- | --- |
| Face Shrine `$C3` | 203–923 | (24,64), (104,64) | `$AE` | 1055, drop-key event `$81` |
| Face Shrine `$D6` | 199–919 | (56,48), (72,96) | `$0D` | 1030, shutter event `$21` |
| Eagle’s Tower `$13` | 202–922 | (24,48), (56,112) | `$1D` | 1026, shutter event `$21` |

All three final landing cells held tile object `$DA` on the spawn frame.
The room events completed after the last tile left play.

A separate room `$D6` run staged the entrance at (24,32) and equipped a
level-one shield on B. From frame 110 the only input was held B until
frame 1450. Link survived with all 24 health and the event resolved at
1045. Releasing B and walking Down for 28 frames, Right for 59 and Up
for 44 (two released frames after each input) took Link through the
north shutter into `$D0`. After the scroll he stood at (79,127) with
24 health. Position and health were untouched after entry in this run.
Key collection in `$C3` remains outside these probes.

### Java room and control checks

On English DX v1.0, the room tests saw all 16 measured coordinates in each
wave. The first tile spawned 128 updates after spawner initialization and
the rest followed at 48-update intervals. Each cell still contained `$DA`
on its spawn frame. After the wave, the exposed objects and tile-map
columns matched the source draw data. The room event stayed pending
while a spawner or child occupied a slot. The Eagle’s Tower and Face Shrine
shutters opened, and collecting the dropped C3 key through the room pickup
handler set the room’s collection bit.

Separate D6 contact checks placed Link against a flying child. An exposed
hit dealt four health units. Shield contact produced jingle `$09` with
zero damage. Both contacts replaced the child with rock fragments.
The game-loop route started at (24,32) with a level-one shield equipped on B.
Holding B through the wave and walking Down, Right and Up reached D0 with
24 health. These checks cover staged room entry. C3 key collection used a
positioned pickup, and exact impact frames and pixel parity were unmeasured.

The fresh-game opening replay cleared all 22 checkpoints and reached
overworld A2 at (88,82) with the shield and 24 health. Route SHA-256
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
[Room checks](../../java/src/test/java/linksawakening/world/room/FlyingTileRoomsTest.java),
[shield route](../../java/src/test/java/linksawakening/app/FlyingTileShieldRouteTest.java),
[opening inputs](../../tools/opening/house-route.tsv).

## Angler’s Tunnel glint sequences

In English DX v1.0, bank `$36:6E1F` handles the visible hint in room
`$63` and the hidden target in room `$67`. Both index the same five-step
coordinate tables at `$36:6DB7` and `$36:6DCB`. The overworld inventory
loader selects the sequence at `$01:4419–4422` from the low two bits of
the random byte ORed with the frame counter. A PyBoy hook on `$01:4419`
fired as the opening-house exit loaded overworld room `$A2`. Opening and
closing the Start subscreen there produced no further draw.

A controlled PyBoy run entered both rooms through a redirected opening-house
warp, once for each seeded sequence. The probe placed Link at the target,
then on ordinary floor between visits. Holding him on the first tile for
eight frames advanced exactly once. Stepping away and returning to that
same tile reset progress to zero. The table records the order subsequently
accepted in both rooms. Positions use raw Link coordinates.

| Selector | First | Second | Third | Fourth | Fifth |
| --- | --- | --- | --- | --- | --- |
| 0 | (88,64) | (120,48) | (120,80) | (40,80) | (40,48) |
| 1 | (40,48) | (120,80) | (88,64) | (40,80) | (120,48) |
| 2 | (40,80) | (120,80) | (40,48) | (120,48) | (88,64) |
| 3 | (88,64) | (40,80) | (120,48) | (40,48) | (120,80) |

On the fifth correct tile the entity slot cleared and the room effect
executed in all eight runs. Room `$63` began with event `$29`. Room
`$67` began with event `$A9` and replaced object `$1B` at room location
`$18` with staircase `$BE`. These are original-ROM observations. The
probe supplied Link’s positions and did not traverse the staircase.

The Java room-session regression reproduces all eight orders, the held
and wrong-tile edges, the visible and hidden target variants, the temporary
four-sprite glint, and both room effects. A separate game-loop run starts
in the authored room `$67` with flippers and a level-one sword. Direction
and sword inputs complete pattern 0 among the Water Tektites. Link walks
onto the revealed stairs and arrives in side-view map `$03`, room `$1F`.
The comparison covers puzzle state and effects. Frame-by-frame sprite
alignment and a continuous dungeon approach remain unverified.
[Java regression](../../java/src/test/java/linksawakening/world/room/AnglersTunnelGlintTest.java)

The opening-house replay completed all 22 checkpoints (route SHA-256
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`).
Map, room, Link position, dialogue flag and shield matched the stored
PyBoy observations at 21 checkpoints. At checkpoint 21 Java had X75
and PyBoy X76. Both exited into room `$A2` at (88,82) with the shield.
The Java per-frame trace matched the prior opening-house capture.

On the original puzzle branch, the added overworld draw changed subsequent shared RNG on the longer
BowWow rescue recording. With the original inputs through checkpoint
210 (prefix SHA-256
`6772eb2118f191cd6614554f18529b0f402f76e6a61870b6595e0538a9e3e14a`),
Java completed checkpoint 155, then died in overworld room `$52` at
(36,93), frame 20562. The integrated develop comparison had completed
checkpoint 210. [Prior rescue results](rescue-forest-approach.md)

### World-load seed and fresh rescue comparison

The next world-load handler calls `ClearLowerWRAM` at `$01:442B`.
The cleared range includes `wRandomSeed` at `$C13D`. The glint
sequence at `$FFB9` survives. A PyBoy hook on the opening house exit
observed the seed and sequence at four points. The setup moved Link to
the house door and removed the opening NPCs before the Down input.

| Bank 01 PC | CPU frame | Seed | Glint selector |
| --- | ---: | ---: | ---: |
| `4419` before GetRandomByte | 72 | 0 | 0 |
| `4422` before the selector write | 72 | 43 | 0 |
| `442B` before ClearLowerWRAM | 73 | 43 | 3 |
| `442E` on return | 73 | 0 | 3 |

Java now keeps the chosen pattern across indoor warps and clears the seed
before the destination entities run. Adjacent-room scrolls preserve the
seed. In the controlled D4 input route, Link visits the upper lane before
moving right to the second tile, avoiding a Water Tektite that knocked
him onto the wrong tile on the earlier route.

With the seed correction alone, the previous fresh rescue controls died
during checkpoint 42, after Octorok recoil at the beach forced Link out of
his eastward lane. Holding B during checkpoints 41 and 42 keeps the shield
raised on the Java approach. The ROM columns retain their original inputs
and durations. Both games reach the return through room `$43` at
checkpoint 211 at (104,44) with 20 health. The previous integrated Java
build died there with the earlier controls. The game still models the
host scanline as zero. Enemy paths and combat timing differ.

With only those two input changes Java reached the Tail Cave beetles and
died during checkpoint 464. In the current route Java also raises the
shield on the rightward approach, lines up at X109 with the flipped second
beetle, and closes in with the sword. The ROM uses its earlier combat
recording. Java collects the Feather at checkpoint 489 and enters Moldorm’s
arena at 613 with 16 health. At 635 Link is at (136,66) in a transition.
Checkpoint 636 sees him in the basement (`$1A`). Timed inputs there run
through checkpoint 662 before the upward movement goal stalls at 663.
PyBoy was still in the arena at (91,111) at checkpoint 636. At 663 the
boss was gone and Link had 32 health. The uninterrupted Java run has yet
to earn the Cello on this revision.

The 899-row route SHA-256 is
`13a35f1731a661e3ef46466be19e22f3b6cfe02bcc9cd4840d6f0b3e6fa5ca5c`.
The Java trace, including the stalled movement attempt, has SHA-256
`2998b2c75fe869bee33e82f04946aeac07b0c77554bbb53c1c5ed1b442218e93`.
The fresh PyBoy run through 663 used prefix SHA-256
`956f478ab1a6f850858b79cebb000a673319bddc33a9b2acb064f213c9825059`
and produced trace SHA-256
`370ebceb633f78239365cb8a749c716b950c352bca82b039046e732fbed414a8`.
The opening-house trace remained byte-identical to the previous Java run.
The first 21 checkpoint images matched it exactly. The overworld exit
image differed by 239 pixels after the world-load seed correction.

## Eagle's Tower ball and pillars

On English DX v1.0, the loader spawns the unique ball from the saved room
and coordinates at `$DB6F–71`. Fresh progress gives room `$16`, slot 15,
at `($50,$27)`. The authored room stream also loads the mover, owl statue
and two moving blocks. [Room entity streams](../../LADX-Disassembly/src/data/entities/indoors_b.asm)
and [dynamic spawn at $00:3820](../../LADX-Disassembly/src/code/bank0.asm#L7371).

PyBoy loaded each room through a redirected opening-house exit. For the
pillar checks, the saved ball position, Link's approach and the equipped
bracelet were seeded before pressing B to lift and pressing B again to
throw. These are separate controlled encounters. All positions and state
bytes below are hexadecimal.

| Indoor B room | Pillar slot | Pillar X,Y | Throw direction | Observed room status after impact sequence |
| --- | --- | --- | --- | --- |
| `14` | 0 | `58,40` | Right from `40,40` | `A7`, ball fell into the pit and returned to room `16` |
| `15` | 1 | `48,40` | Left from `60,40` | `AF` |
| `18` | 0 | `58,50` | Right from `40,50` | `A2` |
| `19` | 0 | `48,50` | Right from `30,50` | `AC` |

The pillar flag is bit `$20` in each observed status. In room `$19`, seeding
the previous count to three produced `$DB72=04` and `$DB6B=04` after the
ROM cutscene. The intact and collapsed layout tables resolve the east exit
of room `$21` to `$22` and `$2B`, respectively.
[Ball handler](../../LADX-Disassembly/src/code/entities/07_wreckingball.asm),
[pillar handler](../../LADX-Disassembly/src/code/entities/07_smashablepillar.asm)
and [map layouts](../../LADX-Disassembly/src/data/maps/layouts.asm).

The Java room-session test moves Link between throw checkpoints, carries
the ball through four adjacent-room loads, breaks each pillar once and
uses the new east exit of `$21`. The game-loop test starts at the west
door in `$15` with three saved pillars. Bracelet and direction buttons
carry the ball through the scroll into `$14`. Link is positioned at the
west-side throw checkpoint before the second bracelet press. Reopening
the disk save in a fresh session preserves the missing pillar, recovered
ball, count and tower flag. [Room-session regression](../../java/src/test/java/linksawakening/world/room/EaglesTowerPuzzleTest.java)
and [game-loop regression](../../java/src/test/java/linksawakening/app/EaglesTowerGameplayTest.java).

Java renders the ROM ball and shrinking pillar sprites, plays impact
sounds and shakes the room. The falling dust, debris and exterior collapse
cutscene remain open. The tests do not trace an uninterrupted dungeon
entrance-to-collapse route through the mover, obstacles and enemies, or
compare the scroll and impact frames pixel by pixel.

The Java opening-house replay completed 22 checkpoints, ending outdoors in
room `$A2` at (88,82) with the shield and 24 health. The route SHA-256 was
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.

## Face Shrine statue and south shutter

Indoor A room `$BD` on map `$05` has event byte `$2B` at
`DungeonEventsTable + $BD` (`$14:40BD`). Its object stream places `$F1` at
`$74`, the two-tile south shutter, and its first two entities are statues
at ROM pixel coordinates (40,64) and (120,64).
[Event table](../../LADX-Disassembly/src/data/events/dungeons.asm),
[room objects](../../LADX-Disassembly/src/data/rooms/indoors_a.asm#L5093)
and [entity list](../../LADX-Disassembly/src/data/entities/indoors_a.asm#L1129).

The level-two bracelet pull enters lifted status `$07`. Release sets
status `$05` (active), state 2, and directional throw speeds.
The statue handler breaks it on an XY collision or a negative Z byte.
It allocates up to six harmless pieces in free slots while the source
slot is still occupied, issues noise `$29` and two poofs, then clears
the statue. Rubble inherits impact Z, ignores walls, and expires on
negative Z after moving. The door trigger requires event bits `$0B`
and a collided object in `$35–$3C` on either axis. The room effect
`$20` opens the shutters.
[Bracelet, impact and rubble](../../LADX-Disassembly/src/code/entities/19_liftable_statue.asm),
[release](../../LADX-Disassembly/src/code/bank14.asm#L1214)
and [shutter effect](../../LADX-Disassembly/src/code/events.asm#L181).

**Controlled setup.** PyBoy ran the English DX v1.0 ROM with a blank save.
The opening-house exit warp was redirected to map 5, room `$BD`, the
house actors cleared, and Link placed at the exit to invoke the ROM loader.
After the room settled, Link's position (55,64), left facing, B-slot bracelet
and level 2 were staged. Java used a new headless game, debug teleport to
the same coordinates, and the same equipment. Both runs then used only
buttons. Positions and frame counts below are decimal.

| Input and observation | Java and PyBoy |
| --- | --- |
| Left 4 frames, B 3, continue B with Right 8, release both and wait 20 | Left statue reaches full carry. The right statue stays in place. |
| Right 30, Down 23, tap B for 1 | Southward throw from Y 87. Link's X was 83 in Java and 81 in PyBoy. |
| Wait 10 frames after release | Six rubble pieces at Z 10. PyBoy sets the resolved flag on this frame with the shutter still closed. |
| Wait another 25, then Down 80 | The left shutter tile changes from `$37` to `$8C`. Link exits south into room `$C5` in both games. |
| Separate floor throw from the same pickup, Right 1, B 1, wait 18 | Six pieces inherit Z `$FF`, rise to zero on the next frame, then expire. The south shutter stays closed. |

The comparison covers the room interaction and destination. The two-pixel
approach difference remains, and the runs did not compare framebuffer or
sound output. The separate fresh-game Java opening replay completed all 22
house-route checkpoints and reached overworld `$A2` at (88,82) with the shield
and 24 health. Route SHA-256
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
[Game-loop regression](../../java/src/test/java/linksawakening/app/FaceShrineStatueGameplayTest.java)
and [opening inputs](../../tools/opening/house-route.tsv).
