# Angler’s Tunnel and Catfish’s Maw encounters

All five entity types run from the production indoor room streams. The headless tests reach both heart drops, both instrument awards, both Ghoma deaths, Cue Ball’s warp activation and the hookshot award after the four Master Stalfos encounters.

The reference was English DX v1.0, ROM SHA-256 `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`, with LADX-Disassembly revision `b68a5de13ac68f68adbd16a585e531a7b00707f5`. The addresses below refer to the entries in `src/code/entities/_handlers.asm` and their target files. Room IDs are hexadecimal indices in `src/data/entities/indoors_a.asm`. Tests open the supplied ROM through `TestRom.open()`. Graphics, attributes, movement tables and dialog contents come from the local ROM.

## Implemented routines

| Map and room | Type and entry | Behavior and helpers |
| --- | --- | --- |
| D4 map 03, room 64 | $8E Cue Ball, `CueBallEntityHandler` at 06:4B7A | `CueBallState0Handler`, `CueBallState1Handler`, $4C59 and $4C91 drive the patrol, corner pause, directional sword guard, spin and two splash slots. $4E64 and `CueBallSpriteVariants` supply body and splash display lists. The inactive path runs the two miniboss destruction timers. |
| D4 map 03, side-view room FF | $65 Angler Fish, `AnglerFishEntityHandler` at 05:5576 | $55CA dispatches the swim, dash and return phases and the separate lure and body hitboxes. $593A, $5901 and $5984 run falling rocks, bubbles and fry in the bounded spawn range ending at slot 4. $58D4 selects the frame-parity rectangle list, with an 80-byte stride and 19 entries drawn. $55BC calls `DropHeartContainer_05` and sets the new heart’s private countdown to 8. |
| D5 map 04, room 93 | $5E Ghoma, `GhomaEntityHandler` at 05:7BE5 | $7C36, $7C52, $7D62 and $7E0A run each crab’s independent patrol, charge/return and eye cycle. $7CD5 also accepts the ocarina trigger. The projectile uses the Goponga flower projectile handler. $7E6C handles destruction and scans the other boss slots. |
| D5 map 04, rooms 95, 92, 84 and 80 | $5F Master Stalfos, `MasterStalfosEntityHandler` at 07:6A41 | The state table through $6EA2 covers the drop, shield stance, sword swing, jump, collapse, reassembly and retreat. $6FB1 and its component renderers supply the sword, slash, shield, head, legs and shadow. Bank 03’s $48BE–$48EE checks room status on entry, and $73EB provides the shield probe. The final destruction uses the bank 07 key-drop producer, including the $7F16 poofs. |
| D5 map 04, room 85 | $5D Slime Eel, `EntityInitSlimeEel` at 05:6CC6 and `SlimeEelEntityHandler` at 05:6CDC | $6D42 and $6E7D update the floor, wall visuals and collision objects on their separate clocks. $70EB and $7283 use the ROM angle and radius tables to draw the rotating tail and check its segments against Link. $7363, $7425 and $74B1 latch the vertical hookshot, follow its slot and retract the body. $79A7 probes the first visible core position and counts eight hit flashes across pulls. $75D1 and $766E handle the false eel, 128-position history and bomb. $7982 draws the eight-entry head rectangle. `BossDestructionHandler_05` leads to the overhead heart drop. |

The message chest in D5 room 96 opens dialog $111. The final Master Stalfos room produces entity $30. Bank 03’s $5C49–$5C75 displays `HookshotSpriteData`, opens dialog $093 at countdown $10 and awards the hookshot at $01. The D4 and D5 dungeon rewards use the existing heart and instrument handlers. D4’s heart persists the side-view boss room FF and its connecting staircase room 66.

## Java fight and reward checks

| Test | Observations |
| --- | --- |
| `AnglersTunnelBossTest` | Cue Ball starts at (32, 40) with 8 HP, sets $15 at the first wall, rejects the armored-side strike, and sets $58 after a vulnerable hit. Eight level-one hits lead to $A0 and $C0 death phases. Angler Fish starts at (104, 48) with 10 HP. A body-only strike misses, a lure strike damages it, and all three child roles appear. The test observes intro dialog $B2, track $19, the $80 dash and one heart after the $FF death timer. |
| `DungeonFourFiveRewardsTest` | A room session closes and reopens the Cue Ball shutters, activates the miniboss warp and revisits the cleared room. A separate session kills Angler Fish in the side-view arena, collects the heart, observes one health-capacity reward and revisits. The instrument rooms 62 and 82 each award their own dungeon instrument at pickup frame 88, set room bit $10 and request dialogs $103 and $104. |
| `CatfishMawGhomaTest` | Both crabs load from room 93 with 12 HP each. Each takes three four-point arrows through the open eye. A live eye projectile, room status bit $20 and both terminal slot states are checked. |
| `CatfishMawStalfosTest` | One session visits the gated rooms before their prerequisites, then fights all four encounters. The first three start at $FF HP, the last at $C0. Each starts with timer $80. Actual bomb damage is $40. Under the tested sword/bomb sequence the retreats take 3, 2 and 2 bomb hits, and the final defeat takes 3. The test checks the retreat flags, message chest, dialogs $112–$114, hookshot reward event, and room 80’s $10 flag. |
| `CatfishMawSlimeEelTest` | A room session observes the $80 initial countdown, changed floor collision, ten OAM entries for the fully extended tail, and four wall openings at $98/$68/$38/$08. A vertical hookshot extends a head. Eight one-point sword hits to exposed cores cause dialog $B5, removal of the tail slot and a $FF death countdown. The overhead heart spawns at Z=8, persists the clear when collected and opens the shutters. Re-entering the room suppresses the boss. |
| `CatfishMawDecoyTest` and `SlimeEelArenaTest` | Four real hookshot entities with a deterministic zero RNG byte exercise the decoy branch. Its head and three pairs render before its $17 enemy bomb spawns. The ROM-free geometry test checks core clipping at both vertical bounds and the end of exposure. |
| Existing hookshot and key-producer regressions | The room-80 pickup test now checks the bank-03 single-sprite hookshot, the separate dialog and award times, and removal. The destruction test retains the terminal drop-field checks and counts all 23 periodic poofs before the final explosion. |

These are assisted engine fights. The Java drivers supply Link coordinates and attack rectangles, fire production arrow, bomb and hookshot entities, and drain dialog events. The Ghoma driver supplies the ocarina playback countdown at 1. The entity-runtime cases supply deterministic RNG and open background collision. The room-session cases use the room’s collision and object systems. The instrument tests enter each instrument room directly. None of the new fight tests writes boss health or forces a boss phase.

## Original-ROM state comparisons

PyBoy 2.8.1 ran the same ROM in CGB mode with fresh in-memory SRAM. Each capture started a new game, reached house A3, replaced the four house-door warp records at $D401, cleared the old room’s 16 entity-status bytes, placed Link at (80, 112), cleared his motion state, and pressed Down. The ROM loaded each destination normally. CPU hooks at the five handler entries sampled WRAM before the handler ran. Angler Fish and Slime Eel had `wDidBossIntro` set to 1 during capture to pass the modal dialog. Enemy HP, phase, RNG and damage were untouched in the emulator.

The warp destinations used the room IDs above, with category 1, arrival (80, 96) for the overhead rooms and category 2, arrival (48, 64) for Angler Fish. Each hook used CPU register C as the slot index. The sampled slot-table bases were $C200/$C210 for X/Y, $C290 for state, $C2E0 for transition countdown, $C310 for Z, $C360 for HP, $C380 for direction, $C3B0 for sprite variant and $C450 for slow countdown. The reports below use decimal coordinates and countdowns.

| Encounter | PyBoy observations | Java comparison |
| --- | --- | --- |
| Cue Ball | Started at (32, 40), HP 8. Corner samples were (127, 40), (127, 103), (32, 103) and (32, 40), each with timer 20. | Start, HP and the first corner match. Java checks the timer write of 21. The next pre-handler sample reads 20 after the common decrement. |
| Angler Fish | Started at (104, 48), HP 10, slow timer 192. First dash sample had (104, 51), HP 10, timer 127 and sprite variant 1. | Start and HP match. Java checks the dash entry timer of 128. The arrival Y and variant at that dash were observed only on the emulator. |
| Ghoma | Slot 0 started at (40, 32) and slot 1 at (40, 80), both with 12 HP. Both entered state 1. | The Java fight checks both loaded positions and damage totals from those pools. |
| Master Stalfos | In room 95 the first call had (72, 64), Z=0, HP 63, timer 0. The initialized pose had Z=127, HP 255, timer 128. The next four state entries had timers 47, 63, 159 and 31. | Java folds the initial pose write into INIT. Its post-initialization HP and timer match. The later emulator checkpoints describe the untouched intro. |
| Slime Eel | The parent entered at (72, 64), timer 128. The first state-2 sample was at (88, 72), timer 254, slow timer 176. At state 3 it was at (112, 128), slow timer 112. | Java checks the parent start and its (88, 72) floor-break position before the first wall opens. Its session test independently checks the four wall timers and reward. |

These comparisons cover handler state at the listed checkpoints. Full-fight input replay, framebuffer/OAM and PCM equality, and save-file reload across Master Stalfos encounters remain unverified. Java’s room flags were verified across room changes in one live session. Per-instruction RNG timing and behavior under a completely full sprite/entity pool remain outside the comparisons.

## Verification gates

| Gate | Passed | Failed | Skipped |
| --- | ---: | ---: | ---: |
| Focused JUnit run, including the five fights, both instrument rooms, decoy, core clipping and existing hookshot/key-producer cases | 33 | 0 | 0 |
| Full Gradle `test`, English DX v1.0 | 3,129 | 0 | 1 |
| Isolated `romFreeTest --tests '*SlimeEelArenaTest'` with no configured ROM | 1 | 0 | 0 |

The default suite collected 3,130 cases across 554 JUnit suites. Its skip was the opt-in `OpenAlPcmSoundOutputLiveTest` (`LA_LIVE_AUDIO=1`). Gradle excludes the separate `known-gap` tag from this gate. The existing scene checks reported 986 identical, zero blocked and zero mismatches. The boss-specific PyBoy comparisons above are separate state observations.

`spotlessApply`, exact-label verification against the local `azle.sym`, and `git diff --check` passed. Earlier full runs exposed mutable-field visibility and a sprite-layer dependency on world constants. The controller fields were encapsulated and the sprite decoder now receives its entity type from the controller. The original architecture checks were retained.

The Java `captureOpeningRoute` regression also completed all 22 checkpoints of `tools/opening/house-route.tsv`, SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`. Link collected the shield in house A3 and exited into overworld A2 at (88, 82), with shield level 1, health 24 and no active transition. The capture and its frames stayed local.

## Catfish’s Maw dive approach and fisherman’s passage

Bank `$19:4847` tests the swimming state, dive modifier and the loaded
water entity’s position on both axes. In room `$D9`, Link’s X at the end
of the countdown selects the tunnel. Room `$EA` uses the fisherman’s
record. The Java room tests give Link flippers and place him on the water,
wait 36 frames at the surface, then press B and follow the room transition.

| Starting room and Link position | Destination map and room | ROM warp landing X,Y |
| --- | --- | --- |
| D9 (40,96) | 11:C0 | (48,20) |
| D9 (72,96) | 11:C1 | (80,20) |
| EA (104,48) | 0F:F5 | (148,82) |

PyBoy on English DX v1.0 with an empty save redirected the house door to
each starting room and set the flippers byte. After entry it positioned
Link at the listed coordinates and pressed B for one frame. The water
entity’s timer read 16 on that frame, 15 on the next, and 1 on frame 16
as Link entered the fade. All three ROM warp records matched Java’s
destination map, room and landing coordinates. Java’s tests assert the
live landing position after the room loads. The comparison covers initial
entry and destination selection. Fade frames, diving pose offsets and
subsequent side-view traversal remain unverified.

## Learning Manbo’s Mambo and returning to the pond

On English DX v1.0, overworld room `$2A` contains the side-view warp
`$02:$0A:$FD` with entry position (11,48). Its first warp returns to
`$2A` at (104,48). The room places three instances of entity `$C7`.
Bank `$18:4500` distinguishes Manbo from the two backing fish by Y.
The invitation stops Link at X=47. Refusal or an empty ocarina slot
list leads to `$18A`. Acceptance with an ocarina opens `$187`.
The fish share a 20-frame beat and use separate ROM animation tables.

The PyBoy run redirected the opening-house exit to (104,48) in `$2A`
with flippers, the ocarina on B and the Ballad already learned.
After the fade, Up for 50 frames, release and 60 idle frames entered
the fish room. The following checkpoints count from the start of swimming
right (held for 120 frames). A was pulsed for two frames every 16 frames
while a dialog was open.

| Frame | Observed ROM state |
| ---: | --- |
| 82 | Manbo opens the invitation `$185` at (47,48). |
| 314 | Acceptance opens `$187`. |
| 458 | The performance starts. |
| 1978 | The 1,520-frame song ends and the 32-frame wait starts. |
| 2010 | The item fanfare starts. |
| 2114 | The award dialog `$188` opens. The song flags still read 4. |
| 2336 | Song flags become 6 and the selected index becomes 1. |

Holding Left for 160 frames returned Link to (104,48). After 60 idle
frames, pressing B played the earned song. Link arrived at (56,96)
in overworld room `$45`. From the prepared river approach to the pond
the ROM run used buttons only.

The Java production-session test repeats the approach for missing
instrument, refusal and acceptance. Starting at the river with the
ocarina, it enters the cave, learns the song, swims back to the river
and plays it to reach the same pond coordinates. This route exposed
two movement issues. Without diving physics Link fell below the cave,
and without its horizontal exit warp he could not return to the river.
The diving handler at `$02:6910` accelerates toward the directional
speed table on alternate frames. The horizontal exit at `$02:6D26`
fades to the room's first warp. The measured comparison covers the
route, dialog sequence, award order and final position. Animation pixels,
audio samples and alignment of individual movement frames remain unmeasured.

The opening regression used route SHA-256
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
All 22 frames matched the prior Java capture, and the Java trace retained
SHA-256 `58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.
