# Final Nightmare in the Egg

Map $08, indoor B room $73 contains the pit warp to $74. The destination's
entity stream creates Final Nightmare ($E6) in slot 0. After Link lands,
the shadow opens dialog $0F5 and sets bit 6 in the arena's room status.
Defeating Dethl opens $0F6, then the stairs give $0D7. The climb ends when
the ROM writes credits mode $01, subtype $00. The room entity runtime latches that write and transfers control to the
[Egg ending sequence](egg-ending.md).

The entity adapter runs the user's ROM routines for initialization, timers,
combat, movement, OAM, transformations and stairs. The corresponding
LADX-Disassembly sources at revision `b68a5de1` are
`src/code/entities/15_final_nightmare.asm`,
`src/code/entities/15_final_nightmare_stairs.asm` and
`src/code/entities/bank3.asm`. The room shares scratch RAM across the shadow
and its child entities. Java owns Link, inventory, projectile slots, the
frame clock, dialog, rendering and audio.

## Encounter checks

`EggArenaEntryTest` places Link over the real pit, runs the fall, warp and
landing, and checks the first dialog. `FinalNightmareTest` loads the arena
entity and object tables, supplies RNG seed 74, and clears the encounter
without setting boss health, forms or transition timers. It controls Link
coordinates and sword rectangles, spawns player projectiles and consumes
dialog requests directly. It exercises these responses in order:

| Shadow | Attack used in the Java clear |
| --- | --- |
| Giant Gel | Magic Powder while in range |
| Agahnim | Sword reflections of its own shots |
| Moldorm | Sword hits on the moving tail |
| Ganon | Spin attacks |
| Lanmola | Magic Rod fireball during the chase |
| Dethl | Upward arrows into the open eye |

The [PyBoy script](../../tools/final-nightmare/checkpoints.py) ran with PyBoy
2.8.1 and ROM SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
Run it with `python tools/final-nightmare/checkpoints.py "$ROM"`.
It starts with blank SRAM, redirects the initial house door to $73, clears
the house entities, positions Link at the exit, then walks into the real pit.
The arena had entity $E6 in slot 0, dialog state $06 and room status $C0.

Each transformation probe restores that arena snapshot, dismisses the
dialog and sets the preceding form, substate, health, position and timers.
The following are the observed post-transition WRAM values in hex.

| Injected form/state | Next form/state | Countdown | Upper sprite sheets |
| --- | --- | --- | --- |
| 01/05 | 02/00 | 40 | EC ED |
| 02/09 | 03/00 | 31 | EE EF |
| 03/03 | 04/00 | 40 | F0 F1 |
| 04/0D | 05/00 | 40 | F2 F3 |

The Dethl threshold probe changed state $00 to $01 with countdown $80.
A separate defeat setup advanced to the stairs in slot 7 at (80,48).
Shortening the stairs timer and moving Link onto them produced credits
mode $01, subtype $00 at Link Y=$12.

The opening house replay completed 22 checkpoints, ending in overworld
room $A2 at (88,82) with shield 1 and health 24. Input SHA-256 was
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.

Remaining evidence gaps include frame-aligned sprite placement and palettes,
hardware OAM priority, RNG timing, contact damage and audio comparison.
Alternate weapon responses beyond the demonstrated route have source coverage
but lack individual emulator comparisons.

## Open Egg to the Nightmare arena

The room loader checks overworld $06 bit $10 at $00:31F1 and selects
`Overworld06Alt` and `RoomGBCOverlay06Alt` ($20:6DF1). From the open doorway,
Link enters $08:$70, dismisses the dungeon name and walks into the first pit.
The fall leads to the four-way room $71. At $02:7A1F–7A49 a wrong exit resets
$C5AA and reloads $71. Correct exits 1–7 also reload $71, preserving its
layout position $1B. The eighth plays the puzzle jingle and moves north to
$73, where the pit leads to the Nightmare arena $74. Going south from $71
clears progress and uses the ordinary neighbor.

The Java gameplay test starts outside the Egg at (88,88) with the open flag
set. From that point it uses only buttons. It walks one correct exit, makes
a wrong turn, walks all eight exits for the default clue, then enters the pit.
The PyBoy run used the same outside position, staged each of the four saved
clue offsets, and used only buttons from room $06. For each pattern the
progress after ten exits was 1,0,1,2,3,4,5,6,7,0. All four reached $74
with $E6 in slot 0. Movement followed coordinates, so the input frame counts
can differ. [Java route](../../java/src/test/java/linksawakening/app/EggMazeGameplayTest.java)
and [PyBoy reproduction](../../tools/final-nightmare/egg-maze.py).

Run `python tools/final-nightmare/egg-maze.py "$ROM"` with the
English DX v1.0 ROM. The opening-house replay also completed its 22 checkpoints
with the established Java frame trace SHA-256
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.
The route above stages the opened entrance and does not exercise the instrument
performance, the book that selects the clue, or combat after landing.

A separate PyBoy probe began outside the closed Egg with the Ocarina on B,
the Ballad selected and eight collected instruments. After pressing B, entity
$DE entered its first state on frame 218. The instruments appeared at 32-frame
intervals from frame 267 to 491. Track $47 began at frame 587, the doorway
object changed to $CB at frame 3003, and the saved open flag was first set at
3054. With just the first three instruments, track $42 began at frame 587.
Pressing A at frame 650 ended that performance with the Egg closed.

### Following the saved library clue

The integrated Java check enters the Mabe library through its door, reads
Dark Secrets with the Lens, saves, and reopens the slot. After rereading the
book, it takes the eight arrows from the visible dialog and uses them as
movement inputs in the Egg. Travel from the library to the opened Egg is
staged. From the Egg exterior the route uses only buttons, includes a wrong
turn and ends in $74. A separate parameterized run walks each of the four
saved book patterns through the same doorway, maze and pit.

The opening-house route still ended at checkpoint 22 in $A2 and reproduced
the Java trace SHA-256 recorded above. The original-ROM maze walker covers
the same four offsets. The bank 15 book comparison and the maze walker
started from separate staged locations.

## Connected Turtle Rock route through Dethl

Append the [Final Nightmare inputs](../../tools/turtle-rock/final-nightmare-java.tsv)
to the [connected D8-to-Egg replay](turtle-rock-encounters.md#thunder-drum-exit-and-connected-egg-entry).
The test starts from that route's original D8 staging and uses controller input
for the remainder, including equipment changes. It enters the Egg with
112 health, 10 Magic Powder, 16 arrows, the level-one Sword and the Rod earned
in Turtle Rock. The library clue has never been selected on this file. The
read-only sequence offset is `$00`, so the route uses the live ROM row
left, left, up, right, right, up, left, up. The first seven exits reload
`$71`; the eighth leads through `$73` to the pit into `$74`.

| Frame after Egg entry | Java checkpoint | Link health |
| ---: | --- | ---: |
| 572 / 2,504 | Entered `$71` and solved the maze into `$73`. | 112 |
| 2,828 | Landed at (88,80) in the arena. Dialog `$0F5` opened and room status reached `$C0`. | 112 |
| 5,547 | Agahnim appeared after three Powder hits on Giant Gel. Seven Powder remained. | 112 |
| 9,766 | Moldorm appeared after four sword reflections. | 96 |
| 11,230 | Ganon appeared after the level-one Sword took Moldorm's tail HP from 255 to 239. | 72 |
| 13,027 | Twelve spins took Ganon's HP from 255 to 231. | 36 |
| 13,528 | The earned Rod defeated Lanmola. Dethl appeared at 255 HP. | 36 |
| 14,667 | Six upward arrows brought Dethl to 249 HP. Ten arrows remained. | 12 |

Dethl loses one HP per arrow on this ROM and starts the defeat dialog below
240 HP. The Bow and Feather were equipped through the inventory. The file
carried five rupees, below the ten-rupee arrow price. The attempt has exactly
enough arrows if all sixteen connect.

| Java inputs | Rows | Frames | Normalized SHA-256 |
| --- | ---: | ---: | --- |
| Egg entry through six Dethl hits | 1,424 | 14,667 | `fe438ede975590a3c8167c3a7224bd156ae11d63d27396c09ec61d243c6b490d` |
| Joined from D8 through six Dethl hits | 4,368 | 86,931 | `b84960800d93c7e499813648e4b3a445c61c6a1c69ccfaa2368a03c44c1fdfcc` |

Hashes use the same normalization and entrance-setup exclusion as the D8
recording. The [joined Java check](../../java/src/test/java/linksawakening/app/TurtleRockVireTest.java)
replays the exact input rows. The staged `EggMazeGameplayTest`,
`LibraryBookRomTest`, `FinalNightmareTest` and `EggEndingSessionTest`
passed separately on English DX v1.0. The two existing PyBoy probes
reproduced all four maze patterns and the staged transformations through the
ending handoff using ROM SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
The PyBoy probe scopes are the opened Egg and the staged arena, respectively.

## Dethl defeat through THE END

Append the [ending inputs](../../tools/turtle-rock/dethl-ending-java.tsv) at
the six-hit checkpoint. Tap Up to face the eye and stay at (135,95), aligned
with Dethl as it hovers at (135,63–64). Jump with the Feather as the arm
sweep approaches. The ten upward arrows land across four eye openings in
groups of three, three, three and one. Link takes one arm hit while landing
between the ninth and tenth arrows and finishes with four health. The replay
starts at the documented D8 setup and uses controller input from there.

The eye's private countdown selects sprite variant 3 and clears hitbox bit 7
while the eye is open at bank $15:$6F11–6F30. The projectile gate at
$03:$7640–765D checks variant 2, the up direction for arrows. The arm collision
at $15:$72DC–72FF tests the arm position and skips damage while Link is in the
air. At $15:$6E66–6E79, HP below $F0 triggers dialog $0F6. After dialog
$0D7, Link walks left to X=80 and up onto the stairs. The climb writes credits
mode $01 and subtype $00 at $15:$4692–4698.

| Frame after Egg entry | Checkpoint | Dethl HP | Arrows | Link health |
| ---: | --- | ---: | ---: | ---: |
| 14,979 | Ninth hit | 246 | 7 | 12 |
| 15,301 | Twelfth hit | 243 | 4 | 4 |
| 15,605 | Fifteenth hit | 240 | 1 | 4 |
| 15,829 | Sixteenth hit | 239 | 0 | 4 |
| 15,830 | Defeat dialog $0F6 | | | 4 |
| 16,508 | Stairs dialog $0D7 | | | 4 |
| 16,943 | Credits handoff at (80,18), subtype/subscene 0/0 | | | 4 |
| 17,821 / 19,717 / 21,484 | Owl and Wind Fish dialogs $0CF, $0D0, $0D2 | | | 4 |
| 24,917 | White handoff at 3/0 | | | 4 |
| 29,239 | Staff roll at subtype 8 | | | 4 |
| 37,962 | THE END at 9/1 | | | 4 |

The file enters the Egg with one recorded death and retains that count through
the ending. Bank $17:$6FFD–7002 holds the nonzero-death branch at 9/1. The
terminal framebuffer's Java `Arrays.hashCode` is `1921524723`, the same as
the isolated nonzero-death ending check.

| Java inputs | Rows | Frames | Normalized SHA-256 |
| --- | ---: | ---: | --- |
| Six-hit checkpoint through THE END | 151 | 23,295 | `23dd2286f3010da72454f1ec937fc17b6d07dfd4993914c24741cd9d59386122` |
| Egg entry through THE END | 1,575 | 37,962 | `5bf335b6d3879c28e6c1061fb891628a65b27ab10c983d1fb571d67f9fa64d64` |
| Joined from D8 through THE END | 4,519 | 110,226 | `c9ecd630d2b7d6906b7986a420fcd0c8be0118631c20df5c23c41b9d0427a7d1` |

The English DX v1.0 PyBoy 2.8.1 checkpoint probe reproduced the staged Dethl
defeat threshold, stairs at (80,48), and credits mode/subtype 1/0 at Link
Y=$12. The [ending evidence](egg-ending.md#sea-staff-roll-and-final-display)
compares the nonzero-death 9/1 display against a separate original-ROM credits
setup. The connected controller input stream was replayed in Java.
The opening-house regression completed 22 checkpoints at (88,82) in room
$A2 with shield 1 and 24 health. Its Java trace reproduced SHA-256
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

## Fresh-file Thunder Drum exit through THE END

Append [fresh-thunder-drum-to-the-end-java.tsv](../../tools/turtle-rock/fresh-thunder-drum-to-the-end-java.tsv)
(1,480 commands, 45,696 frames) to the fresh-file chain ending at the
[fresh Thunder Drum exit](turtle-rock-encounters.md#fresh-file-blaino-defeat-through-thunder-drum-exit)
at frame 1,194,688. From `$00:$10 (88,16)`, Link has 88 health across 11
hearts, all eight instruments, Magic Rod, Bow with 19 arrows, 20 Magic Powder,
22 Bombs, Feather, Sword and Ocarina song mask `$07`.

Link travels to the closed Wind Fish’s Egg in `$00:$06 (88,74)`, selects and
plays the Ballad of the Wind Fish, and opens the shell (door tiles `$C1/$CB`,
overworld status bit `$10`). He enters `$08:$70 (80,124)` with the library
clue unread and maze offset 0, then solves the repeating sequence left, left,
up, right, right, up, left, up. He defeats all six Final Nightmare shadows:
three Powder hits on Giant Gel leave 17 Powder; sword reflections clear
Agahnim; sword hits clear Moldorm; sword spins reduce Ganon to 231 HP; Magic
Rod clears Lanmola; and 16 upward arrows defeat Dethl at 239 HP, leaving
three arrows and four health. Link climbs the stairs to `EndingScreen`,
advances Owl and Wind Fish dialogs `$CF`, `$D0`, `$D2`, and reaches `THE END`
at frame 1,240,384 (subtype/subscene 9/1).

The death count remains 59 from Egg entry through the ending. The terminal
9/1 display buffer Java `Arrays.hashCode` is `1921524723`, matching the
isolated nonzero-death ending check.

| Frame | Checkpoint | Verified state |
| ---: | --- | --- |
| 1,194,688 | Thunder Drum exit | `$00:$10 (88,16)`, 88 health (11 hearts), 8 instruments, Magic Rod, Bow (19 arrows), 20 Powder, 22 Bombs, Feather, Sword, Ocarina songs `$07` |
| 1,197,979 | Egg arrival | `$00:$06 (88,74)`, door closed |
| 1,198,243 | Ballad selected | Ocarina on B, song index `0` |
| 1,201,370 | Egg opened | Door tiles `$C1/$CB`, overworld status bit `$10` set |
| 1,201,677 | Egg entry | `$08:$70 (80,124)`, clue unread, maze offset `0` |
| 1,204,181 | Maze complete | `$08:$73 (81,128)` after left, left, up, right, right, up, left, up |
| 1,206,696 | Giant Gel | First shadow active |
| 1,207,482 | Agahnim | Three Powder hits cleared Giant Gel; 17 Powder left |
| 1,211,751 | Moldorm | Sword reflections cleared Agahnim |
| 1,213,215 | Ganon | Sword hits cleared Moldorm |
| 1,215,227 | Lanmola | Sword spins reduced Ganon to 231 HP |
| 1,215,513 | Dethl | Magic Rod cleared Lanmola; Dethl starts at 255 HP |
| 1,218,252 | Dethl defeated | 239 HP after 16th arrow hit, 3 arrows and 4 health left, dialog `$F6` |
| 1,218,930 | Stairs | Stairs at `(80,48)`, dialog `$D7` |
| 1,219,365 | Credits handoff | Link at `(80,18)`, `EndingScreen` subtype/subscene `1/0` |
| 1,220,243 / 1,222,139 / 1,223,906 | Owl and Wind Fish dialogs | `$CF`, `$D0`, `$D2` |
| 1,231,661 | Staff Roll | Subtype/subscene `8/2` |
| 1,240,384 | THE END | Subtype/subscene `9/1`, display buffer `Arrays.hashCode` `1921524723`, death count `59` |

Reproduce the stock `OpeningRouteCapture` run by setting `organ_route` to the
assembled input through the Organ exit, `ROM` to the user-supplied ROM and
`out` to an output directory:

```sh
cat "$organ_route" \
  tools/turtle-rock/fresh-organ-to-turtle-rock-java.tsv \
  tools/turtle-rock/fresh-turtle-rock-gibdo-key-java.tsv \
  tools/turtle-rock/fresh-gibdo-key-to-bow-java.tsv \
  tools/turtle-rock/fresh-bow-to-blaino-java.tsv \
  tools/turtle-rock/fresh-blaino-to-thunder-drum-exit-java.tsv \
  tools/turtle-rock/fresh-thunder-drum-to-the-end-java.tsv > "$out/fresh-the-end.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/fresh-the-end.tsv" -PopeningOutput="$out/stock")
```

The stock capture reports 21,507 checkpoints, `bowwow_state: 0` and route
SHA-256 `da69cf1fde085f44fb5e001c5e27879518f772b899776c051e9b514fb1fd5b94`.
Its `java-trace.tsv` has 1,240,384 rows and SHA-256
`73dc44ce5894b981337a6cdd055ef74a4cd47159b9f98e04c00d1d6959817f32`. The
first 1,024,544 rows match the published Organ exit trace
(`f4c1a10ef6cb7a25aea2b3f09d3b31ffc845846dca74cc5a29cdb9b456774731`); the
first 1,194,688 rows match the Thunder Drum exit trace
(`25fa121f5a9724835443017a2831202f34bd46d32a37625b253e30f7e750e6eb`).

| Recording | Commands / rows | Frames | SHA-256 |
| --- | ---: | ---: | --- |
| Thunder Drum exit through THE END suffix | 1,480 | 45,696 | `c0c2889d53ee7a3a775904ab37a0ae03912a4bbc896a61d8d778daeaeb342bd1` |
| Full fresh-file Java input | 21,507 | 1,240,384 | `da69cf1fde085f44fb5e001c5e27879518f772b899776c051e9b514fb1fd5b94` |
| Full stock `OpeningRouteCapture` `java-trace.tsv` | 1,240,384 | 1,240,384 | `73dc44ce5894b981337a6cdd055ef74a4cd47159b9f98e04c00d1d6959817f32` |

This verifies a continuous fresh-file controller playthrough in Java. Original-ROM
comparisons remain scoped to the individual PyBoy probes documented above.
