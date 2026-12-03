# Eagle’s Tower entrance and pillar replays

Both replays start at the production D7 entrance, map $06 room $0E at
(80,124). The initial inventory includes the previous six instrument flags,
Flippers, Hookshot, Roc's Feather, level-one sword and shield, level-two
bracelet, bombs and eight hearts. Java loads the production warp destination.
PyBoy redirects the opening-house exit to the same warp destination. After
arrival, each run uses one session and only controller inputs. The replays
start with zero D7 keys and zero destroyed pillars.

Link takes the east corridor through $0F, kills the two Like Likes in $10,
picks up the small key and unlocks the door north. The stairs in $0C lead
to $1A. Link crosses north into $16 and lifts the wrecking ball with B.
Each run carries it south into $1A and back to $16, leaves it near the west
blocks, pulls the handle and retrieves the ball before the gate closes.
Link enters $15 with the ball, throws it across the east partition, walks
around the partition, then lifts and throws it again to hit the pillar.
Both runs record one destroyed pillar and set bit $20 in room $15.

| Checkpoint | Java frame | PyBoy frame |
| --- | ---: | ---: |
| Small key collected in $10 | 1752 | 3913 |
| Locked door opened, arrived in $0C | 2185 | 5888 |
| Ball lifted in $16 | 3132 | 6711 |
| Ball carried into $1A | 3812 | 7170 |
| Ball carried through timed west gate into $15 | 5193 | 9358 |
| First pillar destroyed | 6206 | 10696 |
| West passage approach in $15 | 6607 | 10948 |

The input scripts differ, so the checkpoint frames describe route progress.
After a 240-frame pull, both runs measured the handle at (136,72) and the
blocks at (24,48) and (24,96). Both entered $15 carrying the ball at
(149,69). After the successful pillar impacts the ball settled at (24,72)
in Java and (26,65) in PyBoy, from different throw positions.

On the unmodified Java build, the ball thrown west from (32,92) in $16
removed the lower moving block. The ROM assigns all four moving-block
entities the block hitbox and hit immunity in
`data/entities/hitbox_flags.asm`. Java now initializes those same flags.
The entrance replay repeats that throw, checks that both blocks survive
and then uses the timed gate normally.

Link recovered the ball after the first pillar in both runs. Both stopped
at (20,80) with the ball lifted and the raised crystal block $DC at cell
$51 obstructing the west approach to $14. A separate Java attempt to
approach the crystal in $1A from the north stopped at (135,64), short of
the switch at (136,112). The existing staged last-pillar and save/reopen tests also passed at this milestone.

Reproduce from the repository root with
`/tmp/ladx-dungeon-py312/bin/python tools/eagles-tower/entrance.py --rom /path/to/azle.gbc`.
From `java/`, run
`./gradlew test --rerun --tests '*EaglesTowerRouteTest' --tests '*EaglesTowerGameplayTest' --tests '*EaglesTowerPuzzleTest' -Pla.rom=/path/to/azle.gbc`.

- English DX v1.0 ROM SHA-256 `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`
- Java route through the west-exit checkpoint SHA-256 `655993929142ed4bb106b97895bf1bf38dd14211bdbb6c7fdb69735d3710f5ae`
- Initial PyBoy route SHA-256 `5b84740f8eef5f4d5b6e167ae9f11dc598eb2047842883ee88b25ba801843c33`

All 22 opening-house checkpoints completed. The opening route SHA-256 was
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
The Java trace SHA-256 matched the previous baseline
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

## First-floor crystal after the first pillar

The extended English DX v1.0 replay continues from frame 10,948 with the
first pillar destroyed and Link holding the ball. It uses buttons throughout
after the existing entrance setup.

| Frame | Room | Observed outcome |
| ---: | --- | --- |
| 11,122 | `$15` | Link threw the ball west across the pits. It settled at (38,104). |
| 11,332 | `$07` | Link dropped one floor and landed at (104,112). |
| 11,713 | `$08` | Link entered through the upper west opening. Actor `$66` was at (72,96), with the crystal state still zero. |
| 11,974 | `$08` | A downward sword strike changed `wSwitchBlocksState` from 0 to 2. The ball still belonged to room `$15` at (38,104), and the pillar count was one. |

The state change matches the XOR at bank `00:1EF5`. The same PyBoy command
above checks all four milestones. Input SHA-256 through the ROM crystal strike
`f85bd3c8ccc2f2720771eb3c0527ac724d05ba7fe770b9ba62fd0b9dc6752897`.

The extended Java replay continues in the same session from frame 6,607.
It uses Java-specific timings to line up the same throw and approach the
switch from the north. No engine change was needed.

| Java frame | Room | Observed outcome |
| ---: | --- | --- |
| 6,832 | `$15` | The ball settled at (38,104) after the westward throw. |
| 7,042 | `$07` | Link landed at (104,112) after dropping a floor. |
| 7,428 | `$08` | Link entered the upper west opening at (16,49). The crystal was active at (72,96) with switch state `$00`. |
| 7,560 | `$08` | Link struck downward from the pit approach and the switch state became `$02`. The ball remained in `$15` at (38,104) with one destroyed pillar. |

From `java/`, run `./gradlew test --tests '*EaglesTowerRouteTest' -Pla.rom=/path/to/azle.gbc`.
Java input SHA-256 through the crystal strike
`bb02eabb4c5c44b8782f5a3c755cafbda0b417c585adf009dbc5509fe17c4c4e`.

## Return to the ball and break the pillar in $14

The [Java inputs](../../tools/eagles-tower/entrance-java.tsv) and
[ROM inputs](../../tools/eagles-tower/entrance-rom.tsv) continue from the
crystal strike in the same session. Link goes north to $04, west to $03
and up the stairs to $12. From there he goes south into $15, pushes the
block near the west passage, lifts the parked ball with the Bracelet and
carries it west into $14. The crystal remains in state $02 throughout the
return.

Link carries the ball around the east fence via $11 and throws it south
from the northwest alcove in $14. He returns around the east side, uses
Roc's Feather to cross the spikes and drops through the pit into $06.
He crosses west to $05, takes the stairs in $09, and pushes through the
revolving door from $17 into $13. He holds the shield through the flying
tile wave, enters $14 from the west, lifts the ball again and throws it
north at the pillar from nearly the same position in both runs.

| Checkpoint | Java frame | English DX v1.0 frame |
| --- | ---: | ---: |
| North passage to $04 | 7810 | 12165 |
| Stairs in $03 lead back up to $12 | 8161 | 12516 |
| Ball still parked at (38,104) on return to $15 | 8381 | 12737 |
| Ball lifted in $15 | 8593 | 12949 |
| Ball carried into $14 | 8703 | 13059 |
| Ball thrown onto the west floor of $14 | 9552 | 13761 |
| Link lands in $06 at (120,112) | 10340 | 14519 |
| West stairs lead to $17 | 11000 | 15179 |
| Tile wave clears and east door opens in $13 | 13135 | 17314 |
| Ball lifted on the pillar side in $14 | 13356 | 17535 |
| Second pillar destroyed in $14 | 13853 | 18032 |

Both runs verify the pillar count of two, the $20 room-status bit for
both $14 and $15, and the removal of the intact pillar at (88,64).
Java threw north from (87,106) and finished with the ball at (87,111).
The ROM threw from (88,105) and finished with the ball at (88,113).
The earlier throw across the fence settled at (55,111) in Java and
(55,113) in the ROM. Java lost 15 health units while shielding in $13.
The ROM completed the wave without damage. The recordings establish
route and puzzle milestones. Exact collision, damage and timing parity
remain unverified.

The route through the second pillar required no production engine edits.

- Java input SHA-256 through the second pillar `eb344373240375ec0e8ea0243c66030b649b7720c53ab8618654338f12e87456`
- ROM input SHA-256 through the second pillar `4ec1d205ef2ecbe8c968c0b7ff0f1b778a6a6afdedb2ca6afae29dcbe2fc0af9`

## Third pillar in $19

Both recordings continue from their second-pillar checkpoint in the same
session. Link lifts the ball again in room $14 and walks east against the
pushable block at cell $66, toward the pit at $67. Before the fix, Java
retained both tiles and the eastward throw rebounded to (52,112). The
previous Java input SHA-256 for that observation was
`b84c1fa0cda051943d0028a65ca89c967f4c3fd6e588370a7a8e32b6a65e4e64`.

| Checkpoint | Java frame | English DX v1.0 frame |
| --- | ---: | ---: |
| Ball lifted after the second pillar | 13896 | 18075 |
| Source cell clears and block is falling at (120,112) | 14041 | 18220 |
| Block is gone and eastward throw lands at (154,112) | 14169 | 18348 |
| Return to $15 carrying the ball | 14551 | 18730 |
| Enter $19 carrying the ball | 14850 | 18936 |
| Southward throw settles beyond the pit in $19 | 15022 | 19108 |
| Third pillar destroyed in $19 | 15458 | 19544 |

The ROM pushed-block handler seeds the hit-ignore countdown and checks
background physics at bank `03:5295`. Pit and pit-warp physics give the
block falling status $02, which skips writing the settled block and
resolving the push trigger. Java now admits those two destination physics
values and uses the shared entity pit transition after the timed push.
The replay checks that the source becomes $0D, the pit remains $1D and
the falling entity eventually unloads. Focused room tests cover normal
floor settlement and deep-water removal.

In both replays Link equips Roc’s Feather after the eastward throw,
jumps the pit and carries the ball through $15 into $19. The southward
throw lands at (38,111) in Java and (38,113) in the ROM. Link jumps after
it, lifts it and throws north from (68,101) in Java and (73,102) in the
ROM. Both runs end with Link alive, the intact pillar at (72,80) gone,
three destroyed pillars and the $20 bit set in $14, $15 and $19.
Java’s ball finishes at (68,127) and the ROM’s at (73,129). The replay
verifies the connected puzzle outcome through this pillar. Exact motion,
damage and timing parity and the remaining tower route were outside this check.

- Java input SHA-256 `3f71045106023b6e3cd6bf50be82971aa80cad3260f5cf507e95109a8a762721`
- ROM input SHA-256 `a885491ab11ded58f5c2b444a15cc7b98fc0f9d1131dc806dc67791fbdf49486`

## Fourth pillar approach in $1D and $1C

Both inputs continue from the third-pillar checkpoint. The English DX v1.0
recording uses the supplied retrieval sequence and reaches $1D at (73,39)
with 2 health. Java starts the retrieval at (88,81), so its recording
aligns with the ball before jumping and lifting. Both throw south from
(52,64), then leave the ball on the lower floor of $1D.

The detour goes back through $19 and $15, drops to $07, and goes west
through $06 and $05 to the stairs in $09. From $17 it passes through
the Hinox room $1B and the card room $1C. Both runs then enter $1D
from the west, lift the ball again, and carry it back into $1C at y=89.

| Checkpoint | Java frame | English DX v1.0 frame |
| --- | ---: | ---: |
| First arrival in $1D with the ball lifted | 15679 | 19753 |
| Ball settles below the barrier in $1D | 15830 | 19904 |
| Ball lifted again on the lower floor of $1D | 18298 | 22085 |
| Ball carried west into $1C | 18409 | 22241 |
| Java takes card contact and keeps the ball lifted | 18467 | |
| Java reaches the north throw position | 18507 | |
| Ball settles north of the barrier in $1C | 18605 | 22394 |

The ledge throw settles at (51,92) in Java and (51,96) in the ROM.
On the final carry in $1C the ROM walks to (83,79), throws north and
settles the ball at (83,11), with 2 health and three destroyed pillars.

The east card starts at (104,96) in both runs. The Three-of-a-Kind
handler at `06:4931` applies movement and background collision before
dispatching its state. At `06:49AB` and `06:49B7` it draws the duration
and direction for the next movement interval. Java's traced approach
selected north (Y speed −12) and reached (104,94), where the wall stopped
further northward movement. The ROM selected south (Y speed +12) on its
first interval, reached (104,114) by frame 22240, then selected north and
stopped at (104,94) by frame 22336. Java also moved the card east in a
longer wait probe, reaching (107,94) at frame 18601. The observed
stationary position is consistent with the ROM wall response. The two
routes reach the room with different random timing, and Java's random
source uses a fixed scanline input where ROM routine `00:280D` reads
rLY. These observations leave exact random sequence parity unverified.
The route extension required no production gameplay edits.

The original Java input waited 125 frames before walking west and ended
at first contact. The extended replay walks west immediately for 58
frames from (141,89), takes one hit and reaches (119,89) with the ball
still lifted. It continues west for 30 frames during post-hit
invulnerability, then uses `up 10, b 8, none 90`. Link throws from
(89,79) and finishes with 2 health and three destroyed pillars. The
recordings end at the successful north throw in $1C.

- Original Java approach input SHA-256 `b6c4dfc59876667c7f6313aa297b53362b8f000773e35fbc7b0460f60571c187`
- Extended Java input SHA-256 `f45dffcfff291757eeab986623feca0e2410138593ea27e855c15adc8cf7ac96`
- ROM input SHA-256 `177cfed81566c8d00520362b7f732d6c1dd18ad0c9b5a5753deb622cd6a62af4`

## Return through the bomb passages

The recorded detour starts at the verified north throw in $1C. Link
walks around the cards along the south floor, leaves west into $1B,
jumps the pit near the Hinox and takes the north exit into $17. He
loops around the west side of $17 and takes the revolving door north
into $13.

| Checkpoint | Java frame | English DX v1.0 frame |
| --- | ---: | ---: |
| Leave the ball parked and enter $1B | 18839 | 22628 |
| Reach $17 via the north exit of $1B | 19057 | 22847 |
| Return to $13 via the revolving door | 19415 | 23207 |
| Shield approach at the southeast corner of $13 | 19639 | |
| Returning tile wave clears | | 24861 |
| Re-enter $14 | | 25000 |
| Bomb opens the south wall in $14 | | 25480 |
| Enter the west corridor of $18 with the pillar intact | | 25620 |
| Bomb opens the south wall in $18 | | 25924 |
| Re-enter $1C from the north | | 26064 |
| Hookshot retracts without pulling Link across | | 26396 |

The Java replay ends at (140,109) with the shield equipped and 2 health.
In a probe, holding the shield for the next 1,450 frames exhausted
Link's remaining health during the returning wave. The recorded test
checks the live approach. The ROM cleared the wave with 2 health
by shielding upward from (140,110). The probes establish a difference
in outcome for these inputs. They leave the cause of the Java damage
and whether another shield position succeeds open.

The ROM opened the two passages at cell $72, first in $14 and then in
$18. The passage at cell $02 in $1C leads to the west ledge. At (44,48),
the eastward Hookshot launched and retracted without pulling Link.
Cell $28 was still floor, with all three cards active below the
barrier. The Three-of-a-Kind match handler at bank `06:49D4` checks
all three stopped cards before resolving the reward. The detour needs
the chest as a Hookshot anchor. The ball remained parked at (83,11)
and the pillar count stayed at three. Ball recovery, the final strike
and tower collapse remain unverified.

- Java detour input SHA-256 `bbb16307629fa007cda6ee7b9e4e26643693f8c8da38a8cd03b2d9c6eb326d7d`
- ROM detour input SHA-256 `76d50678239d725a392e59acd8497e30e9271f7fbc9e5be0eb1c133ffe9e6171`

## Card chest in $1C

Both recordings branch at `fourth-ball-north`, with Link on the lower
floor and the ball parked north of the barrier. Link equips the sword
through the inventory and stops all three cards on face 1 in Java and
face 0 in English DX v1.0. Both runs verify that the cards disappear and
the closed chest ($A0) appears at cell $28. Link leaves east into $1D
and returns. The chest is still closed, the cards stay gone, and the
parked ball and three destroyed pillars are preserved.

| Checkpoint | Java frame | English DX v1.0 frame |
| --- | ---: | ---: |
| Branch after parking the ball | 18605 | 22394 |
| Closed chest verified | 19178 | 22800 |
| Arrive in $1D | 19308 | 23058 |
| Return to $1C and verify the closed chest | 19433 | 23178 |

Reproduce with `./gradlew test --tests '*EaglesTowerRouteTest' -Pla.rom=/path/to/azle.gbc`
from `java/` and `/tmp/ladx-dungeon-py312/bin/python tools/eagles-tower/entrance.py --cards --rom /path/to/azle.gbc`
from the repository root. The original detours are retained as
`detour-java.tsv` and `detour-rom.tsv`. Each is replayed from the common
entrance prefix, alongside the card-chest route. The original card-chest
recordings ended after re-entry.

SHA-256 of the bytewise concatenation through the closed-chest re-entry
checkpoint. The ROM hash identifies the replay input ROM.

- Java `5b3f3c088f50e26998111e52d5555b1e914410b283831926b09b333b331164db`
- English DX v1.0 `63eb51f76ee6eec9b2709d1689c2dfc90e46db3b3774f7bd8d985ab9b73ed69a`
- English DX v1.0 ROM `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`

## Fourth pillar and tower collapse

The Java and English DX v1.0 replays continue from their existing closed-chest
re-entry checkpoint. Link rejoins the detour via $1B and $17, shields through
the returning wave in $13, then bombs the south passages of $14 and $18.
He enters $1C on the west ledge with the chest still closed. The Hookshot
pulls him from (44,48) to (119,47) in both runs. Link approaches the ball
through the center of the north wall opening and presses the Bracelet
after getting close. The ROM reads the newly pressed button for the lift
at bank `07:60EF`, so holding B throughout the approach missed the lift.

| Checkpoint | Java frame | English DX v1.0 frame |
| --- | ---: | ---: |
| Return to $13 | 20412 | 24171 |
| Returning tile wave clears | 22102 | 25866 |
| Re-enter $14 | 22246 | 26014 |
| Bomb opens the south passage in $14 | 22605 | 26442 |
| Enter the west corridor of $18 | 22745 | 26582 |
| Bomb opens the south passage in $18 | 23009 | 26886 |
| Reach the north approach in $1C with the closed chest | 23149 | 27026 |
| Hookshot reaches the east ledge | 23443 | 27322 |
| Lift the parked ball in $1C | 23521 | 27400 |
| Carry it into $18 | 23641 | 27520 |
| End of the post-throw wait with the collapse flag | 24811 | 28528 |

Java's shared shield collision skipped Anti-Fairies. The ROM's branch at
`03:6F71` reverses the velocity axis facing the shield. Java now applies
that response. The unchanged Java entrance inputs reached the parked-ball
checkpoint with 18 health after the fix, up from the previously recorded 2.
A pre-fix card continuation at the southeast approach also depleted its
remaining 2 health during the wave. The route checks require Link to be
alive because the original value was an observed health count. The
checkpoints still verify the exact parked ball state, pillar count, and room
status. Full combat and damage parity remain open.

Both final throws start facing north at x=84 in $18, at y=112 in Java and
y=113 in the ROM. The replays end with four destroyed pillars, the $20 bit in
rooms $14, $15, $18 and $19, and bit $04 in the D7 progress flags. Each replay
uses controller inputs in a single session after entrance staging. The
replay ends in $18 after the collapse flag is set.

SHA-256 of the bytewise concatenation of the complete entrance and card inputs.

- Java `649ca246091d2b29c22e241763450bc927b82b038bf2b7a8a0d10c8f6f6f1379`
- English DX v1.0 `c2d32e9031ef23e2cefbed2249d790841aa86af6f96f74f196f1d223382be715`

The fourth pillar reaches state 3 at `07:5EA7–5EBC` and increments the
count 32 frames before handing off to gameplay type $08. The bank 1 picture
dispatcher at `01:67EE` selects tileset $21 and tilemap $24 for D7. Its
exterior controller draws the tower with the ROM OAM tables, lowers it
four times by eight pixels, plays the four explosion cues and fades out.
The shared picture-screen return retains the loaded room and its entities.
After that return the pillar resumes its 32-frame countdown at `07:5EF2`
and commits the room $20 bit and the D7 collapse bit together. The crystal
stays at 2 and Link stays at (84,112) in Java and (84,113) in PyBoy
through that commit.

| Collapse milestone | Java frame | English DX v1.0 frame |
| --- | ---: | ---: |
| Fourth pillar counted | 23872 | 27756 |
| Exterior cinematic handoff | 23904 | 27788 |
| ROM returns to the world reload | 24395 | 28279 |
| Collapsed layout and final room status committed | 24459 | 28343 |

The Java route compares the entire 160×144 framebuffer at six representative
exterior checkpoints against English DX v1.0. SHA-256 uses RGB channels
quantized to five bits. The intact tower, a shaken frame, the first two
dust bursts, the settled tower and the first outgoing fade frame all match.
The fade sample is Java +476 and PyBoy +477 because PyBoy presents that
palette update one frame later. These samples do not cover every shake
boundary or interior fade frame. `entrance.py --cards --post-collapse` prints
the original checkpoints and hashes before continuing the same replay.

The Java final idle increases from 650 to 1162 frames to accommodate the
cinematic and preserve the downstream controller's byte-sized frame phase.
The Java post-collapse tables and hashes below record the
pre-cinematic input. Add 512 frames to their Java landmarks after the
fourth-pillar wait when following the revised card input. The joined Tal Tal
continuation also shifts one frame from Up to Left before the $0C room entry.
With the previous Tal Tal timings, the replay stalled at $0B. The adjusted
inputs reach the same cave entrance and Mirror Shield crossing.

## Post-collapse recovery

The controller-only continuation deliberately uses Continue in both engines
after the fourth pillar. The four pillar room flags and the collapse bit
survive. Continue restores health and resets the crystal switch from 2 to 0.
The original recordings still branch from the same staged dungeon entrance.

| Checkpoint | Java frame | English DX v1.0 frame |
| --- | ---: | ---: |
| Game over in $18 with collapse progress intact | 25134 | 28938 |
| Continue at $0E with shield level 1 and crystal state 0 | 25422 | 29226 |
| Re-enter the east hall in $0F | 25721 | 29525 |
| Verify the closed Shield chest in $1A at cell $23 | | 30382 |
| Restore crystal state 2 with the Hookshot in $08 | | 31990 |
| Reach $17 by the west stair | | 33936 |
| Enter the Hinox room $1B | | 34470 |
| Defeat Hinox and collect its small key | | 35389 |
| Take the $1D stairs to $2A at (136,32) | | 36436 |
| Stop at the raised blocks in $2A at (116,26) | | 36687 |

The Indoor B chest table assigns Shield ($01) to $1A. In that room the
closed chest at cell $23 is separated from the $0C stair landing by pits
and a raised $DC block at cell $24 with crystal state 0. A westward
Hookshot from the stair landing with that state retracted without pulling.
Room $1B uses event $81, which drops a key after the Hinox encounter. The
original-ROM recording collects that key and retains it through $2A. The
$1D stair explicitly warps to $2A. The collapsed layout places $2E north
of $2A toward Grim Creeper in $28. The recorded north approach in $2A
stopped at the $DB block line with crystal state 2. Entry into the
relocated rooms and the Mirror Shield pickup were beyond this post-collapse replay.

Java's connected recovery replay stops at the verified $0F arrival. Appending
the ROM inputs after that checkpoint took Java to (90,68) after 19 frames
of Up, while the ROM reached (89,28) at the corresponding point. The Java
probe stayed in $0F and ran out of health at frame 26493. This establishes
a blocker for the recorded continuation. The probe did not isolate whether
movement, enemy timing, damage, or input timing caused the divergence.

Run the focused Java route test from `java/` with
`./gradlew test --tests '*EaglesTowerRouteTest' -Pla.rom=/path/to/azle.gbc`.
Run the original-ROM continuation from the root with
`python tools/eagles-tower/entrance.py --cards --post-collapse --rom /path/to/azle.gbc`.
For the Java divergence probe, append the controls in the ROM suffix after
`recovery-east-hall` through the first `up 140`.

SHA-256 of the bytewise concatenation of entrance, cards and post-collapse
TSVs, in that order.

- Java `d2c4cbbd1a868e0f2983cc9dfb867821b21921dc44647f5b41a6bd6d226683a8`
- English DX v1.0 `3546e4357d1d55e842f132f9ef8a3be18200f67c7d56ad89c63ba32b60c325a6`
- English DX v1.0 ROM `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`

## Mirror Shield pickup in $1A

The [Java inputs](../../tools/eagles-tower/mirror-shield-java.tsv) and
[ROM inputs](../../tools/eagles-tower/mirror-shield-rom.tsv) branch at
`return-upstairs` in $12. Link has destroyed one pillar and already
struck the first-floor crystal in $08. From $12 he goes through $15
and $19, drops through a pit into $0B, then takes the south passage into
$0F. He crosses the spike-trap hall and returns through $10 and the
$0C stairs to $1A. The crystal stays in state $02.

Link equips the Hookshot through the inventory and fires west from
the stair landing. The closed chest anchors the Hookshot across the
pit. Link walks below the chest, faces up and opens it with A at
(56,58). Both replays verify that cell $23 changes from $A0 to $A1,
room $1A gains chest-open bit $10, and shield level rises from 1 to 2.
Both stop on that input with Link alive.

| Checkpoint | Java frame | English DX v1.0 frame |
| --- | ---: | ---: |
| Branch at $12 | 8161 | 12516 |
| Land in $0B at (40,64) | 9015 | 13183 |
| Return to the closed chest room via the $0C stairs | 10141 | 14369 |
| Hookshot crosses the pit | 10412 | 14651 |
| Mirror Shield pickup | 10459 | 14699 |

Run `./gradlew test --tests '*EaglesTowerRouteTest' -Pla.rom=/path/to/azle.gbc`
from `java/` and
`python tools/eagles-tower/entrance.py --mirror-shield --rom /path/to/azle.gbc`
from the repository root. Replay hashes cover the bytewise concatenation of
the entrance TSV through `return-upstairs` and the respective shield TSV.

- Java `4199f545f95dd3322cd1d1f76b69076a2d2288202edc54323fcf5a12ec7d6b82`
- English DX v1.0 `f1a6b7f358c7710ff9a7a06645df00f425d4fd6c579a0a915d60935a370b41df`

## Post-collapse return to Hinox and the Nightmare Key

The connected entrance, cards and post-collapse recordings reach the Nightmare
Key in $24 on Java and English DX v1.0. Java starts this extension at an active
Hinox in $1B after Continue, with four pillar flags, crystal state $02 and zero
Small Keys. Link defeats Hinox with eight sword hits, collects the Small Key,
uses Roc’s Feather to cross $1C, and throws a bomb north in $1D to lower the
crystal. The route crosses $2A and $2E, clears a single Grim Creeper bat wave in
$28, pushes both outside blocks inward in $24 and uses the Hookshot to reach the
revealed chest from the south.

| Checkpoint | Room | Java frame | English DX v1.0 frame |
| --- | --- | ---: | ---: |
| Active Hinox | $1B | 30980 | 34470 |
| Hinox defeated and Small Key collected | $1B | 31974 | 35389 |
| Crystal lowered | $1D | 33102 | 36602 |
| Upper stair arrival | $2A | 33395 | 36905 |
| Upper passage | $2E | 33849 | 37730 |
| Grim Creeper active | $28 | 34136 | 38012 |
| Grim Creeper defeated | $28 | 35809 | 39818 |
| Nightmare Key room entered | $24 | 36444 | 40232 |
| Both blocks settled and chest revealed | $24 | 36808 | 40576 |
| Chest open and Nightmare Key awarded | $24 | 37182 | 40884 |

Run `./gradlew test --tests '*EaglesTowerRouteTest' -Pla.rom=/path/to/azle.gbc`
from `java/`. Gradle verifies the English DX v1.0 ROM. The route tests cover the
fourth-pillar detour, the cards branch through the Nightmare Key, and the Mirror
Shield branch. The connected replay checks Hinox removal and the key tally,
crystal state and the $2A landing, Grim Creeper removal and shutter release,
the two settled blocks, and both the chest state and Nightmare Key flag.

Frame numbers are cumulative controller frames after the staged dungeon
entrance. The added Java inputs span frames 30981–37182 and end at the chest
award with two health units and the Small Key retained. The comparison covers
route landmarks and state through the key award. The recordings use separate
timings and do not establish frame-by-frame parity or cover the Nightmare door,
Evil Eagle or the instrument.

SHA-256 of the entrance, cards and post-collapse TSVs concatenated in order:

- Java `ca8de6897280d95a958641e8d49c45647d3857246174628807663591b6081f8b`
- English DX v1.0 `686b2b23ce94f6b591dbd527fecd7ca610862e9d0fbb4d965a03353e6250967c`

SHA-256 of the post-collapse TSVs:

- Java `9fd12686858e7e42066312a89066bbc635ddbc860f9d3f79d960c5150511fcb8`
- English DX v1.0 `b8dc2b0380e141c726c5e95afeb5067dca994d12b1d5eec60a39ed9d50ac09c0`

## Nightmare door, rooftop, and Organ of Evening Calm

The [Java inputs](../../tools/eagles-tower/rooftop-java.tsv) and
[English DX v1.0 inputs](../../tools/eagles-tower/rooftop-rom.tsv) continue
from the Nightmare Key chest in $24 with the Small Key retained. Both
leave through $28, walk west through $2E, and open the Nightmare door
in $2D. Link climbs the steps in $2B and uses the Hookshot to cross to
the eastern ledge. The upper half of $2D leads back to the rooftop
doorway in $2E and the ladder in $F8.

Java enters the first rooftop attempt with two health units. After
game over, Continue restores health at $0E and retains both keys and
the open Nightmare door. The miniboss warp returns Link to $28. On the
second visit, Link raises the shield during gusts and lands twelve
level-one sword hits. The ROM run defeats Evil Eagle in one visit with
six Hookshot hits and a level-one shield. Both use the rooftop ladder
to draw low passes.

After the fight, Link catches the falling heart at X = 72. Both
recordings descend to $F8, take the doorway into $2E, and drop east off
the ledge to reach the opened north passage. The rooftop inputs end in $2C
when dialog $106 opens and dungeon instrument bit $02 is set.

| Milestone | Room | Java frame | English DX v1.0 frame |
| --- | --- | ---: | ---: |
| Leave the key room with both keys | $28 | 37859 | 41852 |
| Reach the locked Nightmare door | $2D | 38500 | 42669 |
| Pass through the Nightmare door | $2B | 38672 | 42819 |
| Hookshot across the ledge | $2B | 39170 | 43189 |
| Reach the ladder | $F8 | 39714 | 43872 |
| Rider introduction | $E8 | 39980 | 44306 |
| Bird active at 12 HP | $E8 | 41096 | 45685 |
| Continue and rejoin via the miniboss warp | $0E → $28 | 41777 → 41952 | |
| First successful hit | $E8 | 45595 | 45805 |
| Bird at 6 HP | $E8 | 49007 | 46407 |
| Evil Eagle defeated | $E8 | 50733 | 49943 |
| Heart collected, maximum health rises from eight to nine | $E8 | 51844 | 51207 |
| Return through the reopened passage | $2E | 52187 | 51567 |
| Enter the instrument room | $2C | 52678 | 51913 |
| Organ of Evening Calm awarded | $2C | 52853 | 52098 |

The normal Java route needed two rooftop behaviors from the ROM.
The horizontal pass uses Link’s Y when the side-view physics modifier
is active ($05:5DD9–5DE0). The feather handler uses the shared projectile
collision check, including its directional shield response
($05:62DB–62F9 and $03:6BDE–6C5A). The route compares progression,
selected boss HP, room flags and the reward dialog using separately
timed inputs. Frames are cumulative from the staged dungeon entrance.

Run `./gradlew test --tests '*EaglesTowerRouteTest' -Pla.rom=/path/to/azle.gbc`
from `java/`. From the repository root, run
`python tools/eagles-tower/entrance.py --cards --post-collapse --rom /path/to/azle.gbc`.

| SHA-256 scope | Java | English DX v1.0 |
| --- | --- | --- |
| Rooftop TSV | `68a774a6ae76ac81ca2a055b5858bc56397a13339565c21bc9e1f7e8e89612d8` | `f723fb96481b83b06feed3ec9f28c6cf096d969689aa901dae7c5cde5f680a3d` |
| Entrance, cards, post-collapse and rooftop TSVs concatenated in order | `6e8ebad834f80fde64df2c76a63f5189449e4818f1a7ab57f147b2048d62799b` | `d32f6aaf4f2918a89a8c83aaa017c7b0e64148d921f511db948992c7e2186cba` |

### West-edge fall and recovery

The west-edge fall recorded in the [funded Organ route](catfish-maw-route.md#funded-nightmare-key-through-the-organ-exit)
should scroll from `$06:$E8` down to `$F8`, land on the lower balcony, and leave
Link free to reach the doorway back into `$2E`. In the disassembly,
`$02:6C99–6CB1` checks vertical edges first. At a horizontal edge,
`$02:6D13–6D37` restores X and zeros horizontal speed for the tower rooms,
then runs background collision. The lower room places balcony object `$6C`
in row 5, column 0, and its doorway warp leads to `$2E` at `(24,16)`.

The [Java check](../../java/src/test/java/linksawakening/app/EaglesTowerEncounterTest.java)
stages Link at `(72,80)` on the cleared rooftop with 24 health units. The
English DX v1.0 run used PyBoy 2.8.1 in CGB mode and a fresh in-memory save.
It used the existing entrance tool's new-file inputs, redirected Marin's
house exit to warp bytes `02 06 E8 48 50`, and set clear bit `$20` in `$E8`
and `$2E`. The house exit was triggered from `(80,112)` with Down held for
16 frames, and the ROM ran 150 frames to settle on the rooftop. Java used
the same 150-frame settle after teleporting.
All movement after setup used ordinary controller input.

| Frame after setup | Input since previous checkpoint | Java and English DX v1.0 |
| ---: | --- | --- |
| 180 | Left for 180 frames | Grounded at `$F8 (4,80)` while pressing the west boundary. |
| 243 | Right for 63 frames | `$F8 (67,80)` in front of the doorway. |
| 333 | Up for one frame, then neutral for 89 | `$2E (24,16)`, with all 24 health units. |

The two-column input SHA-256 is
`f903b3948a244133cd6668309cfe128cce90ca4f98f6321bcb0dc7912f729454`.
Before the correction, Java stayed in `$E8` at the corner and reached
`(4,576)` by frame 180. Java gave the horizontal clamp precedence over the
downward scroll and skipped its floor probe on attempted horizontal crossings.
After the correction the room, position, landing, and doorway checkpoints
match. Java settles on the balcony earlier than the ROM. Holding Up through
the entire doorway transition can send Java back into `$F8` after arriving
in `$2E`, while the ROM stayed in `$2E` over the same 90-frame hold.

A separate ROM branch from the live-fight `roof-eagle-ready` checkpoint
at frame 45,685 also landed at `$F8 (4,80)` and returned to `$2E` with no
health loss. It used `left 130`, `none 50`, `right 62`, and `up 90` from
`$E8 (88,80)`. The two-column SHA-256 of the ROM prefix to that checkpoint is
`9078c01b76800c2fa7c3888e2d4ae3e5df309a68f58fb60869c3c1c47eec08f2`.

The focused Java checks passed the funded Mirror Shield and Organ replay,
the staged Eagle's Tower routes, and the side-view motion and room boundary
tests. The English DX Organ replay with `--cards --post-collapse --rooster`
also passed through the overworld exit at frame 53,818.

```sh
(cd java && ./gradlew test -Pla.rom="$ROM" \
  --tests '*EaglesTowerEncounterTest.westEdgeFallLandsOnLowerBalconyAndLinkCanUseDoorway' \
  --tests '*CatfishMawRouteTest.exitsFundedEaglesTowerWithTheOrganAndMirrorShield')
```

## Mirror Shield after tower collapse

The Java route follows the card-chest branch through the fourth pillar, then
follows the existing Continue and crystal recovery inputs. With the Hookshot
equipped and crystal in state $02, it branches at the west end of $15 before the
recovery route's `down 170` toward the west stairs. The
[controller inputs](../../tools/eagles-tower/shield-after-collapse-java.tsv)
drop through $19 to $0B, cross $0F, and follow the north passage of $10 into $0C
before taking the stair to $1A. Walking directly to the north passage in $10
avoids the damage taken when reusing the pre-collapse timing in that room.

| Landmark | Java frame | English DX v1.0 frame |
| --- | ---: | ---: |
| Fourth pillar and collapse flag in $18 | 24299 | 28528 |
| Crystal restored to $02 in $08 | 28500 | 31990 |
| Pit landing at (40,64) in $0B | 29896 | 33199 |
| Closed chest, stair landing at (104,48) in $1A | 30802 | 14369 (independent shield route) |
| Hookshot crossing in $1A | 30908 | 14651 (independent shield route) |
| Shield pickup at (56,58) in $1A | 30955 | 14699 (independent shield route) |

The Java checkpoint verifies shield level 2, the open chest at cell $23,
room $1A's chest bit and the retained collapse flag and four pillars. Link has
four health units. The original shield-after-collapse recording ends at pickup.

For the joined ROM probe, concatenate the entrance and cards ROM inputs,
post-collapse ROM inputs up to the first `down 170` (exclusive), and mirror-shield
ROM inputs from `down 46` onward. Replay with the card and post-collapse checks.
The probe matched the pit landing with four pillars and then stayed in $10 at
the expected chest-arrival checkpoint (frame 34385). The chest and equipment
landmarks above come from the verified independent ROM pickup.

The joined Java input SHA-256 is
`76967328507db81e9449688c134d6923a7f90aea9991d9f418c308065427e0a7`.
Run `./gradlew test --tests '*EaglesTowerRouteTest' -Pla.rom=/path/to/azle.gbc`
from `java/`.

## Mirror Shield through the instrument exit

The joined Java replay starts from the staged D7 entrance at local develop
`1a4bf5b8`. After the Mirror Shield pickup, the
[controller continuation](../../tools/eagles-tower/shield-to-recovery-java.tsv)
takes the $1A stair down to $0C. A Like Like in $10 triggers game over.
Continue restores health and resets the crystal while preserving shield
level 2, the opened chest and the four pillars. With the frame phase
aligned by waiting on the game-over screen, the replay rejoins the existing
post-collapse inputs after their first Continue. The earlier probe that
reused those inputs without aligning the frame phase lost its route in the
spike hall and $0C.

The existing rooftop inputs use Continue and the miniboss warp after the
first rooftop attempt. Link wins the second attempt with twelve sword hits,
catches the heart container and enters $2C. The
[exit inputs](../../tools/eagles-tower/instrument-exit.tsv) dismiss the Organ
award dialog $106, wait for hint dialog $156, and dismiss it to complete the
automatic warp. The original instrument handler at bank $03:5DD9–5DF6
advances the warp after the pickup countdown. `IndoorsB2C` in
`LADX-Disassembly/src/data/rooms/indoors_b.asm` defines its overworld
destination as room $0E at (88,50). The continuation required no engine
changes. Every action after entrance staging uses controller inputs in the
same session.

| Milestone | Joined Java frame | Independent English DX v1.0 frame |
| --- | ---: | ---: |
| Mirror Shield in $1A after collapse | 30955 | |
| Return downstairs to $0C | 31883 | |
| Game over in $10 | 32260 | |
| Continue at the D7 entrance with the shield retained | 33358 | |
| Nightmare Key acquired in $24 | 45118 | 40884 |
| Continue and rejoin via the miniboss warp | 49713 → 49888 | |
| Evil Eagle defeated | 58669 | 49943 |
| Ninth heart container collected | 59780 | 51207 |
| Organ awarded in $2C | 60789 | 52098 |
| Instrument hint in $2C | 62261 | 53570 |
| Instrument warp settled in overworld $0E at (88,50) | 62509 | 53818 |

The joined Java test checks the shield level, opened shield chest, four
pillars and collapse flag at checkpoints after pickup. At the final
overworld checkpoint it also checks the Organ flag, nine heart containers
and that Link is alive.

The original-ROM comparison used the English DX v1.0 ROM with SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
The PyBoy Organ route equips shield level 1 and defeats the boss with six
Hookshot hits in one visit. It confirms the two dialogs and the same settled
overworld destination with the Organ and ninth heart retained. The independent
ROM Mirror Shield route ends at pickup before collapse. The joined ROM
probe described above ends in $10. These recordings leave the combined
shield-and-Organ route on the ROM, frame timing, combat parity and pixel
parity unverified.

| Input bytes hashed in replay order | SHA-256 |
| --- | --- |
| Java shield-to-recovery TSV | `25154fdf687066ca7ca44b3cf661de53b87b2033ac0121701710cae93525304b` |
| Shared instrument exit TSV | `1c8c6eeac3c774037f0ed187fe8a7c6350f86715b3a51acfdd4fbb5f3f4b5a49` |
| Full Java route through shield pickup, shield-to-recovery TSV, remaining post-collapse inputs after `recovery-entrance`, rooftop TSV and exit TSV | `55faa6d30a5b9bfe3722ebb8bf68f6179469510b28ae04decc3801b8cae9afe6` |
| ROM entrance, cards, post-collapse, rooftop and exit TSVs | `e32bb1bb4c3399cffcd369bdaffd9629587266597e2e74e71a50854f45cb39cc` |

Run `./gradlew test --tests '*EaglesTowerRouteTest' -Pla.rom=/path/to/azle.gbc`
from `java/` and `python tools/eagles-tower/entrance.py --cards --post-collapse --rom /path/to/azle.gbc`
from the repository root.

## Bird Key through the exterior ladder descent

The joined Java replay on `e25bf3f7` stages Link in overworld room $0E at
(33,90), at the east edge of the keyhole approach, with the Bird Key and
the usual D7 starting inventory. The tower starts closed. Up uses the key
at the keyhole and sets the persistent layout bit $10. The opening
animation exposes door $E1 at cell $25 and ladder $77 at cells $35 and $45.
Link walks around the foot of the tower, climbs the ladder, enters that
door and dismisses the dungeon title. The exterior prefix waits until
controller frame 1280 to align the byte-sized simulation clock with the
existing dungeon recording at the (80,124) entrance landing.

From there the replay uses the existing joined Mirror Shield and Organ
inputs, including the recorded Continue inputs. The Organ warp returns
Link to (88,50) in overworld $0E with the keyhole's layout bit still set.
Holding Down for 38 frames takes Link across both ladder cells and onto
the ground at (88,88), cell $55, with shield level 2, the Organ and all nine
hearts. The replay continues from the foot of the ladder through the
[Tal Tal shield crossing](tal-tal-flame-shooter.md#connected-crossing-from-the-opened-eagles-tower-ladder).
All inputs after the initial exterior staging run continuously in one Java session.

| Checkpoint | Controller frame |
| --- | ---: |
| Opening animation settled | 660 |
| Aligned dungeon entrance | 1280 |
| Mirror Shield acquired | 32235 |
| Organ awarded | 62069 |
| Instrument warp settled | 63789 |
| Stepped off the ladder | 63827 |

The SHA-256 of the combined controller input is
`058b853447e9f7474bbb2ddeb576900eb6474189daae5ffb1b0ec131a7961b9d`.
The hash uses one `buttons frames` line per action, with a single space
and LF terminators, including the exterior prefix and final Down input
from the test. The replay used English DX v1.0 ROM SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
The joined route was verified in Java. The previous closed-layout result
is retained as evidence from the [historical inside-entrance setup](tal-tal-flame-shooter.md#connected-attempt-from-eagles-tower).

From `java/`, run
`./gradlew test --tests '*EaglesTowerRouteTest.exteriorUnlockThroughEarnedRewardsAndLadderDescent' -Pla.rom=/path/to/azle.gbc`.

## Rooster departure at the Organ

The Java and PyBoy checks use the existing D7 inputs with the rooster flag
set once at setup. Java stages the Bird Key and rooster at the closed tower
in overworld $0E, then opens it and enters using the existing exterior prefix.
PyBoy stages the flag and opened layout at the existing indoor entrance
checkpoint. These setups represent the state at the end of the
[$17 Bird Key route](eagles-tower-encounters.md#bird-key-cave-exit-through-eagles-tower-entry).
The D7 recordings keep their existing controller timings.

The follower flag remains set at the instrument room entrance, in the
Organ award dialog $106, and in the hint dialog $156. Neither engine loads
rooster entity $D5 in the dungeon. PyBoy 2.8.1 hits the original write at
[`AfterSirensInstrumentD7` ($03:5E25)](../../LADX-Disassembly/src/code/entities/bank3.asm#L3504)
after the hint closes, with the Organ awarded and Link still in room $2C.
Java on `7a5746d2` fails at this boundary because the flag is still set when
the Organ entity unloads. The D7 instrument completion event now clears it
on that frame, before the warp loads overworld $0E.

Both runs land at (88,50) with the flag clear and no rooster, then use the
ladder and real entrance to re-enter D7 with the Organ retained and the flag
still clear. The Java test also writes progress at the overworld landing
through the save coordinator, reopens the file, and restores it into a new
session. It verifies the clear flag, absence of the follower, and all eight
dungeon progress bytes.

| Checkpoint | Rooster flag | Java frame | PyBoy frame |
| --- | --- | ---: | ---: |
| Instrument room $2C | Set | 61126 | 51913 |
| Organ award dialog $106 | Set | 61301 | 52098 |
| Hint dialog $156 | Set | 62773 | 53570 |
| Pickup completes in $2C | Clear | 62868 | 53672 |
| Overworld $0E, warp settled | Clear | 63021 | 53818 |
| Tower re-entry $06:$0E | Clear | 63634 | 54431 |

Frames are relative to the staged D7 entrance. The Java count starts after
the existing 1280-frame exterior prefix.

The input hashes cover the existing dungeon TSV bytes joined in replay
order through the Organ warp. The Java hash excludes the exterior prefix.
Both hashes exclude the re-entry inputs `down 38`, `none 250`, `up 75`,
`none 250`.

| Replay | SHA-256 |
| --- | --- |
| Java | `3690d760b3a0c4d4dd004af4590bdf7f46db1c1d834f7f740347a34f489aa682` |
| English DX v1.0, PyBoy 2.8.1 | `e32bb1bb4c3399cffcd369bdaffd9629587266597e2e74e71a50854f45cb39cc` |

Run the Java check from `java/` and the PyBoy check from the repository root.
The comparison covers the follower and reward events with separately timed
dungeon inputs and save persistence in Java. All 52 focused Java tests passed
across the D7 and Bird Key routes, instrument rewards, and save round trips.
PyBoy 2.9.0 diverged at the existing Small Key checkpoint even with the
original setup, so the comparison uses 2.8.1.

```sh
./gradlew test --tests '*EaglesTowerRouteTest.organCompletionEndsRoosterEscortBeforeWarpAndPersists' -Pla.rom=/path/to/azle.gbc
python tools/eagles-tower/entrance.py --cards --post-collapse --rooster --rom /path/to/azle.gbc
```

## First-pillar impact presentation

A staged English DX v1.0 PyBoy run of `entrance-rom.tsv` reached the room
$15 impact at frame 10,448 (hook at $07:61B1). Pillar slot 5 was at (72,64) and entered
state 1 with countdown $50. The first dust slot appeared at frame 10,529
at (80,60), and the first rubble slot appeared at frame 10,533 at
(98,33,Z=$70). Hooks after the ROM draw calls recorded dust tile pairs
$30/$30 and $32/$32 with palette 1 and the second tile flipped, and a
single $16 rubble sprite with palette 3. The rubble handler adds 8 to
visual Y before drawing.

Bank 7 state 2 starts dust every fourth counter tick within X offsets
−16 to +15 and Y offsets −4 to +3. Each nonterminal 32-tick break step
has a three-in-four chance of spawning rubble within −32 to +31 on each
axis. Java uses those ranges, the ROM sprite tables, and the existing
Face Shrine dust lifetime. The Java replay checks both dust tiles,
dust placement, and airborne rubble during the first-pillar wait.
Java uses a room-local random stream for these visuals because sharing
the gameplay stream changed the hiding Zol encounter during ball
recovery. The comparison covers effect slots and sprite attributes.
The rubble also casts a ground shadow. A PyBoy hook after the OAM write
at $15:79DA recorded slot 13 at (98,33), Z=112, with frame counter 97.
The four OAM bytes were $2B,$66,$26,$00 (Y, X, tile, attributes).
The next writes came at counters 99 and 101 as the rubble fell.
Java draws shared ROM tile $26 at screen (94,27) for that position,
on frames matching the slot parity. A focused rendering test checks
the shadow pixel on successive frames. Exact random samples and
frame-by-frame compositing remain unmeasured.

The connected Java routes check all four pillar flags and the changed
tower layout. A full-room runtime check fills all 16 slots and verifies
that the pillar still commits status bit $20. The tower-collapse
cinematic is outside this impact change.

Input SHA-256s for the sampled routes

- `entrance-java.tsv` `f45dffcfff291757eeab986623feca0e2410138593ea27e855c15adc8cf7ac96`
- `entrance-rom.tsv` `177cfed81566c8d00520362b7f732d6c1dd18ad0c9b5a5753deb622cd6a62af4`

## Mountain henhouse after the Organ

The staged checkpoint starts in exterior room `$0A` with Link at
`(72,46)`, the Organ earned and the rooster follower clear. Up enters the
ordinary door into map `$10`, room `$9F`, at `(80,124)`. The placed
`$DC` actor supplies both sprite pairs. The follower flag still takes
precedence over the D7 progress byte in the keeper handler at `$19:5027`.

In English DX v1.0 under PyBoy, hold Up for 22 frames and wait 90 frames
from the staged exterior. The settled keeper was at `(89,80)` with Z
`16`. Its OAM had keeper tiles `$6C/$6E` in palette 0 and rooster
tiles `$74/$76` in palette 3, 16 pixels above the keeper. From the
threshold, Up 16, Left 12, Up 6 and Up 12 frames brought Link within
range. The actor opened `$18D` and set its cooldown to `$80`.
The PyBoy button helper releases each button for one frame after the hold.
The normalized input list (one `action,frames` line per step, including
the final newline) has SHA-256
`41ebeb38ec421b4c433db1ee6f79bee7c9182b4ed02f0c7e7760136601409749`.

`HenhouseEntryTest` uses the same exterior staging and real doorway.
It checks both ROM sprite pairs, their relative placement and palettes,
and the automatic `$18D` interaction. It also checks A-button dialogs
`$18B` and `$18C` before D7. The comparison covers the doorway,
sprite composition and dialog selection across the local checkpoints.
The random flight path and exact frame timing differ between the staged
runs.
