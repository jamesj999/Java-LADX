# Catfish's Maw interior route

The Java replay starts at map `$04`, room `$A1` with a post-D4 inventory, eight hearts, flippers, medicine and Manbo's Mambo. All movement, equipment swaps, attacks and interactions after setup use controller input.

The [Java replay](../../java/src/test/resources/catfish-maw/route.txt) retains all 534 commands from `bbaa95ec` through the second Master Stalfos victory and the fireball room exit into `$8A`. That prefix records 17,667 input frames and has SHA-256 `532aa767ea79f65a825c52ae39e5e3e9a80a951f078108f9973f568adc327fbb`. The extended replay defeats the third Master Stalfos in `$84`. It records 726 commands and 25,122 input frames and has SHA-256 `f8e815ab6f6b0c6b84049d4bf8545ff1efb103dd498bc291d09640999f751780`.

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
| 445, 461, 466 | Bomb hits brought the boss to 190 HP, then 125 HP after a second sword collapse. The third bomb triggered the defeat dialog (`$113`) at the end of the collapse. |
| 470–474 | Master Stalfos fled. Link still had 12 health units and returned west to `$91`. |
| 479–482 | Pushed the center block west from the east approach, went around it to the south and entered `$96` with 8 health units. |
| 488–498 | Killed two jumping enemies with downward sword slashes and took the stairs from `$96` into `$A7`. |
| 505–523 | Swam west into `$A6`, equipped the Feather, climbed the short ladder on the right, jumped twice across the upper platforms and climbed the left ladder to `$89`. Link reaches (24,32) with 8 health units. |

The map layout places `$8F` immediately above `$92`, but the room object streams give `$92` only a west shutter and `$8F` no south door. The open north door in `$96` leads to `$91`, whose event `$23` opens its east shutter when Link steps on the floor switch at `$25`. In Java, pushing the center block north left the shutter closed and blocked access to the switch from the south. Leaving for `$90` let Link approach the reset block from the west.

A staged PyBoy check on English DX v1.0 reproduced `$96 → $91` with Up, and a northward block push left the shutter closed in the ROM as well. A separate staged entry onto the switch at ROM coordinates (88,47) changed the shutter's upper object from `$3B` to `$0B` and cleared event `$23`. The full Java input log was verified in Java. The staged ROM checks cover the door and switch behavior only.

PyBoy with the English DX v1.0 ROM confirmed the entrance and the `$9E → $A9 → $A8 → $81` passage using the [original-ROM controls](../../tools/catfish-maw/entrance-rom-controls.txt) from a staged `$04:$A1` entry. The two weights in `$A9` and four in `$A8` occupy corresponding columns. This comparison covers room transitions and placements. Position, timing and combat parity were outside the comparison.

The earlier replay at `7a153009` reached `$A6` by command 414. A probe that swam straight to the western wall stayed in `$A6` in both engines. The room object stream defines a short ladder (`$64` at `$48`) on the east side, two gaps in the upper platform and a ladder up to the warp to `$89` on the west side. The platform route uses those features. Java's `$AC` jumping Cheep Cheeps stay at their spawn coordinates while the ROM fish move. The disassembly dispatches this type to `CheepCheepJumpingEntityHandler` at `$19:6BC7`. Both replays crossed the passage despite that difference.

## ROM comparisons for the continuation

Both checks used English DX v1.0 (MD5 `07c211479386825042efb4ad31bb525f`) in PyBoy and disassembly revision `b68a5de1`.

- **Switch to second-fight bomb hit.** Staged an indoor entry at `$04:$91` (88,47) from the house warp, with the first fight's room status bit `$20` set, sword and bombs equipped, and 64 health units. The switch changed the shutter object at `$D75A` to `$0B` and cleared event `$23`. From that point the [ROM controls](../../tools/catfish-maw/second-stalfos-rom-controls.txt) connected the downward block push, east exit, second intro `$112`, sword collapse and first bomb hit without further state edits. The boss HP checkpoints were 255, 254 and 190, as in Java. A separately staged direct entry in `$92` also opened `$112`. Feeding the Java fight controls to that staging diverged in positions and contact damage before the first sword hit. The ROM comparison ends after the first successful bomb hit.
- **Western passage.** Staged a side-view entry at `$04:$A7` (136,16) with flippers, the Feather and 64 health units. The [ROM controls](../../tools/catfish-maw/western-passage-rom-controls.txt) connected `$A7 → $A6 → $89` without further state edits. The short ladder climb ended at ROM (140,64) and Java (138,64). The two jumps and the left-ladder exit ended at (24,32) in both engines. The two ROM comparisons started from independent staging and leave the ROM return from `$92` through `$96` unverified.

## Earlier attempts at the fireball room

The earlier 523-command Java run reached `$89` with half a heart after the `$91` return crossing. A southern attempt collected the rupee under the pot at (40,112), then a `$7D` fireball killed Link near (38,112). The northern attempts targeted the heart under the pot at (136,32). They lifted the first pot, then lost the remaining 4 health units to a fireball before reaching the heart. In one repeatable attempt, the northern path reached (109,32) with 4 health units and a fireball at (115,42). Up for 8 frames reached (109,26) with full remaining health, then Right for 16 ended at (108,26) with zero health. Controller Continue recovered at the dungeon entrance with 40 health units. That recovery attempt reached `$9D` with 8 health units and did not return to `$89`. That recording stopped at the last live checkpoint before these attempts. The observed blocker is health and routing through `$89`. The probes did not establish a Java defect that prevents traversal.

The disassembly checks the earlier encounter flags before initializing the third and fourth fights in `$84` and `$80` (`03:48C7`), and the final drop's pickup path awards the Hookshot (`03:648F`). The staged Java fight test exercises the final reward independently of the connected route.

The opening house replay passed all 22 checkpoints, collected the shield and exited to overworld room `$A2` with 24 health units. Its input SHA-256 is `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`. The separate sword replay died in overworld room `$E0` at frame 5,852. The runtime, opening capture driver and opening inputs match `0c7ec8c4`.


## Crossing the fireball room

Waiting 60 frames at command 475 in room $91 preserved an extra half-heart
on the return to the stairs. Eleven additional commands take Link across
the south side of $89 and through its east doorway. At command 534 Java
enters $8A at (10,106) with four health units. The original ROM used the
same eleven commands after its staged western passage from $A7 and also
crossed into $8A. At the final input the ROM had 60 health units and was
still scrolling. The inlet to the passage and the two health totals differ.
The western ROM recording has SHA-256
`abadbc2d6d5978dfc91dfb06af3e4c208719c4b4b3d05f7a8cef816905c526c6`.

## Third Master Stalfos

Link turns back west from `$8A`. A fireball in `$89` takes the last half-heart, and the controller's Continue option restarts Link at the dungeon entrance with five hearts. The replay retains both earned encounter flags. It heads back north through `$A0 → $9F → $9D → $9A → $95 → $96`, then takes `$91 → $8E → $88 → $87 → $84`. The fourth encounter and Hookshot remain beyond this replay.

| Command | Observed Java milestone |
| --- | --- |
| 535–538 | Returned to `$89`, died, then continued at `$A1` with 40 health units. |
| 585 | Reentered `$95` with the first encounter already cleared. |
| 611 | Collected the heart under the pot in `$96` and reached 12 health units. |
| 633–637 | Entered `$8E`, jumped north twice with the Feather and entered `$88` at (74,122). |
| 643–693 | Entered `$87`, collected the northeast pot heart and cleared two Zols with the sword and the third with a bomb. |
| 695, 698 | Entered `$84` with eight health units and reached the third encounter intro (`$112`). |
| 705, 710 | Struck from the west and bombed the first collapse. Boss HP went from 255 to 254 to 190. |
| 716, 721 | Repeated the sword strike and bomb. Boss HP went to 189 and then 125. |
| 722, 726 | Advanced the defeat dialog (`$113`) and watched Master Stalfos flee. Link stayed in `$84` with eight health units. All three rooms carry defeat bit `$20`. |

A staged PyBoy check on English DX v1.0 started at `$04:$8E` (74,125) with the Feather equipped. It used the same four commands as Java at 634–637, with no further state writes. Both engines landed at (74,90) after the first jump and reached `$88` at (74,122). Right for 11 frames moved Java to (85,122) and left the ROM at (74,122). This comparison verifies the north crossing from `$8E`. The continuation through `$88` and the third fight were replayed in Java.

The ROM-backed `CatfishMawRouteTest`, `CatfishMawStalfosTest` and `MainOpeningRouteTest` each passed with English DX v1.0.
