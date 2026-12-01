# Face Shrine encounters

Map $05 loads Facade ($5A) from indoor A room $BC and Smasher ($92) with the warp ($61) from room $C5. Both fights use the normal room loader, entity slots and player item paths. The face, ball, bodies and hazards use display lists decoded from the supplied ROM.

## Original-ROM checkpoints

PyBoy 2.8.1 ran English DX v1.0 in CGB mode with fresh SRAM. The ROM SHA-256 was `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`. Disassembly revision `b68a5de13ac68f68adbd16a585e531a7b00707f5` supplies the entity streams, bank 04 Facade routines, bank 06 Smasher routines, bank 14 bracelet throw and bank 19 dungeon warp table.

These were assisted gameplay captures. The driver started in house A3, redirected the four house exit warp records at $D401 to the encounter, cleared the previous entity statuses, and pressed Down. It supplied inventory, Link positions, dialog advances and the common boss-intro flag. The Facade driver replenished Link's health. Boss HP, attack states, death timers, drops and room flags progressed in the ROM. Frame numbers below are local to each capture, starting when the destination room ID first appeared.

| Checkpoint | Original ROM observation |
| --- | --- |
| Facade arrival and reveal | Frame 27 had slot 0 at (80,72), 18 HP and timer $FF. State 1 began at frame 296 with $FF. State 2 began at frame 551. |
| Arena hazards | The first tile spawned at (40,32) on frame 960, the first pot at (24,32) on 2081, and the first pit at (72,48) on 2309. Placing grounded Link at that open pit on frame 2365 produced motion state 6 and pit timer $40 on frame 2366. |
| Facade damage and heart | Button B placed bombs near the face at 340-frame intervals. HP reached 14, 10, 6 and 2. On the fifth hit, frame 4901, the byte wrapped to $FE and destruction started at $80. At frame 5623 the parent cleared and the heart appeared at (80,72). Heart collection changed $D9BC to $A0 at frame 5736. |
| Instrument room | Walking north after the heart entered $B5. After instrument pickup the room status was $90 and instrument six at $DB6A was $02. |
| Smasher attack | The body started at (88,64) with 8 HP and created its ball at (136,80). At frames 78, 109 and 141 the boss entered lift, pursuit and throw with timers 31, 32 and 32. The first enemy throw started at (117,82), Z=20. |
| Bracelet returns | With the bracelet on B, the driver moved Link into the free ball and aimed each return. Four hits gave 6, 4, 2 and 0 HP at frames 352, 390, 425 and 460. Destruction started at $A0. At frame 812 the boss cleared and $D9C5 was $A0. Entering the warp at (80,72) returned Link to room $D4 at (80,72). |

## Java comparisons and limits

`FaceShrineEncounterTest` loads both rooms through a ROM-backed room session. It checks Facade's initialized position, health, timer, dialogs $B6/$B7, the first tile and pot sites, removal of the corresponding floor objects, airborne tile contact damage and a real Link entering the pit-fall state. Five production bombs take the same number of hits as the ROM. The Java health counter saturates at zero on the lethal hit. The session collects the heart, opens the shutters and scrolls north to $B5. The instrument pickup regression checks the room flag, dungeon award and dialog $105 at pickup frame 88.

The Smasher session observes an enemy throw that can damage Link, then uses the bracelet input, carry state and player throw command to reach the same four damage checkpoints. The session enters the cleared warp and completes the fade into room $D4. Both sessions verify boss suppression on re-entry. The tests supply Link coordinates and advance dialogs independently of the original-ROM driver.

The open pit uses the engine's indoor pit collision and slip timing. Its pull, centering and fall-trigger frame can differ from bank 04. Java removes the ball and active arena hazards immediately on lethal damage. The ROM also gives dying children a destruction presentation. Floor shake, impact debris, shield interactions, frame-by-frame motion, OAM and audio parity remain outside these comparisons. The checks cover the Face Shrine rooms and in-session persistence. They do not cover the later Smasher rematch or a continuous dungeon playthrough.

All ten focused Gradle cases passed. They covered both Face Shrine fights, the D4/D5 boss regressions for Angler Fish, Cue Ball and Slime Eel, and the D4–D6 reward rooms. The separate opening regression completed all 22 checkpoints of `tools/opening/house-route.tsv`, SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`. Link arrived in overworld A2 at (88,82) with shield level 1 and 24 health. Capture files stayed outside the repository.
