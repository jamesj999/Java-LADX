# Eagle’s Tower entrance to the first pillar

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
the switch at (136,112). The route to the switch or an alternate approach
with the ball remains unresolved. The Mirror Shield, the other three
pillars and tower collapse remain outside the connected replay. The
existing staged last-pillar and save/reopen tests still pass.

Reproduce from the repository root with
`/tmp/ladx-dungeon-py312/bin/python tools/eagles-tower/entrance.py --rom /path/to/azle.gbc`.
From `java/`, run
`./gradlew test --rerun --tests '*EaglesTowerRouteTest' --tests '*EaglesTowerGameplayTest' --tests '*EaglesTowerPuzzleTest' -Pla.rom=/path/to/azle.gbc`.

- English DX v1.0 ROM SHA-256 `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`
- Java route SHA-256 `655993929142ed4bb106b97895bf1bf38dd14211bdbb6c7fdb69735d3710f5ae`
- PyBoy route SHA-256 `5b84740f8eef5f4d5b6e167ae9f11dc598eb2047842883ee88b25ba801843c33`

All 22 opening-house checkpoints completed. The opening route SHA-256 was
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
The Java trace SHA-256 matched the previous baseline
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.
