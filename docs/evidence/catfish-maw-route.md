# Catfish's Maw interior route

The Java replay starts at map `$04`, room `$A1` with a post-D4 inventory, eight hearts, flippers, medicine and Manbo's Mambo. All movement, equipment swaps, attacks and interactions after setup use controller input.

The [Java replay](../../java/src/test/resources/catfish-maw/route.txt) preserves the 320 commands from the stopped checkout and extends them to 414 commands and 13,093 frames. Its SHA-256 is `cb30369e9068bcbc475e0a80952a8ae6dcb4eca8e4a7b672625633a7056625a9`.

| Command | Observed Java milestone |
| --- | --- |
| 304 | Entered the first Master Stalfos room, `$95`. |
| 315 | First bomb hit reduced Master Stalfos from 254 to 190 HP. |
| 379 | Master Stalfos fled after three bomb hits and the defeat dialogue. |
| 388 | Opened the decoy chest in `$96` and read Master Stalfos's note. |
| 408 | Took the stairs to the side-view room `$A7`. |
| 414 | Entered `$A6` from the east with 16 health units. |

PyBoy with the English DX v1.0 ROM confirmed the entrance and the `$9E → $A9 → $A8 → $81` passage using the [original-ROM controls](../../tools/catfish-maw/entrance-rom-controls.txt) from a staged `$04:$A1` entry. The two weights in `$A9` and four in `$A8` occupy corresponding columns. This comparison covers room transitions and placements. Position, timing and combat parity were outside the comparison.

A separate PyBoy probe staged a side-view entrance at `$A7` (136,16). Both engines reached approximately (50,88) using left 85, down 36 and left 95. During the following 30 idle frames, the original fish moved and Link took damage. Java's `$AC` jumping Cheep Cheeps remained at their spawn coordinates. A separate `$A6` probe reproduced the stationary Java fish while the ROM fish jumped. The disassembly dispatches this type to `CheepCheepJumpingEntityHandler` at `$19:6BC7`. The [Java continuation probe](../../tools/catfish-maw/western-passage-probe.txt) appends to the main route and ends at the western wall of `$A6`, near (24,85), after walking west and trying the Feather. The ROM probe also remained in `$A6`. Whether the fish discrepancy prevents onward traversal is unresolved.

The five focused Catfish's Maw tests passed. The encounter-level Master Stalfos and Slime Eel tests use room-level fixtures. The continuous route ends before collecting the Hookshot or reaching Slime Eel.
