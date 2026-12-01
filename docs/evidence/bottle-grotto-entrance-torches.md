# Bottle Grotto entrance torches

A fresh PyBoy 2.8.1 replay of the historical BowWow rescue route, the
[swamp extension](bowwow-follower-spawn-height.md), and the 19-row
`tools/opening/bottle-grotto-torches-rom-extension.tsv` completes 942
checkpoints using controller input. Checkpoint 923 is inside the entrance
(`$01:$36`), at ROM position (80, 124) with the dungeon title open. The new
suffix dismisses the title, enters `$01:$31`, equips powder to B, lights both
torches, and passes through the east shutter. Checkpoint 942 is in
`$01:$32` at (10, 74), with 28 health units and 16 uses of powder remaining.

A controlled Java run started in overworld `$24` at (10, 48) with the
rescued BowWow, clock 135, 28 health, four hearts, the level-one sword and
shield, sword on A, feather on B, powder and shield in the first two
backpack slots, inventory cursor 1, and 18 uses of powder. It restored the
native story flags at that checkpoint. The last 16 swamp rows and all 19
torch rows then ran with controller input, including the dungeon entrance
warp, and reached the same final position, health, and ammunition. Both
torches (`$34`, `$35`) change from `$AB` to `$AC` 15 ticks after their
respective powder uses. The shutter tile at `$39` changes from `$3B` to
`$0B` nine ticks after the second ignition.

The `$36` to `$31` scroll saves entry Y 128 in both engines. Live Y after
completion is 127 in PyBoy and 128 in Java. PyBoy still has cached Up at
the native completion hook (`$02:790E`). Both reach the first powder pose
at (68, 74). The controlled Java start has a different global clock and
Spark phase. The comparison covers the entrance and torch gate from
these arrivals.

```sh
cat tools/opening/bowwow-rescue-route.tsv \
    tools/opening/bowwow-swamp-rom-extension.tsv \
    tools/opening/bottle-grotto-torches-rom-extension.tsv \
    > /tmp/ladx-bottle-grotto-torches.tsv
python tools/opening/capture.py --route /tmp/ladx-bottle-grotto-torches.tsv \
    --output /tmp/ladx-bottle-grotto-torches
```

| Input sequence | SHA256 |
| --- | --- |
| Rescue and swamp prefix | `435d580976592c05816d4f8a1be1620651402aee490c29282248b23178a94474` |
| Torches extension | `559c6c7fb3844525853e9b0da45b73b3f90ff01f76ddabdcd9d349c8cb785a98` |
| Combined route | `11e624c2732966b0f57fb02fe94645ea32a45b8fcd62442600580f5cb2a5ec0c` |

## First small key

Append `tools/opening/bottle-grotto-first-key-rom-extension.tsv` after the
torches extension. Its ten controller rows defeat the aggressive and
evasive Stalfos in `$01:$32` and collect the falling key. The fresh PyBoy
run completes 952 checkpoints, ending at frame 89837 in `$01:$32` at
(12, 63), with 28 health units, 16 powder, and one small key. The same
suffix from the controlled Java arrival reaches the same endpoint with
the same resources. Both spawn the key entity (`$30`) at (40, 60) after
the enemies die. The enemy trajectories and their death times differ.
The native run also drops a Guardian Acorn, which remains uncollected.

The event byte for this room is `$81` in
`LADX-Disassembly/src/data/events/dungeons.asm`. The spawn routine at
`$02:5425` uses X `$28`, Y `$3C`, and initial Z `$70` for the Bottle
Grotto key.

| Input sequence | SHA256 |
| --- | --- |
| First key extension | `57e483180d5635dd37bbdeaa5303874d776ee11114acb57333972728ef8bc3a6` |
| Combined route through the first key | `62598ff65a62adbce19dab03c29e83f5c760cf65078fef6526e38332361acc54` |

## First crystal switch

In room `$01:$33`, walking into the switch from below stops Link before
the switch without damage. The crystal's entry in
`LADX-Disassembly/src/data/entities/physics_flags.asm` is
`2 | ENTITY_PHYSICS_HARMLESS`. Its handler calls
`PushLinkOutOfEntity_15` at `$15:4341` and starts the switch animation on
a weapon flash at `$15:4358`.

The Java switch lacked the harmless flag. The replay lost four health
units and recoiled from (89, 77) to (90, 90) before the first sword press,
leaving Link in `$33` with the blocks untoggled. With the ROM flag restored,
controlled Java stops at (89, 73), and PyBoy at (87, 73), with 28 health.
The sword changes the block state from 0 to 2 in both. Both advance to
`$01:$34` at (10, 73) with 28 health, 16 powder, and one small key.

The six rows below follow the first-key route. Fresh PyBoy completes 958
checkpoints at frame 90354. The complete sequence SHA256 is
`2cfae8d85623087a0e62ac4fdbc34edc1842ff681db2904768e943482f1ccfd4`.

```text
right 185 45
down 14 2
right 77 2
up 20 0
a 1 26
right 100 45
```

The earlier rescue prefix produced byte-identical native frame, checkpoint,
combat, instrument, and King traces over the full 958-checkpoint run.
The prior combined hashes were
`64084871e9f1dc2aa93ff1d7b0680379fcf09404d9795d6cd2453cfc04f635c7` through the torches,
`ef7064ee5cd511e49239bc11ad14efe8e7a4c9b2b5b80b3483f276fae23196d3` through the first key,
and `fd89e1ae144fa16a4e93c5150af31bf6e3bdf1d8bcfb51caa8f42655ae886706` through the crystal.

## Paired blocks and the Hinox approach

Append `tools/opening/bottle-grotto-bracelet-rom-extension.tsv` directly after
the first-key extension. Its 182 rows collect the small-key chests in
`$38` and `$39`, return through `$34` from the south, open the north lock
in `$35`, push both `$2F` blocks, and cross the side-view rooms.
Fresh PyBoy reaches Hinox in `$01:$28` at (80, 110) at checkpoint 1065
and frame 97448 with 20 health units, 20 powder, and two small keys.
The replay uses controller input throughout. The per-row ROM button
overrides are in the rescue prefix.

The route defeats Hinox, collects his Fairy, opens the west lock in
`$21`, lights one torch in `$20`, and defeats both Boo Buddies.
Checkpoint 1134 at frame 102018 is in `$01:$20` at (136, 58)
with Power Bracelet level 1, 12 health units, 19 powder, and one small key.
The previous full-route hash
`b62bfa31c3605e5628d9197748e69d1da0d5e38f1aa4742bc237a410d7f78d9a`
produced byte-identical frame, checkpoint, combat, instrument, and
King traces through checkpoint 1134.

| Input sequence | SHA256 |
| --- | --- |
| Bracelet extension | `c6add4439a3ed7d6c5102d76e91ada4329f1ff2614a7bc7114c8c029f8b830ec` |
| Combined route through the Power Bracelet | `ca982d2a394e5665d2d83b3e41ba7c2166fffdc008fe34e858fc1ccb49987397` |

The earlier 112-row Hinox approach ended at checkpoint 1064, frame 97550,
at (80, 110) with 12 health units. It used suffix SHA256
`e5b439400f7b2f01fb7c2294e30196a6e4b64188882d6b1774b077079e52bd8e`
and combined SHA256
`08074c21885f56a5396e75634ca338ab8e88a7b4e6a3f24f68a479e8c2b953d8`.

Native horizontal contact with the east `$2F` block, starting at (124, 63),
calls `$02:742F` for both collision points (111, 56) and (111, 59).
The shared counter advances twice per frame and allocates the pushed
block at `$02:53FB` on the 32nd contact frame. In a native edge control
near Y 54, each frame's single qualifying probe sees the counter reset.
The clear probe jumps from `$02:6F63` to `$02:7461`.

Java had counted only the first probe. The fixed implementation counts
both contacts and clears the counter on a clear probe. A separate
controlled Java load of `$2F` starts Link at (124, 63), with sword A,
feather B, 24 health, and clock 179. The exact native `left 50 4` row
leaves Link at (113, 63) and the moving block at (97, 64) in both.
Different enemy trajectories require separate controller input for the
west approach. In Java both blocks settle on `$34/$35` and the hidden
stairs reveal. The native route through Hinox's entrance and the
controlled Java block comparison cover separate parts of progression.

## Moving platforms

The `$3F` horizontal platform (`$A3`) and `$3E` vertical platform
(`$A4`) share the native handler at `$07:6358`. They begin with zero
speed and accelerate by one unit every four interactive ticks on
their respective axes. At tick 24 they have moved four pixels and
reach speed 6, which starts the `$6A` turnaround countdown. The
subpixel position keeps advancing at the current speed during the
countdown. A rider's horizontal position follows the platform delta,
and the rider's Y is set to platform Y minus 16.

Java previously dispatched only `$A5`, the pressure-activated platform.
The new dispatch runs the autonomous cycle for `$A3/$A4`. From the
controlled `$2F` arrival above, ordinary input takes the revealed stairs
to `$3F` at (136, 16) with 20 health. The side-view inputs below carry
Link upward on `$A4` from Y 95 to Y 48, then ascend the ladder to
`$2C` at (120, 112) with 16 health. Standard movement from there reaches
Hinox in `$28` at (80, 111). The fresh native route reaches (80, 110)
via the same rooms. The two arrivals have separate enemy timing.

```text
down 60 3
left+b* 175 35
none 1 36
left+b 38 16
left+b 31 16
none 1 150
left+b 38 16
up 100 55
```

Replaying the revised forest controls (base `de3e447d…`) and the same four
extensions produces combined SHA-256
`31fce2c66bd067e646949e775bffde69885ac379b04ac362e3679789ee5e0fa4`.
PyBoy again reaches checkpoint 1064 at frame 97550 with no RAM injection.
The full 97,551-row frame trace and the checkpoint, combat, instrument and
king tables match the previous ROM run byte for byte. This version uses
96 explicit per-row ROM overrides.

Both automatic platforms also decode their shared four-sprite display
list at `$07:6348`. The catalog test checks the offsets, tiles, and
attributes against the user-supplied ROM.

## Power Bracelet in Java

A separate controlled Java arrival loads map `$01` room `$20` with Link
at the native pre-powder pose (92, 99), facing Down, with sword A, powder
B, 20 health, 20 powder, and clock 124. Both Boo Buddies start from the
room loader's ordinary entity state. The first powder use lights the
southern torch, which makes both enemies sword-vulnerable. The inputs
below defeat the enemies, reveal the chest, and collect Power Bracelet
level 1 at (136, 58) with 28 health and 19 powder. The chest approach holds Right nine ticks longer to align from Java’s
post-fight position.

```text
b 1 25
up+a* 73 8
left+a* 68 20
up+a* 118 12
left+a* 58 16
right 78 2
down 31 2
right 16 2
up 6 2
a 1 45
a* 480 44
```

## Continuous Java approach to Hinox

The 150 rows in `tools/opening/bottle-grotto-hinox-java-continuation.tsv`
start from a controlled Java overworld `$24` arrival at (10, 48),
facing Down, with clock 135, 28 health, Sword A, Feather B, 18 powder,
an inventory cursor on slot 1, and rescued BowWow following Link.
The usual house intro ran first. Room status flags came from the
native pre-swamp rescue state. The dungeon phase uses normal controls
continuously through the crystal and key rooms, both push blocks,
both side-view platforms, and the dungeon corridor to Hinox.

At local tick 9616 Java reaches `$01:$28` at (80, 111) with 8 health
and two keys. Hinox is active at (88, 48). The fresh native approach
reaches (80, 110) with 20 health. The Java run through the Hinox
entrance and the controlled chest check in `$20` have separate starts.

| Input sequence | SHA256 |
| --- | --- |
| Java controlled swamp-to-Hinox continuation | `afeebf61c733ef308678b0958b6cccdd8bfe7767553923b085adb081d6b5cd9b` |

### Hinox charge timeout

The state 3 handler at `$06:50CE–$5102` clears the state on timeout,
applies motion, and then tests Link's displacement and motion state.
The range on each axis is −24 through +23. The successful proximity
branch increments the current state, sets the timer to `$4F`, and
writes the growl to the wave channel. The recurring bounce uses the
jingle channel.

PyBoy CPU hooks set the input state at `$06:50CE` in the loaded
Hinox room and sampled the result at `$06:5102`. Hinox was at
(88, 48) with zero speed and Link had default motion at Y 48.
These are controlled probes.

| Timer in | Link X minus Hinox X | State out | Timer out | Wave out |
| --- | --- | --- | --- | --- |
| `$00` | +24 | `$00` | `$00` | `$00` |
| `$00` | −24 | `$01` | `$4F` | `$16` |
| `$01` | +24 | `$03` | `$01` | `$00` |
| `$01` | −24 | `$04` | `$4F` | `$16` |

Java now reproduces the timeout reset, proximity branch, and audio
channels. `HinoxMotionTest`, `EntityRuntimeHinoxTest`, and
`GameplayRouteTest` passed together (21 tests). A continuous Java
clear of the fight remains unverified.

### Bracelet use in the east corridor

The native run continues by equipping the Bracelet to B, returning to
`$21`, killing the Keese, lifting the five pots in the eastern corridor,
and crossing into `$22` at (10, 48) with 20 health, 19 powder and one
small key. The native route enters with switch state `$02`, which
raises `$DB` across the west approach. A separate controlled PyBoy
entry with state `$00` reaches the room's crystal and changes the state
to `$02` using the sword. The next chest and the path to Genie remain
unverified in this controller replay.

In a controlled Java `$21` arrival at (104, 57), facing Up, with
12 health, clock 247, and level-one Bracelet on B, the matched input
`up 4 2; b 1 0; b+down 12 18; b 1 45` lifts and throws the first
pot. The pot at room location `$26` becomes object `$0D` and the
carried-entity flag clears after throwing.

## Native replay

```sh
cat tools/opening/bowwow-rescue-route.tsv \
    tools/opening/bowwow-swamp-rom-extension.tsv \
    tools/opening/bottle-grotto-torches-rom-extension.tsv \
    tools/opening/bottle-grotto-first-key-rom-extension.tsv \
    tools/opening/bottle-grotto-bracelet-rom-extension.tsv \
    > /tmp/ladx-bottle-grotto-bracelet.tsv
python tools/opening/capture.py --route /tmp/ladx-bottle-grotto-bracelet.tsv \
    --output /tmp/ladx-bottle-grotto-bracelet
```

## Fresh replay on the 899-checkpoint rescue

The four extensions above, appended to the current
[rescue route](rescue-forest-approach.md#fresh-rescue-through-the-hideout),
give SHA-256 `bcfc1ddf568c9f80db05e4cc7eb1755c22d1c7ef6f178214d306c0a6a91b35e0`.
PyBoy 2.8.1 completes 1,190 checkpoints from a fresh English DX v1.0 game.
It ends in `$01:$20` at (136,58) with the Power Bracelet, 12 health,
19 powder and one small key. The 56 extra rescue checkpoints consume zero
ROM frames. All 1,134 previous checkpoint states match at their new indices.
All 102,019 per-frame records and the complete combat, instrument and Moblin
King traces are byte-identical to the earlier run.

Before the [equipment input correction](room-44-feather-landing.md#fresh-replay-of-the-missed-west-exit-2026-12-01),
fresh Java on the recorded rescue revision first diverged in **room** at checkpoint 918. At 917, both have
32 health in overworld `$44`, with Java at (67,84) and PyBoy at (64,73).
After `left+b 72 56`, Java is still in `$44` at (54,97) while PyBoy has
crossed into `$43` at (148,73). Start the next comparison on the approach
to this west exit. Java later reaches overworld `$24` at checkpoint 1059
and completes 1077 at (25,42) with 12 health. It dies there on frame
96002 at (22,42). These last checkpoint numbers count the fixed-duration
controller rows even when the two players occupy different rooms. The
controlled Java Hinox and Bracelet runs described above start separately.

To repeat the fresh Java continuation after assembling the TSV above:

```sh
(cd java && ./gradlew captureOpeningRoute \
  -PopeningRoute=/tmp/ladx-bottle-grotto-bracelet.tsv \
  -PopeningOutput=/tmp/ladx-bottle-grotto-java)
```

## Sword Moblin patrol in the small-key chest room

In the 1190-row original-ROM recording, Link enters room `$01:$38` at
checkpoint 1015. At 1017 the sword Moblin (`$14`) stops at (40,109)
while Link is at (103,64). It is still at (40,109) at checkpoint 1020.
On Java revision `9ead3486` the Moblin is already at (60,94) by then.
Link took repeated contact damage and died during checkpoint 1037.

Read-only PyBoy hooks on English DX v1.0 recorded the patrol timeout
on PyBoy frame 94821. At `$07:79D0` the Moblin is in state 1 with
timer 0. On return at `$07:79D6` its state is 0 and its timer is 48.
`IncrementEntityState` returns HL pointing at the slot’s state byte.
The following store writes zero to that byte. Java had interpreted the
increment as a transition straight from patrol to pursuit. It now waits
in state 0, where the guard can detect Link or reverse patrol direction
after the timer runs down.

The later pursuit uses `$07:7A13–7A26`. Once the initial alert has ended,
a moving guard updates its pursuit vector and turns on the same dispatch,
every 16 frames for its slot. The first four vector updates in this room
were on PyBoy frames 94912, 94928, 94944 and 94960. The separate alert
pause continues to face Link each frame. The complete read-only PyBoy
run retained frame-trace SHA-256
`a147806334b499958f6cb4fa66abc04adc9fc425e0cfb36e1c7e862757777569`.

A Java room check started in `$33` at raw (10,63) with sword on A,
powder on B, 24 health and zero small keys. It used the original inputs
from 1010 through 1020 to strike both switches and enter the chest room.
The guard stopped at (40,109) at checkpoints 1018–1020. From (100,64)
Link walked left to X72, advanced to Y104 with repeated sword swings,
then moved left to X57 and up to Y90. The guard died, and an A press
opened the chest, increasing the small-key count from zero to one.
After closing the reward dialog, Link walked down to Y105, right to X124,
up to Y90 and east into `$39` with all 24 health. The original recording
earns its key at 1039, going from one to two, and enters `$39` at 1046.
These fight inputs differ. The Java room check used a staged entry.

### Fresh route through three small keys

On engine revision `ba91a25c`, the combined rescue, swamp, torches,
first-key and bracelet recordings contain 1,231 checkpoints. Replay them in
that order from the opening house. Both captures use controller input
throughout. The Java recording adapts to enemy positions in the forest,
Moldorm and Moblin King fights, and Bottle Grotto. Forty-one additional
checkpoints advance Java alone. The combined route SHA-256 is
`06fd244ca14786907b2ae39428b2b0fb9b7902b21943ecf6f53c967875dd3aee`.
The Java frame trace hashes to
`840eb79a73736da1e025228c08dfa3336bb9a3cbae0b9f25d0c56365fbcf17c8`.
The English DX v1.0 emulator frame trace remains byte-identical to the
1,190-checkpoint run recorded above.

| Checkpoint (one-based) | Java observation |
| --- | --- |
| 940 | Ends the rescue in overworld `$35` at (104,80) with BowWow and 32 health, matching the ROM. |
| 1020 | Enters Bottle Grotto `$36` at (80,124) with 32 health. The ROM has 28 health at the same position. |
| 1047 | Collects the key from (40,60) in `$32` after defeating both Stalfos. |
| 1080 | Opens the chest in `$38` at (57,90) with 32 health. The small-key count goes from one to two. |
| 1104 | Opens the chest in `$39` at (140,58) with 32 health. The small-key count goes from two to three. |
| 1112 | Both engines reach (131,96) after the third key. |
| 1113–1117 | The diagonal Feather jump ends at (115,65) in Java and (110,61) in the ROM. By 1117 Java has fallen and respawned in `$39` with 28 health. The ROM has entered `$34`. |

The remaining fixed-duration inputs finish with Java in `$39` at (28,90)
and the original game at the Power Bracelet in `$20`. The fresh Java
recording verifies progression through the third key.

### Floating powder on the second jump

At checkpoint 1093 both engines have 16 powder and the floating pickup
(`$86`) is at (88,80). On the second eastward Feather jump, the ROM removes
the pickup and its powder count reaches 20 (BCD `$20`) by checkpoint 1094.
Java previously passed through the item and kept 16 powder.

Both floating item types select hitbox `$38` in `HitboxFlagsForEntity`.
At `$06:7B75–7B88` the handler copies the item's position, checks for
at least 12 pixels of Link height in top view and tests contact.
The shared collision routine at `$03:6CA5` uses the item's visual Y.
Java now uses the floating hitbox's vertical offset 12 and extent 8 from
`$00:3AE2`. Replaying the same inputs from the opening house removes
the item and restores 20 powder at checkpoint 1094. Java lands at
(103,77) and the ROM at (104,78). The later return jump still differs.

### Hinox bomb release

Hinox calls the allocator at `$06:51D6`. On success, `SpawnNewEntity`
copies the parent's current X and Y into `hMultiPurpose0/1` at
`$03:64E8–64F4`. Hinox then subtracts 12 from X, copies Y, sets the
bomb's height to 16 and calls the shared throw routine. Charge dust writes
to the same scratch bytes earlier, but the allocator overwrites both.

Read-only PyBoy hooks on the fresh D2 route sampled three throws in
room `$28` at `$06:51DB` (after allocation) and `$06:41F8` (after
child positioning). Parent positions (113,30), (136,49) and (138,46)
produced bombs at (101,30), (124,49) and (126,46), respectively.
Before this fix Java reused a previous charge dust position after a puff.
The regression now moves Hinox between a charge puff and a throw and
checks that the child starts relative to his new position.

### Fresh route through Hinox

The fresh run on engine `107262ad` starts at the opening house and reaches
the room after the Hinox reward without stage setup. It uses the same five
route files listed above. The bracelet extension now includes separate
Java inputs for the return jump, paired blocks and sword fight. The
combined 1,269-checkpoint route hashes to
`cb6e60f95c6cfda7a64c1b58e9b22ab26734d0c230cf2ece1104aa44ed3d8d4b`
and the Java frame trace to
`0cca0eacee127f0de7502f633bb8ab2cfbd6af4b8c6bad1b10ddcb08a1d6f265`.
The full PyBoy frame trace is byte-identical to the previous recording
(`a147806334b499958f6cb4fa66abc04adc9fc425e0cfb36e1c7e862757777569`).

| Checkpoint | Java | Original game |
| --- | --- | --- |
| 1117 | Crossed the pit and entered `$34` with three keys | Same room and keys |
| 1123 | Spent a key and entered `$2F` at (125,94) | (124,94) with two keys |
| 1140 | Pushed both blocks and took the stairs to `$3F` | Takes these stairs at 1145 |
| 1154 | Climbed through both platform rooms to `$2C` at (120,112) | Same room and position |
| 1162 | Entered Hinox's room `$28` at (80,111) with 20 health | (80,110) with 20 health |
| 1207 | Final sword hit, Hinox dying at (84,114), Link at 20 health | Separate fight inputs |
| 1211 | Fairy restored Link to 32 health | Same health |
| 1214 | Took the east shutter into `$29` at (39,104) with two keys | (38,104) with two keys |
| 1226 | Entered `$26` at (126,122) with 32 health | (126,121) with 32 health |
| 1227 | Ends the upward Feather jump at (126,89) | Pulled left to (113,89) |

The two engines' jump velocity and Z traces in `$39` match on all
33 airborne frames before the input adjustment. At landing Java reaches
(112,62), with a later pit pull to (115,65). The ROM lands on safe floor
at (110,61). Two extra frames walking north before the Java jump clear
that edge. A separate trial updated both XY fractions before testing
vertical and horizontal collisions in ROM order (`$00:21A8`,
`$02:6E45`). It changed the first ledge animation's OAM position and
the fresh forest recording stalled at checkpoint 86. That trial was
excluded. The underlying movement difference remains open.

Room `$26` contains entity `$52`, the tractor device, at (24,112).
Its active handler applies a temporary vector to Link and moves other
entities on alternate frames (`04_tractordevice.asm`). On the captured
upward jump the ROM also draws the two northern Keese away from their
starting positions. Java leaves those Keese at (72,48) and (88,64) and
applies no horizontal pull to Link. The native run goes on to collect
the Power Bracelet. Java ends in `$26`.

### Fresh route through the Power Bracelet

The ROM handler starts with a 64-frame rest, then applies force for 256
frames. The device temporarily replaces Link’s velocity to apply the
displacement. Other entity slots move on alternating frames according to
slot parity. A grounded Link caught at the center takes the room’s first
warp. The reverse device pushes outward. [Device handler](../../LADX-Disassembly/src/code/entities/04_tractordevice.asm)

Read-only PyBoy hooks in room `$26` observed the handler start at frame
103636 and the first pull at frame 103700 with Link at (126,109). On the
same first upward jump, Java reached (112,90) and the ROM reached (113,89).
All three Keese ended that jump at (62,61), (74,74) and (104,92) in both
engines. The ROM-backed Java tests separately exercised the center fall
into room `$36` at (80,124) from height 112 and the reverse device’s force
and rest interval in Key Cavern.

The revised Java recording crosses the tractor room, unlocks the westward
route and defeats both Boos. The original ROM input sequence is unchanged.
Both runs start in the opening house and collect the Power Bracelet using
buttons. At checkpoint 1250 both are in the Boo room (`$20`) with one key.
At 1269 the chest dialog has closed and both have the bracelet, one key and
19 powder at (136,58). Java has 24 health and the ROM has 12. Java inventory
was checked directly after the last input. This verifies progression with
separate controls. Framebuffer and audio parity and the other inward-device
rooms remain unverified.

| Recording | SHA-256 |
|---|---|
| Combined route | `7e285ffa467f44c95dc15b05e70929edcb3b145d5c31743d71a4a487e0f0a60d` |
| Java frame trace | `7fe5aaa667f3506890217616386662cbe84cca14b87d1c7dc1f12b309c022dde` |
| Original ROM frame trace | `a147806334b499958f6cb4fa66abc04adc9fc425e0cfb36e1c7e862757777569` |

### Fresh route through the Nightmare Key

Append [the Nightmare Key inputs](../../tools/opening/bottle-grotto-nightmare-key-extension.tsv)
to the five files in the native replay command above. From the opening house,
Java and PyBoy both collect the bracelet, equip it on B, defeat the two Keese
in room `$21` and clear the two pots in the lower east passage. In room `$22`,
Link lifts the pot at location `$54`, uncovers the heart, and throws the pot
north across the ledge at the crystal. This changes the switch from `$02` to
`$00` and opens the way east through room `$23`. The native switch state was
also read directly after the throw in an exploratory run.

| Checkpoint | Java | Original ROM |
|---|---|---|
| 1298, lifting the pot | Heart collected, health 24 → 32, carried pot at (72,106) | Heart collected, health 12 → 20, carried pot at (72,106) |
| 1303, enter the ordered fight | Room `$27`, (120,15) | Room `$27`, (120,16) |
| 1334, chest dialog closed | (136,58), Nightmare Key, one small key, 12 health | (136,58), Nightmare Key, one small key, 8 health |

The four hearts under the row of pots are authored entities. Lifting one
pot reveals only the heart beneath it. The bracelet calls the pickup scan at
`$14:50C3` for objects `$20` and `$8E`. It tests active grabbable slots against
the lifted object's coordinates, clears the hidden state, and sets the
disappearance and collection timers. At `$00:0FAF` the game clears the
vertical pose offset each frame. The upward pull sets it to four at
`$00:211A`, then the carried pot follows Link at his own Y. Before these
changes Java kept the heart hidden and held the pot at (72,110).
[Bracelet routine](../../LADX-Disassembly/src/code/bank0.asm)
and [pickup scan](../../LADX-Disassembly/src/code/bank14.asm).

Both games push blocks in `$27`, hit Pols Voice with a pot, then defeat the
Keese and the Moblin with the sword. Clearing them in load order 0, 1, 2
reveals the chest at room location `$28`. The runs use common controls from
the bracelet through room entry and separate controls during the fight. The
final captures start with fresh game state and use controller input throughout.
Health, enemy trajectories and combat timing differ. Framebuffer and audio
parity for the fight remain unmeasured. [Room entities](../../LADX-Disassembly/src/data/entities/indoors_a.asm)
and [ordered trigger](../../LADX-Disassembly/src/code/events.asm).

| Recording | SHA-256 |
|---|---|
| Combined route | `855650e100c51e038adfe3f687dcb9af48f68240e7a1059f421614fe3aa51ecf` |
| Original ROM frame trace | `ce6b00643ab126a4c9d9728fd51538dbc8979017cce16053a0e411d3defd6950` |
| Java frame trace | `d02a03a770abb46631a5def31e90f2af6806a7584473d5331a2685290852148f` |

### Fresh route to Genie's arena

Append [the arena approach inputs](../../tools/opening/bottle-grotto-genie-approach-extension.tsv)
to the Nightmare Key route above. Link spends the remaining small key on the
east gate in room `$24`. In `$25` he throws pots at the two Pols Voices,
collects the Fairy under a pot and clears the remaining enemies with the sword.
Both engines reveal the northeast stairs and enter the platform passage with
32 health. The recording uses separate controls to finish the Gel fight.

| Checkpoint | Room | Outcome in Java and the original ROM |
|---|---|---|
| 1364 | `$3B` | Link stands on the ladder at (136,64). The platform is at (56,80) and both pots are on the floor. |
| 1366 | `$3B` | The platform carries Link down without a pot. He reaches (59,98). |
| 1374 | `$3A` | Link carries the pot onto the second platform. It sinks to (56,114), with Link at (56,98) and the pot at (56,84). |
| 1377 | `$2D` | Link climbs the west ladder and emerges at (136,32). |

The ROM draws the weighted platform from four OAM entries at `$07:6422`.
Its handler selects a four-tile offset while the private countdown is active.
Standing on the platform outside `$3B` refreshes that countdown to eight after
the draw. It takes a carried object to make this platform descend. The pot
uses the sprite pair at `$19:58D9`. Both tables now load from the player's
ROM. The stationary platform also updates its face on contact and release.
[Platform handler](../../LADX-Disassembly/src/code/entities/07_sideviewplatform.asm)
and [side-view pot](../../LADX-Disassembly/src/code/entities/19_side_view_pot.asm).

At checkpoint 1375 a single B frame releases the pot in Java. In the ROM Link
still carries it at checkpoint 1376. Both take the same ladder. In the boss
approach room, Link equips the Feather, walks along the east and south banks
and jumps north from (80,108) to the center island. He walks to its north
edge and jumps toward the Nightmare Key door. The room data places the door
at location `$04`. [Room layout](../../LADX-Disassembly/src/data/rooms/indoors_a.asm).

Checkpoint 1388 ends in Genie's arena `$2B` with the intro dialog open and
32 health in both games. Link is at (80,128) in Java and (80,115) in PyBoy.
At RGB555 precision, the 160 × 128 playfields match pixel for pixel at
checkpoints 1364, 1374 and 1386 (landing on the center island). At 1366,
68 of 20,480 playfield pixels differ. These comparisons exclude the HUD.
The recording ends before combat.

| Recording | SHA-256 |
|---|---|
| Combined route | `a95327c6dca8a94e5759395a49634070eebb9d26276b8435debe6878657a83e7` |
| Java frame trace | `9ced46e3d59e64a331e3e975a73310291743c8d10a252c4eefa04f2fae26ad23` |
| Original ROM frame trace | `1de245c464d9e37ddf8b944a8968e5cd8d48429305c1a2b896a16593aa4e31e4` |

### Genie's first attack cycle

Append the first 15 checkpoints of [the fight inputs](../../tools/opening/bottle-grotto-genie-fight-extension.tsv)
to the arena approach above. Both fresh runs close the intro dialog, walk north
to activate the bottle, hear Genie's taunt, equip the bracelet on B and cross
the room repeatedly while Genie throws fireballs. Link survives this cycle
with 32 health in both games. The cycle uses the same inputs after entering
the arena. Earlier segments retain the separate combat controls described above.

| Checkpoint | Java | Original ROM |
|---|---|---|
| 1389 | Bottle at (80,48) | Bottle at (80,48) |
| 1391 | Bottle at rest at (80,70) | Bottle at rest at (80,70) |
| 1393 | Bottle at (80,70), Genie at (80,32), taunt open | Same entity positions, taunt open |
| 1403 | Link (80,94), bottle (80,70) | Link (80,112), bottle pursuing him at (97,112) |

In the original handler, reaching the center sets private state 3 and skips
the remaining horizontal movement on subsequent frames (`$04:40C7–4118`).
Java previously kept applying the last Y velocity. It reached (80,127) by
checkpoint 1391 and (80,239) at the taunt. The four-sprite jar, its airborne
shadow, the ten-sprite body and its tail, the appearance sequence and the paired
fireballs now use the display lists selected by their respective handlers.
[Genie handler](../../LADX-Disassembly/src/code/entities/04_genie.asm).

At the northward scroll on checkpoint 1388 a PyBoy hook at `$21:5185`
read room `$2D`, direction 2. At `$21:51A7` it selected `$D0`. By the
palette copy at `$21:425E` the active room was `$2B`. The engine now
uses the departing room for adjacent scroll selectors and the arriving
room for warp selectors. At RGB555 precision, the bottle's 16 × 32 crop
matches all 512 original pixels at both checkpoint 1389 (x72, y16) and
1391 (x72, y38). Looking up the destination room had produced 272 and 283
mismatching pixels in those crops. [Palette routines and selector table](../../LADX-Disassembly/src/code/palettes.asm).

On revision `14a4e48d`, the fight diverged. A separate ROM run stood still after checkpoint
1398 and died on frame 110732. Java remained at full health with those
inputs. After dodging instead, a rightward sword strike in PyBoy stunned
the pursuing jar, which opened its hint dialog. Java's jar stayed in the
middle after Genie disappeared. The recording stops before the first throw.
Full-body movement, hit timing, audio, and the complete fight remain unverified.

| Recording | SHA-256 |
|---|---|
| Combined route | `ee8cbde2ebd25b7b242bbb6843ffe75dfe39472e80075d0a69b100199567c39a` |
| Java frame trace | `8cff3fd4aa15d5974648f8bc369fd900ab3d0f0bf490918042d45c70c5d5a167` |
| Original ROM frame trace | `11d84c1a6854f9481122ce3ea6a0ee2a0c89ed7be36852f5a8e577554dbe7a9a` |

### Genie's bottle and the Conch Horn

Use the full [Genie fight extension](../../tools/opening/bottle-grotto-genie-fight-extension.tsv)
after the arena approach. The Java and English DX v1.0 PyBoy captures start
at the opening house and reach the swamp using controller input throughout.
Later combat rows supply separate inputs for each engine. The PyBoy final-phase
controls were found by trying button sequences from a mid-fight snapshot,
then replayed from the opening house with fresh RAM and no memory injection.

| Checkpoint | Java | Original ROM |
|---|---|---|
| 1410 | First wall impact, Link at (133,94) | First wall impact, Link at (140,112) |
| 1447 | Third impact, freed Genie at (24,70), dialog `$053` | Freed Genie at (136,76), same dialog |
| 1463 | Heart collected, 40 health | Genie dying at (100,88), Link has 8 health |
| 1466 | 40 health, five hearts | Heart collected, 40 health and five hearts |
| 1469 | West exit to instrument room `$2A` | Same room, Conch Horn at (80,48) |
| 1474 | Link at (80,58), instrument raised | Same position and pickup animation |
| 1476 | Overworld `$24` at (56,34), 40 health, BowWow state 1 | Same room, position, health and follower state |

Bank 4 at `$4155–4281` drives the bouncing and stunned bottle, its landing
hint and its return to pursuit. Bank 3 at `$4DEF` returns the thrown bottle
to its handler. The freed body uses hitbox `$0C` and checks the flash timer
at `$4517–4538` before its split phase. Java now routes sword contact through
the ROM sword damage table and body and fireball contact through the Link
damage and recoil event. A production-room regression checks eight damage on
a qualifying fireball contact. [Genie disassembly](../../LADX-Disassembly/src/code/entities/04_genie.asm).

The final fights have different costs. In Java, Link could face north near
the west wall and swing repeatedly as Genie approached. In PyBoy he needed to
move between attacks on this route and reached the heart with one heart left.
The final swamp captures also have different flower counts and BowWow positions.
Exact recoil, pursuit, audiovisual timing and post-reward save reload remain
unverified by this recording.

| Recording | SHA-256 |
|---|---|
| Combined route | `8975d03225f83d75090ae0d6a390b5c17ec4ef8891e6d0e33f90debdc42878a5` |
| Java frame trace | `483c4cc6fc308960dd6f845656a42a86a7c6fd3f3f29ae9d5922016321e350e9` |
| Original ROM frame trace | `00af60dcde87a6cd23277ea4a541745d03933cfa1bfa942c4680aaf688efaf73` |

### Returning BowWow to Mabe Village

Append the [58 homecoming checkpoints](../../tools/opening/bowwow-homecoming-extension.tsv)
to the complete Conch Horn route above. Both recordings start in the opening
house and run continuously on controller input. Seven rows in the extension
supply different ROM controls to pass a swamp encounter and complete the
westward crossing into room $30.

| Checkpoint | Java | English DX v1.0 in PyBoy |
|---|---|---|
| 1478 | West into $23 at (149,46), 40 health | Same |
| 1499 | South into $32 at (40,15), 20 health | (40,16), 12 health |
| 1527 | Back in village room $A1, 20 health | Same room, 28 health |
| 1530 | Inside $10:$A7 at (80,124) | Same |
| 1532 | Facing Madam from (80,80), dialog open | Same |
| 1534 | Outside at (56,66), 40 health, BowWow state 0 | Same |

The original handler checks bit 1 of the second instrument and BowWow state 1
at $06:5BD7. It sets the follower state to zero on the interaction frame, opens
dialog $12F at the bottom of the screen and starts a $10 countdown for healing.
A separate PyBoy check staged the original house, inventory and interaction
position. It observed dialogs $131 while kidnapped, $132 while following
before the Horn, $12F on return, and $130 when already home. Only the kidnapped
state produced a hop, peaking at four pixels. The Java game-loop check also
re-entered the house after the handoff and received $130. [Madam’s handler](../../LADX-Disassembly/src/code/entities/06_madam_meow_meow.asm)
and [Java room interaction](../../java/src/test/java/linksawakening/app/BowWowReturnTest.java).

The fresh runs took different damage and picked up different amounts of health
in the swamp and forest. BowWow's final outdoor coordinates differ, (50,59)
in Java and (72,80) in PyBoy. The recordings verify progression, dialog and
health outcomes. They do not establish tether, healing-frame or audiovisual parity.

| Recording | SHA-256 |
|---|---|
| Combined route | `b040081ada00dbcb89a08137dc4e1d34ef7e2d4ff687267f14e131bb574d109f` |
| Java frame trace | `5639e1741f84b6d21cc27c57d82d8dfef1f77a2d51e50a99f2baa2ab060581fc` |
| Original ROM frame trace | `cbfea35e61a2219b746755a48c36b56b3ba81a960e89152a2a56634467d26803` |
