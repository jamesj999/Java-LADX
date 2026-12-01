# Final Nightmare in the Egg

Map $08, indoor B room $73 contains the pit warp to $74. The destination's
entity stream creates Final Nightmare ($E6) in slot 0. After Link lands,
the shadow opens dialog $0F5 and sets bit 6 in the arena's room status.
Defeating Dethl opens $0F6, then the stairs give $0D7. The climb ends when
the ROM writes credits mode $01, subtype $00. Java exposes that boundary
through `RoomSession.endingReached()` and stops advancing gameplay there.
The cinematic is a separate task.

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
