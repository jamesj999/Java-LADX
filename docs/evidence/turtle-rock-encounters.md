# Turtle Rock fight checkpoints

English DX v1.0 (MD5 `07c211479386825042efb4ad31bb525f`). Map 07 uses the Indoors B room streams. The Java checks load each room with `RoomSession.rooms().loadIndoor`. All coordinates below use ROM entity origins.

| Encounter | Java room check | PyBoy observation |
| --- | --- | --- |
| Hot Head, room 34 | The room loads entity 62. Real rod projectiles interrupt its jump. The fight reaches the exposed core at 8 HP, then 4 and 0. Submerging produces moving lava drops. | A rod hit changed shell HP from 255 to 251 and started state 2 with countdown 64. The fifth qualifying flash started state 3 at countdown 128. Its expiry set HP to 8. The final rod shots took 4 HP each. |
| Hot Head reward | One heart appears at Link X, Y 112, Z 112. Collecting it sets room bit 20 (hex), releases the shutters and suppresses the boss on re-entry. | With Link at X 80, the heart appeared in slot 15 at (80,112,112). The room status changed from 8C to AC after collection. |
| Blaino, room 3F | Eight level-one sword hits defeat entity BE. The shutters reopen and the dungeon miniboss warp flag is set. | HP fell from 8 to 0 in unit steps. The lethal hit was observed at sample 713. At 1066 the boss slot was empty, room status had changed from 84 to A4 and the room's warp entity was active in state 1. |
| Blaino knockout | Glove contact in the late uppercut emits a launch through the entity tick. After 12 updates both horizontal displacement magnitude and height are 36. The room warp loads 5D at (80,80) with height 112. Link lands without earning the miniboss flag. | At sample 1766 Link entered motion 0A at (82,112), with X and Z velocities 48. Twelve frames later X was 118 and Z was 36. The ROM landed Link in 5D at (80,80), dropping from height 112 to 0. |

The shell counts hits only at flash countdown 8 while moving over the qualifying lava region. Total shots to break the shell depend on timing and position. Blaino derives the glove rectangle from the first sprite in the current ROM pose. Its late uppercut starts at attack index 22 hex. The knockout destination comes from the warp object in room 3F, which specifies a different Y than the ordinary dungeon entrance spawn.

The comparisons used PyBoy with an empty in-memory save. After normal file-menu entry the probe redirected the opening house exit to each fight room. It supplied equipment, restored Link's health and positioned him for attacks. For the complete Hot Head phase trace it held the boss XY inside the lava region and pressed the rod button on a 28-frame cadence. It preserved the boss HP, state, timers and height. For the knockout it placed Link at the extended glove and cleared collision immunity. Java supplied rod launch origins, sword boxes or glove contact coordinates to the loaded room. Sample indices are local to each probe.

The controls-only route through Turtle Rock, exact fight RNG and per-frame trajectory alignment remain unverified. Fight framebuffer comparisons are open, including Hot Head's shadow, splash overlay and shell fragments, and Blaino's dazed-Link presentation. The separate Java opening-house replay reached room A2 with the shield. Its 22 checkpoint images matched the existing local Java capture for route SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.

Disassembly entry points are `HotHeadEntityHandler`, `BlainoEntityHandler`, bank 03's glove collision at 73EB, `LinkMotionUnknownHandler` in bank 02, `AnimateBossAgony_18` and `DropHeartContainer_05`. The ROM-backed regression is `TurtleRockEncounterTest`.

## Waking the entrance head

Overworld room `$10` places entity `$7F` at (88,32) in front of its door
to dungeon 7, room `$5D`. The head and its shell fragments read their
sprites from bank `$18`. At `$18:733C` the handler checks for song index
2 and active ocarina playback. The Ballad leaves the stone head in place.

A PyBoy run on English DX v1.0 used an empty in-memory save, redirected
the opening-house warp to (88,80) in room `$10`, and supplied an ocarina
on B, all three songs and a level-one sword on A. From a snapshot before
playing, one run played the Ballad and another held Up from (88,48).
The head stayed in state 0 with one HP. The closed entrance stopped Link
at (88,41). A third run selected the Frog’s Song and pressed B. Frames
below count from the first update after that press.

| Frame | ROM observation |
| ---: | --- |
| 0 | Head state 1, 16 HP, options `$C4`, ocarina countdown 186 |
| 187 | Ocarina finished, awakening timer 128 |
| 315 | Shell shedding began with timer 255 |
| 570 | Face animation began with timer 128 |
| 698 | Head began extending downward |
| 826 | Position (87,63), sword clink cleared, options `$84` |
| 922 | Reached (103,63) at the end of the first horizontal sweep |
| 1470 | Sixteenth level-one sword hit, HP zero, dying status |
| 1823 | Entity cleared and room status became `$A0` |

For the fight, the probe repositioned Link below the head, aimed him up,
restored health and pressed A every 24 frames after frame 1100. It left
enemy position, HP and timers to the ROM. From a staged approach at
(88,48), holding Up after the defeat entered `$07:$5D` at (80,124).

The Java game-loop regression plays both songs with B and checks the
closed approach, shell fragments, 16 sword hits, room flag, dungeon entry
and absence of the head after reopening the disk save in a new session. It stages Link beside
the moving head and restores his health during combat. The two runs use
different attack positions. A controls-only fight and frame-aligned
comparisons of neck collision, sprites and audio remain open.

## Vire at the first junction

From a staged Turtle Rock entrance at (80,64) with a level-one sword on A and
14 hearts, walking north loads actor $BD in room $57. In both engines Link
can fight it by moving north whenever his Y exceeds 79 and swinging for four
frames every 32 frames after the first 400 room frames. Both runs observed
the paired shots, all three adult HP, and the split into two one-HP bats.
When the family had disappeared, Link walked south to $5D and returned
north. Vire stayed cleared in both engines.

The English DX v1.0 ROM created the bats at room frame 4174 and cleared the
last family member at 4280, with 56 health and room $57's cleared-entity mask
at $01. The Java playthrough reached its clear at room frame 3354 in the
initial capture. A separate no-attack sample compared the first volley.
At room frame 240 the Java adult was at (154,99,40) and its shots at
(147,59) and (148,62). PyBoy measured (154,100,40), (146,60) and (147,63).
Later positions, damage taken and frame timing vary between the runs.

Bank $18:$69FC dispatches all three forms. State 0 initializes three HP.
The shot spawner sets the subtype in wEntitiesPrivateState1Table to 2 and HP to $4C. Adult death
runs the split routine at $18:$6A31 twice, copies the load order to each bat,
and records the room clear through $00:$3F5E. The engine runs those handlers
from the supplied ROM and transfers the resulting room mask to the Java
room session. Reproduction uses `TurtleRockVireTest` and
`python tools/turtle-rock/vire.py ROM` (driver SHA-256
`f703f142b94682a28daf9a2aef3e611fbdc7f177a93b3bc9f8862cfbdec45981`).
