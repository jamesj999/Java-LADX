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

The controls-only route through Turtle Rock, exact fight RNG and per-frame trajectory alignment remain unverified. Full fight framebuffer comparisons remain open. The separate Java opening-house replay reached room A2 with the shield. Its 22 checkpoint images matched the existing local Java capture for route SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.

Disassembly entry points are `HotHeadEntityHandler`, `BlainoEntityHandler`, bank 03's glove collision at 73EB, `LinkMotionUnknownHandler` in bank 02, `AnimateBossAgony_18` and `DropHeartContainer_05`. The ROM-backed regression is `TurtleRockEncounterTest`.

A bounded PyBoy capture on English DX v1.0 redirected the house exit to
room $3F, placed Link at the late uppercut glove and staged Blaino's private
daze countdown. The original handlers produced the hit at sample 1766. Pose
$6A and two tile-$24 sprites appeared in the OAM buffer at contact. The stars
cleared on the next sample while $6A stayed latched during flight. A second
capture with the countdown untouched retained the preceding standing pose.
The stage with daze reached (X,Y,Z) = (118,112,36) twelve samples after contact.
Room $5D loaded Link at (80,80) with Z=112. The active descent used the
alternate walking pose $01, then returned to idle $00 after touchdown at
sample 1911. Right input moved Link again at sample 1914. The captured
VRAM bytes for the stars matched the CGB `CharacterVfxTiles` source at $2C:4240.
The focused Java regression checks the pose and star lifetime, launch distance,
warp destination, descent pose, recovered idle pose and miniboss flag.

## Hot Head lava and shell effects

The staged English DX v1.0 PyBoy capture used the house-exit redirect and
rod cadence above, with the disassembly at `b68a5de1`. It sampled entity
slots and OAM. Coordinates are entity origins except where marked OAM.

| Checkpoint | Original ROM | Java |
| --- | --- | --- |
| Takeoff | Sample 357 creates a private-state 1 splash at (88,48,0) with countdown 20. The splash handler picks display lists 6 and 5 across the countdown-10 boundary. | The room regression sees both ground-level splash poses from the same ROM rectangle table, indexed locally as 4 and 3. |
| Airborne foam and landing | Sample 377 has the boss at Z 18 and tile `$26` at ground OAM Y 82. At 407 the boss lands at (79,72) and creates one splash and four moving drops. | The renderer places the four-entry `$26` list at ground Y + 10 when body Z is zero or at least 9. Landing keeps the four drops and adds the same timed splash. |
| Shell crack | Sample 4988 spawns two fragments at X 71 and 87 relative to the pre-update boss X 79, with Y 72 and Z 7. At 5014 the fragments switch to the landing handler with countdown 15. | The room regression checks both ROM pair variants at parent X ± 8 and inherited Y/Z. The controller spawns them at countdown 64 with break sound `$29`, then uses the existing drop landing animation and cleanup. |
| Exposed core and reward | The exposed core takes two 4-point hits. The heart appears at (80,112,112). | The regression checks 8 core HP, two 4-point hits, one collectible heart, opened shutters and boss suppression on re-entry. |

Bank `$05` handlers `$63A8` and `$6444` call `$65D9` for the
splash overlay. The splash uses the last two records of `Data_005_66A5`.
The body foam comes from `Data_005_66F5`. The shell break handler calls
`$657F` for the two fragments, which use `HotHead2SpriteVariants`.
Its X-offset lookup deliberately spans the adjacent `$657A/$657C` data.
A second staged PyBoy capture checked the shell shake and moving trail:

| Checkpoint | English DX v1.0 ROM and OAM |
| --- | --- |
| Moving core, samples 1000 and 1008 | Type `$0A` appears eight frames apart. At 1000 the body moves from (80,72,4) to (82,73,4) while the trail stays at (80,68). The first rendered countdown is 14 after the ROM decrements the initial 15. |
| Trail OAM, sample 1000 | In write order, the four (X,Y,tile,attributes) entries are (96,68,`$6C`,`$20`), (88,68,`$6E`,`$20`), (80,68,`$6E`,0), and (72,68,`$6C`,0). These use the current room's 8×16 OBJ tiles and palette 0. |
| Shell countdown 69 through 62, samples 4982–4989 | The X deltas are +1, +1, −1, −1, +1, +1, 0, 0. At 64, the fragments spawn relative to X 79 before the boss moves to X 80. |

The Java room regression checks the countdown window, pre-shake fragment
origin, and trail cadence and origin during the rod fight. The comparison
covers selected entity and OAM checkpoints under staged inputs.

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

## Fresh-file Organ exit through Turtle Rock entry

The [controller suffix](../../tools/turtle-rock/fresh-organ-to-turtle-rock-java.tsv)
continues from the [fresh Eagle’s Tower Organ exit](face-shrine-entrance-route.md#fresh-file-eagles-tower-collapse-through-the-organ-exit).
At frame 1,024,544 Link has 80 health, 26 Bombs, 14 Magic Powder,
two arrows, 19 rupees and no Bow. The first seven dungeon progress bytes
are `03 03 03 03 02 03 07`. The tower entrance’s room status is `$90`.
The Ocarina song mask is `$07` and Manbo’s Mambo is selected.

Link descends the eastern caves and crosses the upper bridges with the
Hookshot. He climbs the western ridge, bombs the cave entrance in `$13`
and raises the Mirror Shield against the flame. On the far side, he
rearranges the inventory for Turtle Rock, selects Frog’s Song and wakes
the head. The level-one Sword defeats it and Link enters the dungeon.

| Frame | Fresh Java checkpoint | Health |
| ---: | --- | ---: |
| 1,024,582 | Descends the tower ladder to overworld `$0E (88,88)` | 80 |
| 1,027,597 / 1,028,186 | Exits the eastern passage in `$1D (24,48)`, then climbs to `$0C (53,102)` | 60 |
| 1,031,174 | Leaves the western caves at `$15 (136,64)` | 52 |
| 1,033,311 / 1,033,406 | Bomb opens the wall in `$13 (88,26)`, then Link enters `$1F:$FE (112,124)` | 40 |
| 1,033,846 / 1,033,847 | Mirror Shield blocks and splits the flame in `$1F:$EE (135,72)` | 40 |
| 1,034,418 | Exits the flame cave to overworld `$03 (72,80)` | 40 |
| 1,036,654 | Frog’s Song wakes the head in `$10` and raises it to 16 HP | 20 |
| 1,038,363 / 1,038,683 | Head reaches zero HP, then room status changes to `$A0` | 20 |
| 1,038,992 | Turtle Rock title dialog in `$07:$5D (80,124)` | 20 |

The entrance checkpoint retains all seven instruments, 25 Bombs, 14 Magic
Powder, two arrows, 19 rupees and 53 recorded deaths. Sword is on A and the
Ocarina is on B with Frog’s Song selected. The inventory cursor is at slot 3,
and the D8 entrance room status is `$8C`.

The headless replay rendered all 1,038,992 frames from New Game and sampled
14,890 controller commands. It used a retained framebuffer in memory and
the stock trace row format. The first 1,024,544 trace rows match the
published Organ exit trace. The checkpoints above count completed updates.

Append the suffix to the complete 1,024,544-frame input in the Organ exit
evidence. Set `organ_route` to that assembled TSV, `ROM` to the local
English DX v1.0 ROM, and `out` to a local output directory.

```sh
cat "$organ_route" tools/turtle-rock/fresh-organ-to-turtle-rock-java.tsv > "$out/d8-entry.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/d8-entry.tsv" -PopeningOutput="$out/stock")
```

| Recording | SHA-256 |
| --- | --- |
| Full Java input through the Organ exit | `4891052cc8de9ce4615c21ae90daad4285a91299a5ec4a461ac62a15e45ca1f7` |
| Java trace through the Organ exit | `f4c1a10ef6cb7a25aea2b3f09d3b31ffc845846dca74cc5a29cdb9b456774731` |
| Turtle Rock entry suffix (438 commands, 14,448 frames) | `1fb3795bd670ca11a0ce6a189edce3bae254ac7415dd307160a84bfa3da9b88d` |
| Full Java input through Turtle Rock entry | `028e4db5528b5aec4fa4f541e7bde5f52179c933f94f30262633278c7216d20d` |
| Full rendered Java trace through Turtle Rock entry | `9f49023f443100839d45055f6d7de110b6426b86f9669415b9aee1c922caa19f` |

## Fresh-file Gibdo key and Bow

From the Turtle Rock lobby, the fresh replay follows the funded key route
with the inventory arranged during the approach. A normal Continue and a
38-frame wait before confirming it synchronize the frame counter for the
successful Vire retry. Link takes a key on each side of the dungeon, spends
both, refills Bombs and Powder, and collects the Gibdo key in `$3E`.

Manbo’s Mambo takes Link first to the lobby and then, after he walks out,
to Manbo’s Pond. He crosses Ukuku Prairie to Mabe, buys three hearts and
leaves the shop with the Bow while the shopkeeper faces north. The shop’s
Bow award sets the arrow count to 20. The route already owns the Shovel
and the Ballad on arrival, so it can go directly to the Bow shelf.

| Frame | Fresh Java checkpoint | Health |
| ---: | --- | ---: |
| 1,046,607 | Vire cleared in `$07:$57 (140,40)` | 16 |
| 1,057,447 | West key collected at `$07:$4C (40,60)` | 28 |
| 1,069,143 | East switch pressed in `$07:$58 (42,26)` before Continue | 0 |
| 1,076,216 | Second key collected at `$07:$5A (42,58)` | 12 |
| 1,079,290 | Bomb refill at `$07:$45 (140,58)` after spending both keys | 28 |
| 1,083,998 | Gibdo key collected at `$07:$3E (41,60)`, with 20 Powder and 25 Bombs | 36 |
| 1,086,164 | Mambo lands at `$00:$45 (56,96)` | 32 |
| 1,092,992 | Three-heart purchase settled at `$0E:$A1 (92,96)`, with 12 rupees left | 52 |
| 1,093,839 | Bow acquired and theft dialog dismissed outside the shop at `$00:$93 (72,98)` | 52 |

Append [Gibdo key inputs](../../tools/turtle-rock/fresh-turtle-rock-gibdo-key-java.tsv)
and [Bow inputs](../../tools/turtle-rock/fresh-gibdo-key-to-bow-java.tsv) in
that order to the full Turtle Rock entry input above. Link has 20 arrows,
20 Magic Powder, 25 Bombs, Manbo’s Mambo selected and 56 recorded deaths
at the Bow checkpoint. The Bracelet is on A and the Sword is on B.

| Recording | SHA-256 |
| --- | --- |
| Gibdo key suffix (2,145 commands, 45,006 frames) | `b308ff4a3afccd75d49bf2621a4e19b3323d41b483e86af3b0f5f126e80a137f` |
| Full Java input through the Gibdo key | `25090940a63a1a8bd2ac46f9431319fe1452554183fdda184fc4d3674859a566` |
| Java trace through the Gibdo key | `5e461897b0fd40621e16370bdba2b8b13d56342e58973770cc668b8652583cf9` |
| Bow suffix (135 commands, 9,841 frames) | `dc6de001c633048be7b938fd5cdedcd46806fcfe4f76d853ec6c6aa97cf56fb0` |
| Full Java input through the Bow | `b054cbeaafddea7435f5632039a2921973fa77b1e595188c0fc55b82f161f39c` |
| Java trace through the Bow | `3833ccf0e6114413165848fc9b2ed0529a6fe13d45bc03b9b503e329ed433974` |

## Fresh-file Bow through Blaino defeat

The [Bow-to-Blaino inputs](../../tools/turtle-rock/fresh-bow-to-blaino-java.tsv)
continue from the Bow checkpoint at frame 1,093,839 with 52 health, 20 arrows,
20 Magic Powder, 25 Bombs, one D8 Small Key, 12 rupees, Ocarina song mask
`$07` and seven instruments. Link crosses the `$0A:$B9` through `$0A:$BC` Tal
Tal caves alive, with a minimum of four health, instead of taking a Continue in
`MAP_CAVE_B` (`$0A`). He uses three normal Continues outside `$0A`: one on the
overworld and two in Vire’s room (`$07:$57`).

Link re-enters Turtle Rock, clears the third lock in `$07:$43`, shoots the
statue eye in `$07:$41` for its key, spends keys on the gear approach, climbs
to `$07:$37`, and defeats Blaino in `$07:$3F`. Both shutters are open and
`dungeonProgressFlags[7] & 1 == 1`, so the miniboss warp is active. He retains
8 health, 19 arrows, 20 Magic Powder and 24 Bombs.

| Frame | Checkpoint | Position | Health | Inventory |
| ---: | --- | --- | ---: | --- |
| 1,093,839 | Bow pickup | `$00:$93 (72,98)` | 52 | 20 arrows, 20 Powder, 25 Bombs, 1 D8 key |
| 1,109,567 | Tal Tal east exit | `$00:$18 (136,18)` | 4 | 20 arrows, 20 Powder, 25 Bombs, 1 D8 key |
| 1,145,199 | `third-lock` | `$07:$43 (149,103)` | 12 | 20 arrows, 20 Powder, 25 Bombs, 0 D8 keys |
| 1,147,350 | `statue-key` | `$07:$41 (39,61)` | 8 | 19 arrows, 20 Powder, 24 Bombs, 1 D8 key |
| 1,149,640 | `gear-keys-spent` | `$07:$43 (10,32)` | 8 | 19 arrows, 20 Powder, 24 Bombs, 1 D8 key |
| 1,151,741 | `upper37` | `$07:$37 (40,80)` | 8 | 19 arrows, 20 Powder, 24 Bombs, 0 D8 keys |
| 1,153,637 | `blaino-cleared` | `$07:$3F (131,77)` | 8 | 19 arrows, 20 Powder, 24 Bombs, 0 D8 keys; shutters open, warp flag set |

| Recording | Commands | Frames | SHA-256 |
| --- | ---: | ---: | --- |
| Bow-to-Blaino suffix | 1,612 | 59,798 | `46cff7c00cd6a5f230db095d190feb6dddf84a001cb69597367b2120f3280e61` |
| Full Java input through Blaino defeat | 18,782 | 1,153,637 | `11628ae9f74a83f03f95d591d7c4267f1a8109da5dba43c094c2de3edc656adb` |
| Java trace through Blaino defeat | | | `f3f767cc009b4c2b458912d6ef7080f42b7ef461157351e5cc28b9dea591a980` |

## Fresh-file Blaino defeat through Thunder Drum exit

The [Blaino-to-Thunder-Drum inputs](../../tools/turtle-rock/fresh-blaino-to-thunder-drum-exit-java.tsv)
continue from `blaino-cleared` at frame 1,153,637. Link returns to flip the
crystal switch in `$07:$52`, defeats Smasher in `$07:$5B`, opens the `$07:$37`
Magic Rod chest, takes Blaino’s warp, lights the `$07:$46` torches for the
Small Key, defeats Cue Ball in `$07:$38`, and collects the Nightmare Key in
`$07:$32`. He traverses the ice passages, defeats Hot Head in `$07:$34` and
takes the Heart Container (11 hearts, 88 health), then collects the Thunder
Drum in `$07:$30`. This sets bit `$02` across all eight
`dungeonProgressFlags[0..7]`. The normal instrument warp exits to overworld
`$00:$10 (88,16)` with Magic Rod, Bow (19 arrows), 20 Magic Powder, 22 Bombs,
Roc’s Feather, Sword and Ocarina songs `$07`.

| Frame | Checkpoint | Position | Health | Inventory and keys |
| ---: | --- | --- | ---: | --- |
| 1,153,637 | Blaino cleared | `$07:$3F (131,77)` | 8 | 19 arrows, 20 Powder, 24 Bombs, 7 instruments, 0/0 keys |
| 1,164,072 | Crystal toggled | `$07:$52 (71,98)` | 8 | 19 arrows, 20 Powder, 22 Bombs, 7 instruments, 0/0 keys |
| 1,167,598 | Smasher cleared | `$07:$5B (95,109)` | 49 | 19 arrows, 20 Powder, 22 Bombs, 7 instruments, 0/0 keys |
| 1,169,746 | Magic Rod | `$07:$37 (55,42)` | 56 | 19 arrows, 20 Powder, 22 Bombs, 7 instruments, 0/0 keys |
| 1,175,587 | Torch room | `$07:$46 (80,115)` | 40 | 19 arrows, 20 Powder, 22 Bombs, 7 instruments, 0/0 keys |
| 1,176,177 | Torch key | `$07:$46 (132,58)` | 32 | 19 arrows, 20 Powder, 22 Bombs, 7 instruments, 1/0 keys |
| 1,182,430 | Cue Ball cleared | `$07:$38 (141,107)` | 24 | 19 arrows, 20 Powder, 22 Bombs, 7 instruments, 0/0 keys |
| 1,183,892 | Nightmare Key | `$07:$32 (136,58)` | 24 | 19 arrows, 20 Powder, 22 Bombs, 7 instruments, 0/1 keys |
| 1,192,597 | Hot Head cleared & Heart Container | `$07:$34 (80,114)` | 88 | 19 arrows, 20 Powder, 22 Bombs, 7 instruments, 0/1 keys |
| 1,193,062 | Thunder Drum | `$07:$30 (80,58)` | 88 | 19 arrows, 20 Powder, 22 Bombs, 8 instruments, 0/1 keys |
| 1,194,688 | Turtle Rock exit | `$00:$10 (88,16)` | 88 | 19 arrows, 20 Powder, 22 Bombs, 8 instruments, 0/1 keys |

| Recording | Commands | Frames | SHA-256 |
| --- | ---: | ---: | --- |
| Blaino-to-Thunder-Drum suffix | 1,245 | 41,051 | `de914da220a9dc1e14dce67a5d44d061547d672343c9a8ed74a7e01c1ea7a9b0` |
| Full Java input through Thunder Drum exit | 20,027 | 1,194,688 | `6d1b1848611e1aa8fb04b1994d750496380576db26b3dfa97a74cedbbaa85108` |
| Java trace through Thunder Drum exit | | | `25fa121f5a9724835443017a2831202f34bd46d32a37625b253e30f7e750e6eb` |

Continue with [Fresh-file Thunder Drum exit through THE END](final-nightmare.md#fresh-file-thunder-drum-exit-through-the-end).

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
`python tools/turtle-rock/vire.py ROM`.

## Eastern switch and trap chest

The entrance replay now also stages Roc’s Feather on B and the level-two
Bracelet and Pegasus Boots in the backpack. After the Vire fight and re-entry check, the same
session travels east without further staging. In $58 Link jumps across the
lava, equips the Bracelet through the menu, lifts the pot at cell $12 and
steps on its switch. Both runs verify the exposed $AA floor switch and
the open east doorway. Both lose health in the lava during the return
crossing. At the $59 chest, Java reached (72,90) and PyBoy (71,90).
The opened object became $A1 and both engines spawned a live Zol. A
Feather jump across the eastern lava strip led into $5A. At the west entrance to $5A Java had 37 health and PyBoy had 34.

In the ROM chest table, indoors B room $59 contains $22. The chest routine
at $07:$7BEA branches on this value and spawns actor $1B with horizontal
speed $08, upward speed $18 and private countdown $50. ZolGelPhysics at
$06:$7D0F updates position first and skips background contact while that
countdown is active. Before the fix the Java Zol crashed on its first
horizontal movement while trying to call a missing collision probe. The
room test now plays 100 frames after opening the chest and checks the Zol
before continuing east.

## Eastern lava puzzle and first small key

Both entrance runs continue from the west side of $5A on ordinary buttons.
Link equips the Boots on A, keeps the Feather on B and crosses the lava.
The revised Java inputs approach the lava along Y=100 and steer northeast
late in the jump, as the ROM inputs do. In this replay both engines first
report Link airborne at (73,100) with Z=2 and velocity (28,0) in sixteenths
of a pixel per frame. The $00:$14C3/$14C7 tables supply the takeoff velocity.
Both engines carry (28,0) through straight flight. The first northeast frame
uses the carried speed for XY movement, clears the run flag at $02:$43F4,
and leaves velocity (27,-1) for the next frame. Java turns after 23 airborne
frames and PyBoy after 21. The comparison covers those motion states and the
key route. Java can continue a straight run on dry ground after landing.
The ROM clears the run flag at $02:$456C. Room-wide timing and side-view
motion are outside this comparison.

Link pushes the block west from the east bank. Bank $07:$512F starts
the block after 16 directional contact frames. Its moving handler queues
turns between tile centers. Steering through all 23 lava cells drops a
small key. Link waits at (129,72) in Java and (129,80) in PyBoy while it
falls. Walking
west and then north collects it and increases the dungeon key count from
zero to one. Java ends at (42,50) with 32 health units and the ROM at
(41,59) with 28. The initial entrance and equipment were staged once.
Emulator snapshots helped find the jump timing. The recorded verification
runs replay from the opening setup without loading snapshots.

Reproduce with `TurtleRockVireTest` and `python tools/turtle-rock/vire.py ROM`.
The SHA-256 hashes of the complete eastern input suffixes are
`402a559949e9a47b57e9be21abfc01f24900730d455dd5dfaf5437cb63fa3e6a`
for [Java](../../tools/turtle-rock/east-java.tsv) and
`85e2d9095e0f09b2aef253464f634acdf68d53412f0253acd567ad38887d370a`
for [PyBoy](../../tools/turtle-rock/east-rom.tsv).

## Smasher rematch and Stone Beak

After earning the lava puzzle key, both runs continue east from $5A and
enter $5B. After the dash physics change in `73e702ca`, the former Java
suffix stopped in $5A. The re-recorded suffix starts at the same earned
key checkpoint and enters $5B at (10,74) with one small key and 28 health
units. The indoor B entity stream places Smasher at column 4, row 3.
Link equips the Bracelet through the inventory, catches the ball and throws
it back four times. The replays check Smasher's HP at 8, 6, 4, 2 and 0.
After the shutters open, Link takes the south exit to $5F and uses the
Feather to reach the chest from below. Both engines open the chest at cell
$28 and set the active dungeon's Stone Beak flag. Java finishes at (140,58)
with 76 health units and still holds the small key. The ROM finishes at
(136,58) with 112.

At $06:$4811–$482B the Smasher ball checks the Bracelet slot, with B taking
priority, and reads the newly pressed button bits in hJoypadState. Holding
A before walking into the ball failed to catch it in the original fight.
Java previously accepted that early hold. The handler now uses the existing
Bracelet press edge. The separate Face Shrine encounter test exercises
both the early hold and subsequent presses. At $06:$48A7–$48BE each return
subtracts two HP and the fourth puts the body and ball into their death states.

The fight timings were chosen using read-only actor positions. Verification
replays the recorded buttons from the same staged dungeon entrance. No
positions, equipment or health are assigned during the route. Run
`TurtleRockVireTest` and `python tools/turtle-rock/vire.py ROM` as above.
The Smasher suffix SHA-256 values are
`f97bd370eec75cbcbc97f0b4f6dfcca2778a0ae3ca5c7d76d1d264c746f5b136`
for [Java](../../tools/turtle-rock/smasher-java.tsv) and
`4678aa23ea40bbec39279f577416ce926059e8acc963a37e5aa8d2e23af25e77`
for [PyBoy](../../tools/turtle-rock/smasher-rom.tsv).

## Stone Beak to the keyed passage

Both recordings continue from the Stone Beak chest with the existing staged
dungeon entrance and equipment. Link dismisses the chest dialog, equips the
sword, clears the four snakes in $5F and exits north to $5B. On returning
to $5A, the room rebuilds its lava puzzle. Link fills it again to reach the
west side, and the key count stays at one. He backtracks through $59, $58
and $57, takes the north exit to $4F and walks east along its lower passage
to $50. Link uses the moving block to fill a path north and east, then
pushes the separate $A7 block at cell $16 into the lava at $17. The
resulting north exit enters the central corridor of $49.

| Checkpoint | Java | English DX v1.0 |
| --- | --- | --- |
| Return to $5B | (126,59), 44 HP, one key | (126,61), 88 HP, one key |
| Enter $50 from $4F | (15,109), 40 HP | (14,110), 60 HP |
| Clear block $16 in $50 | (103,32), source $0D, destination $06 | (103,32), source $0D, destination $06 |
| Enter $49 at the keyhole block corridor | (103,93), cell $26 is $DE, one key | (103,93), cell $26 is $DE, one key |
| Spend the key | Cell $26 becomes $0D, zero keys | Cell $26 becomes $0D, zero keys |
| Attempt the east door in $4A | (140,64), door still $33, zero keys | (140,84), door still $33, zero keys |

Before the fix, the Java push from (88,32) stopped at X=92 with the
block still in place after 102 Right frames. The ROM object physics table
maps $06 to lava physics $0B. The pushed-block handler checks the
destination at $03:$5295 before settling the object. The ground handler at
$03:$78F1 uses the same unload path for lava and deep water. Java now
allows the push and leaves the destination lava intact. The connected
replay checks both cells and proceeds through the keyhole block.

The reproducible stopping point is the second Small Key gate in $4A.
Its object stream places a right key door ($EF) at cell $39, paired with
the left key door ($EE) in $4B. The $49 block consumes the one key from $5A.
In both engines, holding Right for 92 frames on the east bank terminates in
$4A. A westward detour through $49 and $48 reached the east side of $47,
where Feather jumps into the block column at (100,66) ended in a lava
respawn. A separate ordinary-controls branch after $5F went north from
$5B into $53 and took its stairs to $69. Walking and jumping left at
(83,48) hit the central wall. Down+Left reached the lower floor, where the
attempted platform jumps yielded no crossing to $68. These observations
cover the attempted approaches on the original eastern branch.

The replayed suffixes start immediately after the existing Stone Beak
checkpoint. Route discovery used read-only positions and, in the ROM
probe, local snapshots. The committed runners replay from the staged
entrance without loading snapshots or assigning any state mid-route.
Reproduce with `TurtleRockVireTest` and
`python tools/turtle-rock/vire.py ROM`. The input SHA-256 values are
`e242c48fbe5a5724f703f3fdf9d6774c7d868f536cb993aa7d2f6453b3f27675`
for [Java](../../tools/turtle-rock/rod-approach-java.tsv) and
`b48e3aa509ef3e1cad04deae57fb7a37fd67dece42a8bb8487794f215f419e41`
for [PyBoy](../../tools/turtle-rock/rod-approach-rom.tsv).

## Western key and the east key door

The western branch starts at the same first re-entry to $57 with the same
equipment. It clears the snakes in $56, defeats Hinox in $4E, and uses the
$4D moving block and Feather to reach $55. Killing Rolling Bones in $54
opens the north shutter to $4C. The Indoors B room-event table gives $4C
event $81, which drops a Small Key after the Vire and its bats are gone.
The chest table lists other Small Keys in $3D, $40 and $46. The $46 chest
uses event $65 and requires two lit torches. The connected branch uses the
$4C drop and does not change the entrance equipment.

Java previously left the Rolling Bones bar active after the body disappeared.
The bar counted against the $54 kill-all event and blocked the north shutter.
The ROM bar handler at $06:$6F03 waits while the body is dying, then runs
six collapse steps at three-frame intervals. Its last step unloads the
bar and records its cleared-entity bit. Java now follows that sequence.

The return goes south from $54 to $5C and takes the tractor-device warp to
$5D. Both inputs include a retry at the respawned entrance Vire with the
western key retained by ordinary game-over controls. The branch then
returns east through $58 and $59, skips the Zol chest in $59 on the
successful crossing, and clears the $5A lava puzzle for the second key.
It retraces the lower passage of $4F to $50. After the block at $49 and
the east door at $4A, Link has spent both keys. Door contact at ROM Y=72
opened the east door in both engines. Holding Right at Y=64 or 65 had
left it shut even with a key.

| Checkpoint | Java | English DX v1.0 | Small Keys |
| --- | --- | --- | ---: |
| Hinox in $4E | (82,128), 68 HP | (80,114), 44 HP | 0 |
| Rolling Bones and bar gone in $54 | (111,51), 112 HP | (31,81), 60 HP | 0 |
| Pick up the Vire key in $4C | (40,60), 60 HP | (39,61), 48 HP | 1 |
| Tractor warp returns to $5D | (80,124), 52 HP | (80,124), 44 HP | 1 |
| Pick up the lava-puzzle key in $5A | (42,58), 24 HP | (41,58), 16 HP | 2 |
| Spend the key at $49 cell $26 | (102,46), 24 HP | (104,128), 12 HP | 1 |
| Enter $4B through the opened door | (10,72), 48 HP | (11,73), 32 HP | 0 |
| Take the north flip wall into $45 | (80,111), 40 HP | (80,111), 32 HP | 0 |
| Reach the $45 west wall | (20,74), 32 HP | (20,74), 17 HP | 0 |

The west boundary of $45 remains object $49 at cell $40, the hidden
bombable left wall. Its matching wall is object $42 at $44 cell $49.
Neither replay has bombs. A separate controls-only branch entered the
$4B staircase at (88,80) and loaded $67 at (136,128) in both engines. Its
map and warp records connect through $66 to $31 and the $35 Medicine
chest. Blaino's only door is north from $3F to $37. The staircase to
$37 connects through $65 and $64 to $43, so the tested $67 stairs do not
bypass the bomb wall toward Blaino. The $49 north wall is also bombable,
and the north shutter of $45 leads to the $3E key room with no east door
to $3F. A connected bomb acquisition and entry to Blaino remain open.

Run `TurtleRockVireTest` for both Java branches and
`/tmp/ladx-dungeon-py312/bin/python tools/turtle-rock/vire.py ROM --west`
for the original comparison. Every recorded frame after the existing
entrance staging uses controller input. The suffix SHA-256 values are
`bab7be9ef3e92d3a0773fc153d064b86ed2646bfb907ff294cbf80752373a19d`
for [Java](../../tools/turtle-rock/west-java.tsv) and
`17d6bc17b792b6a37aaaf70e3fb000e56f84c336bf505cb15602ed156f398e06`
for [PyBoy](../../tools/turtle-rock/west-rom.tsv).

## Two-key route to the floating bomb refill

The new branch follows the western recording through both key pickups,
both expenditures and the flip wall into $45. It branches at the existing
`room45` checkpoint so the original zero-ammunition west-wall replay
remains intact. The branch walks east from (80,111), then makes two Feather
jumps north along the east side to collect the floating item at (136,64).
The $45 entity stream places $86 at row 3, column 8. The initialization at
$03:$49F4 selects variant 2 from the loaded entity origin. The pickup
dispatch at $06:$7B95 selects `FloatingBombsHandler` at $06:$7BD0.
The $58 floating item instead selects variant 1, which grants powder.

| Checkpoint | Java | English DX v1.0 |
| --- | --- | --- |
| Entry to $45, two keys spent | (80,111), 0 bombs | (80,111), 0 bombs |
| First jump lands beside the eastern blocks | (140,76), 0 bombs | (139,76), 0 bombs |
| Second jump collects variant 2 | (140,58), 10 bombs | (139,64), BCD $10 bombs |
| Open the subscreen | 10 bombs, Bombs slot absent, west wall $49 | BCD $10 bombs, item $02 absent from all 12 slots, west wall $49 |

The ROM's 12-frame second jump reached Y=64 in Java without collecting
the item. Extending the Java hold to 18 frames collected it. This
comparison checks the pickup and inventory outcomes at each engine's
recorded checkpoint. Exact collision-frame alignment remains open.

The reproducible blocker is the missing Bombs inventory item in the staged
file. The refill caps and writes `wBombCount` and returns. It never calls
`GiveInventoryItem`. The Mabe shop's 10-rupee purchase at $04:$7AAE and
the ordinary $38 pickup at $03:$6385 both grant inventory item $02.
Overworld $91 places a $38 pickup at row 2, column 2.
Neither inventory-granting source was reached on this recording. An
ordinary-controls detour from `westreturn` exited to overworld $10,
confirmed re-entry to $5D on a separate run, and reached (17,67) in $11
when heading east toward an external source. The $4B staircase detour from
`seconddoor` climbed the right ladder in $67 at X=136. Walking, jumping
left and jumping diagonally up-left from (136,44) ended above the lava at
X=98 or X=80 without reaching $66. The $35 refill beyond those stairs
also uses the ammunition-only handler. See the preceding section for
the route topology beyond the $45 west wall. Blaino and the Magic Rod
remain beyond this checkpoint.

Run `TurtleRockVireTest` and `python tools/turtle-rock/vire.py ROM --bomb-refill`.
Both recordings use the existing entrance staging and ordinary controls
afterward. The new input SHA-256 values are
`1b3100f2e1c2bafa5972ead9c15e9ee8111fded0fa1bff90d0d6cefd4280759f`
for [Java](../../tools/turtle-rock/bomb-refill-java.tsv) and
`d780924c1d66f6e6c46223c160d1622c0773c3f7cacf1bf10b0aa0d126bee3e6`
for [PyBoy](../../tools/turtle-rock/bomb-refill-rom.tsv).

## Bombs carried into the two-key route

This staged post-D7 entrance adds equipable Bombs ($02) in the third
subscreen slot, with zero initial ammunition. The inventory item
represents equipment already carried in the verified Face Shrine clear.
The route starts from the existing D8 entrance setup with a level-one
sword, Roc's Feather, Powerful Bracelet and Pegasus Boots. Java stages
the entrance warp and PyBoy redirects the house exit before entry. This
is a fresh fixture for the D8 route rather than a save imported from D7.
The recorded inputs after staging include the existing entrance Vire retry,
both key pickups and expenditures, and the $45 floating refill. They
perform no subsequent inventory, ammunition or world-state writes.
The preceding no-Bombs replay remains the negative case.

| Checkpoint | Java | English DX v1.0 |
| --- | --- | --- |
| $45 floating refill | 10 bombs | BCD $10 bombs |
| Subscreen swap | Bombs on A, Feather on B | Bombs on A, Feather on B |
| Blast from (20,74) | 9 bombs, $45 cell $40 becomes $3E | 9 bombs, $45 cell $40 becomes $3E |
| Walk west into $44 | (149,74), paired cell $49 is $3E | (135,74), paired cell $49 is $3E |
| West-bank approach to the next lock | (20,96), 0 keys, cell $61 is $DE | (23,96), 0 keys, cell $61 is $DE |

Walking and jumping directly west on the ROM's lower approach ended at
the central lava near X=70. Both recorded routes instead go north and
jump left across the narrow upper gap, then go south on the west bank.
The southward approach and Feather attempt stop at Y=96. The first
remaining gate on this line is the $44 key block at cell $61, next to
the southwest exit to $43. Both keys from the reused route have already
been spent. The $45 north shutter leads to a separate key route in $3E,
with no passage east to Blaino. The $4B stairs alternative was probed
above and exits on the Medicine route. No further key collection is
included here. The replay ends at the $44 gate before the $43 stairs,
Blaino or the Magic Rod.

Run `TurtleRockVireTest` and
`python tools/turtle-rock/vire.py ROM --bomb-wall`. The comparison checks
inventory, ammunition, wall objects, room entry and the next lock on the
original English DX v1.0 ROM in PyBoy. It does not establish frame or
pixel parity. The appended route SHA-256 values are
`dba56ec55df45b04a1bca2e198d5a8dff17ad93e9b8ee1d3deb31810c8b372e5`
for [Java](../../tools/turtle-rock/bomb-wall-java.tsv) and
`046fa2f837650d68e137b3a2b5cc0c4ee5ddf542cb626c535dff3ba81f5794c7`
for [PyBoy](../../tools/turtle-rock/bomb-wall-rom.tsv).

## Return from the $44 lock to the $3E Gibdos

On develop at `aaf4c60f`, both engines continue from the bomb-wall
recording's `lock44` checkpoint. The initial inventory and entrance
staging are the same as in the preceding section. Both recorded
continuations use ordinary controller input throughout. The recovered
PyBoy snapshots were used to explore timing. The committed ROM replay
runs continuously from the staged entrance and loads no snapshot.

| Checkpoint | Java | English DX v1.0 |
| --- | --- | --- |
| Back through the open wall into $45 | (10,74), 0 keys | (11,74), 0 keys |
| West blast opens $45 cell $32 | (23,74), object $0D | (23,74), object $0D |
| North blast opens $45 cell $34 | (75,26), object $0D | (74,26), object $0D |
| Four hiding Zols cleared and north shutter opens | (104,26), object $43, 3 bombs | (102,26), object $43, 5 bombs |
| Enter $3E from the south | (82,112), two Gibdos, 0 keys | (80,112), two Gibdos, 0 keys |
| Feather jump toward the ledge | (82,106), two Gibdos, 0 keys | (80,106), two Gibdos, 0 keys |

The $44 dialog timing differs. The Java suffix uses confirm presses and
longer waits, spending two extra bombs before leaving $44. Four further
bombs clear the $45 route in both engines. The checks compare progression
and selected object and actor state.

`MapLayout7` places $3E immediately north of $45. The Underworld 2 event
table gives $45 event $21 (kill all enemies, open shutters) and $3E event
$81 (kill all enemies, drop a key). `IndoorsB45Entities` places four $9B
hiding Zols. At $03:$693C the bomb handler checks for object $A9, the
blocks cleared along this route. `IndoorsB3EEntities` places two $1F
Gibdos above the row-$5 ledge in `IndoorsB3E`. The key-drop producer at
$02:$5425 places the drop at (40,60).

The initial probes tried to reach the upper floor directly from the
southern landing in $3E. On the ROM, walking north, a northward Feather jump and a
charged Pegasus Boots plus Feather jump all stopped at Y=106. A separate
ROM probe from the same entrance placed, lifted and threw a bomb north
from (80,111). The bomb bounced back below the ledge. Neither Gibdo was
defeated. The upper entrance at $3E cell $10 connects west to $3D, whose
staircase leads to overworld $02. The $02 staircase and the upper
entry from $3D remain unplayed from this start. The east-end route below
continues to the third key and the $44 unlock.

Reproduce with `TurtleRockVireTest` and
`python tools/turtle-rock/vire.py ROM --gibdos`. The local English DX
v1.0 ROM MD5 was `07c211479386825042efb4ad31bb525f` and the
disassembly checkout was `b68a5de1`. Suffix SHA-256 values are
`fd14cb63e7443e51a6d0a3643a7c969b822b5a1663fbedc0034cd6a4f46e2fec` for
[Java](../../tools/turtle-rock/gibdos-java.tsv) and
`47df85362c670e4ea62b8c110928116c3d9003330b2b043271a9de13bf061cd5` for
[PyBoy](../../tools/turtle-rock/gibdos-rom.tsv).

## Third key and the $44 southwest exit

The English DX v1.0 PyBoy replay continues from the preceding `ledge`
checkpoint. It uses the same staged house exit and inventory, the same two
key pickups and expenditures, and the same bomb refill. From the D8
entrance through $43 the replay uses controller inputs, with no snapshot
load or state edits after staging.

The disassembly's `Overworld02` puts the stair at cell $43 and gives it
warp record `E1 07 3D 58 10`. The return record in `IndoorsB3D` is
`E0 00 02 38 50`. `MapLayout7` puts $3D west of $3E, whose cell $10
is the upper west exit. Those records identify the exterior approach.
The connected run uses the existing southern entrance and passes around
the east end of the ledge instead. In `IndoorsB3E` the $A6 strip covers
row 5, columns 2 through 6, and the $DF floor continues east of it.
The Feather and rightward movement carry Link around column 6 before
turning north. He equips the level-one sword on A from the subscreen
and keeps the Feather on B.

| Checkpoint | Room | Position | Keys | Observation |
| --- | --- | --- | --- | --- |
| Southern ledge | $3E | (80,106) | 0 | Both Gibdos alive |
| Upper floor | $3E | (136,68) | 0 | Both Gibdos alive |
| Gibdos cleared | $3E | (53,47) | 0 | Both defeated by sword input |
| Key drop | $3E | (54,47) | 0 | Small Key actor present |
| Third key held | $3E | (38,52) | 1 | Small Key actor gone |
| Return south | $45 | (76,48) | 1 | Bombable west wall still open, cracked blocks reloaded |
| First return blast | $45 | (88,59) | 1 | Cell $44 cleared, 4 bombs left |
| Second return blast | $45 | (52,60) | 1 | Cell $43 cleared, 3 bombs left |
| Return west | $44 | (124,80) | 1 | Cell $61 still $DE |
| Third key spent | $44 | (29,112) | 0 | Cell $61 becomes $0D |
| Southwest exit | $43 | (145,112) | 0 | Cell $54 is another $DE key block |

The $44 return uses the upper lava crossing and the southwest walkable
strip. The run stops in $43. Its stair at cell $64 leads to the side-view
room $64 via `E2 07 64 18 10`. The key block on the stair approach
remains in place. The exterior $02/$3D approach, $43 stairs, and Blaino
are outside the connected recording.

The Java test preserves the controls through the southern ledge and
continues with the same east-end approach. Java-specific sword and Feather
inputs account for the Gibdos' positions and the $DF floor crumbling under
Link. The route needs no production mechanic changes. It verifies both Gibdos
gone with the key present, key pickup, and the open wall on returning to
$45. The return bombs leave two and then one bomb in inventory, with $45
cell $34 clear after the first blast. In $44, cell $61 changes from $DE
to $0D as the key count goes to zero. Link enters $43 at (149,112) with
its cell $54 key block intact.

Reproduce in Java with `./gradlew test --tests '*TurtleRockVireTest'` from
`java/` with the ROM configured. The
[Java suffix](../../tools/turtle-rock/third-key-java.tsv) SHA-256 is
`6063c3e3b608b151e5dcb60faaf3ba79bc55a2ebb263ce9193f9e5e739b3e368`.
The joined Java rows after the initial Vire sequence, using the same
normalization and recording order as the ROM replay below, have SHA-256
`d96cfc245ab5e30de964b5f5bd457167e335a51b24d30a0351bdf89bc5de4fd8`.

Reproduce with `/tmp/ladx-dungeon-py312/bin/python tools/turtle-rock/vire.py ROM --third-key`.
The ROM MD5 is `07c211479386825042efb4ad31bb525f`. The
[suffix](../../tools/turtle-rock/third-key-rom.tsv) SHA-256 is
`477677abd44a344440196bb8f98658343d79874da26847e2f1e1a8ad05608cac`.
The complete replay rows after the initial Vire sequence have SHA-256
`7d17a713bbf5223a610ae5a58fe75695bd20b950ff7edcbcecb2713b192bc182`
when joined with LF after removing blank and comment rows. The sequence is
`west-rom.tsv` through `room45`, then `bomb-refill-rom.tsv`,
`bomb-wall-rom.tsv`, `gibdos-rom.tsv` and `third-key-rom.tsv`.

## Fourth key, the stair block, and Blaino

At `a34dcfa4`, both connected entrance replays reached the closed Small
Key chest at `IndoorsB40` cell $36. The Underworld 2 chest table assigns
it `CHEST_SMALL_KEY` and the event table lists $00, so it needs no enemy
clear or chest reveal. Link pushes the two $A7 blocks out of the way and
opens the chest from the south. The original entrance inventory suffices
for this key.

| Checkpoint | English DX v1.0 in PyBoy | Java |
| --- | --- | --- |
| First entry to $43 | (145,112), 0 keys, $54 locked | (149,112), 0 keys, $54 locked |
| Approach to $41 | Bomb south from $43, then north from $48 and west from $42 | Clear the snake in $43, cross through its west shutter, then bomb west from $42 |
| Small Key chest $40 | (106,74), 1 key, chest $A1 | (104,74), 1 key, chest $A1 |
| Return to $43 with the original equipment | (116,104), 1 key, $54 still $DE after walking and Feather approaches | Connected comparison ends at the chest |

The Underworld 2 event table identifies additional keys in $3D, $41,
and $46. The direct westward probe from $3E stopped at the wall on the
upper floor. A separate branch from $54 went through $55 and steered
the $4D hole filler west and north to reach $46, whose $65 event reveals
a chest when two torches are lit. The walls prevent lighting both with
the nearby Powder approach tested. The successful route uses $40 and
$41 instead.

The `--blaino` recording stages a Bow, twenty arrows and the Hookshot
alongside the previous inventory at the original house exit. It uses the
same controls and assertions through the first entry to $43. From that
point it follows the bomb passages to $41 and fires a normal upward
arrow at the statue in cell $14. Its event $8F drops a Small Key at
(40,60). Link then opens the $40 chest, spends one key on $42 cell $18
and enters $43 from its raised west approach at (11,33). The Hookshot
catches the stair platform and delivers Link to (55,91). Link spends the
remaining key on $43 cell $54, steps onto the stairs at cell $64 and
takes warp `E2 07 64 18 10`. The route crosses the platforms in $64 and
$65, takes the ladder to $37, and stops after the room $3F Blaino actor
($BE) loads. It ends at (44,19) with four health units, zero Small Keys
and no Blaino combat. The continuous recordings load no snapshots and
make no state changes after entrance staging.

Java's normal arrow previously rebounded below the statue in a focused
$41 shot from (72,60). The ROM arrow handler at $03:$6A4E checks the
upward sprite direction, the statue-eye event trigger and the object
sample from `ApplySwordIntersectionWithObjects` at $03:$7CAB. Java now
uses that intersection for the upward ordinary arrow in a statue-eye
room and hands the resolved trigger to the existing key-drop effect.
The isolated Java regression starts in $41 with a Bow and verifies
that one arrow is spent and the Small Key actor appears. The connected
Java recording verifies the $40 chest. The raised $42 approach,
Hookshot, staircase, platform crossings and Blaino entry were played
continuously in PyBoy.

The English DX v1.0 ROM MD5 is `07c211479386825042efb4ad31bb525f`
and the disassembly was `b68a5de1`. Run the PyBoy paths with
`/tmp/ladx-dungeon-py312/bin/python tools/turtle-rock/vire.py ROM --fourth-key`
or `--blaino`. Run the Java paths with
`./gradlew test --tests '*TurtleRockVireTest' --tests '*PlayerArrowMotionTest'`
in `java/` with the same ROM configured.

| Recording | Suffix SHA-256 | Joined input SHA-256 |
| --- | --- | --- |
| [Java chest](../../tools/turtle-rock/fourth-key-java.tsv) | `59770f33cf875327ed8c05e682b76bc6d9a4c420c5e323617cbabe8602e0a2fc` | `5b693e6d3613428267e7d49a45937d8594d0ff36b94be299913110fa8012182e` |
| [PyBoy with original inventory](../../tools/turtle-rock/fourth-key-rom.tsv) | `c837f83d7e5afe40d59ec9b45e2c42c4ea8c5f7f9a41cc279009da2af0e485df` | `732dac294ba33fde162f9f2821db7ad24e77daad6d3e221b7e3a02fa7596bf67` |
| [PyBoy to Blaino](../../tools/turtle-rock/blaino-rom.tsv) | `350654f2d1e4307169446212e9306c91f80381b685933cc3a64f66f96def0174` | `1d7546cf0676f895d66678cda35a7969d2fa58397e7ff55a55ea639f40504ea4` |

The joined hashes use LF and omit blank and comment rows. They cover
the west route through `room45`, the bomb refill, the bomb wall, the
Gibdos and third key, and the suffix listed in the table.

### Connected Java replay with the ROM entrance gear

The [Java suffix](../../tools/turtle-rock/blaino-java.tsv) starts at
`room43` in the existing third-key replay. The Java fixture equips Bow,
twenty arrows and Hookshot at its existing `$5D` entrance stage alongside
the original equipment. The replay uses ordinary buttons and inventory
menus from that point, with no snapshot loads or mid-route state writes.
Earlier Java and ROM recordings remain available.

| Checkpoint | Java position | Small Keys |
| --- | --- | --- |
| Statue-eye key in $41 | (40,62) | 1 |
| Open $40 chest, cell $36 changes to $A1 | (104,74) | 2 |
| Spend at $42 cell $18 | (134,26) | 1 |
| Enter the raised west approach of $43 | (10,32) | 1 |
| Hookshot lands on the $43 stair platform | (55,92) | 1 |
| Spend at $43 cell $54 | (61,96) | 0 |
| Enter $64 from the stairs | (24,16) | 0 |
| Cross into $65 | (11,48) | 0 |
| Climb to $37 | (40,80) | 0 |
| Reach Blaino in $3F with four health units | (44,18) | 0 |

The suffix SHA-256 is
`1bcd0e21b9ff4da79201a834a331709eb10941012a17141e8150d254857828ce`.
The joined input SHA-256, using the rules above, is
`5e330bea9a355138a01bb9fdb9ef0bff1fbe5a0632134bd07c9713ac41840735`.

Before the fix, the Java arrival froze for a dungeon boss monologue.
The connected PyBoy run reported dialog state 0, Blaino HP 8 and
entity options $84. The ROM options table gives Blaino the boss and
miniboss flags, and `BossIntro` at $00:3EE8 uses the miniboss bit for
music and skips the monologue. Java now supplies $84 through the existing
entity options lookup. The connected replay asserts that no dialog is
active at the Blaino checkpoint.

The staged comparison used the English DX v1.0 ROM and the room-level
Java `TurtleRockEncounterTest`. The ROM probe redirects the initial
house exit to $3F and positions Link and replenishes health during the
fight to isolate sword damage. It reproduced eight single-point hits
followed by actor removal and warp activation. The Java test injects
sword rectangles and checks eight hits, reopened shutters and the
miniboss warp flag. Its separate uppercut case checks the knockout
destination. The staged checks cover those outcomes. They do not
establish shared input timing.

The connected fight attempts stopped at the four-health arrival budget.
Equipping the sword in $3F and waiting out the menu transition allowed
glove contact before the approach. Equipping it in $37, then jumping
in with sword swings and trying a lower flank, preserved health until
the lower approach at (51,70), where contact depleted the remaining
health before any sword hit landed. The committed input ends at the
live $3F checkpoint. The connected defeat and Magic Rod pickup remain
open.

## Blaino defeat, Continue, and the Magic Rod switch

The English DX v1.0 PyBoy replay branches at `upper37` to equip the
level-one sword while keeping the Feather. It enters $3F at (44,19) with
four health units. Each sword hit removes one HP. The following checkpoints
are at the ends of input rows, after the hit has registered.

| Blaino HP | Link X,Y | Link health |
| ---: | --- | ---: |
| 8 | (44,19) | 4 |
| 7 | (71,64) | 4 |
| 6 | (87,68) | 4 |
| 5 | (87,70) | 4 |
| 4 | (108,70) | 4 |
| 3 | (103,59) | 4 |
| 2 | (79,43) | 4 |
| 1 | (86,43) | 4 |
| 0 | (88,44) | 4 |

After the death animation, actor $BE clears, status $DA3F changes from
$84 to $A4, and the $61 dungeon warp reaches state 2. Walking north
through the shutter at (104,0) enters $37 at (106,125). Cell $13 holds the
closed chest $A0, and $46–$48 hold raised crystal blocks $DC. The Underworld
2 chest table assigns $37 `CHEST_MAGIC_ROD`. The entrance stair lands on
the other side of the room layout and the shutter leads to the chest
approach. At the raised blocks, a Feather attempt from the right approach
stops at (120,90).

The separate ROM switch branch starts with two bombs added at dungeon
setup. The equipment and health otherwise match the original replay.
It diverges at `bothkeys` in $5A, bombs the hidden north wall and uses the
second bomb from below the enclosed crystal in $52. The blast changes
`wSwitchBlocksState` ($D6FB) from 0 to 2 at (72,107), with 16 health.
The $5A lava puzzle resets on re-entry. A short Boots and Feather jump
takes Link east from the north passage to (107,26), then he circles
to the east of the moving block, refills the lava and returns to
(41,58) with both keys and 16 health. The two staged bombs are spent.
The first manual continuation reached the upper $3E ledge with 24
health. Applying the prior Gibdo inputs only reduced the two actors to
4 and 5 HP, leaving Link with 16 health at (85,65). The alternative west exit
from $52 into $51 reached the east ledge of $50, where the tested
crossings fell into lava. The $51 stair led to the ice blocks in $63.

In a focused ROM chest probe, setting $D6FB to 2 after the defeat and
before loading $37 let Link jump up through the eastern approach, then
walk west along the top and open the chest from the south. At (55,39)
cell $13 changed from $A0 to $A1 and item $07 appeared in the inventory.
This verifies the chest and its approach under the lowered-block state.
The continuous defeat replay and the continuous switch branch make no
state writes after setup.

## Continuous switch branch through Magic Rod collection

The controller replay now continues from `switch-return` through the
same sequence of key blocks and stairs to Blaino. It equips the sword
alongside the Feather on the upper $3E ledge. The adapted fight clears
both Gibdos, collects room drops, and recovers the third key with 40
health. On the $45 return, the second bomb is placed facing down at
(52,63). At $48, moving two more frames north before placing the bomb
opens the hidden exit. The original placement one pixel farther south
spent the bomb with the wall still closed.

| Checkpoint | No-toggle ROM X,Y and health | Switch ROM X,Y and health |
| --- | --- | --- |
| $45 entry | (80,111), 32 | (80,111), 32 |
| $3E ledge | (80,106), 24 | (83,106), 24 |
| Third key in $3E | (38,52), 8 | (37,54), 40 |
| $43 upper entry with one key | (11,33), 4 | (11,33), 28 |
| $43 Hookshot landing | (55,91), 4 | (54,90), 28 |
| $37 stair approach | (40,80), 4 | (40,80), 28 |
| $3F Blaino entry | (44,19), 4 | (44,19), 28 |
| $37 shutter approach | (106,125), 4 | (106,125), 28 |

The old fight inputs on this branch depleted Link's health with Blaino
still at 8 HP. The new input lands eight one-point sword hits and keeps
Link at 28 health. The hit positions, in order, are (44,23), (44,15),
(68,47), (117,83), (140,64), (104,31), (82,30), and (60,26).
Blaino clears, $DA3F changes from $84 to $A4, and the dungeon warp
activates. In $37, two northward Feather jumps along the eastern lane
reach (120,45). Link crosses west and opens the chest from (55,41),
two pixels south of the staged pickup. Tile $D724 changes from $A0 to
$A1, inventory item $07 appears, and the switch remains at 2.

PyBoy snapshots were used during pathfinding. The recorded replay was
verified from the existing entrance setup in a fresh emulator instance
using only controller inputs after setup. The recording contains 2,833
joined rows spanning 40,862 frames after the shared entrance sequence.
The no-toggle defeat replay produced the same checkpoint output as
before.

The Java diagnostic takes the first ten ROM fight input rows after
equipping the sword at the same $37 checkpoint. On row 9, Link and Blaino
are at (49,37) and (79,40) in Java, compared with (54,64) and (75,52) in
the ROM. On row 10 Java loses its last four health units at (44,35)
with Blaino still at 8 HP, while the ROM reaches (70,64) with four health
and lands the first hit on row 11. This is an input replay divergence
with different spatial states at contact. The staged `TurtleRockEncounterTest`
and PyBoy Blaino probes still reproduce eight one-point hits and the
post-defeat warp. Bank $03:$7538–$7557 gates glove contact on invincibility
and dispatches by attack type. These checks leave the cause of the
earlier trajectory difference open.

Java's normal **Continue** choice returns Link to $5D at (80,124) with
80 health, the sword and the Feather. Walking north reaches $57 at
(80,113) with the same health and a respawned Vire. A follow-up took the
Feather route north to $4F with 72 health and tested its south approach
and eastward crossing. The latter fell into lava. A connected Java
defeat after Continue remains open. The ROM's game-over handler at
$01:$430E resets the switch, so a retry must route the switch again if
it was flipped before dying.

Run the ROM branches with `/tmp/ladx-dungeon-py312/bin/python
tools/turtle-rock/vire.py ROM --blaino-defeat` and `--rod-switch`.
The focused Java checks were `TurtleRockEncounterTest` and
`TurtleRockVireTest.replaysWithBowAndHookshotToBlaino`. The Java
Continue file contains the headless diagnostic inputs through re-entry
to $57 and replaces the rows after `upper37`.

| Recording | Suffix SHA-256 | Joined input SHA-256 |
| --- | --- | --- |
| [ROM defeat](../../tools/turtle-rock/blaino-defeat-rom.tsv) | `c57560e72dfccd86616f40b8f4f6393512691167586ec6b9f76f7ddfada91384` | `0095c1c765b6446c2ef41e60807eafb366da07aab08d9907228cb50db9adaac8` |
| [ROM switch through return to $5A](../../tools/turtle-rock/rod-switch-rom.tsv) | `ee706e84a1c1da2e6beffb7e7f350358b8561455f60b57a56546b6581ecd80a4` | `598ba1917e54efee4857ac72df09db6ae30772e152db1fab76331c0a4469cc15` |
| [ROM Magic Rod collection](../../tools/turtle-rock/rod-collection-rom.tsv) | `c6e5c2f28457e34869b19390e3ea18883a2e1983a2992b89e30a11d06a3f4bd8` | `64a991b35038ea29b4a75840fc3711d8a53a7bfa70d635049dbfefe88d2be6be` |
| [Java Continue diagnostic](../../tools/turtle-rock/blaino-continue-java.tsv) | `dc99074081c0abbbfb9385392661ca6067e17ae87138a288732ffb9b36f4f288` | `fc62f0e5904b5a725aee0b94ebdac9ccb46c18991860d132ad44bfccc90519c8` |

The joined fight and Continue hashes use the west route through
`room45`, then the refill, bomb wall, Gibdos, third key and the original
Blaino route through `upper37` before the new suffix. The switch hash
uses the west route through `bothkeys` followed by the switch suffix.
The Magic Rod hash adds the collection suffix to that sequence.
All joined hashes omit comments and blank rows and use LF, including
the last newline.

## Connected Java Blaino defeat

The [Java defeat recording](../../tools/turtle-rock/blaino-defeat-java.tsv)
follows the existing `TurtleRockVireTest` route through `upper37`. Link
equips the level-one sword in $37, keeps the Feather and enters $3F at
(44,18) with four health units. The controller search read Link and
Blaino's live positions, elevation, pose, and health. It replayed the
route when branching and sent only ordinary button presses and releases
after the existing dungeon setup. The winning inputs preserve Link's
four health units and stop in $3F with the miniboss warp active.

| Frames after the arena checkpoint | Blaino HP | Link X,Y | Checkpoint |
| ---: | ---: | ---: | --- |
| 0 | 8 | (44,18) | Entry |
| 644 | 7 | (112,73) | First sword hit |
| 668 | 6 | (119,73) | |
| 692 | 5 | (111,73) | |
| 716 | 4 | (113,73) | |
| 762 | 3 | (108,78) | |
| 823 | 2 | (105,71) | |
| 994 | 1 | (131,85) | |
| 1018 | 0 | (131,77) | Lethal sword hit |
| 1379 | 0 | (131,77) | Boss removed, shutters open, warp active |

On the first hit, the rightward sword rectangle changed to center
(137,81) with half extents (10,8). Blaino was at (138,64) with
zero elevation and pose $0C. The body rectangle from `HitboxPositions._00`
is centered at (146,72) with half extents (5,5). The glove from
`Data_018_673A` is centered at (154,56) with half extents (8,4).
The sword overlaps the body under bank $03:$6E54–$6E98 and clears the
glove under $03:$740F–$744A. A separate approach took glove damage while
Link was airborne. Java previously also registered a sword hit four frames
into that recoil. Bank $18:$650D–$6516 checks the Link collision-ignore
timer after the glove pass and skips the ordinary body and sword pass
while it is set. Replaying that approach with the guard in place preserved
the glove damage and kept Blaino at 7 HP.

A westward uppercut branch crashed while the inactive $61 warp received
Link's offscreen X. The previous frame was (0,73) at elevation 114 in
motion $0A. The next X was -3 in Java, equivalent to $FD in the ROM
position byte read by banks $02 and $19. The warp adapter now supplies
byte coordinates. That branch crosses X=-3 and reaches $5D at (80,80)
with elevation 112 and the miniboss flag clear.

The connected regression is
`TurtleRockVireTest.defeatsBlainoAndActivatesTheMinibossWarp`. It checks
each one-point hit, Link's health, actor removal, the reopened shutter,
the dungeon progress flag and the visible warp entity. Run it and
`TurtleRockEncounterTest` with the English DX v1.0 ROM configured.

| Recording | Suffix SHA-256 | Joined input SHA-256 |
| --- | --- | --- |
| [Java defeat](../../tools/turtle-rock/blaino-defeat-java.tsv) | `64b2122ed7234eca6ce047e5a0c666e4ab9a5a07458dd8806d0155f7d7ccb67d` | `90be2472563a452ac32a2d1bd594e74eb07d511ce592e30c8051dfc456d19b98` |

The joined hash uses the same Java prefix through `upper37` as the
Continue diagnostic and includes the checkpoint labels. It omits comment
and blank rows and uses LF, including the last newline.

## Connected Java Magic Rod pickup

The Java replay starts with the same representative D8 equipment as
the ROM `--rod-switch` branch, including two bombs, a level-one sword,
Feather, Boots, level-two Bracelet, Hookshot and Bow. After
the existing entrance setup, the route uses controller inputs for
movement, inventory swaps, bombs, combat and the chest interaction.

| Checkpoint | Java observation |
| --- | --- |
| `bothkeys` | $5A at (42,58), two keys, two bombs, 24 health |
| `crystal52` | $52 at (71,98), both bombs spent, switch state $02 in the diagnostic trace |
| `switch-return` | $5A at (42,58), two keys, Powder and Feather equipped |
| `warp` | $3F at (131,77), all eight sword hits registered, 4 health, Blaino removed and miniboss warp active |
| `rod-shutter` | $37 at (106,107), shutter open and chest $A0, Rod absent from inventory |
| `rod-barrier` | $37 at (120,59) after crossing the lowered $DC blocks |
| `magic-rod` | $37 at (55,42), chest $A1, room status bit $10 set, Rod in inventory and Blaino progress bit still set |

The first bomb opens the hidden doorway from $5A to $52. The second,
planted facing north from (71,73), hits the enclosed crystal. On return
to $5A the route refills the lava path, restores the inventory cursor and
aligns the frame counter so the existing Gibdo and Blaino inputs can be
reused. A trial without that alignment reached the Gibdo ledge but missed
the key pickup. A separate run with the crystal unset reached the open
$37 shutter after defeating Blaino and stopped against the raised blocks
at (120,90) with the same crossing inputs. The late warp alternative
reached $5D and healed Link, then encountered a respawned Vire in $57 with
no bombs available in that recording. The completed route uses the
early switch detour.

The ROM `--rod-switch` replay was rerun with PyBoy under
`/tmp/ladx-dungeon-py312/bin/python`. It reached the $37 chest at (55,41)
with 28 health, switch state $02, chest $A1 and the Rod in inventory.
The Java test covers the same progression through the award. The
Java pickup has 52 health after collecting Blaino's dropped fairy.
The replay is `TurtleRockVireTest.collectsTheMagicRodAndReturnsThroughTheWestWing`
and runs with the English DX v1.0 ROM configured.

| Java recording | SHA-256 |
| --- | --- |
| [Switch detour](../../tools/turtle-rock/rod-switch-java.tsv) | `d467cf912642da698c4b726965141a240e0764cb646ad972394ffeabd4f0b7cc` |
| [Chest collection](../../tools/turtle-rock/rod-collection-java.tsv) | `3f94290a444e51dbc63674613c15a99dce4e2f4b1e8192d7580d3c1d826c104e` |
| Joined route through award | `4def33fefb866ec78fac894cfa98d82abf884c9db90f6ee06b323d7c7b788ee0` |

The joined input hash inserts the switch detour after `bothkeys`,
continues the west route through `room45`, then uses the refill, bomb
wall, Gibdos, third-key and Blaino approach recordings through
`upper37`, followed by the verified Java fight and the new chest
suffix. The hash includes checkpoint labels and LF after each input row.
It excludes comments, blank rows and the existing entrance setup.

## Java return from the Magic Rod chest toward the ice passages

[The return recording](../../tools/turtle-rock/rod-return-java.tsv) continues
from `magic-rod` using the inventory and room state earned by the joined Java
replay. Every input after the existing entrance setup is a controller input.
The route rides both vertical platforms in $65 and the horizontal platform
in $64. It equips the Rod through the inventory, clears the snake shutter in
$43, collects the floating bomb refill in $47, and spends a bomb at the
south wall of $42.

| Checkpoint | Java observation |
| --- | --- |
| `side65-return` | $65 at (136,16), 52 health |
| `side64-return` | $64 at (145,48), 52 health |
| `room43-return` | $43 at (72,112), 52 health |
| `rod-equipped` | Rod on A and Feather on B |
| `west-shutter` | $43 west shutter open, 52 health |
| `bomb-refill` | $47 at (24,64), 10 bombs, 56 health |
| `south-passage` | $42 object $74 changes from $40 to $3D |
| `room50` | $50 at (104,15), 36 health |
| `room51-pocket` | $51 at (10,46), 24 health, Rod equipped and Nightmare Key flag clear |

The suffix contains 6,649 frames. Its normalized SHA-256 is
`80e26b6700b3a697d03f8f59f2634940340c9d0cd708e72dacedce11902a4927`.
The full joined input contains 48,466 frames with normalized SHA-256
`7ce8f280d57ed8a754ffe2bed73cc005c96020be2bbca2a3dd13ad4c8cd57300`.
Both hashes include labels and a trailing LF on each input row and omit
comments, blank rows and entrance setup.

The connected attempt stops at the west pocket of $51. Movement reached
(28,48), and a northward Hookshot from (24,32) left Link in the pocket.
The $51 staircase is on the opposite side of the partition at object $18.
In $50, the lava and ledge also prevented access to the staircase at object
$67 during the tested Feather and Boots approaches. The alternate Blaino
warp returned to $5D and reached $57, where a respawned Vire held both
side shutters through the tested Rod and sword attempts. The
[later warp route](#java-warp-route-through-vire-to-the-torch-room) fixes
the Rod hit and follows the shutters to $46.

The staged regression starts $60 at (134,44) with the Rod on A and Feather
on B. A leftward jump and Rod shot clear three consecutive $8A ice objects
at $54 through $56 to $04, while $53 remains $8A. The fixture stages entry
and equipment once, then uses the listed controller inputs. The existing
disassembly identifies the Nightmare Key award in $32 and Hot Head in $34.
The connected Java recording remains short of the ice, the $32 chest, and
the $34 entrance. The original-ROM route is outside this Java comparison.

Run the connected and staged checks with the configured English DX v1.0 ROM
from `java/`:

```sh
./gradlew test --tests '*TurtleRockVireTest' --tests '*TurtleRockEncounterTest'
```

Eleven checks passed in the combined run. Its staged check initially
failed because the test named the wrong object cells. The staged check
passed on its own after correcting the cells to the ROM room data.

## Continuous ROM route from Magic Rod to Thunder Drum

Run the new continuations from a blank PyBoy save with the English DX v1.0 ROM.

```sh
/tmp/ladx-dungeon-py312/bin/python tools/turtle-rock/vire.py ROM --nightmare-key
/tmp/ladx-dungeon-py312/bin/python tools/turtle-rock/vire.py ROM --thunder-drum
```

Both commands use the existing `--rod-switch` staging. The opening house
exit is redirected to Turtle Rock $5D at (80,64), and Link starts with
112 health units, sword, Roc's Feather, level-two Power Bracelet,
Pegasus Boots, Hookshot, Bow and two bombs. From the house exit onward
the replay uses controller inputs in a single emulator instance. Local
snapshots were used to choose inputs during pathfinding. The fresh
replay loads no snapshots. The Magic Rod comes from the $37 chest and the
Nightmare Key from the $32 chest. The original `--rod-switch` command
still ends at the Magic Rod pickup.

| Checkpoint | ROM observation |
| --- | --- |
| Magic Rod and Blaino warp | $37 at (55,41) with 28 health units. Link goes back through $3F and uses the earned warp to $5D at (80,72). |
| Torch key | The rod clears the returning Vire and Hinox. Hinox's fairy restores Link to 56 health units. In $46 both torches become $AC and the chest gives one small key. |
| Key-side ice | $50 → $61 → $60 → $39. In $60 the rod clears the upper row of the low ice barrier and Link jumps across the preserved row. Link leaves the passage with 48 health units and spends the small key at $39's west door. |
| Cue Ball and Nightmare Key | Eight sword strikes from (142,100) reduce Cue Ball from 8 to 0 HP without damaging Link. The north shutter opens. The $32 floor puzzle reveals the chest and opening it sets $DBCF to 1 at (136,58). |
| Boss-side ice | Link returns through $60 and $61 to $50. A northward Hookshot pull and a rightward Feather jump reach $50's eastern exit. In $51, the passage above the west stairs leads to the eastern staircase. Link melts a path to the left shelf in $63 and uses retained ice as steps in $62. |
| Nightmare door and Hot Head | The $3B door changes room status from $80 to $84, and Link enters $34 with 48 health units. The first rod hit drops shell HP from 255 to 251. The fifth qualifying flash reaches state 3. Exposed core HP goes from 8 to 4 to 0, with Link still at 48. |
| Heart Container and Thunder Drum | The heart drop increases maximum hearts from 14 to 15 and sets bit $20 in $DA34. Link takes the eastern path around the lava, jumps west and enters $30. The drum pickup sets bit $02 in $DB6C at (80,58), with 112 health units and the crystal switch still at 2. The replay stops during the pickup sequence. |

The full replay was verified from the house staging. The joined inputs
span 60,227 frames across 3,553 rows after the shared entrance sequence.
The Nightmare Key endpoint is at row 3,244 and frame 52,997 on that same
basis. For the joined hashes, append each suffix to the verified Magic
Rod sequence, omitting comments and blank rows and retaining LF after
every input row, including the last.

| Recording | Suffix SHA-256 | Joined input SHA-256 |
| --- | --- | --- |
| [Nightmare Key](../../tools/turtle-rock/nightmare-key-rom.tsv) | `125c472dc8c9e9543b193fb92b3a926fe51d3baf0218ad854792cd6ee3eb3f2a` | `773097d9f80109641edc4b71006a9ac94a5bbc6d4033fb60fb0a8bfc9e72a68a` |
| [Thunder Drum](../../tools/turtle-rock/thunder-drum-rom.tsv) | `5ba7f1b62dfd536634e906b81969c13a077f73e16af337f5b45561b4a0943505` | `bd36583e4b26c449ec9ddfa0665e79353cdefa147dc33c44dc88b3855dfd5d94` |

## Java warp route through Vire to the torch room

The [Java controller recording](../../tools/turtle-rock/rod-torch-room-java.tsv)
continues from the same `magic-rod` checkpoint as the west-wing branch.
Link takes Blaino's warp, equips the earned Rod and fights the respawned
Vire. The route clears the north shutter in $56, defeats Hinox in $4E
with two Rod hits and steers the $4D lava filler west and then north.
The entrance setup is shared with the existing Java replay. From there
the entire route runs on controller inputs.

| Suffix frame | Room | Java checkpoint |
| --- | --- | --- |
| 1,977 | $5D | Blaino's warp returns Link to (80,72) with 52 health. Rod on A and Feather on B. |
| 2,341 | $57 | A Rod shot puts the adult in BURNING at 3 HP with an active hit-ignore countdown. Link is at (81,99) with 52 health. |
| 2,351 | $57 | The hit-ignore countdown has expired. The adult is still burning at 3 HP. |
| 2,621 | $57 | Both side shutters have opened and no Vire entities remain. |
| 4,818 | $4E | Hinox has died, the west shutter is open and Link has 36 health. |
| 5,585 | $46 | Link enters at (80,115) with 36 health and zero small keys. |

The normalized suffix SHA-256 is
`39654c5e66a1af079919d7c189bdc7cd3fa706fed6a523f6d2fc5597e30f6dfc`.
Appended to the Java recording through the Rod award, it totals 47,402
frames with SHA-256
`07001c40590a4d56b97782499fadc4c7e9dd4b6c2ce4673b38be2a2efebe6184`.
Both hashes include checkpoint labels and LF after each input row
and omit comments, blank rows and the shared entrance setup.

The English DX v1.0 ROM uses Vire's group $00 with Rod damage type $0A
to select damage result $FE at $03:478F. The projectile collision routine
at $03:75A2 checks the target's flags and rejects a hit while the ignore
countdown at $C410 is nonzero. The burn branch at $03:723A sets that
countdown to $0A and the burn timer to $60. The original-ROM replay
observed the adult at 3 HP with status $03, ignore timer $09 and burn
timer $5F on the first observed burn frame. It went through status $01
before clearing the room with no split bats. Java now admits Vire to
the Rod collision check, keeps BURNING when another member of the Vire
family updates, and dispatches the ROM burn and post-burn death handlers.

Before Rod contact was ported, the down-facing shot from (20,59) reached
(24,102) and stopped at the left torch. Both objects remained $AB. A
separate shot on the east side also left both unlit.

## Java torch key and Nightmare Key

The Rod contact at $03:7CDF–$7D69 spawns a state-one powder effect in a
free entity slot and sets its slow countdown to $80. The shared torch
mutation changes $AB to $AC, increments the room trigger and starts the
GBC palette transition. The fireball continues through the torch. Lit
torches and contacts gated by a palette or room transition bypass the
wall check. If the entity slots are full, contact falls through to
ordinary collision without lighting the torch. The indoor $AC tile
lookup matches the four redraw bytes at $03:69A2 in column order.

The [Java continuation](../../tools/turtle-rock/nightmare-key-java.tsv)
starts at `torch-room` and keeps the existing dungeon entrance staging
and all preceding checkpoints. Link earns both keys from the normal
chests using controller inputs. The key-side route follows the
[original ROM recording](../../tools/turtle-rock/nightmare-key-rom.tsv)
through $50 → $61 → $60 → $39. The same $32 filler directions clear the
floor puzzle and reveal the Nightmare Key chest. The original-ROM
Nightmare Key replay was rerun on English DX v1.0 and again set $DBCF to
1 at (136,58).

| Continuation frame | Room | Java checkpoint |
| --- | --- | --- |
| 289 | $46 | Left torch $AC, right torch $AB, chest hidden |
| 481 | $46 | Both torches $AC, chest revealed, zero small keys |
| 590 | $46 | Opened chest $A1, one small key, 28 health |
| 2,928 / 3,903 / 4,314 | $50 / $61 / $60 | Enter each room with one small key |
| 4,390 | $60 | Cells $43–$46 melted to $04, cells $53–$56 remain $8A |
| 4,828 | $39 | Arrive from the ice passage with one small key |
| 5,203 | $38 | Spend the small key entering Cue Ball, 20 health |
| 6,587 | $38 | Cue Ball defeated, shutters open, 20 health |
| 7,813 | $32 | Floor filler reveals the chest, Nightmare Key flag clear |
| 8,049 | $32 | Opened chest $A1, Nightmare Key flag 1 at (136,58), 20 health |

The continuation has 267 input rows. Its normalized SHA-256 is
`52b5b11d79f24c3f44da408cce563d6f926565f6100a57395cba6aae51113f9e`.
The joined route, excluding the shared entrance staging, has 55,451
frames across 2,561 rows and SHA-256
`a67e228e2c0dfeec776d8bd73866db595c16a1dc45c99dadec356393e72dee5e`.
Both include checkpoint labels and LF after each input row and omit
comments and blank rows.

Reproduce from `java/` with the configured English DX v1.0 ROM.

```sh
./gradlew test --tests '*TurtleRockVireTest.earnsTheNightmareKeyAndThunderDrumWithTheMagicRod'
```

All 99 focused cases passed across `TurtleRockVireTest`,
`TurtleRockEncounterTest`, `MagicRodRuntimeTest`,
`MagicPowderRuntimeTest` and `IndoorTorchPaletteEffectTest`. The opening
regression completed all 22 checkpoints of `tools/opening/house-route.tsv`
(SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`)
and reached overworld $A2 at (88,82) with the shield and 24 health.
The D8 comparison covers room state, key awards and route progression.

## Connected Java Thunder Drum award

The [Java inputs](../../tools/turtle-rock/thunder-drum-java.tsv) append
directly to the unchanged Nightmare Key recording. Link dismisses the
key dialog, backtracks through Cue Ball and the key-side ice to $50,
then equips the Hookshot for the eastern exit. He re-equips the Rod for
the ice in $63 and $62, opens the Nightmare door, defeats Hot Head and
collects the Thunder Drum. The replay keeps the existing entrance staging
and uses controller inputs throughout the continuation. It reaches the
award without a Continue or a production game change.

The comparison uses English DX v1.0 and the verified
[ROM inputs](../../tools/turtle-rock/thunder-drum-rom.tsv). Frames are
relative to each engine's Nightmare Key checkpoint.

| Checkpoint | Java frame and state | ROM frame and state |
| --- | --- | --- |
| Nightmare Key in $32 | 0, (136,58), 20 health, item dialog still open | 0, (136,58), 48 health, item dialog closed |
| Return to $50 | 2,449, (120,112), key retained | 1,712, same position and key |
| Hookshot crossing to $51 | 2,891, (10,41) | 2,186, (11,44) |
| $63 entry and west shelf | 3,414 / 3,997, lands on the left shelf at (46,64) | 2,761 / 3,266, descends toward the shelf at (48,66) |
| $62 entry and ice steps | 4,107 / 4,498, bottom row $63–$67 melted, steps $33 and $44 retained | 3,373 / 3,764, same ice cells |
| Nightmare door and Hot Head entry | 4,815 / 4,946, $3B north-door bit becomes $04, Hot Head starts at 255 HP | 4,163 / 4,294, same door bit and boss HP |
| Shell hit, exposed core, final hit | 5,265 / 5,838 / 5,845 / 5,861, boss HP 251 → 8 → 4 → 0 | 4,660 / 5,268 / 5,270 / 5,287, same HP checkpoints |
| Heart drop and collection | 7,663 / 7,937, room $34 sets bit $20, shutters open | 6,420 / 6,634, same bit and shutters |
| $30 entry and award | 8,265 / 8,402, D8 instrument bit $02 first set at (80,58) | 6,962 / 7,230, $DB6C bit $02 verified at (80,58) during pickup |

Both runs retain their starting health through the return and the fight.
In $63, both clear the upper row $12–$16 and melt a vertical path through
$23. Java delays steering left on the drop and melts $32 on the approach
to the shelf. The timings in $62 preserve the two ice steps used by the
ROM route. Java stays on the same firing line at (80,114) as the ROM and
dismisses the death dialog one page at a time. The Heart Container restores
both runs to 112 health. With the staged 14-heart start, the ROM records
15 maximum hearts after the pickup and Java's vitals cap the total at 14.
The comparison covers gameplay state and progression through the award.

| Java recording | Input rows | Frames | Normalized SHA-256 |
| --- | ---: | ---: | --- |
| Thunder Drum suffix | 266 | 8,402 | `1a964e6cd1d69ce719b39d286c8cfde62fce27004be46e97476292eefb3a9ace` |
| Joined route excluding entrance setup | 2,827 | 63,853 | `6b39b9632133a5a9b6031576f94f4c379306e7fb5dae4ab7f12b5f3745244400` |

Both hashes include checkpoint labels and LF after each input row and
omit comments and blank rows. All 50 focused Java tests passed across
`TurtleRockVireTest`, `TurtleRockEncounterTest` and `MagicRodRuntimeTest`.
The opening house replay passed all 22 checkpoints and ended in $A2
at (88,82) with the shield and 24 health. The original-ROM comparison
runs with `tools/turtle-rock/vire.py ROM --thunder-drum`.

## Thunder Drum exit and connected Egg entry

The ordinary Java entrance fixture equips the Sword and Roc’s Feather
and carries the Bracelet, Boots, Bombs, Hookshot and Bow. It starts
with no Ocarina, learned songs, earlier instruments or defeated-head
bit in overworld `$10`. At the Drum award, Java has the Rod on A,
Feather on B, and Bracelet, Hookshot, Boots, Bow, Bombs, Powder and Sword
in the backpack. The instrument bytes are `00 00 00 00 00 00 00 03`,
including Blaino’s defeat and the Drum award in the last byte.

The shared exit recording confirms the Drum dialog, advances both pages
of the Egg hint, and lands in overworld `$10` at (88,16) with 112 health
and movement unlocked. The original-ROM run has the same landing,
award, health and clear head bit. Its dialog indices are `$07` and
`$57`, first observed on post-award frames 1 and 1,028. The landing
is observed on frame 1,247. Java verifies the award dialog at frame 120,
the two hint pages at frames 1,384 and 1,505, and the settled landing
at frame 1,626. These are checkpoint samples with different confirm-button
timings. [Java inputs](../../tools/turtle-rock/thunder-drum-exit-java.tsv)
[Original-ROM driver](../../tools/turtle-rock/vire.py)

The separate Java endgame replay stages the Ocarina in the final backpack
slot, song mask `$07`, the first seven instrument bytes
`03 03 03 03 03 03 07` (including the D7 collapse), and the head’s
`$20` clear bit in overworld `$10` at the original Turtle Rock entrance.
Frog’s Song accounts for the already defeated head. Manbo’s Mambo is used
for the return to the foothills. The D8 progress byte and Egg opening bit
start clear. The same inputs earn the Rod, Nightmare Key, Heart Container
and eighth instrument before taking the ordinary instrument warp. All
inputs after the single entrance setup use the controller, including both
song selections. [Endgame inputs](../../tools/turtle-rock/wind-fish-egg-java.tsv)

An exploratory controller run took the western ridge through
`$11 → $12 → $02 → $03`, jumped across the flame stream with Roc’s
Feather and took the lower cave door to `$13`. The east approach stopped
among the rocks, including a right hold against the seam at (140,91).
The completed route uses the outdoor Mambo warp and the foothill path.

| Frame after settled Drum exit | Java checkpoint |
| ---: | --- |
| 832 | Mambo lands Link at Manbo’s Pond in `$45` at (56,96). |
| 1,390–2,246 | Link equips the Bracelet, lifts the rock east of the pond and goes through `$46 → $36 → $35 → $25`. |
| 2,802–3,269 | After lifting two rocks in `$25`, Link crosses `$26` and climbs via `$16` to the closed Egg in `$06`. The door object is `$AA` and the opening bit is clear. |
| 3,533–4,135 | Link selects and plays the Ballad with the Ocarina on B. The eight-instrument track `$47` is playing approximately 600 frames after input. |
| 6,660 | The shell has opened to objects `$C1/$CB`, and the room’s `$10` opening bit is set. |
| 6,785 | Link walks through the live doorway to `$08:$70` at (80,124) with all eight instruments and 112 health. |

The separate Egg probes on English DX v1.0 verified the three-instrument
cancellation and the eight-instrument performance, live shell opening,
persisted opening bit and entrance to `$08:$70`. The existing maze probe
also reached the arena through all four clue variants from its own
already-open Egg setup. The connected Java recording continues from room
`$70` through the maze, Final Nightmare fight and credits to THE END. The ROM
checks establish the D8 exit and Egg behavior from their respective setups.
[Connected fight inputs and checkpoints](final-nightmare.md#connected-turtle-rock-route-through-dethl)
[ROM Egg performance](egg-song.md)
[ROM maze driver](../../tools/final-nightmare/egg-maze.py)

| Java inputs | Rows | Frames | Normalized SHA-256 |
| --- | ---: | ---: | --- |
| Drum exit suffix | 13 | 1,626 | `dff2c683e14904a075cc36167cd251a5a1d7ccd2409a1960e1cd154c0ee0f057` |
| Joined through Drum exit | 2,840 | 65,479 | `a06ea1f3ad3c1441f109cc1f290a7b99a2db0e472c93e4f2f051b78db1bd0814` |
| Endgame suffix | 104 | 6,785 | `a67ac0670162e28584a3d0a1630e1c11cdb95d592a37dd8a48b12bfb57cd3197` |
| Joined through Egg entry | 2,944 | 72,264 | `0c6735bcb133108032c23d4be6c376c9602cd1e5bf926546f9eb3be3956e1f59` |

Append the exit suffix to the verified joined Drum inputs, then append
the endgame suffix for the staged run. The hashes include checkpoint
labels and LF after each row and omit comments, blank rows and the
entrance setup. Both Java branches keep the existing 14-heart fixture
and heart-cap behavior.

From `java/` with the ROM configured:

```sh
./gradlew test --tests '*TurtleRockVireTest' --tests '*EggSongGameplayTest' --tests '*EggMazeGameplayTest'
```

From the repository root:

```sh
python tools/turtle-rock/vire.py ROM --thunder-drum-exit
python tools/final-nightmare/egg-song.py ROM
python tools/final-nightmare/egg-maze.py ROM
```

All 68 focused Java cases passed across the Turtle Rock, Magic Rod,
Ocarina, Manbo warp and Egg suites. The opening house replay completed
22 checkpoints and ended in overworld `$A2` at (88,82) with the shield
and 24 health. Its input SHA-256 is
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
