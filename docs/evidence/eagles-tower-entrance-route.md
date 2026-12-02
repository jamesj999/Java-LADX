# Eagle’s Tower entrance to the first-floor crystal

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
the switch at (136,112). The Mirror Shield, the other three pillars and tower collapse remain outside
the connected replay. The
existing staged last-pillar and save/reopen tests still pass.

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
above checks all four milestones. Extended input SHA-256
`f85bd3c8ccc2f2720771eb3c0527ac724d05ba7fe770b9ba62fd0b9dc6752897`.
The return to the ball and second pillar remain unverified.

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
Extended Java input SHA-256
`bb02eabb4c5c44b8782f5a3c755cafbda0b417c585adf009dbc5509fe17c4c4e`.
