# Dungeon traps and enemies source audit

The initial audit recorded source locations and existing engine behavior.
The implementation and verification notes below cover the laser dispatch
change and the two real-room tests.

## Handler and room references

The [handler table](../../LADX-Disassembly/src/code/entities/_handlers.asm#L58)
supplies the entry labels. All 19 addresses match the local `azle.sym` from
the same disassembly revision. The rooms below are indexed from the disassembly's
[Overworld](../../LADX-Disassembly/src/data/entities/overworld.asm),
[Indoors A](../../LADX-Disassembly/src/data/entities/indoors_a.asm),
[Indoors B](../../LADX-Disassembly/src/data/entities/indoors_b.asm) and
[Color Dungeon](../../LADX-Disassembly/src/data/entities/color_dungeon.asm)
entity streams. Room numbers and bank addresses are hexadecimal.

| Type | Bank and entry label | Room table and IDs |
| --- | --- | --- |
| `$2A` Laser | [04:6C61 LaserEntityHandler](../../LADX-Disassembly/src/code/entities/04_laser.asm#L44) | Indoors A CB. Indoors B 03, 04, 1F, 20, 21, 25, 40, 53, 56 |
| `$2B` Laser Beam | [15:75D6 LaserBeamEntityHandler](../../LADX-Disassembly/src/code/entities/15_laser_beam.asm#L7) | Spawned by Laser |
| `$E2` Flame Shooter | [15:4D43 FlameShooterEntityHandler](../../LADX-Disassembly/src/code/entities/15_flame_shooter.asm#L10) | Indoors A EE |
| `$9E` Fireball Shooter | [07:711C FireballShooterEntityHandler](../../LADX-Disassembly/src/code/entities/07_fireball_shooter.asm#L4) | Indoors A 15, 60, 68, 89, 99, B9, CC, D0. Indoors B 08, 10, 1B, 5E, B7 |
| `$52` Tractor Device | [04:6824 TractorDeviceEntityHandler](../../LADX-Disassembly/src/code/entities/04_tractordevice.asm#L19) | Indoors A 26, CA. Indoors B 5C |
| `$53` Reverse Tractor Device | [04:6824 ReversedTractorDeviceEntityHandler](../../LADX-Disassembly/src/code/entities/04_tractordevice.asm#L20) | Indoors A 53 |
| `$51` Knight | [04:69AE KnightEntityHandler](../../LADX-Disassembly/src/code/entities/04_knight.asm#L1) | Indoors B C6 |
| `$91` Anti-Kirby | [06:423A AntiKirbyEntityHandler](../../LADX-Disassembly/src/code/entities/06_anti_kirby.asm#L1) | Indoors B 01, 04 |
| `$BD` Vire | [18:69FC VireEntityHandler](../../LADX-Disassembly/src/code/entities/18_vire.asm#L2) | Indoors B 3A, 4A, 4C, 57 |
| `$F3` Hopper | [36:5FA2 HopperEntityHandler](../../LADX-Disassembly/src/code/entities/bank36.asm#L5268) | Color Dungeon 0B, 14 |
| `$F2` Flying Hopper Bombs | [36:5FA2 FlyingHopperBombsEntityHandler](../../LADX-Disassembly/src/code/entities/bank36.asm#L5267) | Color Dungeon 0B, 0D, 10 |
| `$B2` Beetle Spawner | [15:750D BeetleSpawnerEntityHandler](../../LADX-Disassembly/src/code/entities/15_beetle_spawner.asm#L1) | Overworld 89 |
| `$F9` Hardhit Beetle | [36:4CB6 HardhitBeetleEntityHandler](../../LADX-Disassembly/src/code/entities/bank36.asm#L2202) | Color Dungeon 00 |
| `$F5` Bouncing Boulder | [36:5B5E BouncingBoulderEntityHandler](../../LADX-Disassembly/src/code/entities/bank36.asm#L4547) | Spawned at runtime in the Color Dungeon. Spawning contexts occur in rooms 00, 03, and 0C |
| `$A8` Wrecking Ball | [07:6007 WreckingBallEntityHandler](../../LADX-Disassembly/src/code/entities/07_wreckingball.asm#L5) | Eagle's Tower room 16 on fresh progress. The room loader uses the saved ball location |
| `$32` Iron Mask's Mask | [03:5B88 IronMasksMaskEntityHandler](../../LADX-Disassembly/src/code/entities/bank3.asm#L3053) | Spawned when Link removes the mask from Iron Mask. Indoors A 63 is one parent room |
| `$D8` Thwomp | [19:57B4 ThwompEntityHandler](../../LADX-Disassembly/src/code/entities/19_thwimp_thwomp.asm#L342) | Indoors A 1E, 1F |
| `$D9` Rammable Thwomp | [19:558B ThwompRammableEntityHandler](../../LADX-Disassembly/src/code/entities/19_thwimp_thwomp.asm#L10) | Indoors A AA |
| `$D7` Thwimp | [19:56C5 ThwimpEntityHandler](../../LADX-Disassembly/src/code/entities/19_thwimp_thwomp.asm#L201) | Indoors A DC, DD |

The Beetle Spawner's child uses type `$B2` too. Hardhit Beetle has a separate
handler and room entry.
[Child spawn](../../LADX-Disassembly/src/code/entities/15_beetle_spawner.asm#L27)

## Production integration findings at the audit baseline

- `RoomLoader` reads ROM entity streams. `RoomLoadCoordinator` passes the
  loaded snapshot and ROM collaborators to `RoomEntityRuntimeBuilder`.
  `EntityRoomInitialization` installs the handler families and initializes
  the room slots.
  [RoomLoader](../../java/src/main/java/linksawakening/world/room/RoomLoader.java#L203),
  [RoomLoadCoordinator](../../java/src/main/java/linksawakening/world/room/RoomLoadCoordinator.java#L349),
  [EntityRoomInitialization](../../java/src/main/java/linksawakening/world/entity/EntityRoomInitialization.java#L95)
- The laser parent, sensor and beam already tick in `EntitySlotPipeline`.
  Registry support alone is an incomplete inventory of implemented behavior.
  [Laser dispatch](../../java/src/main/java/linksawakening/world/entity/EntitySlotPipeline.java#L914)
- `IronMaskHandler` registers the living enemy, type `$24`. The existing
  hookshot path already spawns type `$32` as a separate entity. The
  disassembly gives the detached mask its own handler for presentation and
  item-grab processing.
  [IronMaskHandler](../../java/src/main/java/linksawakening/world/entity/handler/IronMaskHandler.java#L14),
  [Hookshot spawn](../../java/src/main/java/linksawakening/world/entity/EntityProjectileController.java#L571),
  [Detached mask handler](../../LADX-Disassembly/src/code/entities/bank3.asm#L3053)
- The Wrecking Ball depends on persistent room state and an explicit load-time
  spawn. Reading the room's entity stream alone will miss it.
  [Saved location default](../../LADX-Disassembly/src/code/bank1.asm#L377),
  [Room loader spawn](../../LADX-Disassembly/src/code/bank0.asm#L7375)

## Audit baseline verification

The room references come from static source inspection. No new tests,
production room replays or emulator comparisons were added for this audit.
With `LA_ROM` set to English DX v1.0, `./gradlew spotlessApply` passed.
The existing `EntityRuntimeLasersTest`, `IronMaskRuntimeTest`, and
`EntityRuntimeHookshotTest` passed all 10 focused tests. The full
`./gradlew test` gate passed 3,118 tests, with zero failures and one skipped
OpenAL live test.

## Implementation and real-room coverage

Types `$2A` and `$2B` now dispatch through `EntityHandlerRegistry`. The
handler owns the existing parent, sensor and beam callbacks. Room setup still
prepares each slot's role. The registry runs the callbacks between the same two
stages that bracketed direct dispatch in the slot pipeline.
[LaserHandler](../../java/src/main/java/linksawakening/world/entity/LaserHandler.java)

`DungeonTrapRoomTest` loads the room streams through `RoomSession` and reads
the ROM through `TestRom.open()` via the room fixture. It covers sensor movement,
beam spawn, travel and the eight-point Link damage event in Eagle's Tower
`06:03`. It also covers the standard hookshot removing the Iron Mask's mask
in Angler's Tunnel `03:63`. The detached mask appears at the hookshot head
with a ROM-backed sprite definition. Both cases run against real room
collision, using scripted Link coordinates at the entity-frame boundary.
[DungeonTrapRoomTest](../../java/src/test/java/linksawakening/world/room/DungeonTrapRoomTest.java)

The first baseline probe aimed below the laser at `(64,120)`. The beam
disappeared after `(66,112)` without a damage event. The first mask probe
sampled after one frame and missed the odd-slot target. The final scenarios aim
along the beam's horizontal path and exercise both hookshot slot parities.
Those scenarios passed against the baseline Java dispatch before the move.


With `LA_ROM` set to English DX v1.0, `./gradlew spotlessApply` passed.
The focused Gradle test selection covered `DungeonTrapRoomTest`,
`EntityRuntimeLasersTest`, `IronMaskRuntimeTest` and both test classes
matching `*EntityRuntimeHookshotTest`. It passed 31 tests with zero failures
or skips. The full `./gradlew test` gate passed 3,120 tests, with zero
failures and one skipped OpenAL live test.

## PyBoy state comparison

PyBoy 2.8.1 used the English DX v1.0 ROM and an empty in-memory save. The setup
followed the house-door redirection used by the Slime Eye capture. It replaced
the four warp entries with dungeon map `06`, room `03`, spawn `(80,96)`,
cleared the house entity statuses and positioned Link at the door. The ROM
loader populated the dungeon slots. After the transition settled, the probe
cleared Link's invincibility once and held his position at `(52,96)` with zero
X/Y speed each frame. Entity slots, timers and RNG ran normally after room
entry. This was an injected room visit. [PyBoy warp setup reference](../../tools/slime-eye/capture.py)

| Checkpoint | Baseline Java room tick | PyBoy observation |
| --- | --- | --- |
| Beam spawn | Frame 26, slot 15 at (72,96) | Sample 23, slot 15 at (72,96) |
| Four live ticks after spawn | X 68, 64, 60, 56 at Y 96 | X 68, 64, 60, 56 at Y 96 |
| Fifth live tick | Beam removed with 8 points of Link damage | Beam removed with 8 in the health subtraction buffer |

The comparison aligns at beam spawn. The frame numbers use different entry
points and the sensor has an existing trajectory discrepancy. In PyBoy its
first step was from `(72,96)` to `(56,96)`. The existing Java direction-1
step uses `(-6,+14)`. Java's movement table and sensor collision behavior
remain as they were at the audit baseline. No mask or pixel comparison was
performed.

## Remaining scope

The detached mask's weapon-grab follow-through remains open. The Flame
Shooter, Fireball Shooter, Knight, Anti-Kirby, Vire,
Hopper, Flying Hopper Bombs, Beetle Spawner, Hardhit Beetle, Bouncing Boulder,
Thwimp and both Thwomp types retain their audit status. The wrecking ball
and pillars have a [subsequent gameplay and save verification](dungeon-puzzle-entities.md#eagles-tower-ball-and-pillars).

The [tractor device follow-up](bottle-grotto-entrance-torches.md#fresh-route-through-the-power-bracelet) covers the Bottle Grotto pull and a staged Key Cavern reverse-device check.

## Beetle spawner follow-up

Overworld room `$89` loads the invisible `$B2` spawner. Bank `$15:750D`
counts frames with Link in the proximity window on both axes and searches
slots 4 down to 0 every 64 eligible frames. The spawned beetle starts
toward Link. Bank `$15:757F` handles its movement, collision and later
random direction changes. Sprite pairs come from ROM label
`BeetleSpriteVariants` at `$15:7577`.

The ROM-backed room test holds Link near the loaded spawner, observes a
moving child, and applies a sword box overlapping both. Only the child
takes damage. A second case keeps Link outside the window for 144 frames
and observes no child. These checks use controlled Link coordinates.

For the PyBoy comparison the opening-house exit was redirected to room
`$89` at (40,40) with an empty save. The room loader placed the parent in
slot 1 at (104,96). Holding Link at (100,90) with zero X/Y speed advanced
the parent's counter from 0 to 64 and produced a beetle in slot 4 at
(104,96), with transition and background-collision countdowns of 24 and
32. Sixteen ticks later the beetle was at (99,88). The Java room test
checks the slot and both positions. Later random turns and framebuffer
timing remain unmeasured.

## Turtle Rock hole filler

The four Turtle Rock rooms with entity `$B1` are `$32`, `$4D`, `$50` and
`$5A`. Bank `$07:510C` starts movement after 16 consecutive ticks of
contact with a held direction. New directional presses steer the next grid
step. At each aligned position the filler lays object `$0D`. It continues
over physics flags `$0B`, `$50` and `$51`. On stopping it scans for the
last two flags in rooms using trigger `$0E`.

In PyBoy, a redirected house exit loaded map 7 room `$4D`. Link was
placed at (116,64) beside the filler at (104,64). Holding Left and
changing to Up, Left and Down just before the three corners filled every
gap. On input frame 399 the filler stopped at (24,112) and the event flag
was set. After 90 more frames the chest occupied packed location `$28`.
The Java gameplay check uses the same start and turns at the same
coordinates. It verifies all 12 floor cells and the chest. In room `$5A` the redirected warp landed at (132,80). Steering through
23 lava cells completed the PyBoy puzzle on input frame 748. After 90 more
frames the dropped key occupied slot 15 at (40,60). The Java gameplay
check steers the same cell sequence and detects the dropped key.
Neither route traverses the dungeon from its entrance.
