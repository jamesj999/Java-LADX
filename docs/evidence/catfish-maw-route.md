# Catfish's Maw interior route

The Java replay starts at map `$04`, room `$A1` with a post-D4 inventory, eight hearts, flippers, medicine and Manbo's Mambo. All movement, equipment swaps, attacks and interactions after setup use controller input.

The [Java replay](../../java/src/test/resources/catfish-maw/route.txt) retains all 534 commands from `bbaa95ec` through the second Master Stalfos victory and the fireball room exit into `$8A`. That prefix records 17,667 input frames and has SHA-256 `532aa767ea79f65a825c52ae39e5e3e9a80a951f078108f9973f568adc327fbb`. The 726-command prefix defeats the third Master Stalfos in `$84` at 25,122 input frames and has SHA-256 `f8e815ab6f6b0c6b84049d4bf8545ff1efb103dd498bc291d09640999f751780`. The 910-command prefix collects the Hookshot in `$80` in 910 commands and 33,533 input frames. Its SHA-256 is `ddfb3492c92432d90ec426d4cac20aa797bbf1826ebf18cf46858f0da5df9af7`.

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

Link turns back west from `$8A`. A fireball in `$89` takes the last half-heart, and the controller's Continue option restarts Link at the dungeon entrance with five hearts. The replay retains both earned encounter flags. It heads back north through `$A0 → $9F → $9D → $9A → $95 → $96`, then takes `$91 → $8E → $88 → $87 → $84`. The next section follows the replay from that third victory.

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

## Fourth Master Stalfos and Hookshot

From `$84`, Link goes south to `$87` and east to `$88`, where he dies. Continue restarts him at `$A1` with five hearts and all three earned encounter flags. He goes west through `$A0` to `$9F`, clears the enemies to open the west shutter, and takes the stairs in `$9E`. In the side-view passage he rides and jumps between the rising weights, crossing `$A9 → $A8` and climbing out into `$81`. He clears crystals with the sword and uses the Feather to reach the west doorway at Y=64.

| Command | Observed Java milestone |
| --- | --- |
| 740, 743 | Died in `$88` and used Continue to return to `$A1` with 40 health units. The three prior rooms retained defeat bit `$20`. |
| 815, 822 | Reached `$9E` through the west shutter of `$9F`, then descended into `$A9` at (136,16). |
| 837, 847 | Crossed west into `$A8`, then climbed out into `$81` with 12 health units. |
| 864–866 | Passed from `$81` at (20,64) into map `$04`, room `$80` at (149,64). Master Stalfos initialized with 192 HP. Link settled inside with four health units. |
| 875 | Opened the fourth encounter dialog `$114` after crossing to the west side while the boss was airborne. |
| 884–906 | Struck from the west, planted a bomb beside the collapsed boss and retreated west each time. Three sword strikes and three explosions defeated him. |
| 910 | Collected the Hookshot near (101,64) with four health units. Inventory contained item `$06`, pickup dialog `$93` was open and room `$80` carried completion bit `$10`. |

`MapLayout4` and the indoor object streams give `$80` its single east entrance from `$81`. The warp records in `IndoorsA9E` and `IndoorsAA8` anchor the two ends of the passage. Dungeon event `$21` at `14:409F` opens the shutter after the enemies are cleared. The Master Stalfos initialization at `03:48C7–48EE` checks mask `$30` in each prior room before the fourth fight. The route earns bit `$20` in all three. Dialog selection at `07:6B1D–6B32` uses `$114` in the fourth room, and the drop handler at `03:648F` dispatches the Hookshot award for `$80`.

An east-side attempt reached the intro and died when Master Stalfos swung. A west-side attempt landed the first bomb and died after advancing into the boss's recoil path. In the successful run, retreating to X=55 let the boss settle back at X=72 before the next sword strike.

The connected fourth leg and pickup were verified in Java against English DX v1.0 ROM data. The earlier PyBoy comparisons cover the `$91` switch, the second encounter through its first bomb hit, the western fireball crossing and the `$8E → $88` jump. The new input sequence from `$84` onward has no matching emulator replay. The staged `CatfishMawStalfosTest` separately verifies the fourth encounter's flag gate and reward event. The comparison for the fourth fight ends at pickup.

Both ROM-backed tests, `CatfishMawRouteTest` and `CatfishMawStalfosTest`, passed for this replay.

## Return after the Hookshot

The Java replay preserves the first 1,057 commands from `79323059`, including
all four Master Stalfos victories and the Hookshot pickup. The prefix to the water hole
contains 1,122 commands and 43,535 input frames, with SHA-256
`efd42375659e658d68924e46806e0c34ed14295cead216ef1d7727c6e87aaf10`.

| Command | Observed Java milestone |
| --- | --- |
| 925–931 | Returned east to $81 with half a heart, died, and selected Continue. Link restarted at $A1 with five hearts and the Hookshot. |
| 965–973 | Reached $9A through $9F and $9D, lost the remaining health, and continued again. |
| 1048–1051 | Cleared the north shutter in $9A and crossed through $95 to $96 with one heart. |
| 1073–1075 | Used the Power Bracelet to lift the pot in $96 and collected its heart, reaching 12 health units. |
| 1078–1095 | Entered $91 from the south, used the Feather to reach the west doorway, and entered $90 at (149,58) with 12 health units. |
| 1096–1105 | Jumped past the east spike traps, took one hit from the Star, struck the Moblin while crossing the upper part of $90, and exited north to $8D at (34,108) with 8 health units. |
| 1115–1122 | Equipped the earned Hookshot on A and swam to the dive location at (89,83), still with one heart and all four victory flags. |

The old 1,083-command recording (SHA-256
`1c51b6a81a00e9cedbbef3387af286e8787288becf72b308b6483d4d5b075be7`)
ended with Link's death in $91 at (44,58). A staged ROM probe at $91 (44,66)
with the Feather on B also stayed at X=44 after Right+B for 42 frames.
The revised Java route takes the west door through $90. The final position
is inside the dive trigger's ROM bounds at $02:507A–509F. The water-hole prefix ends before B is pressed. The staged checks and the
continuation of the entrance replay are recorded below.

### Staged checks toward the key and door

PyBoy used English DX v1.0 (MD5 `07c211479386825042efb4ad31bb525f`) and
disassembly revision `b68a5de1`. Each row starts independently from a
house-door warp redirected to the indicated room and ROM coordinates. The
staging set flippers, the Hookshot on A and 64 health units. Controller
inputs drove the listed checks after room load. In the input column,
`-` means wait and the numbers count frames.

| Staged room and coordinates | Inputs | ROM result |
| --- | --- | --- |
| $8D (88,80) | B 1, - 80 | Dived at (88,84) and entered $A3 at (88,16). |
| Side-view $A3 (42,48) | Down 75, Left 200, - 60 | Swam west from $A3 to $A2. |
| Side-view $A2 (130,92) | Left 180, Up 100, Left 65, Up 130, Right 12, Up 100, - 60 | Climbed the west ladder and entered $86 at (136,26). |
| $86 (82,42) | Left 2, A 12, - 28, Down 17, Left 18, Up 10, A 12, - 100 | Hooked the chest and pulled to (58,41). Opened it from (40,58). The chest object changed from $A0 to $A1, `wHasDungeonBossKey` became 1 and the pickup dialog opened. |
| $8B (80,54) | Up 48, - 20 | Reached (80,26) and got locked-door dialog $87 at Slime Eel's north entrance. |

The Nightmare Key is the $86 chest entry in `data/chests/indoors_a.asm`.
The $A2 warp leads to the east stairs in $86. The staged chest check starts
on the center approach, so the connection from those stairs to the
Hookshot firing position remains unverified. The $8B north door object
is $F8 and the matching entrance is the south door of $85.

Java already handled swimming and B dives, but lacked the $8D transition.
The change uses the ROM bounds at $02:507A–509F and room warp zero,
preserving Link's X at entry to $A3. The focused Java test starts
independently in $8D and verifies that B carries Link into $A3 with
the same X as in PyBoy.

## Connected water-hole route to the Nightmare Key

Each engine ran one continuous controller replay starting at the water-hole
approach in map `$04`, room `$8D`, with the Hookshot on A, flippers and eight
hearts. Java started from a room warp to (88,80) and settled for five frames.
PyBoy redirected the house exit to the same coordinates and settled at (88,84).
The original ROM was English DX v1.0, MD5
`07c211479386825042efb4ad31bb525f`. The routes use different swim inputs
and compare progression, bridge terrain and pickup state at the checkpoints.

| Checkpoint | Original ROM | Java |
| --- | --- | --- |
| Dive into `$A3` | Command 2 at (88,16) | Command 2 at (88,16) |
| Swim west into `$A2` | Command 5 at (124,91) | Command 7 at (132,94) |
| Climb the west ladder to `$86` | Command 10 at (136,26) | Command 14 at (136,26) |
| Shoot south from the east ledge | Command 14 leaves `$9D` bridge objects at `$27–$67`, with `$17` still floor | Command 18 produces the same objects |
| Walk south across the bridge | Command 15 at (119,107) | Command 19 at (119,105) |
| Open the chest from the south | Command 20 opens it at (40,58) with 64 health units | Command 24 opens it at (41,58) with 48 health units |

The chest object changes from `$A0` to `$A1` at `$22`, the Nightmare Key
flag changes from 0 to 1 and dialog `$A9` appears in both engines. The
ROM dialog index comes from `wDialogIndex` at `$C173`.

In Java, firing at the ledge originally let pit suction continue during the
shot. Link fell before he could use the bridge. The bridge also extended
past the landing and rewrote the north wall. The ground pass now follows
the active-Hookshot branch at `$02:7549`. The bridge's stop condition uses
the vertical collision point from `$15:744E` and `$03:7ACD`, with the
existing pre-move position still selecting the object to rewrite.

- [ROM controls](../../tools/catfish-maw/nightmare-key-rom-controls.txt) contain 21 commands and 1,454 frames. SHA-256 `be90b5e3d2c798a02ab089950090a4a621c46235374f12aef933446e8e0396b8`.
- [Java controls](../../java/src/test/resources/catfish-maw/nightmare-key-route.txt) contain 25 commands and 2,206 frames. SHA-256 `b20e4e5ccdef10b96b93cdca0b9387b5f3a11c814e951ddbcd0509d5429c8e35`.
- [PyBoy replay](../../tools/catfish-maw/nightmare-key.py) takes the local ROM path. Run `python tools/catfish-maw/nightmare-key.py /path/to/azle.gbc` from the project root.
- The ROM-backed `CatfishMawRouteTest` and `HookshotBridgeRuntimeTest` cover the replay and bridge regression. The staged replay starts at the dive location in `$8D`.

## Nightmare Key with the earned Hookshot

Commands 1123 and 1124 press B for one frame and wait for 80 frames.
From the entrance replay’s earned position (89,83) in $8D, Link arrives
in $A3 at (89,16) with 8 health and the Hookshot still on A. The dive prefix
SHA-256 is `0715c148c0a120dbff585de87e9adab398a36403b86623ce3d7af5acf8253534`.

Reusing the staged Java swim controls took two Blooper hits in `$A3`. With
Right 65 and Down 180, the first hit near (119,16) drained four health
units over several frames. During Left 300, the Bloopers at (6,114) hit
Link near (16,107). The remaining health drained by frame 234 of that
command at (22,102). Down 95 from the dive avoided contact, but trying
Left from there stopped near (83,63) against the central rock. In `$A2`,
a separate descent to Y=112 exposed Link to both Bloopers near the base of
the west ladder.

The connected replay uses the east channel in `$A3` and holds the crossing
at Y=94 through `$A2`. All checkpoints below retain eight health units.
The four encounter completion flags and the earned Hookshot persist through
the chest pickup.

| Commands | Inputs | Java result |
| --- | --- | --- |
| 1125–1126 | Right+Down 65, Down 105 | Reached (113,90) in `$A3`. |
| 1127–1129 | Left 300, wait 45, Left 240 | Entered `$A2` at (134,94) and reached the west ladder approach at (19,94). |
| 1130 | Up 250 | Climbed to the east stairs of `$86` at (136,26). |
| 1131–1135 | Left 16, Down 20, A 12, wait 55, Down 61 | Shot south to build the bridge and crossed to (119,105). |
| 1136–1141 | Left 80, Up 50, Right 2, Up 2, A 12, wait 100 | Opened the chest at (41,58), earned the Nightmare Key and reached dialog `$A9`. |

The chest [entrance replay prefix](../../java/src/test/resources/catfish-maw/route.txt)
contains 1,141 commands and 45,031 input frames. SHA-256
`017148d6f91e5e78981b33b41d9865596f7a08941e09187a63796330664cb36d`.
The original-ROM reference covers the water-hole-to-chest segment with its
own staging and controls.

All eight focused Java tests passed across the route, Master Stalfos and
Hookshot bridge suites. The staged PyBoy reference also reached the chest
with object `$A1`, Nightmare Key flag 1 and dialog `$A9`.

## Return from the Nightmare Key chest to the western shutter

The [Java entrance replay](../../java/src/test/resources/catfish-maw/route.txt)
continues from command 1141 using controller inputs in the same session.
Link takes the stairs back to $A2, dies there and uses Continue at $A1.
Continue restores 40 health units and retains the earned Nightmare Key
and Hookshot. Link clears the $9A shutter and uses the previously cleared
$95 room to reach $96, then crosses $A7 and $A6 to the fireball room.

| Command | Java checkpoint | Existing English DX v1.0 evidence |
| --- | --- | --- |
| 1141 | Open chest object $A1, Nightmare Key flag 1, dialog $A9 in $86 | The staged water-hole replay reached the same object, key flag and dialog. |
| 1180 | Continue brings Link back to $A1 with the key and Hookshot | No matching original-ROM Continue was recorded for this segment. |
| 1309, 1316, 1354 | $A7 → $A6 → $89, with ladder exit at (24,32) | The staged western passage reaches the same rooms and ladder exit. |
| 1366 | $8A at (10,103) with 4 health units, Hookshot on A and both shutters closed | The previous western ROM input sequence also reaches $8A, with 60 health units and scrolling still active. |

The replay has 1,366 commands and 54,271 input frames. SHA-256
`554a08422bd1eb30f5e974bcefecd8276fc91021750f66105741e313cf48a237`.
The focused ROM-backed `CatfishMawRouteTest` passed all three cases.
The ROM comparisons use independent staged starts and cover the listed states.

The connected run stops at the $8A shutter. In further Java attempts the
Anti-Fairy took the last four health units before the Stars were cleared.
The $8B doorway reference above was recorded without a Nightmare Key and
shows the locked-door dialog. Opening it with the earned key, defeating
Slime Eel and collecting the heart and Wind Marimba remain unverified in
this connected replay.

## Slime Eel approach and Hookshot damage blocker

Room $8A loads event $21, the kill-all trigger with the open-locked-doors
effect. The ROM checks the live actor slots at $02:5FFC–602C. All three
Stars ($9C) have options1 $00 and count toward the trigger. The Anti-Fairy
($15) has the exclusion bit set and can be left alive. PyBoy confirmed a
sword kill and a Hookshot kill in separate attempts. In a powder attempt,
the Anti-Fairy went from active to burning to dying and then disappeared.
English DX v1.0 gives this Anti-Fairy's powder hit result $FE (burn).

The Hookshot is a material Java combat defect on this route. The ROM
Hookshot handler ($18:7C54–7C62) runs the shared projectile damage
check with attack type $06. For a Star, that selects two damage against
one initial HP. Java's `collideHookshotWithEntities` handles Final
Nightmare and Iron Masks and skips the Star even within the collision
rectangle. This takes away a ranged kill with the item already on A
when the connected replay reaches $8A with four health units.

| Probe | Staging and input frames | Result |
| --- | --- | --- |
| PyBoy Hookshot | Redirect house exit to map $04, room $8A at (55,78), Hookshot on A. Hold Down 20 to leave the house, settle 85, then Up 1, A 1, wait 12 and 65. | One Star entered dying status by the 12-frame checkpoint and disappeared by the 65-frame checkpoint. Link retained 64 health. |
| Java Hookshot | Debug warp to $04:$8A at (98,100), Hookshot on A and 64 health. Settle 30, then Up 1, A 1, wait 8 and 55. | At three frames after A the chain was at (98,87) and a Star at (101,87). All three Stars retained one HP at the end and both shutters stayed shut. Link finished with 60 health. |
| PyBoy powder | Redirect house exit to $04:$8A at (91,42), powder on B with $20 BCD ammo. Hold Down 20 to leave the house, settle 85, then Down 1, B 1, wait 12, 110 and 45. | Anti-Fairy status changed from $05 to $03 to $01 to absent. All three Stars were still present and the shutters stayed closed. |
| Key door in both engines | Independently stage $04:$8B at (80,54) with the D5 Nightmare Key flag set. PyBoy uses the house exit with Down 20 and settle 100. Java uses a debug warp and settle 30. Then Up 32, wait 35, Up 32, wait 35 in both. | The north door became $A4 and both entered $85 with Slime Eel ($5D) loaded. At the final checkpoint PyBoy was at (80,125) and Java at (80,127). |

The north-heart detour branched after command 1354 of the connected Java
replay, with the earned key and Hookshot and eight health units. Inputs
were wait 55, Start 1, wait 35, twice (Left 1, wait 12), Left 1, wait 12,
Up 1, wait 12, three times (Left 1, wait 16), B 1, Start 1, wait 35,
Right 79, Up 10, Right 29, B 1, wait 16, Right 19, B 1, wait 12. B
equipped the Power Bracelet via the menu and lifted the first north pot.
After taking a hit near the Moblin at (92,30), Link reached (108,32) with
four health units and died at (108,35) before reaching the heart at
(136,32). The detour is separate from the committed live replay.

The ROM-backed `CatfishMawRouteTest` passed all three cases on
`bd38cf8b`. The connected run ends with the earned key and Hookshot in
$8A. The staged comparison covers the individual interactions through
arena entry. Clearing all three Stars in one run and connecting that
clear to the door remain open. The Hookshot defect was diagnosed here
and remains open.

## Hookshot correction and connected Star clear

The Java Hookshot now applies attack type $06 through the shared projectile
damage path at the collision point corresponding to ROM $18:7C54–62.
Ordinary damage clears the chain timer as at $03:779A. The frontal Iron
Mask response still removes the mask, and the Final Nightmare projectile
gate still applies. The first shot in the connected Java replay puts one Star
into dying status at command 1372.
The independent Java debug-warp reproduction did not register a dying Star
at its expected checkpoint. The regression assertion uses the input sequence
that produces the observed hit in the connected route.

The first corrected run of the old inputs failed at command 1180 in $A2
because the Hookshot had killed both Bloopers before Link could take the
hit that led to Continue. The updated [connected Java replay](../../java/src/test/resources/catfish-maw/route.txt)
waits for one frame at commands 1170, 1174 and 1176 in place of those shots.
A surviving Blooper takes Link's last four health units, then Continue at
command 1180 returns him to $A1 with 40 health and the earned key and Hookshot.

| Command | Connected Java result |
| --- | --- |
| 1366 | Entered $8A at (10,103) with eight health and both shutters closed. |
| 1371–1379 | One eastward Hookshot from (113,112) and two northward shots from (77,111) killed the three Stars. The Anti-Fairy dealt four damage after the first shot. |
| 1380 | Both shutters opened after the Stars disappeared. The Anti-Fairy was still active. |
| 1383 | Entered and settled in $8B at (10,103) with four health units, Hookshot on A and the earned Nightmare Key. |

The updated replay has 1,383 commands and 54,673 input frames. SHA-256
`44163ee08d918ade142434b58083a1f0a22f815242a47772c0f58cbd0d5c7e13`.
Health after route setup came from gameplay and Continue.

In $8B, continuing north from (80,103) stopped at (80,90), where the
clockwise Spark took the remaining health during a Hookshot attempt. In a
fresh connected run, Right 73 and Right+B 35 jumped past the Spark and
reached (118,103) with four health. Up 70 and a northward Hookshot did not
cross the interior ledge. From (142,103), Up+B 32 also left Link on its
south side. The connected run reached the lower passage of $8B. Its
connection to the higher Nightmare Key door approach remains unresolved.
The independently staged $8B-to-$85 door entry above is the arena evidence.

All 90 focused Hookshot, Catfish Maw, projectile collision and Final
Nightmare tests passed with the English DX v1.0 ROM.

## Upper approach through $8C

The connected [Java replay](../../java/src/test/resources/catfish-maw/route.txt)
now reaches the keyhole block in $8C with the Hookshot and Nightmare Key earned
earlier in the same session. It has 1,395 commands and 55,329 input frames.
SHA-256 is `db5ef371ab1196795e47865a0ff96c69f70ccb0ab21b48fa663a30ba878cd964`.

| Command | Connected Java result |
| --- | --- |
| 1383–1387 | Link jumps past the Spark in the lower lane of $8B and continues east into $8C at (25,103) with four health units. |
| 1388–1393 | Link follows the lower edge around the block, enters $A4 at (24,16), then climbs straight back to the $8C stair landing at (120,96). |
| 1395 | Link reaches (135,90). Object $48 is still the $DE keyhole block, the Small Key count is zero, and dialog $8C opens. The Nightmare Key flag remains 1. |

The room streams tie the east edge of $8B to $8C. The stairs in $8C lead to
$A4, whose far end connects through $A5 to $94. The same stairs return Link
to the east side of the $8C block. With a Small Key, northward contact opens
that block. The Hookshot can then pull Link west from approximately (103,49)
to the block on the far bank. Walking north before leaving west preserves
the upper Y coordinate across the boundary into $8B. The northern door in
$99 is also a shutter. The original ROM reports event $2C there, which waits
for the horse-piece trigger even though the $99 actor list has no horse pieces.
That probe left the north shutter closed.

PyBoy used English DX v1.0 (MD5 `07c211479386825042efb4ad31bb525f`)
and redirected the house exit to map $04, room $8B at (118,103).
The setup equipped the Hookshot on A, gave Link 64 health, and initialized
the current and persistent D5 Nightmare Key flags. In the first run, the
Small Key count was zero. The first nine commands of the
[ROM controls](../../tools/catfish-maw/upper-approach-rom-controls.txt) and
then Up for 50 frames reached (137,90) in $8C with object $DE and dialog
$8C. The two stair coordinates matched Java. The ROM settled at X=18
on the initial $8C entry, compared with Java's X=25.

A second ROM run initialized one Small Key in both dungeon item buffers
and executed all 22 controls without further writes. It spent the key,
replaced $DE with $0D, pulled Link to (25,45), returned to $8B at (138,29),
set the north door status bit $04, and loaded Slime Eel ($5D) in $85.
An independently staged Java run started at the $8C stair landing with
both keys. It needed additional Up frames after consuming the Small Key.
From (103,49), its Hookshot landed at (25,48), and its return entered
$8B at (138,32). It opened the north door and loaded $5D in $85.

The connected run's blocker is the unearned Small Key. An earlier branch
at command 864 tried the $81 block puzzle before the fourth Master Stalfos
fight. Sword swings from the west approach left the inward pushes blocked
by crystals. Enemy contact reduced Link to four health before either push
was completed. A separate branch from command 1091 tried to regain the
north exit of $91 for the $8F chest and died before reaching it. Neither
branch established a puzzle or collision defect. The connected replay
ends at the keyhole, and the complete upper approach is staged evidence.

## Small Key route investigation

The connected route still reaches the locked $8C block at command 1395.
The replay and its earlier milestones retain the SHA-256 above.
All three cases of `CatfishMawRouteTest` passed with English DX v1.0 on
develop `4465d8ed`.

The interrupted Java probe prints `key` from `nightmareKey()` and `keys`
from `smallKeys()`. In particular, `key1 keys 0` means that Link owns
the Nightmare Key and has zero Small Keys. Neither recovered attempt
recorded a Small Key award.

| Java probe | Start after command | Checkpoint | SHA-256 |
| --- | ---: | --- | --- |
| [Approach toward $97](../../tools/catfish-maw/small-key-97-approach-probe.txt) | 1180 | The recovered run ends in $9A at (92,102), with 12 health, a closed shutter and zero Small Keys. | `517ed401d0a70198991ead385cfa5126b83e64828721cb35c87e32dc7e775935` |
| [$81 north-side attempt](../../tools/catfish-maw/small-key-81-probe.txt) | 847 | Link cuts the crystal at cell $23 and reaches (56,48) with eight health. A 35-frame downward push leaves the block at $33 unchanged. The inward push puzzle and its reward remain unresolved. | `022061ff65180d451e926fcfd10bc4c9eae18f6baa7892655569e307e21bfeaa` |
| [$8C to $A4 detour](../../tools/catfish-maw/small-key-a4-probe.txt) | 1395 | Link enters $A4, descends to (104,94) and moves east. The Goomba's contact takes the last four health units at (104,112) before Link reaches $A5. | `5920334940cef2a399d2f8e1331fa7511f30254be5c4f6c2994248449834c927` |

Each file contains a branch of ordinary input commands following the named
prefix of the connected replay. The $8F alternative from command 633 used
Up+B 35, Up 28, Up+B 35, Up 8, Right+A 12, Right+B 35 and Right 40.
It finished in $8E at (92,19), reaching neither the east doorway nor the
$8F chest. These checkpoints establish the limits of the attempted paths.

PyBoy with English DX v1.0 (MD5 `07c211479386825042efb4ad31bb525f`)
reproduced the locked-block checkpoint using the first nine upper-approach
ROM commands followed by Up 50. Java reaches (135,90) and the ROM
(137,90). Both have object $DE at cell $48, zero Small Keys, Nightmare
Key flag 1 and dialog $8C.

A separate original-ROM staging redirected the house exit to map $04,
room $97 at (56,76) with 64 health and zero keys. After Down 20 and a
100-frame wait to settle the entry, the [chest controls](../../tools/catfish-maw/small-key-97-rom-controls.txt)
reach (56,58), open the chest at cell $23 ($A0 to $A1), increment the
Small Key count from zero to one, and display dialog $AA. The Nightmare
Key flag stays zero. Control SHA-256 is
`cbb0e6c023442546304c99982485fc1b6781499490918baaed470250db4b32ec`.

The original-ROM run staged with both keys also reproduced Small Key
consumption in $8C ($DE to $0D), north-door status bit $04 in $8B and
Slime Eel ($5D) loaded in $85 at the final wait. It used the existing
upper-approach ROM controls, SHA-256
`d997375e124a2aadc2984376e33b620b1d81a65ba42e73468554d56cc78f4947`.
The $97 chest and arena checks begin from separate staged states.

The [timed $94 detour](../../tools/catfish-maw/small-key-94-probe.txt)
also branches after command 1395. Waiting 120 frames in $A4 lets the
Goomba move west before Link drops. A second Feather jump at the east
wall crosses into $A5, and Up+B catches its east ladder to $94 at
(120,32). The final ten commands test several southward approaches to
the ledge. Link finishes at (20,48) with four health units and zero
Small Keys. SHA-256 is
`b2ba62f968655fe468bf2dabbc20a848412741126a8e290fcdb1608ed7458cd4`.

With the house exit redirected to $04:$94 at (120,32), PyBoy ran those
same ten commands with the Feather and Hookshot equipped. Enemy contact
and intermediate positions differed. Both runs ended at (20,48) above
the ledge, and the ROM still reported event $2B. The connected blocker
is access to a Small Key source. The tunnel detour now reaches $94
alive, where the tested southward approaches leave Link above the ledge.

## Connected pickup and spend of the $97 Small Key

The [western branch](../../java/src/test/resources/catfish-maw/small-key-97-route.txt)
starts after command 1180 of the entrance replay on develop `540a1298`.
Link starts the branch at $A1 with 40 health units, the earned Hookshot
and Nightmare Key, and all four Master Stalfos wins.

The map layout and room streams give a route through
$A1 → $A0 → $9F → $9D → $9C → $99 → $98 → $97.
The $98 west wall has a floor opening at cell $20 above the $F2
shutter at $50. It meets the $97 east opening at $29. The east door
macro in $97 at $59 is below that opening.
The $99 west opening likewise has floor at $40, below the overwritten
$F2 macro at $30. These openings make the route independent of the
ledge in $94.

| Branch command | Java checkpoint |
| --- | --- |
| 29 | Reaches $9C from $9D. Hookshot and sword remove both Iron Masks to open the north shutter. |
| 86 | Jumps through the north exit into $99 with 12 health units. |
| 90 | Enters $98 from $99 at (149,83). |
| 99 | Lands at (36,72) on the west side after three Feather jumps, with four health units. |
| 115 | Walks west through the upper opening of $98 and enters $97 at (145,46). |
| 119 | The westward Hookshot catches the chest and pulls Link to (74,45). |
| 127 | Opens the chest from (56,58), with object $A1, Small Key count one, Nightmare Key flag one and dialog $AA. |

The existing [staged chest controls](../../tools/catfish-maw/small-key-97-rom-controls.txt)
were rerun with English DX v1.0. The ROM also opened the chest from
(56,58), changed cell $23 from $A0 to $A1, awarded one Small Key and
displayed dialog $AA. An additional staged approach from the east opening
at (149,46) used Left 2, A 1 and idle 105, pulling Link to (72,45).

A separate alignment probe at (149,39) used Left 2, A 1 and idle 105.
The ROM pulled to (44,37), whereas Java retracted with Link still at
(147,39). The connected recording uses Y=46, where both engines latch
onto the chest.


After pickup, Link takes a fatal hit in $97 and selects Continue.
The return replay clears $9A, collects two hearts in $96, crosses
$A7 and $A6 into $89, and clears the three Stars in $8A. It passes
through $8B into $8C and uses the $A4 stairs to reach the east side
of the keyhole block.

| Branch command | Java checkpoint |
| --- | --- |
| 146 | Continue returns Link to $A1 with 40 health units and both earned keys. |
| 271 | Exits the ladder into $89 at (24,32) with 16 health units. |
| 302 | Reaches $8C at (25,103) with one Small Key and eight health units. |
| 309 | Reaches (135,96) below the $DE keyhole block with one Small Key. |
| 310 | Up spends the key. The count is zero, cell $48 is $0D, and Link stands at (135,78) with eight health units and the Nightmare Key. |

The [staged upper-approach controls](../../tools/catfish-maw/upper-approach-rom-controls.txt)
were rerun with both keys initialized. The ROM also spent one Small Key
and changed cell $48 from $DE to $0D. The connected Java branch ends
at the spend in $8C. The ROM chest and spend runs use separate stages.

The branch has 310 commands and 9,895 input frames after the shared
1,180 commands, for 58,034 input frames from the entrance. The branch
SHA-256 is
`a1ab8bcce37dd1809ab2ca0ede50763088fe138562112638684fd9bd3cf32e12`.

## Connected Slime Eel approach

On local develop `85dd125c`, the western branch retains the original 310
commands byte for byte. The continuation follows the staged Java approach
from the unlocked block. Up 46 and Left 31 reach (104,32), then Down 17 and
Left 1 align the Hookshot at (103,49). The pull ends at (25,48).

| Branch command | Java checkpoint |
| --- | --- |
| 318 | Enters $8B at (138,32) with eight health units. |
| 321 | Opens the Nightmare door and enters $85 at (80,128). |
| 324 | Reaches (80,113) with eight health units, Slime Eel ($5D) loaded and intro dialog $B3 open. The Nightmare Key and Hookshot are present, the Small Key count is zero, and $8B has north-door bit $04. |

The connected branch has 324 commands and 10,369 input frames. Including
the shared entrance prefix, the replay runs for 58,508 input frames.
The branch SHA-256 is
`a700f8ad000d8abb1af4f0dfe897275862213f547abc391b09bbdcd0d9d7d16f`.
The ROM-backed `CatfishMawRouteTest` passed all four tests on English
DX v1.0 (MD5 `07c211479386825042efb4ad31bb525f`).

### Fight blocker

Append the [timed Hookshot probe](../../tools/catfish-maw/slime-eel-hook-probe.txt)
to branch command 324 to reproduce the battle attempt. Its 68 commands
take 1,613 input frames and have SHA-256
`aaf4c952a18e9fb7d64aa61e95cc10fb1bf7b26d2467d7b1d14c6a52bb1ed908`.
The probe clears $B3, equips the sword on B and approaches from the southwest.
At probe command 62, Down 2 leaves Link at (43,104), within five pixels
horizontally of the southern head at (48,128), with its countdown at 59.
On command 63, A launches the chain to (43,101) while the countdown is 58.
The chain travels north to Y=26 and retracts. The southern head stays
at (48,128) at 255 HP. Capturing the head and following with a sword strike
remains the reproducible blocker for this line.

- From probe command 56, waiting 300 frames at (48,102) costs four health
  units. Right 9, Up 5 and Down 1 reach (48,108). During the next 124
  idle frames the tail drains the remaining four units. After a further
  356 idle frames, Start selects Continue and returns Link to $A1 with 40
  health units, the Hookshot, the Nightmare Key and a zero Small Key count.
- Replacing probe command 56 onward with Left 10, Up 60, Right 7 and Up 1
  reaches (45,40). Four repetitions of A 1, idle 9, B 1 and idle 25
  preserve all eight health units but run between the hookable head
  appearances. That north approach ended without an exposed-core hit.

The existing original-ROM comparison covers the staged upper approach into
$85 (control SHA-256
`d997375e124a2aadc2984376e33b620b1d81a65ba42e73468554d56cc78f4947`).
The staged Java fight test and disassembly establish the vertical Hookshot
and eight-hit core sequence. The controller probes above are Java-only.
They reached neither the heart container nor the Wind Marimba.

### Hookshot direction after putting away a charged sword

Before the equipment fix, the sword retained its charge while unequipped.
Re-equipping it in the arena restored the facing lock. Even extending
command 62 of the fight probe to Down 8 moved Link south to (43,110)
while he still faced north. Clearing the hold when the sword is put away
lets Down turn Link south. In the corrected Java replay the Hookshot
moves from (43,110) to (43,113) and (43,116). This shot still misses the
head.

A staged English DX v1.0 check isolated the facing behavior. Holding B
kept Link facing north while he walked south. Releasing B and continuing
Down changed his facing to south and cleared the sword charge. Pressing A
then launched the Hookshot with Y velocity +48 in sixteenths of a pixel
per frame. The Java equipment regression covers putting a charged sword
away and re-equipping it without an intervening spin.

### Connected fight replay and staged ROM comparison

The fixed [fight suffix](../../java/src/test/resources/catfish-maw/slime-eel-fight-route.txt)
starts after western branch command 324, with intro dialog $B3 open. Its
first 90 commands take 2,551 input frames and end at frame 61,059 from
the entrance. The SHA-256 of those first 90 commands is
`7f2f24b0b0831000d2eb6cd46a97624b51e104e6e0bbd299fdd670da96970714`.
The western branch hash above still applies. The shared route file
SHA-256 is
`db5ef371ab1196795e47865a0ff96c69f70ccb0ab21b48fa663a30ba878cd964`.
The replay preserves the key spends, prior victories, Nightmare door and
arena intro checkpoints.

The bank $05 handler uses the head positions (48,16), (112,16),
(48,128) and (112,128). In state 1, countdowns 16–47 select hookable
variants $0B and $0E. At $7395–$73D2, Link must face vertically and a
live type-$03 chain must satisfy both unsigned comparisons
`(headX-chainX+8)&255 < 16` and
`(visualHeadY-chainY+12)&255 < 24`. The third southward chain position
sampled at Y=116 is precisely outside the Y window. The chain reaches
Y=119 before disappearing, but the head timer is still 48 when the
head processes that position. The original shot from (43,110) misses
in both Java and staged English DX v1.0.

Waiting eight extra frames makes the same close shot latch. In the staged
ROM it enters state 2 at timer 40 with the head still at (48,128), then
enters state 3 with timer 95 when the chain disappears. The core stays
outside the playable Y range on that short pull. A farther option fires
south from (43,91) with the head timer at 32. In the staged ROM this
latches at timer 21, pulls the head to (48,100), and resets the retract
timer to 95. The southern core is 14 pixels below the head and must
fall in the interval [20,124). Walking down for ten frames after chain
cleanup puts the core within sword range. Two sword presses 25 frames
apart advance the ROM's hit counter twice, when the flash timer reaches
$16.

| Fight suffix commands | Connected Java checkpoint |
| --- | --- |
| 64–65 and 82–83 | Each chain pulls a real southwest head to (48,100) with 255 HP. |
| 68, 70, 72 and 86, 88, 90 | Each set of three strikes reduces head HP to 254, 253 and 252. Link retains eight health units. |

The emulator runs stage the room and inventory, wait for the naturally
spawned southwest head, and set Link's position and invincibility byte
before the local shot. They compare these fight windows; they do not
replay the entrance, synchronize the entire RNG stream, or verify award
timing.

### Reproduced tail knockback discrepancy

From suffix command 90, append `down 9, left 8, idle 336, right 8,
up 20, down 1, idle 2, A 1, idle 18`. The third shot starts at
(43,91), again with a head timer of 32. During the pull, Link overlaps
the tail segment at (36,90), while the parent is at (80,72). Before
the fix, Java set Link's knockback to (+24,+3), in sixteenths of a pixel per frame.
The pull terminates early and the head retracts from (48,121), whose
core Y=135 is outside the vulnerable span. Link ends at (48,100)
with five health units.

The original ROM gives (-24,+12) with those same three positions. The
isolated check held Link at (43,91) until the rotating segment matched
(36,90), then cleared invincibility at the contact call. The tail uses
the visible segment for its two unsigned overlap comparisons at
$05:729B–$72B1. Its recoil call at $05:72BE reads the parent slot's
position tables via $03:7ED9 and $03:7EE9. Java previously passed
the visible segment into the recoil-vector helper. The difference
reversed horizontal knockback and changed Link's recovery path. The
emulator check isolates contact geometry and recoil, so it does not
establish the outcome of the full third pull in the ROM.

The staged shot, sword, and matched-tail probe SHA-256 values are
`d175f7e9360ba2e4a456e924af976099db38137ee03b9b977b3f2ce9ddae5fac`,
`0f9f31e0a1b15d350582d7e2971db1c9a3c39dbc10d1097caa5dbaa695cb9ec2`
and `39fe88b357cb15513475565551dd763c149ae2153fcf7b5dbb3c4c63b682370a`.
The regression replays this same contact on the connected route. It checks
Link at (43,91), the rendered segment at (36,90), the parent at (80,72),
and the applied Link speed of (-24,+12) on the next movement frame.

### Connected heart container and Wind Marimba

The full fight suffix is 119 commands and 4,299 input frames, for
62,807 frames from the entrance. Its SHA-256 is
`587081cc48ad80caf850e4524e6b9da4ef08388cec1e660f3a6d00f2fc5098d6`.
After the sixth hit, the award route fires from (41,96) with the southwest
head timer at 32. The extra distance from the tail clears the contact window.
The pull returns the head to (48,105), leaving the core in range.

| Fight suffix command | Connected Java checkpoint |
| --- | --- |
| 99 | Third pull ends with the head at (48,105) and 255 HP. |
| 102 | Seventh core strike reduces the head to 254 HP. |
| 104 | Eighth core strike reduces the head to 253 HP and opens death dialog $B5. |
| 113 | Link gains a ninth heart and refills to 72 health units. Room $85 has its defeat bit set and both shutters are open. |
| 117 | Link enters instrument room $82 through the north exit. |
| 119 | Wind Marimba dialog $104 opens and the dungeon 5 instrument bit is set. |

The award route uses button inputs from the same entrance setup as the
six-hit replay. ROM comparison covers the staged contact and earlier
fight windows. The connected reward and its timing were verified in Java.

### Connected instrument exit and Southern Face Shrine entry

The Java replay continues from fight command 119 in the same session. It
dismisses the Wind Marimba and shrine hint dialogs, waits for the instrument
warp, and dives from inside the Catfish's Maw enclosure. It then swims west
through the two underwater rooms and surfaces outside the enclosure. The
overworld inputs use the ROM room layouts and object physics to follow the
shore through $D8, $C8, $C9, $B9, $A9, $99 and $9A, cross the lake from $9B
to $9D, and climb the eastern shore via $8D. Link equips his level-one
Power Bracelet in the subscreen, lifts the rocks in $8E and $9E, and cuts
bushes with his sword. The ruins route runs through $9F, $AF, $BF, $BE and
$BD, doubles back into $BD via $AD, then takes the north stair in $BC to
$AC. The $E3 doorway at $AC:$35 has the ROM warp record
`E1 16 8F 50 7C`.

| Suffix command | Input frames from award | Java milestone |
| ---: | ---: | --- |
| 8 | 2,424 | Instrument warp settles in $00:$D9 at (88,64). |
| 14 | 2,617 | Dive enters $11:$C1 at (80,20). |
| 18 | 3,030 | Link crosses west into $11:$C0. |
| 23 | 3,589 | Link surfaces outside the enclosure in $00:$D9 at (40,96). |
| 67 | 7,007 | Link reaches the eastern shore in $00:$8E. |
| 101 | 7,524 | Link clears the $8E rock passage and enters $00:$9E with the Bracelet equipped. |
| 130 | 8,463 | Link enters the ruins at $00:$AF. |
| 149 | 9,989 | Link enters $00:$BC from the east. |
| 165 | 10,551 | Link reaches the shrine door in $00:$AC at (88,63). |
| 166 | 10,621 | The normal door warp settles in Southern Face Shrine $16:$8F at (80,124), with 8 health units. |

The initial D5 entrance setup supplies the pre-D5 gear. The connected suffix
keeps the earned Hookshot and Wind Marimba and uses the existing Flippers,
Sword and Bracelet. The inventory contains no Bow at either checkpoint and
the Face Key count is zero at entry. The overworld input file ends in the
shrine's entrance room.

| Input segment | Commands played | SHA-256 of inputs played |
| --- | ---: | --- |
| `route.txt` prefix | 1,180 | `5e7b064636bfc20b24670949679c4214e060e35abfbdae0bc2d68ffd10a5b3c0` |
| `small-key-97-route.txt` | 324 | `a700f8ad000d8abb1af4f0dfe897275862213f547abc391b09bbdcd0d9d7d16f` |
| `slime-eel-fight-route.txt` | 119 | `587081cc48ad80caf850e4524e6b9da4ef08388cec1e660f3a6d00f2fc5098d6` |
| `southern-face-shrine-route.txt` | 166 | `b2482d035e0ebe5f414736af18f21b4bfafe33304de28a809ea8c460b99f4214` |

**Original-ROM comparison.** Three English DX v1.0 PyBoy runs used separate
starts. For the instrument exit, the house exit was redirected to $04:$82 at
(80,108) with the first four instrument bits set and the fifth clear. Up for
76 frames and 90 idle frames reached the award dialog at (80,58). A presses
during the dialogs brought Link to the settled $D9 spawn at (88,64) by
1,570 frames from the staged start. The reverse tunnel probe staged the
house exit separately at $00:$D9 (88,64) with Flippers, the ghost door bit
and the Wind Marimba bit set. It used Java suffix commands 9–23 verbatim.
Both runs reached $C1 at (80,20) and surfaced through $C0's (40,96) warp.
The ROM was still in $C1 at command 18 and drifted to (36,96) by command
23. These are milestone comparisons. The overworld traversal past $D9
was verified in Java.

The existing `tools/face-shrine/armos-knight.py` comparison separately
redirects the house exit to $AC at (88,80), equips a Bow and supplies
arrows before play. Its controller run enters $16:$8F and $16:$7F,
then earns the Face Key at frame 1,467. That setup is independent of the
D5 replay's inventory.

All five ROM-backed `CatfishMawRouteTest` cases passed with English DX v1.0
on develop base `765048da`.

### Bow-free Armos Knight checkpoint

On develop base `aaf4c60f`, the connected Java route equips the Pegasus Boots
on A through the subscreen in $16:$8F. It retains the level-one sword on B,
Flippers, the earned Hookshot and Wind Marimba, and two Bombs. Link enters
$16:$7F at (80,78) with eight health units and the Knight at 12 HP. The first
dash lands at suffix frame 468 with Link at (85,78), the Knight at 10 HP, and
Link still at eight health units. The 11 added input commands, serialized one
per line with a final newline, hash to
`d43129479e156cac3355bbb36e1f6adee60223b8c843d91e6bd4331700b55156`.

The Knight's health group is $15 in `data/entities/health_groups.asm`.
The selector row at $03:453C and damage table at $03:473C give zero damage
for an unboosted level-one sword, Hookshot, Bombs, and thrown objects. A
level-one spin or Pegasus dash selects sword damage type $01 for two HP.
An arrow deals one HP, and the Magic Rod deals one HP. The sword boost
selection is at $03:71A2–$71BD.

The connected Java attempts stopped after fatal counterattacks with the Knight
still at 10 HP and the Face Key count at zero. From the first hit, the first
attempt used `up 17`, `right 24`, `a+left 33`, `up 2`, `a+up 26` and
`right 48`, ending at (36,67). A wider approach used `right 64`,
`right 25`, `a+left 40` and `right 32`, ending at (69,96). Link had
already used the staged D5 Medicine by the time he reached the shrine.
These are reproduced route failures. The first hit establishes that the
equipped dash can damage the Knight in the connected run.

The separate PyBoy run used English DX v1.0 (MD5
`07c211479386825042efb4ad31bb525f`) and disassembly
`b68a5de13ac68f68adbd16a585e531a7b00707f5`. It redirected the new file's house
exit to $AC at (88,80) and staged Boots on B, level-one sword on A, eight
health units out of nine hearts, two Bombs, zero arrows and no Medicine.
Every transition, attack and pickup after the house exit setup used buttons.
It entered $8F at frame 4,640 and $7F at 4,760. At frames 5,002, 5,095,
5,191, 5,227, 5,281 and 5,385, the $03:71C0 hook recorded attack type $01
and pre-hit HP 12, 10, 8, 6, 4 and 2. The run earned the Face Key at frame
5,916 with dialog $0A4, room status $9C and eight health units. This compares
damage and reward milestones from a staged shrine approach.

Run `python tools/face-shrine/armos-knight-dash.py ROM` with PyBoy. Script
SHA-256 is `a4bbbd8ee1a93c24956a906ac81e92fe7dff9276460aca21aa43467ee2085934`.
The companion input file SHA-256 is
`a17f1d984cfe3914c382b9d1c97031d05dc275d5043f83426dc9d96b396686da`.

### Connected Face Key pickup

The route on base `2032111f` preserves the first Boots hit at suffix frame
468. Java maps the staged ROM's Boots button B to A. From the first hit,
`a+left 20`, `- 1`, `a+down 12`, `a+right 28`, and `a+up 28` land the
second hit. The Knight has 8 HP and Link still has eight health units.
Continuing with `a+left 20`, `- 1`, `a 12`, and `a+up 68` leads to a
fatal counterattack. An alternate spin-charge attempt also ran out of
health at 8 Knight HP.

The fixed route uses the default Continue selection after 360 idle frames.
After 110 more idle frames Link is at the shrine entrance with 40 health
units. The arena reloads the Knight at 12 HP. The replay repeats both
Boots hits, then releases four timed spins while repositioning around the
Knight's hops. The finish script also waits for the death sequence and
walks Link to the dropped key.

| Frame from the second Boots hit after Continue | Checkpoint |
| ---: | --- |
| 80 | Knight at 6 HP |
| 376 | Knight at 4 HP |
| 572 | Knight at 2 HP |
| 788 | Knight at 0 HP |
| 1,285 | Face Key count 1 and dialog $0A4 in $16:$7F at (116,26) |

Link has four health units at pickup and retains the Hookshot and Wind
Marimba without acquiring the Bow. The 120-command finish script is
`java/src/test/resources/catfish-maw/armos-knight-finish.txt`, SHA-256
`887b1bcce0303e61c5ff848fc0b2948078443a7eb3c94b16d5d60483e801cffe`.
The setup, first attempt and Continue inputs are in `CatfishMawRouteTest`.

PyBoy 2.8.1 reproduced the six staged ROM hits and pickup at frame 5,916.
With PyBoy 2.9.0 the first hit happened at 5,003 and the same inputs stopped
at 8 Knight HP. In the staged ROM approach Link dashes from above the
Knight and knocks it down-screen. In Java's connected approach Link lands
the first hit from below and knocks it up-screen. The direction agrees
with the sword recoil routine at $03:6FCC. The two routes compare damage
and pickup milestones, with different approaches and recovery inputs.

All five ROM-backed `CatfishMawRouteTest` cases passed on the fixed replay
with English DX v1.0.

### Connected return through the ruins

`face-key-ruins-exit.txt` starts on the Face Key award frame in
`$16:$7F` at (116,26) with four health units. It closes dialog $0A4,
walks south through $8F, and exits to overworld $AC. The recorded attempts
use five ordinary Continues after deaths in the ruins. The last attempt
takes $BC east to $BD, goes north into $AD to get around the statue wall,
returns to $BD, and crosses $BE to $BF. It keeps the Face Key, Flippers,
Hookshot and Wind Marimba. Boots stay on A and the sword stays on B.

| Suffix frame | Command | Checkpoint |
| ---: | ---: | --- |
| 601 | 9 | $AC at (88,64), four health units |
| 1951 | 33 | First Continue returns to $AC with 40 health units and the Face Key |
| 12540 | 192 | $BF at (10,112), four health units |
| 12643 | 195 | $BF at (18,73), still four health units after holding Up for 25 frames |

At the endpoint, the north approach from the west lane stalls. In the
follow-on probe, Right 34 reaches (28,73) and Up 113 leaves Link at
(26,69) with zero health. Earlier attempts also tried the upper $BC
corridor directly, and tried the upper and lower crossing lanes in $BE.
The final $BE crossing wakes the first statue, backs off, and then
crosses its lane while it is moving.

The $BF ROM room and entity streams place three Armos, a Zol and a hiding
Zol in the ruins. The Armos handler in
`code/entities/06_armos_statue.asm` wakes on contact, waits $30 ticks, and
then enables contact damage. A local PyBoy probe on English DX v1.0
redirected the house exit to $BF at (10,112) with four health units,
Sword on B and Boots on A. The Java endpoint inputs Right 14, B+Up 64,
Up 25, Right 34 and Up 113 also ended at zero health in $BF on ROM, at
(39,90). On that run the Armos at (56,96) woke during Right 34.
The Java and ROM inputs started with different room histories. The local
comparison establishes a fatal approach in both runs and leaves room
behavior differences unresolved. No production mechanics changed.

The connected continuation and staged original-ROM entrance comparison follow below.

- Return suffix SHA-256 `5136f0fe134a3723b91f7c6a2ebf3568e3833e1e98652a093da34cbe6bef6025`
- Unchanged Southern Face Shrine input SHA-256 `b2482d035e0ebe5f414736af18f21b4bfafe33304de28a809ea8c460b99f4214`
- Unchanged Knight finish input SHA-256 `887b1bcce0303e61c5ff848fc0b2948078443a7eb3c94b16d5d60483e801cffe`
- English DX v1.0 ROM SHA-256 `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`

### Eastern shore return and staged D6 approach

The Java continuation starts at the live $BF endpoint above. It takes the
western open column of the $BF–$AF seam at X=21, cuts through the bushes,
then uses the north opening of $AF at X=56. `OverworldBF` and `OverworldAF`
in the ROM room streams show those openings. The replay uses the Boots to
cross $9F west into $9E. The health recovered through normal Continue
inputs in the preceding ruins segment carries forward through the same
session.

| Continuation frame | Checkpoint |
| ---: | --- |
| 171 | $AF at (21,106) |
| 411 | $9F at (56,122) |
| 523 | $9E at (149,110) after the westward dash |
| 789 | $9E at (120,90), with four health units, the earned Face Key, Hookshot, Flippers and Wind Marimba |

The first probe held B+Left from $9F at (56,97) and died before crossing.
The dash from Y=110 crossed safely. At $9E the first attempt to walk
north from the east corner ended at zero health. The retained input
re-crosses the seam and uses an upward dash to reach Y=90. From the last
live checkpoint, an additional Up 25 ended at (126,96) with zero health.
Another Continue recovered 40 health at $AC on the first probe. Repeating
the ruins controls from that restart died in $BE. The connected endpoint
is the last live $9E checkpoint. A separately staged ROM probe at $9E
(149,110) with Boots and full health used Right 4, A+Up 80, Left 28 and
Up 25. It reached Y=90 and finished at (146,90) with 68 health of 72,
showing different contact and movement with the staged room history.

The original-ROM entrance verifier starts independently in the water
south of $9D's Armos island with the Face Key, Flippers and Hookshot.
`Overworld9D` supplies the $C6 stairs at cell $22 and the warp to
$1F:$F1. Swimming up the island stair and waking the Armos at (40,48)
opens access to that warp. The replay continues west into $F0, hooks
across the gap at Y=80, and exits through the ladder to $9C at (88,16).
The two $8C approaches branch from $9C. X=120 reaches the keyhole from
the south and sets $8C status bit $10. Link returns to $9C, lines up at
X=56 and re-enters $8C on the doorway side. The raised entrance then
warps him to $05:$D4 at (80,93) by the final checkpoint, with 48 health
and the key retained. It uses controller input after the house exit
staging. The Java entrance test independently checks the opening flag
and D6 warp from staged positions.

The connected route case and both `FaceShrineEntranceTest` cases passed.
The staged verifier passed on English DX v1.0 with PyBoy 2.8.1. Run it with
`/tmp/ladx-dungeon-py312/bin/python tools/catfish-maw/face-shrine-approach.py --rom /path/to/azle.gbc`.

- Connected Java continuation SHA-256 `ecc444a224ca82637045e6748085a7b51e64b3754952aacb4c3eb052decae668`
- Staged ROM inputs SHA-256 `1b748253f2ea24d1d900948a02b339becdd1ce1746d6fe1161008ade8f93f7e8`

### Connected Face Key delivery to D6

The connected replay follows the recorded eastern-shore input through
command 12 ($9E at (149,110), four health units). It branches there to
collect hearts and pull the rocks in the X=120 lane with the Power
Bracelet. It crosses north into $8E, works west below the Bombers, and
collects a fairy before crossing into $8D. The southern water lane in
$8D leads into $9D. The room streams `Overworld9E`, `Overworld8E`,
`Overworld8D`, and `Overworld9D` show the rock lanes, cliff and water
boundaries. An eastward detour through $9F ended at zero health while its
Bomber was dropping bombs. The original eastern-shore input remains available
with the earlier endpoint recorded above.

The disassembly entity streams identify two Tektites ($0D) in $9E,
two Bombers ($BA) in $8E, and a Bomber and Armos ($0F) in $9D. A ROM
probe staged at the $9E branch point saw both Tektites and stalled at
(149,90) after Up 1 and B+Up 60. Room $9D also contains an owl event
($41). The replay wakes
the Armos, reaches the stairs from above, and enters $F1. Early attempts
through the passage use two ordinary Continues. The final attempt passes the
fish ($CC) in $F1 and equips the Hookshot while on the $F0 ladder.
It follows the original-ROM inputs across the gap and out to $9C,
raises the entrance from X=120 in $8C, then returns via $9C and
approaches the doorway at X=56. It stops at the D6 entry with the
Face Key, Flippers, Hookshot, Sword, Boots, Power Bracelet, Wind
Marimba and the earlier dungeon victory flags.

| Suffix frame | Command | Connected Java checkpoint |
| ---: | ---: | --- |
| 236 | 16 | $9E at (92,90), 12 health after two hearts |
| 1103 | 58 | $8E at (120,112), 12 health |
| 1647 | 85 | $8D at (90,95), 52 health after the fairy |
| 1938 | 90 | $9D water at (122,80), 52 health and the Face Key |
| 3095 | 123 | $1F:$F1 at (136,96), four health |
| 5069 | 155 | $1F:$F1 at (136,96), 40 health after the final Continue |
| 5717 | 170 | Hookshot lands in $1F:$F0 at (40,79) |
| 5918 | 174 | Ladder exit to $9C at (88,16) |
| 6591 | 180 | $8C keyhole at (120,58), status bit $10 set |
| 7106 | 186 | D6 entry $05:$D4 at (80,124), 40 health |

The bounded PyBoy 2.8.1 shoreline comparison uses the same house-exit
staging as the original verifier, redirected to $8E at (27,95), with 72
health, Flippers and the Face Key. It confirms both Bombers, crosses the
west seam to $8D at (89,95), then uses the same five directional holds as
Java to reach the water in $9D at (122,73), with 72 health. Java and ROM
enter from different room histories. This comparison verifies the water
entry and actor placement. The separate water-to-D6 stage still ends at
(80,93) with 48 health after its longer final Up input.

- Connected 186-command suffix SHA-256 `90f9ba1072248007276dd0d7a688be9273baeb9d713cc0fcc5b6f0b55fec5195`
- Eight shoreline comparison inputs, serialized as one `button frames` pair per line with LF including the final LF, SHA-256 `1566904830a1350afde58e0747671764c942c2201e4c268583de58a5f58d79f8`

### Connected D6 Powerful Bracelet

The same Java session continues from $05:$D4 at (80,124) with 40 health,
two bombs, eight rupees, Hookshot on A and Sword on B. All subsequent
movement, equipment swaps, pickups and the Continue use recorded controller
inputs. Link equips Bombs and Roc's Feather and places one bomb at (72,70)
to clear all three $D3 Wizrobes. An earlier placement at (80,64) left one
Wizrobe alive. Skipping the staged replay's first A press in $CF saves a
bomb while still allowing Link to collect the 50-rupee chest.

Link lifts the pot over the bomb in $C1, returns to $C8 and crosses the
west switch blocks before the bomb at (64,65) detonates. In $C1 he lifts
the pot covering the floor switch, collects its heart and steps on the
switch to open the west shutter. The route through $C0, $B8, $B9 and $B2
reaches the floating refill in $B3. Jumping with Roc's Feather collects
ten bombs. Revisiting the $C1 bomb pot in a separate trial left the
pickup slot empty. The return through $B8 in the recorded route ends in
a death from Zol contact. The ordinary Continue restores 40 health and
retains the refill. Link re-enters from $8C and clears $D3 again.

The stocked run takes the east exit from $C8 after the delayed blast,
bombs the $C1 wall and uses the sword on $C2's four Zols to reveal its
stairs. It crosses $D9 and $D8, uses a centered bomb on the two $D2
Wizrobes and finishes the Mini-Moldorm with the sword. The $CE chest
changes from $A0 to $A1 at cell $11, sets the room's chest flag and raises
the bracelet from level 1 to 2 with six bombs before and after the award.

| Suffix frame | Command | Connected Java checkpoint |
| ---: | ---: | --- |
| 1075 | 41 | $D3 at (127,66), three Wizrobes cleared with one bomb |
| 1711 | 54 | $CF at (122,74), 58 rupees |
| 3529 | 111 | $C1 at (90,58), two bombs after the pot pickup |
| 8247 | 211 | $B3 at (136,58), 11 bombs after the floating refill |
| 10611 | 259 | $B8 at (105,67), zero health and 11 bombs |
| 10723 | 262 | Continued to $D4 at (80,124), 40 health and 11 bombs |
| 15583 | 395 | Basement $D9 entry at (136,16) |
| 16784 | 412 | $D2 at (56,78), 28 health and eight bombs |
| 18172 | 452 | $CE at (74,74), unopened chest, eight health and six bombs |
| 18547 | 458 | $CE at (24,42), opened chest and level 2 bracelet |

The disassembly's `IndoorsAC1Entities` assigns the heart and bomb to the
two pots. `IndoorsAB3Entities` places `ENTITY_FLOATING_ITEM` at (136,64),
and `FloatingItemEntityHandler` in bank $06 selects the ten-bomb variant
from that position and requires a jump for collection. `DungeonEventsTable`
has $23 (floor switch opens shutters) for $C1, $A1 (kill all reveals stairs)
for $C2, and $21 (kill all opens shutters) for $D2.

The English DX v1.0 replay in PyBoy 2.8.1 uses the existing D6 entrance
staging and its own controls. It reaches the unopened $CE chest at
(74,74) on frame 5930 and earns the bracelet at (24,42) on frame 6306,
with 56 health. This verifies the staged dungeon route and award in the
ROM. The connected Java run starts with different inventory and health.
The refill detour, Continue and exact combat timing have only been
replayed in the connected Java session.

- Connected D6 controls in `face-shrine-bracelet.txt`, SHA-256 `af5753725480498d6d0204d0fa3cead3a0d9e72336e48000007f50fdd04095fb`
- The 458 command lines alone, with LF and a trailing LF, SHA-256 `175dfa9829f49fff9bd3f93f94f176b4cd666a7a4ee66d729826477a3e64bb51`
- Staged Java `entrance-java.tsv`, SHA-256 `33d371914b167262b79bd32e42f5b679181b791d37dce0e611c04b9c12d03f3a`
- Staged ROM `entrance-rom.tsv`, SHA-256 `ac97a52125114d4267fbe8a882e751f555719adad9b5d5bdd194e9463128d011`

## Joined Face Shrine route from the Powerful Bracelet to B9

The Java session continues from CE at (24,42) with eight health units
and six bombs. The east pot's fairy restores 48 health units. Link
lifts both CE statues, opens the C8 and C9 shutters with thrown
statues, and crosses CF with the Pegasus Boots and Roc's Feather.
The D5 crossing follows the lower edge of the conveyor lane to
avoid the spike traps.

In D1, the inventory path passes below the Ocarina slot to avoid
opening its song menu. A bomb at (90,75) catches three Wizrobes.
Link clears the last from the west and crosses CD and C6 to the BE
Small Key chest. A normal Continue after the BE enemy hits restores
40 health units at the entrance and retains the key. Link returns
through D5 and D6, spends that key at the D0 north gate, and bombs
the CC wall to enter C5.

The earlier CD pot detour recovered one bomb. Its bomb and the
Bracelet survived Continue, but the D1 Wizrobes returned when
Link took the east route again. A separate direct crossing reached
C6 with four health units and died at the BE entrance. Adjusting the
D5 conveyor crossing preserved enough health to reach the chest.

The English DX v1.0 results remain separately staged. The PyBoy
entrance recording passed Smasher and reached C3. The BA probe
confirmed both horse-piece outcomes. The key probe confirmed the
local B4 key, Nightmare Key and Facade entrance checkpoints.

| Frames after the Bracelet checkpoint | Room | Checkpoint |
| ---: | --- | --- |
| 1303 | CE | Fairy heals Link to 56 health units, with six bombs |
| 2519 | C9 | Crossed the opened C8 shutter |
| 3624 | CF | Dash-jumped to (136,93) |
| 6554 | D6 | Flying-tile wave cleared |
| 7398 | D1 | Entered with 52 health units and six bombs |
| 8843 | D1 | All four Wizrobes cleared with two bombs left |
| 12065 | BE | Small Key awarded |
| 13194 | D4 | Continued with 40 health units, the key and two bombs |
| 16307 | CC | Entered after spending the BE key |
| 16787 | CC | Collected the heart under the east pot |
| 17982 | C5 | Fourth ball hit takes Smasher to zero HP |
| 18472 | C5 | Smasher's fairy heals Link to 60 health units |
| 18875 | BD | Floating refill increases the bomb count from one to eleven |
| 20000 | DB | Entered the basement from BD after lifting the statue |
| 20302 | DA | Crossed DB after braking the second jump above the narrow platform |
| 20690 | C3 | Arrived from DA with 56 health units and eleven bombs |
| 22172 | C3 | Held the shield through the flying-tile wave |
| 22426 | C3 | Collected the tile-wave key |
| 22867 | C3 | Spent the key on the northeast block |
| 23399 | BA | Crossed BB's statue-operated west shutter |
| 28165 | BA | Both horse-piece shutters open after retries |
| 28400 | B9 | Crossed BA's west shutter with 20 health units and eleven bombs |

The successful Smasher sequence uses the east side of C5 and lands
four ball hits with 12 health units throughout. Two earlier attempts
ended after one or two hits. The DB retry brakes Link's leftward
momentum to land at (54,48), then jumps to the west exit. The staged
timing and a longer jump dropped Link below the ledge.

The C3-side approach to B4 stopped below BB's upper corridor.
That branch tried walking and jumping northwest.
Both stopped at (68,42) below the ledge, with four health units
remaining after the second attempt. A second probe re-entered BA
from B9 and found both shutters reset. The recorded milestone ends
at the successful westward crossing, with zero Small Keys. The route
below forks earlier at C8 and reaches B4 from the upper corridor.

The 640 controller inputs in `face-shrine-east.txt` have SHA-256
`12258a97f3361a2a129743f847f5f0cba9d0aa0b1f6e86276c3b736cb078761c`
when serialized as `buttons frames` with LF, including the final LF.

## Fresh-file approach to the first Master Stalfos

The [fresh controller suffix](../../tools/key-cavern/fresh-catfish-maw-stalfos-java.tsv)
continues the [ghost escort capture](ghost-escort.md#fresh-ballad-route-on-develop-820607a0)
from develop `26d8ba4c`. At the handoff, Link has seven heart containers,
28 health, and the Bombs item with zero ammunition. The route uses the
earned Sword, Roc’s Feather, and Ocarina through the inventory menu.
It starts with two approaches to the western shutter in `$9F`, using
the normal Game Over menu to continue after the first attempt.

Link clears the four Keese and Iron Mask to open the western shutter,
takes the stairs from `$9E`, and crosses the rising weights in
`$A9 → $A8`. In `$81` he clears the crystal destinations with the
sword, pushes both blocks inward, and collects the Small Key. Mambo
returns him to `$A1` with the key. He spends it at the north door in
`$9F`, crosses `$9D`, and dies at the north shutter approach in
`$9A`. A second Continue restores 40 health and preserves the unlocked
door. On the return, Link collects an enemy heart in `$9D`, clears the
three Stalfos in `$9A`, and enters the first arena with 24 health.

| Zero-based Java frame | Observation |
| ---: | --- |
| 531,688 | Entrance handoff at (80,124), dungeon title open, 28 health and zero bombs. |
| 534,844 | Continue returns Link to `$A1` with 40 health. |
| 537,906 | West shutter cleared and `$9E` reached with 20 health. |
| 538,880 | Exit the weight passage into `$81` at (136,90). |
| 544,173 | Second inward block push spawns Small Key actor `$30` at (40,60). |
| 544,803 | Collect the Small Key at (41,62), with 16 health. |
| 545,454 | Mambo returns Link to `$A1` with the earned key. |
| 546,400 | Through the north door into `$9D`, with the key spent. |
| 547,828 | Second Continue returns Link to `$A1` with 40 health. |
| 549,202 | Enemy heart brings Link to 32 health in `$9D`. |
| 550,149 | The `$9A` north shutter is open. |
| 550,276 / 550,654 | Settled in `$95` at (81,115), then move north to (81,84). Master Stalfos is loaded at 255 HP. |

Two further attempts in `$95` used jumping slashes and charged sword
attacks. Both lost the remaining health before the first collapse.
The enemies fought on the approach yielded health and rupees, and
the bomb count stayed zero. The immediate blocker for the documented
fight strategy is acquiring bomb ammunition and carrying it to the
arena. The fresh replay ends at the live first encounter checkpoint.
It has no Master Stalfos victory or Hookshot pickup. Gameplay code
is unchanged.

### Original ROM cross-check

The [first-encounter PyBoy probe](../../tools/catfish-maw/first-stalfos.py)
redirects Marin’s house exit once to `$04:$95` at (80,125), with the
first four instrument flags, post-D4 equipment, Sword on A, Bombs on B,
30 bombs, and eight heart containers. The staging settles at (80,115).
After that, controller input produces the following checkpoints in the
original English DX v1.0 ROM.

| Frames after staging | Link position | Link health | Master Stalfos HP |
| ---: | --- | ---: | ---: |
| 0 | (80,115) | 64 | 255 |
| 379 | (103,78) | 56 | 254 |
| 670 | (103,84) | 56 | 190 |

The staged check covers the first sword collapse and bomb hit. The
fresh Java route and the staged ROM route have different equipment,
health, and control timing.

### Reproduction

Set `entrance_route` to the full Catfish’s Maw entrance input from the
ghost escort capture, `ROM` to the local English DX v1.0 ROM, and
`out` to a local output directory.

```sh
cat "$entrance_route" tools/key-cavern/fresh-catfish-maw-stalfos-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stock")
/tmp/ladx-dungeon-py312/bin/python tools/catfish-maw/first-stalfos.py "$ROM"
```

The full input preserves the prior entrance recording byte for byte.
Stock `OpeningRouteCapture` completed 6,426 checkpoints across 550,655
frames. Its first 531,689 trace rows match the entrance capture byte for
byte. The full trace also matches the controller replay that supplied
the inventory and boss health diagnostics.

| Recording | SHA-256 |
| --- | --- |
| Prior full entrance input | `c82509fcfe79dc823fb5f09841f54e8bf8327c0447f408c359d8bccc55b480c3` |
| Prior stock Java trace prefix | `6f7ce8048403c7b57d006c7a833e696d536927b03b2e8178b48e1200ccd12a14` |
| D5 Java input suffix | `9c0bbb14ee5b799d886d776f98e7465480058a24ba2088500cec5130eafd94cf` |
| Full Java input | `bb394fb44f65e2f8ad56ef54d225ab76554570e88b8730424ba4b860d5f89caf` |
| Full stock Java trace | `779eda18d0e3db2ffe858b4872f774b31bfe433be49a2d36b417b7815cba7cb6` |
| Original English DX v1.0 ROM | `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60` |
| Staged PyBoy script at `b6f4ba99` | `b66af88d978951a0ace5222005594ef1eee1114de5485f7b943d2529af29ef1f` |
| Staged PyBoy checkpoint output | `d504c4b3b1aea1a92f49b4d608a20e0e5e011223e2d1cd1da4c4d371b0a1669a` |

## Joined Face Shrine Nightmare Key via the upper B4 corridor

`face-shrine-key.txt` forks from the shared C8 arrival at frame 1923
after the Powerful Bracelet award. Link carries the inventory earned by
the joined D5 replay. He uses a delayed bomb on the C8 crystal, passes
west through C1 and C0, and takes B8 and B2 to B3. A sword strike
changes the B3 crystal and a Feather jump collects its bomb refill.
Link enters upper B9, BA and BB at corridor height, then clears B4's
two Wizrobes and collects their drop at (40,60).

The replay spends the B4 key at the D0 north gate after Continue.
Link defeats Smasher, spends the C3 flying-tile drop on the northeast
block, and opens both BA shutters. Facing the C3 tile wave with the
shield preserves 32 more health units than holding it while facing
away. The lower B9 entrance leads through DC, DD and BF to the C7
Dodongos. After clearing them and crossing C6, Link enters BE's east
water lane and approaches its Small Key chest from the north via the
east pocket of B6.

Walking, jumping and Hookshot probes from that water lane stopped at
the ledges. A separate joined attempt via D1 and CD reached the same
water approach while carrying B4's key and could not reach the C6
lock platform from there. The recorded route retains BE's earned key
through Continue, uses Smasher's warp to return from D4 to C5, and
reopens the BA shutters. A thrown bomb from BF's east ledge clears
all three Pols Voices on the return. Both C7 Dodongos reappear after
Continue and are cleared again. Link Hookshots from the east side of
C6, spends the BE key on block `$11`, and reaches B6 through BE's west
lane. A thrown pot opens the Nightmare Key chest.

| Frames after the Bracelet checkpoint | Room | Checkpoint |
|---:|---|---|
| 3463 | C8 | Delayed blast has fired with Link beyond the crystal blocks |
| 4167 | C0 | Crossed the C1 west shutter |
| 6834 | B3 | Bomb refill increases the count from three to thirteen |
| 7407 | BB | Upper corridor at (18,24) |
| 8391 | B4 | Two Wizrobes cleared and Small Key at (40,60) |
| 8462 | B4 | Small Key collected |
| 12806 | D4 | Continue retains the B4 key |
| 16095 | CC | B4 key spent on the D0 north gate |
| 22072 | C5 | Fourth ball hit defeats Smasher |
| 38129 | B9 | Crossed BA's west shutter at mid-room height |
| 43954 | C7 | First Dodongo pair cleared |
| 47686 | BE | Chest awards one Small Key |
| 54662 | C5 | Entrance warp returns Link after Continue with the BE key |
| 62569 | B9 | Second lower entrance from BA |
| 64921 | BF | One thrown bomb clears the three Pols Voices |
| 66944 | C7 | Second Dodongo pair cleared |
| 68005 | C6 | At (36,32) with one key and block `$11` closed (`$DE`) |
| 68037 | C6 | BE key spent and block `$11` open (`$0D`) |
| 69212 | B6 | Chest `$23` open (`$A1`), Nightmare Key flag set, 44 health units |

`MapLayout5` and the indoor room streams show the B4 approach above
BB, the B9 stairs to DC, and the C6 passages to C7 and BE.
`DungeonEventsTable` gives B4 the `$81` kill-all key drop and BF and C7
the `$21` kill-all shutter event. The English DX v1.0 PyBoy
[verifier](../../tools/face-shrine/nightmare-key.py) passed the staged
B4 drop and pickup, the B9 stairs, the C6 Hookshot and block spend,
and the B6 pot-triggered award. The joined route and its key
accounting were replayed in Java.

The 1462 branch commands have SHA-256
`dabb41e19adfa3a9f7b958a83cbee3979abd40d316b504121b357fc3d51914bd`
when serialized as `buttons frames` with LF, including the final LF.

## Fresh-file bomb purchase and first two Master Stalfos victories

The [stocked controller suffix](../../tools/key-cavern/fresh-catfish-maw-stocked-java.tsv)
branches from the previous fresh replay in `$9D` at (84,57), with 32 health
and the Bombs item at zero ammo. The earlier fresh suffix remains available
through its original `$95` endpoint.

In the ROM, the fixed enemy drop table at `03:559D` includes bombs, and
the random fallback at `03:55C7` includes bombs in two of its eight
slots. The ordinary drop gate at `03:5648–566F` applies first. The
connected opening fights had yielded hearts and rupees, so this branch
used a deterministic shop purchase. The nearest fixed refill found was a
variant-2 floating item in `IndoorsA9BEntities` at (72,96), worth ten bombs
under `06:7BD0`. Three Java approaches from `$9D` reached `$9C` and
died before clearing the two Iron Masks that gate its west shutter
(event `$21`). The route then left D5 and played Mambo to the pond in
overworld `$45`. The fixed bomb actor at the tree in Mabe `$91` stayed
uncollected after two dash approaches. The shop has a ten-bomb pack for
ten rupees after the second instrument, in the right shelf slot
(`04:77B5`, `04:77DC`).

The connected file had stolen the shovel. On the first return to the shop
the owner opened `$38` and carried out the penalty. A normal Continue
returned Link to the stocked shop. Link accepted offer `$33` for ten
bombs, went east through Ukuku Prairie, and swam through the previously
recorded tunnel into Catfish’s Maw. The first fight used a sword collapse
before each of three bomb hits. The second fight used two collapses and
two bombs in the successful attempt after a lower-health run died after
its first bomb hit.

| Zero-based Java frame | Connected checkpoint |
| ---: | --- |
| 549,202 | Shared prefix ends in `$9D` with 32 health and zero bombs. |
| 573,787 / 575,311 | The theft penalty starts in the shop. Continue returns with 40 health. |
| 577,415 | Paid purchase completes with ten bombs. |
| 592,738 | Reentered `$A1` with ten bombs and the previously unlocked door. |
| 603,687 | Returned to the first arena with 24 health and ten bombs. |
| 604,533 / 604,866 / 605,353 | Bombs reduced the boss's HP to 190, 125 and 60. The third hit opened defeat dialog `$113`. |
| 605,533 / 606,488 | Master Stalfos fled, setting bit `$20` in `$95`. The decoy chest in `$96` opened note dialog `$111`. |
| 612,725 | Switch in `$91` opened the east shutter. |
| 618,842 | Two lifts supplied two extra bombs in `$96`. A third pot supplied a heart. |
| 626,659 | Master Stalfos fled from `$92`, setting its defeat bit. Link had 12 health and six bombs. |
| 647,287 | Reached `$87` with 32 health and six bombs after resetting the `$91` block via `$92` and jumping through `$8E`. |
| 648,480 | Two Zols cleared by sword and the northeast pot heart collected in `$87`. |
| 652,629 | Alive in `$87` at (132,112), with 12 health, six bombs and the last Zol active near (46,62). |

The initial route north from the second victory reached `$8E` with four
health and died at the north approach. A west-side alternative in `$91`
died at the block approach. Entering and returning from `$92` reset that
block and gave a repeatable route through `$8E → $88 → $87`. In `$87`,
the first approach to the northeast pot died. The sword-first retry
cleared two Zols and collected the pot heart. The last Zol activated on
the far side of the central blocks. The north shutter stayed closed.
A bomb placement facing the block at (68,48) was rejected without
spending ammo. Lifting the southeast pot allowed the approach to
(132,112), where the southern blocks still stopped westward movement.
The stocked suffix ends at that live checkpoint. The fresh-file
continuation below starts from the same state.

### Original ROM comparison and replay

The [refill probe](../../tools/catfish-maw/bomb-refill.py) stages English
DX v1.0 directly in `$04:$9B` at (72,92), with Sword on A, Feather on B,
Bombs owned and zero ammo. It checks actor `$86` variant 2 at (72,96).
Holding B for 24 frames removes the actor and changes the ROM bomb
counter from `$00` to `$10` in BCD. The first-arena ROM probe also
reproduced HP 255, 254 and 190 with its existing controls. The staged
shop check reproduced the theft penalty and Continue, then used the
right shelf to buy ten bombs with the Bombs item already owned and zero
ammo. Its wallet went from 17 to seven rupees. The [shop evidence](mabe-shop-theft.md)
describes the original comparison. The stocked
overworld detour, both complete fights and the `$87` attempts were
controller replays in Java.

Use the same `entrance_route`, `ROM` and `out` variables as above.

```sh
cat "$entrance_route" tools/key-cavern/fresh-catfish-maw-stocked-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stocked")
python tools/catfish-maw/bomb-refill.py "$ROM"
python tools/catfish-maw/first-stalfos.py "$ROM"
python tools/shop/theft.py "$ROM"
```

Stock `OpeningRouteCapture` completed 7,527 checkpoints across 652,630
frames, matching the controller probe frame for frame. The stocked route
preserves the full entrance input byte for byte. The first 549,203 Java
trace rows also match the previous fresh `$95` capture
through the `$9D` branch point. The matching 531,689-frame entrance
prefix has SHA-256
`6f7ce8048403c7b57d006c7a833e696d536927b03b2e8178b48e1200ccd12a14`.

| Recording | SHA-256 |
| --- | --- |
| Stocked Java input suffix | `f916bff5733b0b1da4ad7889d876f6c76cd09aa06dbc217003a9976b453b9b1f` |
| Full stocked Java input | `64b9c38569f9f00a5b22013cbe44bd242e9adb8222bbcc4d946930b577ef80a3` |
| Shared Java trace through the branch | `9f8b0bf5339380ded4d260a6317f43b32a16e68bc1c1c020ffc87ab493bccc3b` |
| Full Java trace | `f697005838bf3e188de1537c789e3dce238251a20f252f185254ed494e89dc7b` |

## Joined run from the B6 award through the Nightmare door

`face-shrine-nightmare-door.txt` starts immediately after the B6 award in
the `10226f6d` joined run. The award leaves Link with 44 health units,
five bombs, the Bracelet on A and the Hookshot on B. This continuation
uses the existing controller harness in the same session. The earlier
recordings remain intact.

The return through BE and C6 follows the west-lane and water-lane inputs
in `nightmare-return-java.tsv` and `nightmare-ammo-java.tsv`. The joined
inventory puts different items under the cursor, and the CD inputs
reached the bomb pot without the Feather equipped. Link collected the
bomb but reached D1 with four health units. Contact and a projectile
ended that attempt before the west shutter clear. Controller Continue
retained the B6 key and all six bombs. The recorded recovery takes the
Smasher warp from D4 through C5 to BD, jumps for the ten-bomb refill, and
runs the basement through DB and DA to C3.

The CA return clears the hiding Zols and crosses east into CB. The
`facade-arena-java.tsv` bomb approach worked with the joined inventory
after equipping bombs on A and retaining the Feather on B. The first
pit traversal from (27,107) sent Link back to CA. In the recorded traversal,
one frame of Up aligns Link at (27,106) before the west jump sequence.
Another ten frames of Left at the north wall align Link at x=80 for the
C4 exit.

| Frames after the Bracelet checkpoint | Room | Checkpoint |
|---:|---|---|
| 69212 | B6 | Chest awards the Nightmare Key, five bombs and 44 health units on hand |
| 73454 | CD | Pot pickup increases bombs from five to six |
| 73761 | D1 | Four health units and four active Wizrobes |
| 74716 | D4 | Continue retains the Nightmare Key and six bombs |
| 75403 | BD | Floating refill increases bombs from six to sixteen |
| 76562 | C3 | Basement return at (24,32) |
| 78855 | CB | Entered from CA at (10,99), with 20 health units |
| 79264 | CB | Bomb placed at (70,61) |
| 79460 | CB | Wizrobe cleared, with 15 bombs remaining |
| 80201 | C4 | Arrived at (80,112) with the earned key and door tiles `$A4/$A5` |
| 80381 | C4 | North door tiles `$43/$44` after approaching with the B6 key |
| 80411 | BC | Crossed the doorway at (80,128) with Facade loaded, 20 health units and 15 bombs |

The 298 continuation commands have SHA-256
`58ae58f5d8d327e087fc9efb132e00503cdcab3004910277515fa5c954ecc840`
in the same `buttons frames` serialization. The joined Java regression
checks the award, key retention through Continue, refill, Wizrobe clear,
both C4 door states and BC entry. It stops at the doorway transition.

The joined Catfish’s Maw regression and all three `FaceShrineRouteTest`
tests passed with the local English DX v1.0 ROM.

## Fresh-file continuation to the Hookshot

Append the [Hookshot input suffix](../../tools/key-cavern/fresh-catfish-maw-hookshot-java.tsv)
to the full stocked Java recording. The continuation starts in `$04:$87`
at (132,112) with 12 health units, six bombs and the two earned victory
flags. The full run starts at new game. All subsequent state changes come
from controller input, including the equipment changes and Continue after
the third fight.

Link goes around the central blocks from the northeast, equips Sword on A
and Bombs on B, and slashes down from (68,48). The last Zol dies without
spending a bomb, opening the north shutter. After the third fight, Link
dies in `$88` and Continues at `$A1` with 40 health units and four bombs.
In `$9F`, one Keese flew to (164,145), beyond the wake range of the
reachable floor. Exiting east and returning reset that Keese while
preserving the other three kills. Link hits the Iron Mask from behind and
collects its heart, leaves through the west shutter, and takes the stairs
in `$9E`. The Feather bridges the gaps in the weight passage and the
crystal room on the way to `$80`.

| Input frames completed | Connected checkpoint |
| ---: | --- |
| 652,630 | End of stocked input in `$87` with 12 health and six bombs. |
| 653,146 / 653,358 | Last Zol dying, then third arena entered with 12 health and six bombs. |
| 654,039 / 654,626 | Bombs reduce the third boss to 190 and 125 HP. |
| 655,138 | Master Stalfos has fled from `$84`, setting bit `$20`. |
| 656,109 | Continue at `$A1` with 40 health, four bombs and all three victory flags. |
| 659,266 / 660,102 | Last Keese cleared after reentry, then Iron Mask cleared and heart collected. |
| 660,992 / 661,747 | Enter `$A9` at (136,16), then reach `$81` at (136,91) with 16 health. |
| 662,249 | Fourth arena entered with eight health, four bombs and Master Stalfos at 192 HP. |
| 662,636 | Fourth intro dialog `$114` opens with Link at (55,64), Sword on A and Bombs on B. |
| 663,204 / 663,498 / 663,792 | Three sword collapses and bomb hits bring the fourth boss to 127, 62 and zero HP. |
| 664,273 | Link collects the Hookshot at (101,64). Inventory contains item `$06`, dialog `$93` is open and room `$80` has completion bit `$10`. Eight health and one bomb remain. |

Two earlier fourth-arena attempts died from contact. The successful route
crosses farther west while the boss is airborne and swings from X=55
after the intro. Link approaches only after each collapse, places the
bomb at X=105, and retreats to X=55 for the next strike.

The 189 added commands cover 11,643 input frames. A controller probe
using the Java headless driver from this branch played the full run with
English DX v1.0. Its first 652,630 trace rows match the stocked
`OpeningRouteCapture` byte for byte. The first 662,909 rows also match
the earlier probe through dismissal of the fourth intro. The final fight
and pickup checkpoints were read from the live Java session. The
continuation has Java replay evidence.

```sh
cat "$entrance_route" \
  tools/key-cavern/fresh-catfish-maw-stocked-java.tsv \
  tools/key-cavern/fresh-catfish-maw-hookshot-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/hookshot")
```

| Recording | SHA-256 |
| --- | --- |
| Hookshot Java input suffix | `c78a082c26188d0911d2eb6e43bb9e221f4b059746c6e32c467b57e947672cbf` |
| Full Java input | `59147ec51eb97edce248f462ca2ac2890040787d432b45983945cbfa6026f0d1` |
| Shared Java trace through fourth arena entry | `503a6c14073d4187fd79e89eebabc092794574f82ae3a67c7de6989e483b7f16` |
| Shared Java trace through intro dismissal | `e73b682b97186d4e5a33449dbe60c29b346ffe132d520cf6e896446935eb2dd3` |
| Full Java trace | `b2210c11aba67e84bc9acf7105cf5009107b173ede927f9b7f1be7fdde638e2f` |

## Joined Facade fight and Coral Triangle

The [Facade recording](../../java/src/test/resources/catfish-maw/face-shrine-facade.txt)
continues the same D5-started session from BC at (80,128) with 20 health
units and 15 bombs. Bombs are on A and Roc's Feather is on B. Holding Up
immediately after entry left Link near the south edge and the bombs missed.
Waiting 65 frames for the transition, then holding Up for 40 frames, reaches
(80,75) in time for three hits during the reveal. The fourth placement
follows the opening dialog and is timed so the blast reaches Facade as it
reappears. For the last hit, Link places the bomb at (60,75) and retreats
along the south side. The five placements leave ten bombs.

| Frames in continuation | Frames after the Bracelet checkpoint | Checkpoint |
|---:|---:|---|
| 65 | 80476 | BC transition settled and Facade at 18 HP |
| 266 | 80677 | First hit, 14 HP |
| 427 | 80838 | Second hit, 10 HP |
| 590 | 81001 | Third hit, 6 HP |
| 1260 | 81671 | Fourth hit, 2 HP |
| 1548 | 81959 | Fifth hit, 0 HP and Facade dying |
| 2434 | 82845 | Heart Container at (80,72), Link at four health units |
| 2633 | 83044 | Heart collected, ten maximum hearts and BC clear and heart flags set |
| 2718 | 83129 | B5 entered, instrument bit still clear |
| 2948 | 83359 | Coral Triangle awarded, B5 visited and instrument flags set, dialog `$105` |

The 57 commands have SHA-256
`86e707d817caa53060a19610216c53131e033cc0769c030fd72ea6788bf005e2` in
`buttons frames` serialization. The annotated recording has SHA-256
`c1abd6ea9258286bc75369dca300cae1f9f9d5f36cba2384d62b72b67cc55426`.

The focused Java replay checks the earned Hookshot, Powerful Bracelet and
remaining bombs at the award. The earlier [D6-only Java replay](face-shrine-entrance-route.md#connected-facade-clear-and-coral-triangle-award)
starts from a staged Face Shrine entrance and informed the bomb and dialog
timing. The [original-ROM comparison](face-shrine-encounters.md) used a
separately staged fight with health replenishment. It covers the five-hit
damage sequence, heart drop and instrument award. The joined D5-to-D6
inputs and timing were verified in Java only.

## Fresh-file continuation to the Nightmare Key

Append the [Nightmare Key input suffix](../../tools/key-cavern/fresh-catfish-maw-nightmare-key-java.tsv)
after the fresh Hookshot pickup. The suffix adds 171 commands and 14,969
input frames. It starts at the actual award in `$04:$80` and uses
controller input throughout.

Link dismisses the pickup dialog and plays Manbo’s Mambo to return to
`$A1`. Enemy contact in `$A0` ends the first approach. Continue restores
40 health and retains the Hookshot, all four Master Stalfos completion
flags, and one bomb. The next attempt clears the `$9A` north shutter and
reaches `$96` with four health. The detour toward the heart at (104,64)
ends in a fatal hit. After another Continue, Link defeats the final
Stalfos in `$9A` from the upper east lane and reaches `$96` with 32
health. The successful approach takes the north door into `$91`, jumps
across its pits, and uses the west exit to `$90` and its north exit to
`$8D`. The crossing starts at (89,83), matching the earlier entrance
replay’s dive position. Link keeps all 24 health units from the dive
through the chest.

| Input frames completed | Connected Java checkpoint |
| ---: | --- |
| 664,273 | Hookshot award at (101,64) in `$80`, with eight health and one bomb. |
| 665,426 | Mambo returns Link to `$A1` at (80,124). |
| 666,991 / 673,145 | Continue restores 40 health at `$A1` on each retry. |
| 676,203 / 676,767 | Cross the `$9A` north shutter into `$95`, then reach `$91` through `$96`, with 32 health. |
| 677,318 / 677,746 | Enter `$8D` at (34,111), then equip the Hookshot on A and swim to (89,83). |
| 677,827 / 678,297 | B dives into `$A3` at (89,16). The east channel leads west into `$A2` at (134,94). |
| 678,832 | Climb the west ladder into `$86` at (136,26). Chest object `$22` is `$A0` and the key flag is clear. |
| 678,935 / 678,996 | The south shot sets `$27–$67` to bridge tile `$9D`, leaving `$17` as floor `$0D`. Link crosses to (119,105). |
| 679,242 | Open the chest from (41,58). Chest object `$22` is `$A1`, the Nightmare Key flag is 1, and dialog `$A9` is open. The four encounter flags, earned Hookshot, 24 health and one bomb remain. |

The Java trace matches the existing Hookshot trace byte for byte through
its first 664,273 rows. The focused ROM-backed
`CatfishMawRouteTest.reachesNightmareKeyFromWaterHole` also passed.

```sh
cat "$hookshot_route" tools/key-cavern/fresh-catfish-maw-nightmare-key-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/nightmare-key")
```

| Recording | SHA-256 |
| --- | --- |
| Nightmare Key Java input suffix | `0c7cbfdf88bf173d3da773398f1ba28c49198733ee1073b2862de38c24e8ccb4` |
| Full Java input | `7f4b5701e0ec2e951b4ff6a9d0d3d5d7ac72b220dc0a45906655eff46c2b862e` |
| Full Java trace | `ace1abb72f3f0fb2779bb2897280c5cc3305abecde6e2d5d61e1af2f73b77da7` |

The [PyBoy reference](../../tools/catfish-maw/nightmare-key.py) was rerun
on English DX v1.0. It redirects the house exit into `$8D` and stages
the equipment, flippers and health. Its separate controller sequence
confirms the dive, underwater room order, east stair landing, bridge
tiles, and `$A1` chest object with key flag 1 and dialog `$A9`. The
comparison covers those checkpoints from the staged water hole. The
fresh-file return from the Hookshot award and frame timing are covered
only by the Java replay.

## Fresh route toward the $97 Small Key

Append the [western approach inputs](../../tools/key-cavern/fresh-catfish-maw-small-key-approach-java.tsv)
to the complete Nightmare Key recording. The 203 commands add 9,724 input
frames. Link uses Manbo’s Mambo to return to the dungeon entrance and
follows the joined route through the western rooms. The recording retains
the first attempt at the $9C shutter and the controller Continue. On the
second attempt, Link clears the Iron Masks with the Hookshot and sword,
then crosses $99 with Roc’s Feather and enters $98.

| Input frames completed | Fresh Java checkpoint |
| ---: | --- |
| 679,242 | Nightmare Key award in $86. |
| 681,644 | Mambo returns Link to $A1. |
| 684,698 | Continue returns Link to $A1 with the Nightmare Key. |
| 688,572 | North exit from $9C leads to $99 at (80,128). |
| 688,759 | West exit from $99 leads to $98 at (149,83). |
| 688,966 | Feather jump reaches (101,60) in $98 with eight health, the Nightmare Key and zero Small Keys. |

The stock capture matches the existing 679,242-frame Nightmare Key
trace prefix byte for byte and agrees with the exploratory Java trace
through the final checkpoint.

```sh
cat "$nightmare_key_route" tools/key-cavern/fresh-catfish-maw-small-key-approach-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/small-key-approach")
```

| Recording | SHA-256 |
| --- | --- |
| Western approach Java input suffix | `166078b0c20df8fd9218332f23eb36494b5ef04272384499a65ea87f39801463` |
| Full Java input | `53e2e3396c5bc8c44b6e69cea7717d6e9b06863fbae5cf638c0686ee17829501` |
| Full Java trace | `e6f73127b05afed0fdc0f49e3c1897588b54fd6ff47092622ea678f9bf8aee28` |

A bounded PyBoy check staged English DX v1.0 at the east opening of $98
with Roc’s Feather and 64 health units. The recorded approach reached
(101,61) with all 64 health, one pixel south of Java, with the four
blade traps at the same positions. Holding Up+Left for five more
frames and Up+Left+A for 22 frames took eight health units in both
runs. Java ran out of health before reaching
the west opening, while the staged ROM reached (72,54) with 56.
A separate Java attempt with Pegasus Boots and Feather reached
(76,83) with eight health before contact with the next pair of traps
ended the attempt. The remaining obstacle is crossing $98 with enough
health to reach the upper west opening into $97.

A separate staged ROM check at (56,76) in $97 used Up 19, A 1 and
100 idle frames. It opened the chest at (56,58), changed the object
to $A1, awarded one Small Key and displayed dialog $AA. The staged
[$8C stair detour](../../tools/catfish-maw/upper-approach-rom-controls.txt)
also let Link spend a Small Key, changing cell $48 from $DE to $0D.
This approach recording stops before those checkpoints. The following branch
restarts from its second visit to $9C.

## Fresh $97 Small Key, $8C spend and Slime Eel entry

Append the [Small Key and Slime Eel inputs](../../tools/key-cavern/fresh-catfish-maw-small-key-and-slime-eel-java.tsv)
directly to the complete fresh-file Nightmare Key recording. The 413-command
suffix shares its first 104 commands with the western approach above. At
the second $9C entry, Link separates the Iron Masks and clears them with
the Hookshot. He walks to Y=44 before jumping north, preserving 16 health
through $99. In $98, he starts the Boots charge at X=137, jumps at X=129,
steers north before landing beside the second trap pair, then jumps west again.
He takes the upper west exit and aligns at Y=46 for the Hookshot pull in
$97.

Link opens the chest from below. The recording retains the attempts to
approach it and the ordinary Continue after the award. From $A1 he carries
both keys through $9A, $95, $96, the western side-view passage and $89.
He clears the $8A Stars, traverses the lower $8B passage and uses the $A4
stair landing to reach the east side of the $8C block. After spending the
Small Key, he hooks west across $8C and opens the Nightmare door from $8B.
All health comes from gameplay and the game's Continue option.

| Input frames completed | Fresh Java checkpoint |
| ---: | --- |
| 686,180 | Second $9C entry at (149,72) with 32 health and zero Small Keys. The next input is the branch point. |
| 688,132 | Enters and settles in $98 at (149,83) with 16 health. |
| 688,515 | Enters $97 at (149,39) with 16 health. |
| 689,476 | Chest award in $97 at (55,58), with four health, one Small Key, the Nightmare Key and dialog $AA. |
| 690,984 | Continue at $A1 with 40 health and both keys. |
| 699,468 | Stands below the $8C keyhole at (135,96), with one Small Key and 16 health. |
| 699,518 | Stands past the block at (135,78), with zero Small Keys and 16 health. |
| 699,992 | Slime Eel ($5D) active in $85, with Link at (80,113), 16 health and intro dialog $B3. |
| 701,558 | Ends the fight probe at (20,104) with eight health. Tail contact displaced Link from the southwest firing lane during both waits. A core hit remains unverified on this fresh route. |

```sh
cat "$nightmare_key_route" tools/key-cavern/fresh-catfish-maw-small-key-and-slime-eel-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/slime-eel")
```

The stock Java trace through 679,242 input frames matches the Nightmare
Key capture byte for byte. Through 686,180 frames it matches the western
approach stock capture byte for byte, including the second entry into
$9C. Its first differing row is frame index 686,180, the first input
after the branch. These comparisons cover the fields in
`java-trace.tsv`. Health, key counts, dialogs and actor positions are
also checked against the command checkpoint output and the live probe
where those fields are logged.

| Recording | SHA-256 |
| --- | --- |
| Small Key and Slime Eel Java input suffix | `9dadad89204314c5d1e9c5376c0f3b2b8e0f53d81745bc8fd3df01e7696dc51c` |
| Full Java input from the command above | `96985c66698d7e5a1376c075930e77766818909cf832e06715ee18d37addbde6` |
| Shared trace through 686,180 frames | `675cb419173e9feb340cc00c691d40a5a261b02e78dcda984933c4acd0eb6935` |
| Full Java trace | `4bd76bf4788eed3fc83b8991cc91970dabc106e8bd631dacb6ce99f34c988727` |

An original-ROM probe staged English DX v1.0 at (36,56) in $98 with
Roc's Feather and the file's original 24 health. Up 19, Left+A 35 and
Left 30 crossed west into $97 with all 24 health. A separate approach
from Y=56 fell short of that exit. The earlier staged ROM chest and
$8C checks cover the $97 chest change from $A0 to $A1, dialog $AA,
Small Key consumption, the $8C block change from $DE to $0D and entry
into $85. They use independent starting states. The fresh-file input
history, trap timing, and fight probe are Java evidence.

### Fresh-file Slime Eel clear and Wind Marimba

The award route branches at the $B3 intro, after 699,992 input frames.
The first 413 lines of the Small Key recording end at that checkpoint.
The southwest probe remains in its original file. The new continuation
adds 60 commands and 4,249 input frames. [Award inputs](../../tools/key-cavern/fresh-catfish-maw-slime-eel-award-java.tsv)

```sh
{
  cat "$nightmare_key_route"
  head -n 413 tools/key-cavern/fresh-catfish-maw-small-key-and-slime-eel-java.tsv
  cat tools/key-cavern/fresh-catfish-maw-slime-eel-award-java.tsv
} > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/slime-eel-award")
```

Link dismisses the intro and equips the sword on B, keeping the Hookshot
on A. He waits at (140,73) for southeast head appearances. Following the
earlier joined fight, the firing lane lets the chain retract far enough
to bring the core into sword range. All three shots connect during the
head's 16–47 countdown window and expose a real core. Each southward shot
is followed by one-frame B taps with 24 released frames between taps to
clear the swing and avoid the facing lock. For the second shot, Link waits
ten extra frames at the wall and fires from X=120 to clear the tail, then
steps left before striking. The tail catches him during retraction after the
sixth hit. He recovers at the east wall with 12 health before the final
pull. The continuation uses no Continue or healing before the boss heart.
[Joined fight inputs](../../java/src/test/resources/catfish-maw/slime-eel-fight-route.txt)

| Input frames completed | Fresh Java checkpoint |
| ---: | --- |
| 699,992 | $04:$85, Link at (80,113) with 16 health, intro $B3 and the Nightmare Key. |
| 702,107 / 702,126 | Fires from (118,96) with the southeast head at (112,128), timer 40. The pull leaves the head at (112,105). |
| 702,161 / 702,186 / 702,211 | First three hits take the head to 254, 253 and 252 HP. Link retains 16 health. |
| 702,578 / 702,597 | Fires from (120,96) at timer 41. The pull again leaves the head at (112,105). |
| 702,634 / 702,659 / 702,684 | Hits four through six take the new head to 254, 253 and 252 HP. |
| 702,707 | Tail recoil displaces Link to (137,112) with 12 health. |
| 702,878 / 702,897 | Fires from (118,96) at timer 37. The third pull leaves the head at (112,105). |
| 702,932 / 702,957 | Seventh and eighth hits take the head to 254 and 253 HP. The eighth opens death dialog $B5. |
| 703,862 | Boss heart collected in $85. Link has eight heart containers and 64 health, the room's $20 defeat bit is set, and both shutters are open. |
| 704,075 | Enters instrument room $82 through the north exit. |
| 704,241 | At (80,58) in $82 with 64 health, Wind Marimba dialog $104 open and dungeon 5 progress flag $02 set. |

A temporary Java probe used normal controller input from a new file and
read the head timer, HP, tail positions, dialog IDs and award flag. It
skipped framebuffer composition during input discovery. The unmodified
`OpeningRouteCapture` uses the normal frame loop and replays the route
from a second new file through the award. Both use English DX v1.0
(MD5 `07c211479386825042efb4ad31bb525f`). The stock trace matches the earlier
`/tmp/d5-key-eel-local/stock-full` capture byte for byte through the
699,992-frame branch checkpoint. The first different trace row is frame
index 700,332, when the earlier run has already closed $B3. All 704,241
rows in `java-trace.tsv` also match the discovery trace. The exact head
timing and reward are fresh Java evidence. The earlier original-ROM
comparison staged the room, equipment and local shot with independent
starting states. [Staged ROM fight comparison](#connected-fight-replay-and-staged-rom-comparison)

| Recording | SHA-256 |
| --- | --- |
| Award input suffix | `bf35505bc52c381369dd864e93028871e5353d90a3b91019ec1c4a01e46a657a` |
| Full award input | `d4077453d5848ee0e28eb4881a8fe04c8e189d2aff7a6325d4aea4900d047075` |
| Shared Java trace through 699,992 frames | `2f6454700b3cbbc6888a52b5ffd5646eee8ee83e6d35f3b7e0fb9a8ab3cd7fbe` |
| Full award Java trace | `7972e622f4fefc564ea1b070796321ccb5ec6ea5d5691b39bf73271e3f148fe2` |

### Fresh-file Wind Marimba exit and Southern Face Shrine ruins approach

The fresh ruins inputs append 222 controller commands and 14,636 frames
to the 704,241-frame Wind Marimba award recording. The first 23 commands
close the award and hint dialogs, take the instrument warp to $D9 and
return through the dive passage. [Fresh inputs](../../tools/key-cavern/fresh-southern-face-shrine-ruins-java.tsv), [joined route](../../java/src/test/resources/catfish-maw/southern-face-shrine-route.txt)

The fresh file follows the joined route through $99, then takes different
damage in $9A and $9B. A fatal lake attempt and controller-selected Continue are retained. The retry
crosses $9B via its upper land lane, enters the water at X=88, and
swims east through $9C and $9D before climbing onto the eastern shore.

At $8E, the route equips the earned level-one Bracelet on A from slot 0.
The cursor moves left and up together from slot 7, followed by two Up presses. This
avoids opening the Ocarina's song menu at slot 3. The joined rock pulls
carry over from that point with the sword on B. In $BF, Link wakes the
first Armos, waits at (20,55) for it to move away, and crosses the south
lane west into $BE.

| Input frames completed | Fresh Java checkpoint | Health |
| ---: | --- | ---: |
| 704,241 | $04:$82 at (80,58), Wind Marimba dialog open | 64 |
| 706,665 | Instrument warp settles in $00:$D9 at (88,64) | 64 |
| 706,858 | Reverse dive reaches $11:$C1 at (80,20) | 64 |
| 707,830 | Surfaces outside Catfish's Maw in $00:$D9 at (40,96) | 64 |
| 716,544 | Swims east into $00:$9D at (124,77) | 32 |
| 717,104 | Eastern shore $00:$8E at (28,90) | 32 |
| 717,619 | Clears the rock passage and reaches $00:$9E at (117,16) | 32 |
| 718,329 | Enters $00:$BF at (50,26) | 12 |
| 718,797 | Crosses west into $00:$BE at (52,112) | 12 |
| 718,877 | Reaches the north crossing in $00:$BE at (52,32) | 12 |

The retained endpoint precedes the joined route's `left 113` command.
That command wakes the Armos near (40,32). In the fresh discovery run,
contact exhausted the remaining 12 health by trace index 718,952
at (57,32), before reaching $BD. A discarded $BF approach also ended
in fatal contact. This segment ends before the Southern Face Shrine.

The staged ROM exit comparison reached the normal $D9 instrument exit and
reverse-passage surface warp. The staged Knight replay reran on English DX
v1.0 with PyBoy 2.8.1. All six Boots attacks used damage type $01, with
pre-hit HP 12, 10, 8, 6, 4 and 2. The staged run earned the Face Key at
frame 5,916 with room status $9C and eight health units.
[ROM exit comparison](#connected-instrument-exit-and-southern-face-shrine-entry), [Knight replay](../../tools/face-shrine/armos-knight-dash.py)

The ROM Armos handler enables damage after the $30-tick wake interval.
The fatal fresh crossing is a Java observation.
[Armos statue handler](../../LADX-Disassembly/src/code/entities/06_armos_statue.asm)

```sh
cat "$marimba_award_route" tools/key-cavern/fresh-southern-face-shrine-ruins-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/fresh-ruins")
```

The stock `OpeningRouteCapture` replay started from a new file on
`c285db56` and reached the retained endpoint in 8,554 commands. Its first
704,241 trace rows match the previous stock award capture byte for byte.
All 718,877 stock rows match the corresponding rows from input discovery.

| Recording | SHA-256 |
| --- | --- |
| Ruins input suffix | `fd9df0552201fa140880ab90ad6410e630df739b690fd22594a09793a9226b85` |
| Full input | `e251d72317511c8b592a303dd0cbcd37da8a4cb1cf1a22c34932eb2e510f9673` |
| Full Java trace | `e47107af01ec04808980baf9fdfebe9f72e0608a5c8a39404ef8ba0747786bc2` |

### Fresh-file Face Key pickup

The continuation adds 195 commands and 4,507 frames to the $BE crossing
recorded on `f7f73433`. Link taps left to wake the west Armos, retreats north
and east, and waits for it to leave the upper lane. He crosses into $BD
with all 12 health units. The $AD loop costs four health on the way to $BC.
The joined route's `right 67` command at (24,27) led to fatal contact in
the fresh attempt. In the recorded continuation, Link equips the earned
Hookshot on A, stuns the Armos, and slashes the nearby Zol with B before
crossing east to the north stair.
[Fresh Face Key inputs](../../tools/key-cavern/fresh-southern-face-shrine-key-java.tsv)

Inside $16:$8F, Link equips the Pegasus Boots on A. Two dashes lower the
Knight from 12 HP to 8. The third approach is fatal, and the same controller
recording selects Continue. Link returns to the shrine entrance with 40 health,
repeats the two dashes and lands four timed spins from the joined Java fight.
He collects the dropped key with four health and ends with dialog $0A4 open.
[Joined fight](#connected-face-key-pickup)

| Input frames completed | Fresh Java checkpoint | Link health |
| ---: | --- | ---: |
| 718,877 | $00:$BE at (52,32), the published handoff | 12 |
| 719,166 | $00:$BD at (149,26), crossing west | 12 |
| 720,265 | $00:$BC at (25,27), Armos stunned by the Hookshot | 8 |
| 720,554 | $16:$8F at (80,124), normal entrance warp settled | 8 |
| 720,948 | $16:$7F at (80,78), Knight at 12 HP | 8 |
| 721,110 | Second dash leaves the Knight at 8 HP | 8 |
| 721,682 | Continue settles in $16:$8F at (80,124) | 40 |
| 722,099 | Second dash of the retry leaves the Knight at 8 HP | 40 |
| 722,179 / 722,475 / 722,671 / 722,887 | Spins leave the Knight at 6 / 4 / 2 / 0 HP | 40 / 28 / 16 / 4 |
| 723,384 | $16:$7F at (116,27), Face Key count 1 and room status $9C | 4 |

The ROM's statue handler starts a $30 wake countdown and clears the
harmless bit when it expires. The ROM damage tables give group $08 Armos
the $FF stun result for Hookshot type $06 and give group $15 Armos Knight
two HP of damage for boosted level-one sword type $01. The ROM room data
links the $AC doorway to $16:$8F. [Statue handler](../../LADX-Disassembly/src/code/entities/06_armos_statue.asm),
[health groups](../../LADX-Disassembly/src/data/entities/health_groups.asm),
[damage tables](../../LADX-Disassembly/src/code/entities/bank3.asm#L23),
[overworld room data](../../LADX-Disassembly/src/data/rooms/overworld_b.asm)

The separate staged English DX v1.0 PyBoy 2.8.1 replay checks the doorway
at frame 4,640, the 12 HP arena entry at 4,760, six Boots hits with type
$01 and pre-hit HP 12, 10, 8, 6, 4 and 2, and the award at frame 5,916.
The ROM ends with Face Key byte $DB13 equal to 1, room status $9C, dialog
$0A4 and eight health units. The two runs share the arena health and
reward checkpoints. The overworld crossing, Continue and spin inputs
were verified in Java. [ROM Boots replay](../../tools/face-shrine/armos-knight-dash.py)

```sh
cat "$fresh_ruins_route" tools/key-cavern/fresh-southern-face-shrine-key-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/fresh-face-key")
```

The stock capture ran from a fresh file on `f7f73433` in 8,749 commands.
The input prefix matches the published ruins recording byte for byte,
including the checked-in Wind Marimba and ruins suffixes. All 718,877
prefix trace rows match the previous stock capture byte for byte. The full
stock trace matches the discovery trace, whose read-only checkpoints
recorded the Knight health, Face Key count and dialog ID.

| Recording | SHA-256 |
| --- | --- |
| Face Key input suffix | `6f15e23f6f8d2cb77625d41fcda50b3331873c031c8fc58c7b13bc5adf36a3f9` |
| Full input | `1df7279d6d43a9b65771871fe4c50c3e871d17588c8fc538eeb4195470b6bf8d` |
| Full Java trace | `076d401e65cd6f82b19b14b824ec70e252f1437fb198439bfbb5ebc78c3de807` |

### Fresh-file Face Shrine entrance

This continuation starts at the earned Face Key award at frame 723,384.
Link leaves the Southern Face Shrine with four health and uses three
ordinary Continues on the return through the ruins. He equips the
Hookshot to stun Armos in $AD, $BE and $BF, then swaps back to the Boots
for the dash from $9F into $9E. At X=120 he pulls the rocks with the
level-one Bracelet, defeats the lower $8E Bomber with a thrown rock, and
collects its fairy. The water route through $8D carries him to $9D, where
the Hookshot stuns the island Armos and Link takes the stairs into $F1.

The level-one Bracelet, Boots, Flippers, Hookshot and Sword all carry
forward from the fresh file. After crossing the $F0 gap with the
Hookshot, Link climbs out into $9C. He approaches the keyhole at X=120
in $8C, returns to $9C, and takes the separate doorway approach at X=56.
The regular entrance warp loads $05:$D4 with 36 health and one bomb.

Inside D6, Link equips his remaining bomb and Roc's Feather. A bomb
placed at (72,70) detonates when all three Wizrobes are vulnerable,
clearing $D3 and opening the north shutter. An earlier trial detonated
while they were hidden. Link enters $CF, jumps up to the
chest from the south, and collects its 50 rupees. The wallet rises from
59 to 109, the $CF room status reaches $9C, and Link finishes with 36
health and zero bombs.
[Fresh D6 inputs](../../tools/key-cavern/fresh-face-shrine-entrance-java.tsv)

| Input frames completed | Fresh Java checkpoint | Health |
| ---: | --- | ---: |
| 723,384 | $16:$7F at (116,27), Face Key award dialog | 4 |
| 723,985 | $00:$AC at (88,64), shrine exit | 4 |
| 729,036 | Third Continue at $00:$AC, Face Key retained | 40 |
| 730,948 | $00:$BF at (10,111), after the $BE crossing | 12 |
| 731,784 | $00:$9E at (149,110), after the dash | 12 |
| 732,926 | $00:$8E at (120,119), after the rock lane | 4 |
| 734,085 | $00:$8D at (90,95), after collecting the fairy | 52 |
| 734,376 | $00:$9D at (122,80), in the water | 52 |
| 736,025 | $1F:$F1 at (136,96), after the Armos island stairs | 36 |
| 736,609 | $1F:$F0 at (41,78), after the westward Hookshot pull | 36 |
| 736,810 | $00:$9C at (88,16), after the ladder | 36 |
| 737,483 | $00:$8C at (120,58), entrance raised | 36 |
| 737,913 | $00:$8C at (56,63), doorway approach | 36 |
| 737,998 | $05:$D4 at (80,124), entrance load settled | 36 |
| 739,792 | $05:$D3 at (72,70), bomb placed | 36 |
| 740,008 | $05:$D3 at (127,70), all three Wizrobes cleared | 36 |
| 740,644 | $05:$CF at (122,74), chest collected and wallet at 109 rupees | 36 |

The staged English DX v1.0 PyBoy verifier was rerun separately. Its shore
start crosses $8E and $8D into $9D at (122,73) with 72 health. Its
island start reaches $F1 at (136,96), hooks across $F0 to (40,79),
and exits at $9C (88,16). The first $8C approach changes the room status
from $80 to $B0, including the $10 unlock bit. The separate door approach
reaches $05:$D4 at (80,93) with 48 health. The original-ROM starts stage
the gear and key. [Staged approach verifier](../../tools/catfish-maw/face-shrine-approach.py)
The ROM controls SHA-256 is
`1b748253f2ea24d1d900948a02b339becdd1ce1746d6fe1161008ade8f93f7e8`.
The earlier staged D6 replay also opens the $CF chest and counts up to
50 rupees, at ROM frame 1,063. [D6 dungeon checkpoints](face-shrine-entrance-route.md)

```sh
cat "$fresh_face_key_route" tools/key-cavern/fresh-face-shrine-entrance-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/fresh-d6")
```

The stock `OpeningRouteCapture` completed 9,192 commands and 740,644
input frames. The full input preserves the published Face Key recording
byte for byte, and the first 723,384 stock trace rows match the prior
stock trace byte for byte. The full trace also matches the discovery
replay, whose read-only diagnostics checked the $8C status ($B0), Face
Key count (1), D3 Wizrobe clear, $CF chest flag and wallet.

| Recording | SHA-256 |
| --- | --- |
| D6 input suffix, 443 commands | `a39168cf9677f7106032c75db3dd6df7ac9d6e06177be19a855444bc1628e5b4` |
| Full input | `0bd74932b19fb86e4e1453134de9a7dda1e3a76e8fa5b04e14dddd8a08861063` |
| Full stock Java trace | `15fb8bdfe6d4b32b03a04b761fa70d2f749fcb931f2f61ed8d1d4e693d0f2970` |

## Fresh-file Powerful Bracelet pickup

The [controller suffix](../../tools/key-cavern/fresh-face-shrine-bracelet-java.tsv)
starts at frame 740,644 in `$05:$CF` at (122,74) with 36 health,
109 rupees, and no bombs. Link returns through `$D3` and enters `$C8`
from `$C9`. The level-one Bracelet lifts the `$C1` bomb pot. Link spends
that bomb on the `$C8` crystal and crosses the west blocks before it
detonates. Lifting the second `$C1` pot exposes the floor switch and
heart, and stepping on the switch opens the west shutter. The route
through `$C0`, `$B8`, `$B9` and `$B2` reaches the `$B3` floating bombs.
A Feather jump collects ten bombs. Zol contact in `$B8` leads to the
normal Continue, which returns Link to `$D4` with all ten bombs.

After Continue, one bomb clears `$D3` and another flips the `$C8` crystal.
Link bombs the `$C1` east wall, then clears all four `$C2` Zols with the
sword to reveal the stairs. He crosses `$D9` and `$D8`, where he gathers
a heart. In `$D2` he kills the Mini-Moldorm with the sword and collects
its health drop. The first bomb between the Wizrobes detonates while
they are hidden. The second blast catches both and opens the north
shutter. Link walks up to the `$CE` chest and opens it with Bombs still
on A. Its tile at cell `$11` changes from `$A0` to `$A1`, its room
status goes from `$88` to `$98`, and the Bracelet upgrades from level one
to two. The chest press preserves the five remaining bombs.

| Frame | Fresh Java checkpoint | Health | Bombs |
| ---: | --- | ---: | ---: |
| 742,768 | `$C1` bomb pot pickup | 24 | 1 |
| 743,772 | `$C1` west approach after the `$C8` crystal blast | 24 | 0 |
| 744,278 | `$C1` floor switch opens the west shutter after the heart pickup | 32 | 0 |
| 747,543 | `$B3` floating refill collected at (136,58) | 16 | 10 |
| 751,088 | `$B8` game over | 0 | 10 |
| 751,204 | `$D4` after Continue | 40 | 10 |
| 751,897 | `$D3` Wizrobes cleared again | 40 | 9 |
| 753,929 | `$C2` reached through the bombed wall | 24 | 7 |
| 756,717 | `$D9` entry after the `$C2` stairs reveal | 8 | 7 |
| 758,188 | `$D2` Mini-Moldorm gone and health collected | 16 | 7 |
| 758,890 | `$D2` Wizrobes gone and north shutter open | 16 | 5 |
| 759,109 | `$CE` entry at (74,74), chest still closed | 16 | 5 |
| 759,484 | `$CE` award dialog at (24,42), Powerful Bracelet earned | 16 | 5 |

At the award, the wallet holds 110 rupees. Bombs and Roc’s Feather are
equipped. The subscreen holds the upgraded Bracelet, Magic Powder (16),
Pegasus Boots, Ocarina, Shovel, Shield, Hookshot and Sword. The Face Key
and earlier instrument and victory progress are retained. The run ends
on the award dialog with zero Small Keys and no D6 map, compass, or
Nightmare Key.

```sh
cat "$fresh_d6_route" tools/key-cavern/fresh-face-shrine-bracelet-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/fresh-d6-bracelet")
```

`fresh_d6_route` is the complete recording through the `$CF` chest
above. Stock `OpeningRouteCapture` completed 9,569 commands and 759,484
frames. The input prefix and the first 740,644 trace rows match the
prior stock capture byte for byte. The full per-frame trace also
matches the discovery replay. Stock checkpoints confirm health and
the award dialog. Read-only discovery diagnostics provide the
ammunition, wallet, chest tile, room status, and Bracelet level.
The trace comparison covers its recorded fields. The inventory animation
counter is outside that trace and read 45 in stock versus 47 in discovery
at the award.

The earlier staged English DX v1.0 result in **Connected D6 Powerful
Bracelet** covers the `$CE` pickup with separate inputs. The fresh refill,
Continue and fight timings are Java evidence.

| Recording | SHA-256 |
| --- | --- |
| Input prefix through `$CF` | `0bd74932b19fb86e4e1453134de9a7dda1e3a76e8fa5b04e14dddd8a08861063` |
| Stock Java trace prefix through frame 740,644 | `15fb8bdfe6d4b32b03a04b761fa70d2f749fcb931f2f61ed8d1d4e693d0f2970` |
| Bracelet input suffix, 377 commands | `ffd04345f84143e40e8c766abd49f9c0a864fe93b66cecd6da6ffed4a3bd12de` |
| Full Java input | `d245c374744f1e4a16ae25b2333f8b3c68c42091121f0e8ea49b70c87ff12848` |
| Full stock Java trace | `dacc740338c8a7682a7e58b109ea77d28cf65cb49aa72dc2601efc14e5e21c71` |

## Fresh-file Smasher defeat and approach to the Dodongos

The [controller suffix](../../tools/key-cavern/fresh-face-shrine-smasher-java.tsv)
continues from the earned Powerful Bracelet in `$05:$CE` at (24,42).
Link closes the award dialog with 16 health and five bombs. An extra A
press places one bomb before he equips the Bracelet. The east pot’s
fairy restores him to 64 health. He lifts both statues and uses the last
C8 bomb to flip the crystal after crossing the west blocks. That leaves
the C1 west lane passable. Link presses the switch under the northwest
pot and takes the C0 and B8 route to the ten-bomb refill in B3.

The first trip to B4 reaches the raised blocks at its south entrance.
Link backtracks to the B3 crystal, strikes it with the sword, and returns
to B4. Three bombs clear the two Wizrobes, and Link collects their Small
Key. Manbo’s Mambo returns him to D4 with the key and seven bombs.
He spends the key on D0’s north gate, collects the CC heart and bombs
the north wall. The first Smasher fight ends in a Continue. On the
second attempt, four throws from the south side of the room defeat Smasher.
The fairy restores Link to 64 health. Stepping onto the miniboss warp on
the way north sends Link to D4. He takes the active warp back to C5 and
goes north to BD.

Link jumps for the BD refill, lifts the statue over the stairs, and
crosses DB and DA to C3. He shields through the flying tiles, collects
their Small Key and spends it on the northeast block. In BB he opens
the west shutter with a thrown statue. The BA horse throws are adjusted
to the pieces’ actual landing positions until both shutters open. The west
crossing reaches the lower B9 stairs, then DC and DD lead to BF. A thrown
bomb and two floor placements clear the Pols Voices.

| Frame | Fresh Java checkpoint | Health | Bombs |
| ---: | --- | ---: | ---: |
| 759,484 | CE Powerful Bracelet dialog at (24,42) | 16 | 5 |
| 760,955 | CE fairy has finished healing | 64 | 4 |
| 765,328 | Crossed the C1 west shutter into C0 | 62 | 0 |
| 768,836 | B3 floating refill collected | 54 | 10 |
| 772,386 | B4 Small Key collected at (40,61) | 30 | 7 |
| 773,296 | Mambo return to D4 with one Small Key | 26 | 7 |
| 776,573 | Entered CC after spending the B4 key | 22 | 7 |
| 778,960 | First Continue at D4, with the D0 gate and CC wall open | 40 | 6 |
| 782,892 | Smasher dying after the fourth hit | 20 | 6 |
| 783,404 | Smasher gone and fairy collected | 64 | 6 |
| 784,152 | BD floating refill collected | 64 | 16 |
| 785,134 | Entered C3 from the statue basement | 64 | 16 |
| 786,838 | C3 Small Key collected | 60 | 16 |
| 787,444 | Reached BB after spending the C3 key | 56 | 16 |
| 801,961 | Both BA horse-piece shutters open | 64 | 16 |
| 802,186 | Reached lower B9 from BA | 64 | 16 |
| 805,057 | BF Pols Voices cleared | 36 | 12 |
| 805,221 | C7 entered with both Dodongos active | 36 | 12 |
| 806,387 | Both Dodongos still active and the west shutter closed | 4 | 8 |
| 806,976 | Second Continue at D4 with the Smasher warp active | 40 | 8 |

In C7, the first bomb expires and the next three are swallowed, one by
one Dodongo and two by the other. The encounter requires three per
Dodongo. Contact damage and three falls into the floor gaps exhaust
Link’s health before either dies. The closed C7 west shutter blocks this
approach to C6 and the BE Small Key. The fresh recording ends after
Continue with zero Small Keys and the Nightmare Key flag clear. Facade
and the Coral Triangle remain beyond this checkpoint.

### Reproduction and original ROM scope

Set `bracelet_route` to the complete fresh input through frame 759,484,
`ROM` to the local English DX v1.0 ROM, and `out` to a local output
directory.

```sh
cat "$bracelet_route" tools/key-cavern/fresh-face-shrine-smasher-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/smasher")
```

The 954 fixed commands add 47,492 frames. Stock `OpeningRouteCapture`
completed 10,523 checkpoints and 806,976 frames. The complete input
preserves the Bracelet recording byte for byte, and the first 759,484
stock trace rows match the Bracelet stock capture byte for byte. The
full stock trace matches the discovery trace for all recorded fields.
Stock checkpoints report health, keys, rooms and actor presence.
Read-only discovery diagnostics supply ammunition and shutter masks.

Existing English DX v1.0 comparisons cover the four Smasher hits and the
BD basement to C3 in the [staged entrance replay](face-shrine-entrance-route.md#connected-route-through-the-statue-basement).
The [staged horse-piece check](../../tools/face-shrine/horse-pieces.py)
covers the closed and open BA shutter outcomes. The
[staged key probe](../../tools/face-shrine/nightmare-key.py) covers
the B4 drop, B9 stairs, C6 key block and B6 award. The
[Face Shrine encounter capture](face-shrine-encounters.md) uses a separate
assisted Facade fight through the heart and instrument award. The fresh
timings, bomb use, Continues and C7 attempt are Java evidence.

| Recording | SHA-256 |
| --- | --- |
| Input prefix through the Powerful Bracelet | `d245c374744f1e4a16ae25b2333f8b3c68c42091121f0e8ea49b70c87ff12848` |
| Stock Java trace prefix through frame 759,484 | `dacc740338c8a7682a7e58b109ea77d28cf65cb49aa72dc2601efc14e5e21c71` |
| Smasher input suffix | `02d6b3d1fc817ca6eaaf76b56026a34d00ebbab205c110340247b47fc97185a5` |
| Full Java input | `94741d635f19876388e898bce8327ea5bf62258a613dbf138cbfdce6ebd995ac` |
| Full stock Java trace | `8e8e0969736308d8614435178201bb4b43b05111520ca7f58139f3cfb07e8d7a` |
| English DX v1.0 ROM | `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60` |

## Fresh-file C7 clear and BE Small Key

The [controller suffix](../../tools/key-cavern/fresh-face-shrine-be-key-java.tsv)
appends to the second Continue in D4 at frame 806,976. Link takes the
active Smasher warp and jumps for the replenished BD bombs. He crosses
the basement, shields through the C3 tiles, reopens the BB and BA
shutters, and takes the lower B9 stairs back to BF. Three bomb
placements clear the returning Pols Voices.

Link takes the B7 north detour for the floating bombs and the heart
under the east pot. Pushing the refill block south obstructs the middle
lane, so he exits north, solves the B1 horse pair, and collects its
floating heart. Re-entering B7 resets the block and lets him return to
BF along the pot lanes.

In C7, one bomb expires on the north floor. Link feeds the lower
Dodongo three times from (40,98), retreating up the west lane while it
digests. He feeds the remaining Dodongo from (78,35) and retreats
west between placements. The first Dodongo's fairy restores Link to
full health during the second fight. Both snakes are gone and the
west shutter opens with 18 bombs left.

Link Hookshots across C6 and swims into BE's east lane. He circles
the chest via B6's east pocket and returns to BE, then presses A
facing north at (104,42). The Small Key count changes from zero to
one on the final frame.

| Frame | Fresh Java checkpoint | Health | Bombs |
| ---: | --- | ---: | ---: |
| 806,976 | D4 Continue with active Smasher warp | 40 | 8 |
| 807,179 | Reached C5 via the warp | 40 | 8 |
| 807,623 | BD floating bomb refill collected | 40 | 18 |
| 811,827 | Both BA shutters open | 44 | 18 |
| 814,995 | BF Pols Voices gone and both shutters open | 16 | 15 |
| 816,769 | B7 floating bomb refill collected | 4 | 25 |
| 819,319 | B1 floating heart collected and healing complete | 36 | 25 |
| 820,676 | C7 entered with both Dodongos active | 32 | 25 |
| 821,637 | First Dodongo gone and its fairy active | 24 | 21 |
| 822,297 | Both Dodongos gone and west shutter open | 64 | 18 |
| 822,470 | Crossed C7's west shutter into C6 | 64 | 18 |
| 823,023 | Hookshot reached the C6 west platform at (56,47) | 64 | 18 |
| 823,528 | Reached BE via the east water lane | 64 | 18 |
| 823,972 | Entered B6's east pocket | 56 | 18 |
| 824,307 | BE chest awards one Small Key at (104,42) | 48 | 18 |

Set `smasher_route` to the complete input through frame 806,976,
`ROM` to the local English DX v1.0 ROM, and `out` to a local output
directory.

```sh
cat "$smasher_route" tools/key-cavern/fresh-face-shrine-be-key-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/be-key")
```

The suffix adds 404 fixed controller commands and 17,331 frames.
Stock `OpeningRouteCapture` completed 10,927 checkpoints and 824,307
frames. The full input preserves the Smasher input byte for byte, and
the first 806,976 trace rows match the preceding stock capture. The
full trace also matches the discovery trace. Stock checkpoints report
rooms, health, keys and actors. Read-only discovery diagnostics supply
ammunition and shutter masks. This continuation records Java gameplay.

| Recording | SHA-256 |
| --- | --- |
| Full Java input prefix through frame 806,976 | `94741d635f19876388e898bce8327ea5bf62258a613dbf138cbfdce6ebd995ac` |
| Stock Java trace prefix through frame 806,976 | `8e8e0969736308d8614435178201bb4b43b05111520ca7f58139f3cfb07e8d7a` |
| BE Small Key input suffix | `cab27f75402337c967026ef82b8c7221d4cfd232c541708ae27bd4b50b041957` |
| Full Java input | `e112bd31b3c6c9a4583ee3f8b95a103033e6584225d8d8c7b40a4318c6432f04` |
| Full stock Java trace | `dea761adc5401f001ff1a6b9812c7036da082f27d420878ab95801bdb698cf09` |
| English DX v1.0 ROM | `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60` |

## Joined instrument exit and rooster grave

The [rooster grave recording](../../java/src/test/resources/catfish-maw/rooster-grave.txt)
continues from the Coral Triangle award at `$05:$B5`. It uses the same
staged D5 entrance as the joined Facade replay. At the handoff, the
game has Bombs on A, Roc’s Feather on B, the Ocarina in subscreen slot 0
and the earned level-two Bracelet in slot 4. The learned song mask is
`$02` and the selected index is 1, Manbo’s Mambo. All actions after the
D5 setup come from controller input.

Link dismisses the award and hint dialogs and takes the instrument warp.
He equips the Ocarina and plays Mambo to reach the pond. The recorded
southern attempt reaches `$94` and `$A4`. Pulling the two plants in
`$94` lets Link reach X=84, where westward walking and Feather jumps
stall. A southern detour enters `$A4`, where the west edge is blocked
at the tested positions. Link plays Mambo again and takes the forest
route through `$44–$42`, `$52`, `$62–$60`, `$70–$A0`, and
`$A1–$A2`. The recording preserves the detour and the successful
recovery. Link uses the Bracelet to clear obstacles and pushes up at the
vane. He stops near the still-dormant rooster in the grave.

| Input frames after the award checkpoint | Observed checkpoint |
| ---: | --- |
| 2,699 | Normal instrument warp settles in overworld `$8C` at (56,64). |
| 4,187 | Mambo reaches room `$45` at (56,96). |
| 11,660 | Mambo returns Link to the pond with 44 health units. |
| 18,083 | Mabe room `$92` entered from the south at (20,128), Bracelet on A and vane flag clear. |
| 18,476 | Grave stairs lead to `$1F:$F4`; the vane's room status bit `$20` is set. |
| 18,725 | Link stops at (88,85) in `$1F:$E4`, near skeleton actor `$DC` at (80,64), with 12 health units. |

The 347 commands cover 18,725 input frames. The `buttons frames`
serialization has SHA-256
`87526e8293b067da0c21f675d0e6f8bac1e2937d92780fdb15c1d48dd20e3bc0`.
The annotated file has SHA-256
`3c04d66ce48f482ff1fa4710934c7758bca9dbeb614d863233b24fc52b73a042`.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.reachesUndergroundRoosterAfterEarningCoralTriangle')
```

The instrument exit matches the destination encoded in the
[ROM room data for B5](../../LADX-Disassembly/src/data/rooms/indoors_a.asm#L4893).
The bounded original-ROM check used English DX v1.0 in PyBoy with
a fresh file with a redirected opening-house exit to overworld `$92`
at (88,104), and staged the Bracelet on B and song flags at `$02`.
Each run started from that same village snapshot with its respective
bracelet level staged before pressing Up. At level one, 300 Up frames
and 65 idle frames left Link at (88,90) with room status `$80`.
At level two, holding Up reached `$1F:$E4` on frame 273. After 65
idle frames, village status was `$A0` and skeleton actor `$DC` was
at (80,64). This checks the vane gate, underground destination and actor
against the ROM. The D5-to-Mabe journey and the checkpoint frames in
the table are Java evidence. Revival needs the Frog’s Song, which
the connected starting inventory did not have.

## Face Shrine funds for Mamu

The [C9 chest recording](../../java/src/test/resources/catfish-maw/mamu-funds.txt)
branches from the shared D6 checkpoint at `$05:$C8`, (80,111), with 58 rupees
and the Powerful Bracelet. It uses controller input to open the east shutter,
cross the gap and open the C9 chest. At frame 1,423 Link is in `$05:$C9` at
(120,58), the award dialog has closed, and the wallet has counted up to 158.
The room's opened-chest bit is `$10`. At frame 2,534 Link has returned to
`$05:$C8` at (80,111) with 158 rupees and Manbo's Mambo still learned.

A separate Java probe fed the existing `face-shrine-key.txt` inputs from that
funded C8 checkpoint. At the first `upper-bb` marker, Link was at the D6
entrance `$05:$D4`, (79,124), with 40 health units and all 158 rupees.
The marker expected `$05:$BB`, (18,24). The funded branch needs a new
continuation from C8 before it can use the existing instrument and grave
recordings. The lesson and rooster revival remain unverified on this branch.

The 57-command recording spans 2,534 frames and has SHA-256
`ae2f57e8db3ef8ba2a5030198c857250dc3c8a504838c3f8f3dd52e85303785e`.
The unchanged grave recording still reaches the dormant rooster with 60 rupees.
Its SHA-256 is `3c04d66ce48f482ff1fa4710934c7758bca9dbeb614d863233b24fc52b73a042`.

The apparent overworld 200-rupee lead at room index `$FC` resolves to two
different chest records. The Armos Maze entrance in overworld `$AE` leads
to map `$11`, which selects Indoors B. A separate exploratory Java run started
at (72,105) in `$AE` with Roc's Feather equipped, entered the stairs using
ordinary controls, and opened the chest at `$11:$FC`. It displayed Secret
Seashell dialog `$EF` and the wallet stayed at zero. The 200-rupee entry is in
Indoors A, whose other 200-rupee entries are in D4 `$4E`, D5 `$A0` and D6
`$B1`. A route to the D6 `$B1` reward remains open for investigation.

Run the focused Java replays with an English DX v1.0 ROM.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.carriesFaceShrineFundsToCatfishMawChestBarrier' \
  --tests '*CatfishMawRouteTest.reachesUndergroundRoosterAfterEarningCoralTriangle')
```

### Carrying the C9 funds out of Face Shrine

The [funded exit recording](../../java/src/test/resources/catfish-maw/mamu-funds-exit.txt)
continues the 158-rupee C8 branch. Link equips the Ocarina through the
subscreen and plays the already learned Manbo’s Mambo. The dungeon song
returns him to the entrance, where walking south takes the normal exit.
A second performance outdoors puts Link at Manbo’s Pond with the full wallet.

| Input frames after the funded C8 return | Java checkpoint |
| ---: | --- |
| 1,065 | Face Shrine entrance `$05:$D4` at (80,124) |
| 1,230 | Overworld `$00:$8C` at (56,101) after leaving the shrine |
| 1,981 | Manbo’s Pond `$00:$45` at (56,96) |

The 28-command exit file has SHA-256
`6d7d3018b0a576fede891f523280b9e6082950ee72711134356ee24825e98d2e`.
The C9 and grave recordings are unchanged.

The [Face Shrine layout](../../LADX-Disassembly/src/data/maps/layouts.asm#L58)
and [B1 room stream](../../LADX-Disassembly/src/data/rooms/indoors_a.asm#L4753)
place the 200-rupee chest at cell `$22`, with the approach through B7's
north door. BF has north and south doors leading to B7 and C7 and a separate
stair warp to DD. The existing lower-B9 replay reaches BF through the
DC/DD basement and reaches C7 from BF. From the other side, C6 adjoins
C7 at its west shutter. The funded B4-key probe diverges before reaching
the basement or the Dodongos. The [chest table](../../LADX-Disassembly/src/data/chests/indoors_a.asm#L178)
gives both B1 and D5's A0 the 200-rupee reward.

The alternative [D5 chest room A0](../../LADX-Disassembly/src/data/rooms/indoors_a.asm#L4368)
has its chest at cell `$17` and connects east to the D5 entrance.
Exploratory Java inputs from the shrine exit reached `$9C` but stalled at
the south cliff at Y=32. From the pond, the southern approach reached the
upper lanes of `$85` and `$84`, where walking and Feather inputs stalled at
the cliff at Y=48. The east approach reached `$56` and stalled among the
mountain obstacles at (92,26). None of these probes reached the D5 entrance
warp in `$D9`. The funded exit segment ends at the pond with 158 rupees. The exit checkpoints
are Java replay evidence.

### Manbo’s Pond to the Catfish’s Maw chest barrier

The [joined D5 suffix](../../java/src/test/resources/catfish-maw/mamu-funds-d5.txt)
starts at the existing funded pond checkpoint with 56 health and 158 rupees.
Link equips the Bracelet and follows the [ghost escort course](ghost-escort.md)
through `$46 → $36 → $35`, the `$25–$29` mountain rooms, and `$3B–$9B`.
In `$9B`, a first timing attempt crossed at Y=64 and died to enemy contact.
The recorded retry dives and uses A strokes near Y=57 to reach the stairs
with 20 health. From there it takes `$9A → $99 → $A9 → $B9 → $B8 → $C8 → $C9`,
touches dry ground in `$D8`, and dives from `$D9` into the two-room entrance
passage. The successful Java suffix uses controller inputs without a new
staged start or a Continue.

| Suffix frame | Checkpoint | Position | Health | Rupees |
| ---: | --- | --- | ---: | ---: |
| 6,512 | Overworld `$00:$9B` | (139,15) | 20 | 158 |
| 9,213 | Dive passage `$11:$C0` | (48,20) | 12 | 158 |
| 10,267 | Dungeon entrance `$04:$A1` | (80,124) | 12 | 158 |
| 12,060 | Chest barrier `$04:$A0` | (120,74) | 4 | 158 |

The $A0 room stream places nine consecutive `$A6` blocks at cells
`$30–$38`, ending at the solid east wall in cell `$39`. Both formal
horizontal doors open onto the south side. The chest at `$17` is north of that row.
The Java suffix approaches from the east and tries walking, a Feather jump,
and the Hookshot. Link remains south of the barrier and the chest stays closed.
The indoor A chest table specifies 200 rupees for this room. The wallet remains
142 rupees short of Mamu’s lesson.

The separate English DX v1.0 PyBoy probe used the
[first Stalfos room fixture](../../tools/catfish-maw/first-stalfos.py),
redirecting the opening-house exit once to map `$04`, room `$A0`, at (120,104)
with 64 health, Hookshot on A and Feather on B. Each trial began at the same
fixture. Up for 100 frames, or Up for 10 frames followed by Up+B or Up+A for
100 frames, ended at Y=74. A second set staged the exit at (120,74), which
settled at (140,74) after enemy contact. All three holds again ended at Y=74.
The chest tile stayed `$A0` in all six trials. The ROM checks cover the local
barrier and the Java checks cover the connected course.

The 233-command suffix has SHA-256
`c95cf456e593cfda4b7517d75c45ba9928095a6c5c0f7387a5f81b770cb5fe1a`.
The English DX v1.0 ROM has SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
The earlier funded chest and pond inputs retain the hashes recorded above.

### The upper seam and the 200-rupee chest

The [D5 layout](../../LADX-Disassembly/src/data/maps/layouts.asm#L47)
places `$9D` above `$9F` and `$A0` immediately east of `$9F`.
The [room streams](../../LADX-Disassembly/src/data/rooms/indoors_a.asm#L4288)
pair the `$9D` south key door with the `$9F` north key door.
That entrance leads to the upper lane of `$9F`. The three `$0F` floor
cells at `$17–$19` reach its east edge and meet `$A0`'s west floor
at `$10–$11`. The [indoor physics table](../../LADX-Disassembly/src/data/objects/physics.asm#L279)
assigns `$0F` no collision. In `$A0`, pit cells `$12–$15` separate the
entry from the chest at `$17`, which the Hookshot can grab.

The [PyBoy probe](../../tools/catfish-maw/upper-chest.py) redirects the
opening-house exit once to `$04:$9D` at (80,102). The stage has 64 health,
Hookshot on A, Feather on B and 158 rupees. It initializes one Small Key in
both the current and saved D5 buffers. From there, controller input spends
the key, enters `$9F`, walks south to Y=23 and crosses east through the
upper seam. After lining up at (18,26), the Hookshot pulls Link across the
pit. He walks below the chest and opens it facing north.

| PyBoy frame after staging | Room | Position | Rupees |
| ---: | --- | --- | ---: |
| 106 | `$04:$9F` | (80,16) | 158 |
| 241 | `$04:$A0` | (11,23) | 158 |
| 328 | `$04:$A0` after the pull | (102,25) | 158 |
| 737 | `$04:$A0` with chest bit `$10` set | (120,42) | 358 |

The [connected Java suffix](../../java/src/test/resources/catfish-maw/mamu-funds-upper-chest.txt)
branches at the funded D5 entrance checkpoint (frame 10,267 of
`mamu-funds-d5.txt`). It crosses southern `$A0` on the way to the lower
door into `$9F`. An enemy hit in `$9F` forces one normal Continue, which
keeps the 158 rupees and the earned equipment. On the second pass, Link
walks north inside `$9F`, crosses the upper seam, and uses the earned
Hookshot to reach the chest. Manbo's Mambo returns Link to the entrance
with 358 rupees. He then takes the normal exit into the water in `$D9`.
The route stops there with the lesson price covered.

| Java suffix frame | Checkpoint | Position | Health | Rupees |
| ---: | --- | --- | ---: | ---: |
| 1,221 | Lower `$04:$9F` entry | (149,83) | 4 | 158 |
| 2,056 | Continued at `$04:$A1` | (80,124) | 40 | 158 |
| 3,133 | Upper `$04:$9F` lane | (126,26) | 28 | 158 |
| 3,227 | Upper `$04:$A0` entry | (10,26) | 28 | 158 |
| 3,560 | Hookshot landing | (102,25) | 28 | 158 |
| 4,033 | Chest open and dialog closed | (120,42) | 28 | 358 |
| 5,018 | Mambo return to `$04:$A1` | (80,124) | 28 | 358 |
| 5,183 | Overworld `$00:$D9` | (88,88) | 28 | 358 |

The 76-command Java suffix has SHA-256
`cef7759ae4876333eb269c1bfd381b7f54834006e6f6f7f9ade56616af983e9e`.
Its `buttons frames` serialization has SHA-256
`6eb221df2605681b23ddc6b27d06f2d89886b5c4dd9d895555dbe9bed7f672b4`.
The PyBoy probe has SHA-256
`0f02aaef1e5fa111e7694d4182b3044a160e18a9ebafd9b0d99bc887e453c4bd`
and uses the same English DX v1.0 ROM hash recorded above.

```sh
python tools/catfish-maw/upper-chest.py "$ROM"
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.earnsMamuFundsThroughCatfishMawUpperSeam' \
  --tests '*CatfishMawRouteTest.carriesFaceShrineFundsToCatfishMawChestBarrier')
```

### Funded route to the Signpost Maze entrance

The [Java continuation](../../java/src/test/resources/catfish-maw/mamu-maze-approach.txt)
starts at the funded `$D9` exit with 358 rupees and Manbo’s Mambo selected.
It dives through `$11:$C1 → $C0` and surfaces outside the enclosure. In
`$D8`, Link swims around the cliff to the low approach, goes north onto
dry ground and plays Mambo. The route adapts the pond-to-Mabe inputs from
[the grave approach](../../java/src/test/resources/catfish-maw/rooster-grave.txt),
then heads east through `$93 → $94` and south through `$A4`. It includes a
Continue after enemy contact on the lake shore and another on the forest
approach. Both keep the earned rupees and equipment. The only staged state
is the original D5 setup.

| Suffix frame | Java checkpoint | Position | Health | Rupees |
| ---: | --- | --- | ---: | ---: |
| 2,394 | Dive passage `$11:$C1` | (80,89) | 28 | 358 |
| 3,205 | Outside the enclosure in `$00:$D9` | (40,96) | 28 | 358 |
| 16,014 | Manbo’s Pond `$00:$45` | (56,96) | 32 | 358 |
| 32,376 | Mabe Village `$00:$92` | (20,128) | 16 | 358 |
| 40,608 | Signpost Maze entrance `$00:$B4` | (120,15) | 12 | 358 |

The 529-command recording has SHA-256
`43d29fa73c526ee09dfa7f41308997b90c036ed69e3beedc57c9fe343c81668f`.
The two-column `buttons frames` input stream has SHA-256
`f78917dbeb58276a90a559eac5dae32f3a198979f42095fd26c7feb941429b04`.

The earlier staged English DX v1.0 comparison covered the `$D9` dive and
surface warp. The [Signpost Maze and Mamu evidence](eagles-tower-encounters.md#signpost-maze-entrance-to-mamu)
covers the sign dialogs, stair trigger and lesson in separate staged probes.
The original ROM also reproduced the northbound `$B4` Feather crossing
from (111,85) to (124,46). These comparisons use independent starting
states. The route from the funded D5 exit was replayed in Java.

The approach recording ends on the north side of the pits in `$B4`.
The first southbound Feather probes landed short and returned north after
pit damage. They left the first sign unread and the wallet at 358.

### Southbound crossing and the first four signs

The [new controller suffix](../../java/src/test/resources/catfish-maw/mamu-maze-crossing.txt)
joins the approach at its final frame. The [B4 object stream](../../LADX-Disassembly/src/data/rooms/overworld_b.asm#L1479)
places a hookable sign (`$D4`) at cell `$45`. It has no liftable rock
(`$20`) across the pits. Staged southward Hookshot trials on the north
side of that sign did not produce a usable crossing. The east lane near
X=120 gave Link room to start charging on solid terrain and carry the
Boots' speed into a Feather jump. Once south of the pits, Link enters
`$C4`, goes around the ledges via `$C5`, and returns to the first sign
from below with Hookshot and Feather equipped.

| Crossing suffix frame | Java checkpoint | Position | Rupees |
| ---: | --- | --- | ---: |
| 155 | Boots equipped in `$B4` | (120,15) | 358 |
| 226 | Charged launch in `$B4` | (120,48) | 358 |
| 321 | South of the pits in `$C4` | (120,20) | 358 |
| 901 | Below the first sign in `$C4` | (88,122) | 358 |

The 53-command suffix has SHA-256
`57205164fed61c3fbed93280ec52725c3a5bca53ba427f7fd922677b4e1afd01`.
Its two-column `buttons frames` stream has SHA-256
`ff08390eed987524c9330931dfbff961c316bdeaa1b613dc762fb14055d2e253`.
The preceding approach recording retains its earlier hash.

A separate PyBoy 2.9.0 run on English DX v1.0 redirected the opening-house
exit to `$00:$B4`, cleared the room actors, and set Link to (120,42)
facing south with 24 health, Boots on B and Feather on A. It held B
for 36 frames before pressing A for one frame, continued holding B for
26 more frames, idled for 18, held Down for 55 and idled for 70.
No state was written after staging. The run reached (120,46) at launch,
(120,104) after landing and `$00:$C4` at (120,15) without losing
health. The five `frame room x y health` rows, including the intermediate
frame 63 at (120,93), have SHA-256
`9333d299f5bbf967ab8a5a9abfe37668582b5b00b26d72c45aec35b55117b7a6`.
This probe covers the southbound pits and room transition. The funded Java
replay retains the Moblin and uses the existing branch's health and inventory.

The joined Java replay reads the first four signs in order. It checks the
dialog text against the ROM, uses the Hookshot and Feather to cross west
from `$D5`, then equips the earned Bracelet to clear the rock by sign four.

| Sign | Room/cell | Dialog | Position after dismissal | Health |
| ---: | --- | --- | --- | ---: |
| 1 | `$C4/$65` | `$1AB` | (88,131) | 12 |
| 2 | `$C5/$64` | `$1A9` | (72,122) | 12 |
| 3 | `$D5/$54` | `$1AC` | (72,106) | 8 |
| 4 | `$D4/$52` | `$1AA` | (40,106) | 8 |

The joined checkpoint has 358 rupees, song flags `$02`, and Manbo's Mambo
selected. At that health, the existing eastbound return over the `$D4`
pit and a trial that turned west eight pixels farther north both ended
with zero health before sign five. The low-health replay ends after sign four.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.readsFirstFourMazeSignsWithEarnedCatfishMawFunds' \
  --tests '*SignpostMamuRouteTest')
```

### Heart detour and the funded lesson

The purchase branch shares the original joined D5 setup and inputs
through approach frame 31,740, at `$00:$A0 (108,15)`. The
[heart detour](../../java/src/test/resources/catfish-maw/mamu-maze-hearts.txt)
lifts the three bushes in cells `$26`, `$25` and `$24` with the
Bracelet and collects the [room's buried hearts](../../LADX-Disassembly/src/data/entities/overworld.asm#L753).
Link returns to the same position with 40 health, up from 16, and 358
rupees. The longer visit changes the enemy phase on the approach.
At the original input stream's frame 39,542 in `$A4`, the branch uses a
[shorter path past the Octoroks](../../java/src/test/resources/catfish-maw/mamu-maze-a4.txt).
It rejoins the original pit crossing at `$B4 (120,15)` with 36 health.
The approach and crossing recordings used by the eight-health sign-four
test retain their original hashes.

| Recording | Commands | Frames | File SHA-256 | Two-column input SHA-256 |
| --- | ---: | ---: | --- | --- |
| A0 heart detour | 30 | 519 | `4928de065199d0f17f4b09580af37d8c9c0756c3500b780925db39b5327aaccf` | `e255c4ab1bb349b4e3ab8d32f8bf3f56e6765932b9efffc24acaaae966f2e926` |
| A4 replacement | 8 | 298 | `0295d19d8a2d40a3f7536a53556fbe759aa0ec8cb9fb2a17e04f34b55337a3f5` | `56d91b40e6b661124f4c9d7b99212c767a4db882f0017af83c3cf331870d27a1` |

The original crossing ends at `$C4 (82,122)` on this branch. Three more
Right frames line Link up below sign one at (88,122). The combined
`buttons frames` stream from the funded D5 exit through that alignment
contains 610 commands and 41,263 frames. Its SHA-256 is
`41ea11671197de546456aac9f5803fd67e0815fc0566021e1929d5c3c8d5c82a`.

The healed branch reaches sign four with 32 health. Link uses the
original eastbound Hookshot crossing, then heads north on the east side
of `$D4` and crosses west along the shallow-water lane. In `$D5` he
recovers from the Zol's knockback after sign seven before lining up for
sign eight. The subsequent waypoints and lesson run in the shared
[Signpost replay](../../java/src/test/java/linksawakening/app/SignpostMamuRouteTest.java).
The integrated Java source has SHA-256
`da496e0f8016da92c51b2329e38dfc5c74be026f05299c1d8aa32f4ae6cb88ed`.

The connected test reads all fourteen signs, enters `$11:$FB` through the
revealed stairs, and accepts Mamu's offer. The wallet falls from 358 to 58.
After the award and farewell, the wallet remains at 58, song flags are
`$03` (Manbo's Mambo and the Frog's Song of Soul), and the selected song is
the Frog's Song at index 2. All inputs after the original D5 setup are
ordinary controller inputs.

The English DX v1.0 reference evidence covers the staged pit crossing
above, the sign dialogs and stair trigger, and the lesson offer,
performance and song award. The funded replay is an uninterrupted Java
session from the joined D5 setup through the purchase.
[Staged signs and stairs](eagles-tower-encounters.md#signpost-maze-entrance-to-mamu)
· [Staged lesson](eagles-tower-encounters.md#learning-the-frogs-song-from-mamu).

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.revivesRoosterWithEarnedCatfishMawFunds' \
  --tests '*CatfishMawRouteTest.readsFirstFourMazeSignsWithEarnedCatfishMawFunds' \
  --tests '*SignpostMamuRouteTest.carryFrogsSong*')
```

### Funded lesson through the Mabe grave exit

The connected replay leaves Mamu’s cave at `$00:$D4 (136,48)`. Link
equips the Ocarina, selects the previously learned Mambo in the inventory
popup, and plays it to reach `$00:$45 (56,96)` with 58 rupees and both
song bits still set. He equips the earned Powerful Bracelet on A and
Roc’s Feather on B for the forest approach.

The [pond-to-Mabe recording](../../java/src/test/resources/catfish-maw/mamu-pond-to-mabe.txt)
reuses the earlier pond approach through Tal Tal Heights. With eight
health units on the return from Mamu, the unmodified forest recording
stalls after enemy contact in `$42` and a Continue. The new recording
uses that Continue to resume at the pond with 40 health and takes the
southwest forest route through `$52 → $62 → $61 → $60 → $70 → $80 → $90`
before rejoining the approach to Mabe from `$A2`. The wallet still holds
58 rupees at `$00:$92 (20,128)`.

The 106 commands cover 5,763 frames. The annotated file SHA-256 is
`ec5f83d91fc32f2d38f44087c1b8571d00ce76620cae737e3f640865991a3f4a`.
The two-column input stream SHA-256 is
`faafa88816b88a8f2a9062ff834fa5f23a565a70b19546437664f72cc07054ac`.

| Java checkpoint | Observation |
| --- | --- |
| Vane and stairs | The village status gains bit `$20`. Link reaches the dormant skeleton in `$1F:$E4 (88,83)`. |
| Song and revival | Link steps back to (88,91) to avoid the revival bomb, selects the Frog’s Song in the popup and plays it on B. Dialog `$16D` precedes the follower flag. After dismissal the grave status gains bit `$20`, the skeleton is gone and one active rooster is present. |
| Lift and exit | Up and the Bracelet lift the rooster at (88,79) with positive Link height. Link releases it, exits through `$F4` and returns to Mabe at (88,82) with an active rooster, both song bits, the Frog’s Song selected and all 58 rupees. |

All Java travel, recovery, equipment changes and song playback use
controller input after the original D5 setup. The route ends at the
grave exit with four health units.

The English DX v1.0 PyBoy comparison used two independent starts from
a fresh file with the house exit redirected. At Mamu, the staged wallet
held 358 rupees and the learned song mask was `$02`. The paid lesson
left 58 rupees, song mask `$03` and selection index 2. After the ordinary
exit to `$D4 (136,48)`, the probe selected Mambo in RAM and played B,
reaching `$45 (56,96)`. The village probe staged (88,104), level-two
Bracelet on A, Ocarina on B, song mask `$03`, Frog’s Song selected and
58 rupees. Holding Up opened the vane and reached `$E4` on frame 274.
After playing B, the spirit appeared on frame 186, the bomb on 898
and the award dialog on 1058. Dialog dismissal set the follower flag
and grave status bit; Up and A lifted the rooster to height 21. A
release and the south exit returned to `$92` with an active rooster
and 58 rupees. The comparison covers those milestones. The forest leg
runs in the connected Java replay.

### Funded grave exit through the Bird Key

The [onward controller suffix](../../java/src/test/resources/catfish-maw/mabe-to-bird-key.txt)
joins the funded D5 replay at the grave exit in `$00:$92 (88,82)`
from `79df691a`. Link has four health, 58 rupees, both songs and the
revived rooster. He selects Mambo, flies north over the `$44` pits,
and takes the upper approach through `$34–$36`. A Continue after
enemy contact in `$25` restores 40 health at the pond. Link repeats
the approach, equips the sword, and clears the rocks toward `$17`.
A second Continue follows a failed flight through the `$B6` enemies.
After re-entering the cave he takes the east walking lane at Y=74.

| Suffix frame | Connected Java checkpoint |
| ---: | --- |
| 3,853 | First Continue reaches `$45 (56,96)` with 40 health and the rooster. |
| 8,327 | The `$17` door reaches `$0A:$B6 (80,124)` with 16 health. |
| 10,750 | The sword changes the `$B7` crystal at cell `$25` from `$DD` to `$0D`. |
| 12,914 | The Feather jump reaches the enclosed shelf via `$BB`. Link re-enters, dashes through `$BC` with the Boots, and reaches the eastern shelf at `$18 (136,18)`. |
| 15,056 | Link swims past the active waterfall, climbs the `$1C` ladder, crosses the upper bridges and enters `$0A:$7E (96,124)` with eight health. |
| 17,343 | After flying through `$7D`, `$7B` and `$7A`, Link receives the Bird Key at `$0A:$7A (74,59)`. The key count is one, the collection bit is set, and the rooster is active. The recording stops at the award dialog. |

The 460 commands use ordinary inputs after the verified grave exit.
The annotated suffix SHA-256 is
`c6aa19548d63c405b1e0bba12266d54602eaf8fb653496fadb2b919729c38ca5`.
The two-column input SHA-256 is
`2a26277229a1bff3f9121b65137ea7a3e09cf40708f1f9a602979e06d8491489`.
The English DX v1.0 ROM SHA-256 is
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.

The [staged room-$17 driver](../../tools/rooster/bird-key-from-room-17.py)
in PyBoy 2.8.1 reproduces the crystal cut, the two `$18` exits and the
Bird Key award with the waterfall drained. Its separate `--undrained-bridges` run
reproduces the swim to `$1C`, the ladder and the westbound arrival in
`$0A`, then follows a different route. The Mabe departure, both
Continues and the joined undrained route through the key are Java evidence.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.collectsBirdKeyAfterFundedCatfishMawRoosterRevival')
```

### Funded Bird Key pickup through Eagle’s Tower entry

The [post-pickup recording](../../java/src/test/resources/catfish-maw/bird-key-to-eagles-tower.txt)
starts at the award dialog in `$0A:$7A (74,59)` with eight health and the
rooster earned in the funded revival. The preceding recording from
`be2c60d2` is unchanged. The test continues in the same Java session
using controller input through the Eagle’s Tower title.

The [staged room-$17 return route](eagles-tower-encounters.md#bird-key-cave-exit-through-eagles-tower-entry)
supplies the room sequence. The funded replay uses additional flights
over the `$0B` bridge, through `$F9–$FA` and `$80–$82`, and past
the `$8E` and `$0F` enemies. Releasing the rooster at the `$86→$87`
seam costs four health to the pit. Link lifts it again and keeps those
four health through entry.

| Suffix frame | Connected Java checkpoint |
| ---: | --- |
| 3,518 | Exits `$7E` at overworld `$0A (120,112)` with the Bird Key and rooster. |
| 6,681 | Exits `$FA` at the eastern shelf of `$1D (120,80)` with eight health. |
| 11,400 | Link is airborne with the rooster at `$0A:$87 (92,131)`. |
| 12,754 | Exits `$8E` at the tower ridge in `$0F (72,80)`. |
| 13,250 | At `$0E (36,97)` beside the rock at cell `$51`, with the keyhole at `$41` and layout bit `$10` clear. |
| 14,045 | After pulling and throwing the rock and pushing into the keyhole, Link is at `(24,90)`. Bit `$10` is set, cell `$25` is door `$E1`, and cells `$35` and `$45` are ladder `$77`. |
| 14,678 | In D7 after dismissing the title, at indoor `$06:$0E (80,124)` with four health. The opened layout, Bird Key and rooster flag persist. The rooster entity is absent indoors, as expected from the [follower loader](../../LADX-Disassembly/src/code/bank1.asm#L2052). |

The 292 commands use the English DX v1.0 ROM identified in the previous
section. The annotated recording SHA-256 is
`00bcdd932965a2984105d3526f537c692ed522bf3dc5395c6b850c965a949d4a`.
The two-column input SHA-256 is
`cd97c47237d21300db8708fa603edb6415432044d3d3f0930262d07cf2d2d320`.
This connected run is Java evidence. The available original-ROM
comparison starts from staged room `$17` and covers shared checkpoints
through the eastern shelf of `$1D`.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.entersEaglesTowerWithTheFundedBirdKeyAndRooster')
```

### Funded Eagle’s Tower entry through the Mirror Shield

The [controller suffix](../../java/src/test/resources/catfish-maw/eagles-tower-mirror-shield.txt)
starts in `$06:$0E (80,124)` after the unmodified `947308b8` entrance recording.
It inherits four health, the Bird Key, the rooster flag, and the equipment
and dungeon rewards of the funded Java session. The test uses the existing
prefix setup. From tower entry it only sends controller inputs, including four
Game Over Continues. The opened north door in `$10` persists through the last
Continue.

The [staged D7 shield route](eagles-tower-entrance-route.md#mirror-shield-pickup-in-1a)
provides the west-gate, crystal, upstairs return and chest approach. Here Link
uses the Pegasus Boots in the spike hall, goes through the timed gate without
carrying the ball, and hits the first-floor crystal with the Hookshot from the
west aisle. The last A press opens the chest.

| Suffix frame | Connected Java checkpoint |
| ---: | --- |
| 1,551 | The first Continue restores 40 health at the D7 entrance. |
| 6,004 / 6,385 | Picks up the Small Key in `$10`, then spends it to enter `$0C`. |
| 6,538 | Reaches the closed chest's stair landing in `$1A (104,48)`. |
| 10,657 | Continues at the entrance after running out of health in the `$08` pits. |
| 13,894 | Walks across the lowered blocks at the west edge of `$08 (6,96)` after the Hookshot strike. |
| 15,265 | Lands in `$0B (40,64)` on the return from upstairs. |
| 16,567 / 16,876 | Revisits the closed chest landing and anchors the Hookshot to cross to `(72,47)`. |
| 16,923 | Opens the chest from `(56,58)` with eight health. Cell `$23` changes to `$A1`, room bit `$10` is set, and shield level rises to 2. |

The 395 commands use the English DX v1.0 ROM identified above. The annotated
suffix SHA-256 is `76cc6ee9c7bb86bb4c0fe4a26140436dc0c3aa9e2b22b8ad4a786cc820389d59`.
The two-column input SHA-256 is
`aac10f8479c60196ceb8c9666b844c336a7c7be5ba655f346ad0578d879abd22`.
The linked original-ROM comparison uses the separately staged D7 route.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.collectsMirrorShieldFromFundedEaglesTowerEntry')
```

### Funded Mirror Shield through tower collapse

The [controller suffix](../../java/src/test/resources/catfish-maw/eagles-tower-collapse.txt)
starts at the open Mirror Shield chest in `$06:$1A (56,58)` from `4286183c`.
It stays in the funded Java session and uses ordinary controller inputs,
including Game Over Continues and Mambo returns to the entrance. The route
uses the opened north door, timed west gate and first-floor crystal.
After placing the ball north of the card-room barrier, Link matches the cards
and returns through `$1B` and `$17` to keep the closed chest available for the
Hookshot crossing.

| Suffix frame | Connected Java checkpoint |
| ---: | --- |
| 3,199 | Continues at the D7 entrance with 40 health and the Mirror Shield. |
| 14,726 | First pillar down in `$15`. |
| 46,305 | Second pillar down in `$14`. |
| 47,910 | Third pillar down in `$19`. |
| 58,503 | A closed chest appears in `$1C`, with the ball parked at (89,11). |
| 63,229 | Fourth pillar down and the collapse cinematic active in `$18`. |
| 63,791 | Gameplay resumes in `$06:$18 (84,112)`. All four pillar room bits and D7 collapse bit `$04` are set. |

A Zol depleted Link’s last four health during the final pillar sequence.
The recording stops at the committed collapse, before another Continue.
The 1,323 commands use the English DX v1.0 ROM identified above. The
annotated suffix SHA-256 is
`66ae8633c5d57d3a395844407ae38371bb68f53593d72a2ae8933dc264fbecd4`.
The two-column input SHA-256 is
`73253a789a99454bacff15c6cd2f672a950e6acc7147583c6db3fe06685828a3`.

PyBoy 2.8.1 passed the [staged D7 routes](eagles-tower-entrance-route.md)
with `--mirror-shield` through the chest at frame 14,699 and `--cards` through
four pillar breaks, nine collapse state checkpoints, and six quantized
picture hashes. The staged cards run sets the collapse bit at frame 28,343.
The connected route from the funded chest, including its Continues and
Mambo returns, was exercised in Java.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.collapsesFundedEaglesTowerAfterMirrorShield')
```

### Funded tower collapse through the Nightmare Key

The [Nightmare Key suffix](../../java/src/test/resources/catfish-maw/eagles-tower-nightmare-key.txt)
begins at the zero-health collapse endpoint of `bcbe5380` in `$06:$18 (84,112)`.
It accepts the default Continue and keeps playing the same funded Java session.
The recording includes retries at the spike hall, western stairs and `$1D`.

| Suffix frame | Connected Java checkpoint |
| ---: | --- |
| 528 | Continue settles in `$06:$0E (80,124)` with 40 health, the Mirror Shield, collapse bit `$04` and pillar bit `$20` in all four rooms. |
| 29,961 | Reaches the upper stair landing in `$2A (136,32)` after lowering the crystal in `$1D`. |
| 30,702 | Grim Creeper's introduction opens in `$28`. |
| 32,375 | Grim Creeper is gone, the room clear bit is set and the shutter is open. |
| 33,374 | Both blocks are in place and the Nightmare Key chest is revealed in `$24`. |
| 33,780 | Opens the chest from (136,58) with 16 health. Both the current and persistent D7 Nightmare Key flags are set. |

The 833-command annotated suffix SHA-256 is
`e39aeab8ea85017f120a8c14aee076bee8fd143c422bf15a8f68a3d8ba3b323b`.
The two-column input SHA-256 is
`89c21594aea3855d1b28c41f8acbd7308bc77892d6a6292d8c9fce1eff274774`.

PyBoy 2.8.1 on English DX v1.0 reproduced the Grim Creeper clear at frame
39,818 and the key award at frame 40,884 in the
[separately staged D7 route](eagles-tower-entrance-route.md#post-collapse-return-to-hinox-and-the-nightmare-key).
The funded Continue and its retained Mirror Shield and pillar bits were
verified in the connected Java replay.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.earnsNightmareKeyAfterFundedEaglesTowerCollapse')
```

### Funded Nightmare Key through the Organ exit

The [controller suffix](../../java/src/test/resources/catfish-maw/eagles-tower-organ-exit.txt)
starts at the open Nightmare Key chest in `$06:$24 (136,58)` from `fd6bd1a5`,
with 16 health units, zero Small Keys, nine heart containers, the Mirror
Shield and the rooster follower flag. It plays forward in the same funded
Java session. Goombas deplete Link’s health during the first approach.
Continue restores 40 health at the entrance, and the Grim Creeper warp
returns Link to `$28` with the Nightmare Key and Mirror Shield.

Java’s first Hookshot hit took Evil Eagle from 12 to 10 HP. Before the fix,
later passes left it at 10 HP through suffix frame 24,015. The ROM decrements
the bird’s hit cooldown in its own active handler at `$05:5B78`. Java’s
shared countdown skips an entity while generic projectile recoil is active.
The bird handles its own recoil, so its handler now advances the cooldown
when the shared clock has skipped it.

| Suffix frame | Connected Java checkpoint |
| ---: | --- |
| 3,918 | Continue settles in `$06:$0E (80,124)` with 40 health, the Nightmare Key and the Mirror Shield. |
| 5,126 | Reaches `$2B` through the Nightmare door and sets the north-door bit in `$2D`. |
| 6,739 | The rider’s introduction opens in rooftop room `$E8`. |
| 9,346 / 11,328 | Hookshot hits reduce Evil Eagle to 10 and then 8 HP. |
| 13,924 | The sixth Hookshot hit defeats Evil Eagle. Link has eight health and the Mirror Shield equipped. |
| 15,042 | The falling heart raises the maximum from nine to ten containers, restores 80 health and sets clear bit `$20` in `$E8` and `$2E`. |
| 16,049 / 17,521 | Award dialog `$106` and hint dialog `$156` open in `$2C`. Instrument bit `$02` is set and the rooster flag remains set. |
| 17,616 / 17,617 | The rooster flag is still set after the hint closes. It clears on the next frame as the Organ entity unloads, with Link still in `$2C`. |
| 17,770 | The ordinary instrument exit settles in overworld `$0E (88,50)` with the Organ, 80 health, the Mirror Shield and the rooster flag clear. |

The 301-command annotated suffix SHA-256 is
`470cfc08e7270fa74d63c95135efc95927f2efc81184be7d582e45e017d9ec1b`.
The two-column input SHA-256 is
`3a56439109a854c418a9e0317885c4149f5a35d1e8649332651303a4d69ba76b`.

The [staged English DX v1.0 route](eagles-tower-entrance-route.md#rooster-departure-at-the-organ)
passed again on PyBoy 2.8.1. It defeats Evil Eagle at frame 49,943, collects
the heart at 51,207, awards the Organ at 52,098, clears the rooster flag in
`$2C` at 53,672 and lands in overworld `$0E (88,50)` by 53,818. Those
frames start at the staged dungeon entrance. The ROM setup uses a level-one
shield and its own inventory, health and controller timings. This comparison
covers progression milestones and the follower clear before the warp.
The funded route stays on the rooftop platform. An exploratory attempt
that walked off the west edge continued falling below the playfield in
`$E8` and then `$F8`.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.exitsFundedEaglesTowerWithTheOrganAndMirrorShield')
```

### Funded Organ exit through Turtle Rock entry

The [controller suffix](../../java/src/test/resources/catfish-maw/organ-exit-to-turtle-rock.txt)
continues the same funded Java session from the ordinary Organ warp at
`7027986b`, replayed on develop with the west-edge fix `31642bd4`. At
overworld `$0E (88,50)`, Link has 80 health, the Organ, the earned level-two
Mirror Shield and Hookshot, his level-one sword, flippers, the Ocarina and one
bomb. The rooster flag is clear and the opened tower layout bit `$10` is set.
The Ocarina's learned mask is `$03`. Manbo’s Mambo is selected at index 1,
so the suffix selects the already learned Frog’s Song at index 2 through the
inventory at Turtle Rock.

The suffix follows the eastern passages from the
[D7 overland recording](../../tools/eagles-tower/tal-tal-overland-java.tsv),
including the Feather jump in `$0A:$82`, and uses the
[Signpost route’s western approach](tal-tal-flame-shooter.md#connected-signpost-maze-replay-through-turtle-rock-entry)
for the water, ladders, Hookshot anchors and western caves. It opens the
flame cave with the last bomb, uses the raised Mirror Shield, and fights
with the level-one sword after playing Frog’s Song. The same session runs
on controller inputs through the D8 title, with no Continue in this suffix.

| Suffix frame | Connected Java checkpoint |
| ---: | --- |
| 38 | Descends the opened tower ladder to `$0E (88,88)` with 80 health. |
| 1,906 / 3,091 | Leaves the eastern cave passages at `$1E (56,16)` and `$1D (24,48)`. |
| 3,680 / 6,429 | Climbs the ladder to `$0C (53,102)`, crosses the Hookshot bridges and exits the western caves in `$15 (136,64)`. |
| 8,545 / 8,640 | Spends the last bomb at `$13 (88,26)`, opening cell `$05` from `$BA` to `$E1`, then enters `$1F:$FE (112,124)`. |
| 8,930 | Lines up at `$1F:$FE (135,90)` with the Mirror Shield equipped on B and 44 health. |
| 9,099 / 9,100 | Blocks the flame at `$1F:$EE (135,72)` on shield tick 169 and observes the two fragments on tick 170. |
| 9,351 / 9,671 | Reaches `$1F:$EE (96,39)` at unchanged health on shield tick 421, then exits to `$03 (72,80)`. |
| 10,897 / 10,899 | At `$10 (88,80)`, Link has 36 health, the sword on A and the Ocarina on B. Frog’s Song raises the head from 1 to 16 HP. |
| 12,604 | Sixteen sword hits defeat the head. It is gone, `$10` has clear bit `$20` and Link has 28 health. |
| 12,913 | Settles at the D8 entrance `$07:$5D (80,124)` with 28 health, the title dialog and the retained Organ, Mirror Shield and songs. |

The 428-command annotated suffix SHA-256 is
`8ad341c078f22bfc94ea1562033fc4e52ae70a3997ffa729f38883f38441ca2d`.
The two-column input SHA-256 is
`2d1beb43ec9b53097c20d3905189d5ba23cb35e04cf7610f48bf95c02cd86edb`.

PyBoy 2.8.1 on English DX v1.0 reproduced the cave and fight milestones in
separate staged runs. The [cave driver](../../tools/flame-shooter/overland-entry.py)
entered at `$1F:$FE (112,124)`, blocked and split the flame on the same
shield ticks, and crossed at `(96,39)` with its starting 72 health.
A local variant started at `$13 (88,26)` with one bomb, held A for two
frames, waited 185 frames and observed room status bit `$04` and zero
bombs. It used 23 Right frames to align in `$FE` and reproduced the same
crossing checkpoints. The [head driver](../../tools/flame-shooter/head.py)
staged the sword and Frog’s Song at `$10 (88,80)`, counted 16 single-HP
hits, cleared the head on tick 1,768 after the song and entered `$07:$5D`
with 24 health. The staged checks cover the local gameplay outcomes. The
Organ-to-D8 connection and its retained save state were exercised in Java.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*CatfishMawRouteTest.entersTurtleRockFromTheFundedOrganExit')
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*EaglesTowerEncounterTest.westEdgeFallLandsOnLowerBalconyAndLinkCanUseDoorway' \
  --tests '*FlameShooterCaveTest' --tests '*TurtleRockEntranceTest')

python tools/flame-shooter/overland-entry.py "$ROM"
python tools/flame-shooter/head.py "$ROM"
```

## Funded Turtle Rock to the Thunder Drum exit

The funded session continues from the existing Turtle Rock entrance in
`$07:$5D (80,124)`. The only staged setup is the existing Catfish’s Maw
entrance. All later actions, including the ordinary Continue selections,
use controller inputs on the same file. The new route tests advance the
production simulation without composing gameplay frames. The checkpoints
below record Java state. The separate staged Turtle Rock Java and emulator
replays provide the local encounter references.

Link clears Vire, opens the west and east key paths, and collects the
Gibdo’s key and the room’s bombs and powder. He takes Manbo’s Mambo to the
pond and goes to Mabe. Dusting the raccoon in `$51` restores Tarin. Indoor
Marin in `$92` then teaches the Ballad of the Wind Fish, setting the song
mask to `$07`. The route gets the Shovel and Bow from the shop through
ordinary shop, theft and Continue inputs. The Bow provides the arrow for
the Turtle Rock statue and its Small Key.

Back in Turtle Rock, Link opens the remaining locks and defeats Blaino.
He uses the warp during the trip to the crystal in `$52`, defeats Smasher,
and reaches the Rod chest above Blaino. The Rod lights both `$46` torches
and opens the way through the ice. Link spends the torch key for Cue Ball,
steers the `$32` floor filler to reveal the Nightmare Key chest, defeats
Hot Head with the Rod, and takes the normal Thunder Drum exit.

| Input frames after the D8 entrance | Room and position | Checkpoint |
| ---: | --- | --- |
| 6,441 | `$07:$57 (140,40)` | Vire cleared. |
| 17,281 | `$07:$4C (40,60)` | West Small Key collected. |
| 28,977 | `$07:$58 (42,26)` | East switch pressed before Continue. |
| 36,050 | `$07:$5A (42,58)` | East Small Key collected with the west key retained. |
| 39,124 | `$07:$45 (140,58)` | Bomb refill after spending the first two keys. |
| 43,240 | `$07:$3E (104,26)` | Powder refill and health pickup. |
| 43,832 | `$07:$3E (41,60)` | Gibdo cleared and its key collected. |
| 55,945 | `$00:$51 (107,65)` | Tarin restored with powder. |
| 62,358 | `$00:$92 (40,92)` | Marin starts dialog `$04`. |
| 65,666 | `$00:$92 (40,92)` | Ballad learned and selected. |
| 70,787 | `$00:$93 (72,98)` | Bow owned with 20 arrows. |
| 115,988 | `$07:$41 (40,62)` | Statue Small Key awarded after an arrow hit. |
| 121,919 | `$07:$3F (131,77)` | Blaino cleared, shutters open and warp available. |
| 132,354 | `$07:$52 (71,98)` | Crystal toggled by bombs. |
| 135,880 | `$07:$5B (95,109)` | Smasher cleared and shutters open. |
| 138,028 | `$07:$37 (55,42)` | Magic Rod collected. |
| 144,459 | `$07:$46 (132,58)` | Small Key collected after lighting both torches. |
| 150,712 | `$07:$38 (141,107)` | Cue Ball cleared after spending the torch key. |
| 152,174 | `$07:$32 (136,58)` | Nightmare Key collected. |
| 160,879 | `$07:$34 (80,114)` | Hot Head cleared and its Heart Container collected. |
| 161,344 | `$07:$30 (80,58)` | Thunder Drum awarded and dialog `$107` open. |
| 162,970 | `$00:$10 (88,16)` | Normal instrument exit with the Ballad and seven instrument bits. |

The original setup supplies the first four instrument bits. The funded
route earns the Wind Marimba, Organ of Evening Calm and Thunder Drum.
The funded branch leaves Face Shrine after taking its rupees and before
fighting Facade, so the Coral Triangle bit is still clear at the D8 exit.
The connected replay returns to Face Shrine to earn it before playing
Marin’s Ballad at the Egg.

| Annotated suffix | Input frames | SHA-256 |
| --- | ---: | --- |
| [turtle-rock-keys.txt](../../java/src/test/resources/catfish-maw/turtle-rock-keys.txt) | 43,832 | `884ba0ab7e6c513683421587e366edef045075ae099da6d2fec6fc622110a2c1` |
| [turtle-rock-to-mabe.txt](../../java/src/test/resources/catfish-maw/turtle-rock-to-mabe.txt) | 26,955 | `4f19abdbbf9155ca50839bd9979ce21103c32328284d5db2af14e7bcc79bc545` |
| [mabe-to-blaino.txt](../../java/src/test/resources/catfish-maw/mabe-to-blaino.txt) | 51,132 | `1c8e9eba89918cbf1c5cbf70ed6fa55b44029d8e264860bdc2db99abaa9e5b26` |
| [blaino-to-thunder-drum-exit.txt](../../java/src/test/resources/catfish-maw/blaino-to-thunder-drum-exit.txt) | 41,051 | `2e5b358d310063934824d315f479e77999914675d4299647755b66e08249b6d3` |

## Coral Triangle and the Wind Fish’s Egg

From the Thunder Drum exit, Link returns to Face Shrine on the same file.
He uses the retained room progress to collect keys and ammunition, defeats
Facade with bombs, and takes the Coral Triangle. Its award supplies the
eighth instrument bit. Link restocks arrows and hearts at the Mabe shop
before walking up Mt. Tamaranch and playing the Ballad. The Egg’s door
tiles and permanent overworld status bit change before Link enters.

| Input frames after the D8 entrance | Room and position | Checkpoint |
| ---: | --- | --- |
| 175,021 | `$05:$D4 (80,124)` | Face Shrine reentered. |
| 205,216 | `$05:$C5 (113,112)` | Face Shrine Smasher cleared. |
| 232,955 | `$05:$C7 (108,45)` | Dodongo Snakes cleared. |
| 257,980 | `$05:$B6 (56,76)` | Face Shrine Nightmare Key collected. |
| 262,568 | `$05:$CD (136,32)` | Ammunition restocked for Facade. |
| 274,105 | `$05:$BC (80,72)` | Facade cleared and its Heart Container collected. |
| 274,396 | `$05:$B5 (80,59)` | Coral Triangle awarded with dialog `$105` and all eight instrument bits present. |
| 277,095 | `$00:$8C (56,64)` | Normal Face Shrine instrument exit. |
| 289,839 | `$0E:$A1 (92,96)` | Arrow purchase brings the total to 25. |
| 292,320 | | Restocked to 96 health and 25 arrows, with 35 rupees left. |
| 295,849 | `$00:$06 (88,74)` | Egg closed with all eight instrument bits present. |
| 299,240 | `$00:$06 (88,74)` | Egg opened after playing the Ballad. Door tiles `$C1/$CB` and room status bit `$10` verified. |
| 299,547 | `$08:$70 (80,124)` | Egg entered with six Magic Powder and 25 arrows. |

| Annotated suffix | Input frames | SHA-256 |
| --- | ---: | --- |
| [thunder-drum-exit-to-coral-triangle.txt](../../java/src/test/resources/catfish-maw/thunder-drum-exit-to-coral-triangle.txt) | 114,125 | `793f34d39deb1b62382d03a38bb3984fdcfa601e3c86053745a8433884101309` |
| [coral-triangle-to-wind-fish-egg.txt](../../java/src/test/resources/catfish-maw/coral-triangle-to-wind-fish-egg.txt) | 22,452 | `5e65b32475e6d1c9b0ede421d0e8aa32b154c3ee8619b031a52d70d743ba634f` |

## Final Nightmare and THE END

The file uses the unread-clue maze. The arena sequence uses three doses
of Magic Powder for the opening form, the level-one Sword for Agahnim,
Moldorm and Ganon, and the earned Magic Rod for Lanmola. Link equips the
Bow and Roc’s Feather, lines up below Dethl, and jumps the arm sweeps.
Sixteen upward arrows reduce Dethl from 255 to 239 HP. The final hit leaves
Link with four health units and nine arrows. The death count at the Egg
entrance is retained through the credits.

| Input frames after the D8 entrance | Room and position | Checkpoint |
| ---: | --- | --- |
| 302,051 | `$08:$73 (81,128)` | Eight turns through the maze. |
| 302,375 | `$08:$74 (88,80)` | Final Nightmare dialog `$F5`. |
| 305,094 | `$08:$74 (88,72)` | Three powder doses used and Agahnim active. |
| 309,313 | `$08:$74 (82,98)` | Moldorm form. |
| 310,777 | `$08:$74 (88,54)` | Ganon form. |
| 312,574 | `$08:$74 (95,74)` | Ganon cleared with 20 health units left. |
| 313,075 | `$08:$74 (96,58)` | Magic Rod defeats Lanmola and Dethl appears at 255 HP. |
| 314,012 | `$08:$74 (135,95)` | First arrow hits Dethl. |
| 314,532 | `$08:$74 (135,95)` | Twelfth arrow hits Dethl. |
| 314,848 | `$08:$74 (135,95)` | Sixteenth arrow hits Dethl and opens defeat dialog `$F6`. |
| 315,526 | `$08:$74 (135,95)` | Stairs dialog `$D7`. |
| 315,961 | `$08:$74 (80,18)` | Credits handoff complete at subtype/subscene 1/0. |
| 316,839 / 318,735 / 320,502 | | Owl and Wind Fish dialogs `$CF`, `$D0` and `$D2`. |
| 323,935 | | White transition at 3/2. |
| 328,257 | | Staff roll at subtype 8. |
| 336,980 | | **THE END** at 9/1. |

| Annotated suffix | Input frames | SHA-256 |
| --- | ---: | --- |
| [wind-fish-egg-to-the-end.txt](../../java/src/test/resources/catfish-maw/wind-fish-egg-to-the-end.txt) | 37,433 | `a7767bfa6d8d59b579ca1bba3d80693f5985b3642a8d1ec711d2e70a4f74527e` |

The terminal Java display buffer has `Arrays.hashCode` value `1921524723`.
The full funded connection is verified in Java. The prior ROM comparison
uses separately staged encounter and credits runs. [Final Nightmare and
ending evidence](final-nightmare.md#dethl-defeat-through-the-end).

Run the following commands from `java/`.

```sh
./gradlew spotlessApply && ./gradlew spotlessCheck compileJava compileTestJava romFreeTest --warning-mode all --console=plain
LA_ROM=/Users/jamesjohnson/Documents/Personal/LinksAwakening/java/src/main/resources/rom/azle.gbc ./gradlew routeReplayTest --tests 'linksawakening.app.CatfishMawTurtleRockRouteTest' --warning-mode all --console=plain
LA_ROM=/Users/jamesjohnson/Documents/Personal/LinksAwakening/java/src/main/resources/rom/azle.gbc ./gradlew test --warning-mode all --console=plain
```
