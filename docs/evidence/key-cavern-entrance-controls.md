# Key Cavern entrance controls

The same 2,503 controller frames in PyBoy 2.8.1 and Java's headless
`GameSession` opened the entrance shutter, earned the first small key, and
spent it to enter room `$54` in dungeon map `$02`. Both runs reached `$54`
with health 12 and no small keys remaining.

The replay starts from a controlled dungeon setup. PyBoy starts a blank file
and redirects the house exit through the ROM's normal room loader to `$52`.
Java initializes a new headless session and loads the same room through
the room session. The Java setup sets the encounter seed to its historically recorded $A2 before the first input. Both set Link to (72,108), facing up, with a level-one sword on A
and a level-one Power Bracelet on B. The backpack also carries the level-one shield, Roc’s Feather and magic powder (19 uses) already earned on the fresh-game route. The controlled entrance keeps its original three full hearts and leaves the first backpack slot empty for the bomb pickup. All actions after setup use buttons.

| Frame | Room | Observed progression in both runs |
| ---: | :--- | :--- |
| 118 | `$52` | Lifted a pot with the Power Bracelet |
| 225 | `$52` | Threw the pot into the north shutter and opened it |
| 273 | `$51` | Passed through the entrance shutter |
| 911 | `$51` | Defeated the Gel, two Bombites, and Sword Moblin and revealed chest tile `$A0` |
| 1064 | `$51` | Collected one small key from the chest, which changed to tile `$A1` |
| 1479 | `$4F` | Reached the room with four hidden Zols |
| 1800 | `$4F` | Defeated the four Zols and opened the north shutter |
| 1945 | `$4E` | Entered the next room north |
| 2155 | `$4C` | Reached the staircase room |
| 2337 | `$56` | Took the staircase warp to the basement with one key |
| 2503 | `$54` | Spent that key and entered through the south doorway |

The ROM checks the thrown pot against the entrance's shutter metatiles
in [bank 03 near `$546A`](../../LADX-Disassembly/src/code/entities/bank3.asm).
Room event dispatch at [`$02:5D4F`](../../LADX-Disassembly/src/code/events.asm)
drives the kill-all chest and shutter checks. The native incoming room status
at the last checkpoint is `$88`, including the open south door bit `$08`.
The Java test checks both that bit and the outgoing north door bit in `$56`.

Enemy trajectories and exact Link positions differ during the run. At the final
checkpoint the ROM was at (80,110) and Java was at (82,100). The route to the dungeon entrance from a fresh file is outside this replay.

## Room $54 and the east basement door

After the shared entrance trace, the PyBoy continuation adds 52 frames of Up.
On frame 2555, the Aggressive Stalfos in slot 7 proposed position (96,79),
height 19, with signed X/Y speeds of −16/−9. Bank 06 calls
`ApplyEntityInteractionWithBackground` before updating height during its jump.
The ROM reported left collision flag `$02` against room metatile `$94`
and restored X to 97. The Y position stayed at 79. The next frame repeated
the X correction and continued the ascent. The Java handler previously
skipped background checks during pursuit and jumping. It now integrates both
axes, restores a blocked X before probing Y, and keeps the fractional
accumulators and jump state intact.
[Stalfos handler](../../LADX-Disassembly/src/code/entities/06_stalfos_aggressive.asm)
[Axis collision code](../../LADX-Disassembly/src/code/entities/bank3.asm)

Separate combat inputs from the same entry cleared the room and spawned the
small key at (40,60) in both runs. After collecting it, both returned to the basement from the key area, returned to `$56`, and spent the key on the east door to
enter `$57` at (28,70). The Java test verifies both directional door bits.

| Checkpoint | PyBoy frame | Java frame |
| --- | ---: | ---: |
| Stalfos defeated | 2641 | 2729 |
| Second key dropped | 2849 | 2924 |
| Second key collected | 2981 | 3049 |
| Returned to `$56` | 3167 | 3235 |
| Spent second key and entered `$57` | 3375 | 3443 |
| Took the stairs into `$4D` | 3791 | 3860 |

PyBoy reached `$57` with health 16 after picking up a dropped heart on the
return path through `$54`. Java reached it with health 8. Both skirted the conveyors and took the stairs
to `$4D`, at (72,80) with zero small keys. After correcting the basement warp seed clear, Java attacks the remaining Moblin to the left and uses the sword on the approach to the stairs. The continuous route from `$4D`
to Slime Eye remains to be verified.

In `$57`, a local native hook at `$02:7C25` and `$02:7C3F` observed
metatile `$D1` (physics `$F2`) pushing left one pixel every fourth CPU
frame, including (33,51) to (32,51) on replay frame 3414. Metatiles
`$D0` and `$D2` pushed up and right respectively. Java has entity conveyor
movement and still lacks this displacement for Link. The two routes use
different left durations to align with the stairs.
[Link conveyor routine](../../LADX-Disassembly/src/code/room_transition.asm)

## Reproduction

With a locally supplied ROM and the repository's PyBoy dependencies installed,
run from the repository root.

```sh
python tools/key-cavern/live.py --rom /path/to/azle.gbc \
  --extension tools/key-cavern/room-54-rom.tsv --trace-stalfos \
  --output /tmp/key-cavern.json
cd java
./gradlew test --tests '*KeyCavernEntranceControlsTest' --tests '*AggressiveStalfosRuntimeTest'
```

The replay uses [entrance.tsv](../../tools/key-cavern/entrance.tsv), SHA-256
`cc808f311564dd72676dbefee87c51d12d2ac73f65c93db06b15d1ebebfb39e7`.
The ROM used for the native comparison had SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
The continuations are [room-54-rom.tsv](../../tools/key-cavern/room-54-rom.tsv)
(SHA-256 `652a6e166466177a2dae93d8ced8c0ac797ce960450a59989c946861f95e07b2`)
and [room-54-java.tsv](../../tools/key-cavern/room-54-java.tsv)
(SHA-256 `5cb470afdc73e717504842430a2b482624a21aa9ab9a3ccd9387248647f9e7ec`).

## Upper-floor pot pickups

From the existing upper-stairs checkpoint, both engines accept the same
[upper-floor inputs](../../tools/key-cavern/upper-floor.tsv). Holding Up for
130 frames takes Link into the south entrance of `$4A` at (72,107).
He lifts the southeast pots with the Bracelet and collects their placed heart
and bomb. On PyBoy frame 4155 and Java frame 4224 he stands at (140,107)
holding the second pot, with one bomb in inventory and zero small keys.
Health is 24 on PyBoy and 16 on Java. The input file SHA-256 is
`9b897798c5764139f5725331b9a43b2059250c892e60225c56f1b19cdd98d4bb`.
Append `--extension tools/key-cavern/upper-floor.tsv` to the PyBoy command
above. The Java controls test includes the extension.

### Two continuations from the first bomb

Each branch repeats the staged entrance and plays through the first bomb.
Append one further `--extension` with the corresponding ROM transcript.
The Java controls test runs both branches independently.

| Checkpoint | PyBoy frame | Java frame | Observation |
| --- | ---: | ---: | --- |
| Boots room, southeast approach | 4592 | 4554 | Both stop at (132,106) after 40 frames of Left. The pushable block at tile `$67` has a dashable rock immediately west at `$66`. The Boots chest is still closed. |
| Bombed east wall of `$4A` | 4666 | 4869 | Both equip the earned bomb on B, place it against wall `$39`, and open the passage. |
| West bank in `$4B` | 4772 | 4999 | PyBoy (55,67), Java (50,65). Bomb count is zero. |
| Walking east into the pit | 4822 | 5025 | PyBoy enters falling motion `$06` at (72,67). Java enters its pit fall at (70,68). |
| PyBoy pit recovery | 4922 | | The ROM returns Link to (10,67), with health reduced from 20 to 16. The Java trace ends at the fall with health 4. |

The three columns of pit tiles `$AF/$B0` in `$4B` separate the west bank
from the stairs leading to the Nightmare Key chest in `$47`. The historical approach used a sword and Bracelet. The corrected entrance includes the previously earned Feather. The continuous route below obtains the Boots before attempting the long jump. The Boots room's southeast approach and the Nightmare
Key approach are distinct branches. Neither opens the Boots chest.
[Room layouts](../../LADX-Disassembly/src/data/rooms/indoors_a.asm)
[Indoor object physics](../../LADX-Disassembly/src/data/objects/physics.asm)
[Chest contents](../../LADX-Disassembly/src/data/chests/indoors_a.asm)

| Input transcript | SHA-256 |
| --- | --- |
| [Boots approach, ROM](../../tools/key-cavern/boots-approach-rom.tsv) | `0f8ddef718355d9ed43cd0be2213a318ec5f7d77ecb93df52347703437258f21` |
| [Boots approach, Java](../../tools/key-cavern/boots-approach-java.tsv) | `523bdf2fd391a6384af195f8d34ca6304a301534d1c703f4071fe6d6fe372452` |
| [Nightmare Key approach, ROM](../../tools/key-cavern/nightmare-key-approach-rom.tsv) | `774193b2e38e172cdb6281b3675d3ea892946bba5bba6eb665a2ef92bdf34873` |
| [Nightmare Key approach, Java](../../tools/key-cavern/nightmare-key-approach-java.tsv) | `8e6576f9f5c42435333d1b59dc78915ad387964d6d89dfc10c14f604ba648d5b` |

### Pegasus Boots from a separate west-doorway room stage

This run starts directly in `$02:$46` at (24,48), facing right with the
same sword and Bracelet. It skips the approach through the Dodongo Snake
room `$45`. The unopened chest and both pushable blocks load from the ROM.
The same [376 controller frames](../../tools/key-cavern/boots-west-staged.tsv)
on Java and PyBoy take Link around the north edge, push the lower block
left and the upper block up, then open the chest from below.

At frame 328 Link is at (106,58) and both blocks have moved. At frame 376
he is at (72,58), the chest tile at `$24` has changed from `$A0` to
`$A1`, and inventory contains Pegasus Boots (`$08`). The input SHA-256
is `940342fd017f99386339f6844d2b7d45db93edaee7740629f1a2e9d45c8e7a0c`.
All state writes used for staging precede the first controller frame.

```sh
python tools/key-cavern/live.py --rom /path/to/azle.gbc \
  --setup boots-west --output /tmp/key-cavern-boots.json
```

The ROM-enabled Java controls test passed both entrance branches and the
west-doorway pickup. The separate opening regression replayed all 22
`house-route.tsv` checkpoints (SHA-256
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`).
The Java state trace matched the previous house replay through the exit
to overworld `$A2` at (88,82) on frame 2958. The D3 comparisons cover
room state, items and controls. No fresh-file D3 clear was recorded.

## Connected west-doorway and Nightmare Key route

From the first bomb in `$4A`, Link reaches the floating ten-bomb refill in
`$40` with the Feather, feeds both Dodongo Snakes in `$45`, and takes the
east door into the west side of `$46`. He pushes the blocks, opens the Boots
chest, dashes through the rocks, and bombs the east wall of `$4A`. With
Boots and Feather equipped together, he crosses the horizontal pit in
`$4B` and the vertical pit leading to the Nightmare Key chest in `$47`.
He returns across both pits, defeats the five hiding Zols in `$4D`, and
defeats the Pairodds and hiding Zols in `$48`. Both small keys are collected.

| Checkpoint | PyBoy frame | Java frame |
| --- | ---: | ---: |
| Ten-bomb refill collected | 6031 | 6068 |
| Dodongo room | 7294 | 7366 |
| Both Dodongos defeated | 8461 | 9412 |
| Boots chest opened | 8939 | 10076 |
| Nightmare Key collected | 11868 | 12280 |
| Small key from the five Zols | 14227 | 16413 |
| Small key from the Pairodd room | 17162 | 19021 |

The ROM stores ammunition as packed BCD. The refill brings the bomb count
to 11 (`$11`). At the Nightmare Key checkpoint `wHasDungeonBossKey` is 1.
Java checks the corresponding dungeon flag, the Boots chest tile and
inventory, and both subsequent key counts. The Dodongo handler uses the
bank-05 movement and feeding tables. The running collision in bank 02
breaks metatile `$4F` in the Boots room.

To replay these checkpoints together, pass the four extensions in order.
The Java test reads the corresponding Java transcripts automatically.

```sh
python tools/key-cavern/live.py --rom /path/to/azle.gbc \
  --extension tools/key-cavern/room-54-rom.tsv \
  --extension tools/key-cavern/upper-floor.tsv \
  --extension tools/key-cavern/nightmare-key-rom.tsv \
  --extension tools/key-cavern/small-keys-rom.tsv \
  --output /tmp/key-cavern-small-keys.json
```

Through the Pairodd key, the SHA-256 of the five transcript files
concatenated in replay order is
`4749fa118d9151d3a4c49e77c50a56131633c0788c0aa08e79f35cef09d3511a` (ROM)
and `beb3fbb32056c54b6a221294bdd7df48f86f88789235916668321700ca39e002` (Java).
These are progression and controller checks. Combat trajectories and frame
counts differ between the engines.

After the Pegasus/Feather boost correction, the Java return route starts
four frames earlier and holds the westward dash jump four frames longer.
An earlier sword swing in $4D restores the enemy-drop timing used by the
continuation. The revised inputs keep the two small-key checkpoint frames
listed above. `KeyCavernEntranceControlsTest` then continues through the
boss door, Slime Eye and Sea Lily’s Bell. A separate PyBoy replay of the
ROM controls through the Bell finished at frame 30841 of its staged route
with the Bell’s inventory flag set. Both replays start at the staged D3
entrance. See the [D8 velocity comparison](turtle-rock-encounters.md#eastern-lava-puzzle-and-first-small-key)
for the takeoff and midair steering samples.

## Recovery on the current branch

The original ROM reached Sea Lily’s Bell with the staged post-D2 equipment
and a three-heart start. After setup, the replay sent controller inputs
only. Append `boss-passage-rom.tsv` and `bell-rom.tsv`, in that order, to
the command above. Both files are in `tools/key-cavern`.

| Checkpoint | ROM frame | ROM room | Observed state |
| --- | ---: | --- | --- |
| Tractor key | 18810 | $53 | Three small keys |
| Bombite key | 22886 | $41 | Four small keys |
| Side stairs | 25598 | $AA | All four keys spent |
| Pairodd shutter | 26815 | $5C | 4 health units |
| Heart refill | 27467 | $5C | 24 health units |
| Nightmare door | 28555 | $5A | 24 health units |
| Slime Eye split | 29414 | $5A | 24 health units |
| Heart container | 30439 | $5A | Four max hearts |
| Sea Lily’s Bell | 30841 | $59 | 32 health units, instrument flags $03 |

The ROM SHA-256 is
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
The seven ROM transcripts concatenated in replay order hash to
`bd230c22a2f580f737952bf72d437f8585edfff5599ab24f6fc621e521ebcc65`.

The production Java replay reaches the Nightmare Key, the Zol key and the
Tractor key. The original six-frame idle row in room `$48` left the Pairodd
key on the floor with the counter still at one. With a 120-frame pause,
the counter reaches two at the same position (35,47); the three-key
checkpoint in `$53` also passes. The equivalent ROM checkpoint has two
keys. The six Java transcripts with this pause hash to
`c6ea8f2bd76347ca1f81420940b6d4463fad14db3a97420609ef59501254d482`.

The focused Java test passes three of four cases. The connected case
fails at `bombite-key` with room `$43` and three keys, where the assertion
expects room `$41` and four. In the controller trace, Link enters `$43` at
(79,95), drops to 7 health at (48,51), and reaches zero health at (21,66)
after the `right 16` input. This is the first transition to zero health
in the failing segment. It occurs before the bomb-wall approach and
prevents the recovered Java route from reaching the later boss checkpoints.

## Java route recovery

The replay now gets all four keys, spends them, crosses the side-view
Thwomp, and collects Sea Lily’s Bell. The old Java replay spent four
health falling in the Tractor room and another four crossing `$47`.
It then fought the Timer Bombites at close range and was inside the
blast window when the first lit Bombite exploded. The original ROM run entered `$43`
with 12 health, whereas Java entered with 16. The difference that
mattered was the position and timing during the fight. Changing the
sword approach and pauses cleared the shutter with the same three-heart
start and ROM-based combat rules.

| Java checkpoint | Controller frame | Health units |
| --- | ---: | ---: |
| First Timer Bombite clear | 24754 | 4 |
| Heart on the north edge of `$42` | 25155 | 12 |
| Fourth key in `$41` | 26162 | 4 |
| Fairy in `$41` | 26609 | 24 |
| Timer Bombite return clear | 28719 | 8 |
| Heart after killing the east Zol in `$4A` | 29409 | 16 |
| Four key blocks spent and side stairs entered | 31106 | 16 |
| Thwomp landing | 31743 | 16 |
| Pairodd chamber reached | 32315 | 16 |

The late route uses the floating refill and a Pairodd heart drop. A
Pegasus dash along the top of the Keese room preserves 20 health for
Slime Eye. After the split, the sword approaches leave a wider gap to
the active half.

| Java checkpoint | Controller frame | Observed state |
| --- | ---: | --- |
| Pairodd shutter opened | 35027 | All three Pairodds defeated |
| Nightmare door crossed | 36134 | 20 health units |
| Slime Eye split | 36746 | Two halves, 16 health units |
| Slime Eye heart collected | 37732 | Four max hearts |
| Sea Lily’s Bell | 38488 | Room `$59`, 32 health units, instrument flags `$03` |

The seven Java inputs in replay order hash to
`9246ecb7324e8289313199f912e7979b461ce8725fa6ff8e0e29a43d4349d142`.
Both paths start at the controlled D3 entrance and send controller inputs
after setup. Combat positions and timings differ across engines.
The connected Java test, opening regressions, Bombite fuse/collision
tests, and Slime Eye control test passed together (12 cases).
PyBoy also reproduced the existing ROM Bell clear at frame 30841.
