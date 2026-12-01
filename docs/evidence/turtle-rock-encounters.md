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
