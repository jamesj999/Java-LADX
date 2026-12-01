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
Run it with `python tools/final-nightmare/checkpoints.py /path/to/azle.gbc`.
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

Remaining evidence gaps include a continuous normal-button Egg clear,
frame-aligned sprite placement and palettes, hardware OAM priority,
RNG timing, contact damage and audio comparison. Alternate weapon responses
beyond the demonstrated route have source coverage but lack individual
emulator comparisons.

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

Run `python tools/final-nightmare/egg-maze.py /path/to/azle.gbc` with the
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
