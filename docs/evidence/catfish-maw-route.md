# Catfish's Maw interior route

The Java replay starts at map `$04`, room `$A1` with a post-D4 inventory, eight hearts, flippers, medicine and Manbo's Mambo. All movement, equipment swaps, attacks and interactions after setup use controller input.

The [Java replay](../../java/src/test/resources/catfish-maw/route.txt) retains commands 1–388 from `7a153009` and continues to the second Master Stalfos encounter. It contains 427 commands and 13,972 frames. Its SHA-256 is `adb45c53b5f55e6a76e3a23713526dd016f47f923a8dd3b3b82103b2127de40a`.

| Command | Observed Java milestone |
| --- | --- |
| 304 | Entered the first Master Stalfos room, `$95`. |
| 315 | First bomb hit reduced Master Stalfos from 254 to 190 HP. |
| 379 | Master Stalfos fled after three bomb hits and the defeat dialogue. |
| 388 | Opened the decoy chest in `$96` and read Master Stalfos's note. |
| 401 | Walked north from `$96` into `$91`. |
| 405–410 | Pushed the center block north, exited west to `$90`, and reentered `$91` with the block reset. |
| 415–418 | Pushed the block east from the west approach and held on the floor switch until the east shutter opened. |
| 420–424 | Exited north to `$8E` and returned to `$91`. The shutter stayed open. Pushing the reset block south cleared the eastward passage. |
| 425–427 | Entered `$92` from the west with 12 health units and reached Master Stalfos's second-encounter intro (dialog `$112`). |

The map layout places `$8F` immediately above `$92`, but the room object streams give `$92` only a west shutter and `$8F` no south door. The open north door in `$96` leads to `$91`, whose event `$23` opens its east shutter when Link steps on the floor switch at `$25`. In Java, pushing the center block north left the shutter closed and blocked access to the switch from the south. Leaving for `$90` let Link approach the reset block from the west.

A staged PyBoy check on English DX v1.0 reproduced `$96 → $91` with Up, and a northward block push left the shutter closed in the ROM as well. A separate staged entry onto the switch at ROM coordinates (88,47) changed the shutter's upper object from `$3B` to `$0B` and cleared event `$23`. The full Java input log was verified in Java. The staged ROM checks cover the door and switch behavior only.

PyBoy with the English DX v1.0 ROM confirmed the entrance and the `$9E → $A9 → $A8 → $81` passage using the [original-ROM controls](../../tools/catfish-maw/entrance-rom-controls.txt) from a staged `$04:$A1` entry. The two weights in `$A9` and four in `$A8` occupy corresponding columns. This comparison covers room transitions and placements. Position, timing and combat parity were outside the comparison.

The earlier replay at `7a153009` took the stairs to `$A7` at command 408 and reached `$A6` at command 414 with 16 health units. Its SHA-256 was `cb30369e9068bcbc475e0a80952a8ae6dcb4eca8e4a7b672625633a7056625a9`. A separate PyBoy probe staged a side-view entrance at `$A7` (136,16). Both engines reached approximately (50,88) using left 85, down 36 and left 95. During the following 30 idle frames, the original fish moved and Link took damage. Java's `$AC` jumping Cheep Cheeps remained at their spawn coordinates. A separate `$A6` probe reproduced the stationary Java fish while the ROM fish jumped. The disassembly dispatches this type to `CheepCheepJumpingEntityHandler` at `$19:6BC7`. The [Java continuation probe](../../tools/catfish-maw/western-passage-probe.txt) appends to that earlier replay and ends at the western wall of `$A6`, near (24,85), after walking west and trying the Feather. The ROM probe also remained in `$A6`. Whether the fish discrepancy prevents onward traversal is unresolved.

The ROM-backed `CatfishMawRouteTest` passed. The replay stops at the second fight's intro. Combat in that encounter, the Hookshot and Slime Eel are beyond this replay.
