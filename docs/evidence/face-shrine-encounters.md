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

## Southern Face Shrine and the Face Key

From a staged bow-equipped approach in overworld room `$AC`, controller inputs
took Link through the fixed door into `$16:$8F` and north to the Knight in
`$16:$7F`. In Java and English DX v1.0, twelve arrow hits took the Knight from
12 HP to zero, the Knight dropped the Face Key, and Link walked up to collect it.
Neither run repositioned Link or the Knight during the fight.

The ROM updates Z even at zero velocity and applies two units of gravity at
`$06:536D`. The previous Java guard kept the Knight from starting its ordinary
pursuit hops. With the guard removed, the grounded pursuit and landing branches
run. Two earlier unit expectations for the slam tick and rubble Y changed by
one to include the initial gravity step.

Bank 03 checks a dropped key's height at `$5CDC` before testing contact.
A special key starts the item music and the `$68`-tick pickup at `$64A5`.
During the presentation `HoldEntityAboveLink` selects the item pose and blocks
movement. The Face Key variant triggers dialog `$0A4` and writes the key byte
when the countdown reaches `$10`. Java now applies the hold to the dungeon
keys and the fourth Master Stalfos encounter's hookshot.

Run `python tools/face-shrine/armos-knight.py ROM` with PyBoy. The script
redirects the house exit, equips Link and sets starting health before the shrine
approach. From the first Up input it only reads memory and sends buttons.
The ROM reached zero HP at frame 961 and awarded the key at frame 1467 with
room status `$9C`. The script SHA-256 was
`a1defaa576d393123206c6ad0e3805e19409065f37ef723dcfb00cc7c68659a2`.

The Java regression `SouthernFaceShrineTest` carries the earned key into a
staged approach to the northern keyhole in `$8C`. The shrine rises, the key
stays in inventory, and walking up from the separate doorway path enters
`$05:$D4`. Travel between the shrines and between the two northern paths
was staged. The two fight drivers fire at different intervals. The comparison
covers damage, defeat and reward, with exact trajectories and frame timing open.

The integrated house replay cleared all 22 checkpoints, reaching overworld A2 at
(88,82) with the shield and 24 health. Its Java state trace SHA-256 was
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

## Reading the ancient mural

From the cleared Knight room, walk north into `$16:$6F`. Pressing A while
facing the inscription in the dark opens dialog `$0E6`. Use powder on the two
torches in the lower part of the room, then approach the inscription facing
north and press A. The close-up displays dialog `$0E7`. After advancing the
text and waiting for the picture to settle, A, B or Start dismisses it.

The room stream places unlit objects `$AB` at `$53` and `$56` and entity
`$42` at the north wall. `OwlStatueSouthFaceShrine` ($18:5E1B) moves the
entity to X=$50 and selects a four-sprite ROM display list based on the torch
palette effect. Its A interaction tests the current background palette for
`$E4`. The next interactive tick enters gameplay $0A, sets a $20 re-read
countdown and sets bit 4 of the **overworld** $AC status ($D8AC).
Bank 01's mural handler ($6AF8) requests tileset $14 and tilemap $15. In
subtype 4 it opens $0E7 at counter $80, pauses the counter during dialog,
and waits for the counter to wrap before accepting the exit button.

### Staged comparison

Run `python tools/face-shrine/ancient-mural.py ROM` with PyBoy 2.8.1 and the
English DX v1.0 ROM identified above. The dark and lit routes each start with
fresh SRAM. In house $A3 the script redirects all four exit records to indoor
$16:$7F at (80,40), clears the previous entity slots, places Link at the house
exit, sets Knight room status $9C and Face Key count 1, sets sword level one, and equips ten powder
uses on B. After taking the house exit, both ROM routes use only controller input.
The Java dark-reading check uses the same Knight-room start. The Java lit
route now begins outside with a bow, sword ownership and powder and earns
its own key as described below.

| PyBoy frame after staging | Observed checkpoint |
| --- | --- |
| 184, dark route | A at (80,27) opened $0E6. Both torches remained $AB, BGP was $FE and $D8AC was zero. |
| 188, lit route | The left torch became $AC at (68,99), with BGP $F9. |
| 263 | The right torch became $AC at (92,99), with BGP $E4. Two uses consumed. |
| 360 | A at (80,35) had entered the mural and $D8AC was $10. |
| 581 | Subtype 4 displayed $0E7. |
| 1592 | After advancing with A and dismissing with Start, Link was back in interactive $16:$6F at (80,35) with both torches lit and $D8AC still $10. |

Java reproduced the dark refusal, separate torch changes, powder consumption,
story flag at scene entry, dialog, and return to player control. The settled
160×144 picture matched PyBoy over every pixel. SHA-256 of row-major RGB
channels reduced to five bits each was
`abba6877d6f525a31a71f178308ee1c337e5b5d6678e09d4bac6011a0761843b`.
Only the settled picture was pixel-compared. Java used a 22-frame Right hold
to approach the second torch, versus 25 in PyBoy, and paced dialog advances
independently. Exact transition timing, audio and saving/reloading remain
unmeasured for the mural.

All nine focused cases passed across the mural, Knight/Face Key, NPC sprites
and Marin cinematic regressions. The opening house replay again cleared 22
checkpoints with the Java state trace hash recorded above.

### Leaving the shrine and hearing the owl

In the integrated Java route Link starts outside in `$AC` with the bow on A,
30 arrows and ten powder uses on B. Buttons take him through the entrance,
the twelve-hit Knight fight, Face Key collection, both torch lightings, the
mural and back out through the three indoor rooms. The shrine interior and
return use one uninterrupted game session. Travel from the owl to the
northern keyhole remains staged.

At `$06:6813` the owl in room `$AC` checks the mural's room-status bit
`$10`. The sword ownership check at `$06:68EF` also applies. The owl
lands, opens the room's dialog through the overworld lookup, sets bit
`$20` after Link hears it and flies away. Java previously left the owl
waiting in state zero even when the mural flag was set.

The extended PyBoy mural driver walks down from the mural to the real exit.
It opened owl dialog `$0C8` at (88,64) on frame 2278 and set `$D8AC` to
`$B0` by frame 3385. After the owl departed, Down moved Link to (88,72).
Java verified the same dialog, both story bits, departure and return to
player control. The ROM fight and mural runs start separately. The
extended mural driver SHA-256 was
`bd6dd95ffc8af95de0b4ca6270a0b46a237781e5a025ccfebb56f566a33819b9`.

## Northern shrine rise debris

The $8C opening at $19:6841 emits the dust branch of entity $A7
($07:5F4D). Its first private countdown is $AC. Later rise stages reset
only the transition countdown to $30. During shake updates after that
private timer expires, the handler attempts one spawn when the frame
counter is divisible by four. It samples X from $19:6A47 and Y from
$47–$4E. The pair stays at its spawn position. It uses tile $30 until
the last four draws, then tile $32, with OBJ palette 1 and an X-flipped
right half. The final draw writes the entrance object $E3 at $33 and
adds status bit $20 to the existing keyhole bit $10.

The PyBoy probe used fresh SRAM and the English DX v1.0 ROM. It redirected
the house exit to $8C at (120, 72), supplied one Face Key, and walked up
into the keyhole. Frames are measured from the keyhole status write.
At frame 168 there was no dust. Frame 180 showed three pairs and frame
192 showed four, including the later tile variant. The pairs were still
emitting at frames 216 and 274. At 324 the entrance object was $E3,
status was $B0 and dust was still visible. By 350 it had cleared and the
Face Key byte still held one. The local probe SHA-256 was
`1468b88d1e60614f6cc94069888361aac01a605750cb53daf1d23a0a215b6c94`.

Java's staged test observes no dust at 160, both variants at 192, dust
still present after the entrance becomes traversable at 324, and no dust
at 350. The decoded pixels for tiles $30–$33 matched across Java's
gameplay VRAM and PyBoy's bank 0 (SHA-256
`b2ca92df63789f78b9c5fa71bc60942611cca4fe77d6abf8450ed30e552ebdd8`).
The two starts use different frame-counter phases and random streams.
Counts can differ at a sampled frame near emission onset. Java retains
the final dust draw for the rest of its render frame, while DX clears
the entity slot after writing OAM. The staged ROM rise left its live warp
table without the $05:$D4 destination, so the crossing check is from
Java's live room. The focused test also checks the retained key and
persistence across save and reload.
