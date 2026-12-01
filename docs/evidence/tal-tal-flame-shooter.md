# Tal Tal mountain cave Flame Shooter

The production room stream `IndoorsAEEEntities` places one nozzle at ROM entity coordinates (136, 16) in map $1F. Bank $15 emits a downward child every 16 interactive ticks. The child starts four pixels below the nozzle, travels one pixel per tick and expires after $30 ticks. The upward Mirror Shield contact in bank $03 at $6EBA sets Link's Y speed to $04 and collision-ignore timer to $08. On its next update the child splits into two harmless fragments. The sword branch at $6FEA leaves the child intact. Java reads the three sprite-pair tables, fragment X offsets and speeds, and entity properties from the supplied ROM.

## Staged approach

Both runs start the approach in the southern corridor of room $FE at (135, 57) with 24 health units. Java starts a headless new game, equips the shield on B and teleports to the corridor. PyBoy starts an English DX v1.0 new game (ROM MD5 `07c211479386825042efb4ad31bb525f`), redirects the house exit to the corridor, clears the house actors and stages Link at the house exit with the shield equipped. It restores the resulting corridor state for each case.

From the corridor, held Up takes Link across the ordinary north seam into $EE. B is held for the two raised-shield cases. With the Mirror Shield, the driver walks up the stream until a block near Y=38, then turns left across the upper passage. Position, damage, and projectile state in $EE come from gameplay. The approach stages equipment and cave access. The D8 interior is outside this check.

| Checkpoint | Java | Original ROM |
| --- | --- | --- |
| First raised Mirror Shield block | f135, (135, 72), recoil active | f148, (135, 72), speed Y=$04, ignore=$08 |
| First two fragments | f136, (135, 72) | f149, (135, 72) |
| Across the upper passage | f387, (96, 39), HP 24 | f400, (96, 39), HP 24 |
| Shield down, first damaging contact | f138, (135, 69), 20 pending damage, invincibility=$1F | f151, (135, 69), speed Y=$30, ignore=$10, invincibility=$1F |
| Level-one shield raised, first damaging contact | f138, (135, 69), same response as shield down | f151, (135, 69), same response as shield down |
| Health after first hit settles, both damage cases | f178, (133, 93), HP 4 | f191, (133, 93), HP 4 |

Frames are zero-based from the first movement input in each staged run. The 13-frame difference is visible at first contact. These checkpoints cover gameplay outcomes and relative timing between the listed events. They do not establish frame-by-frame or pixel parity.

## Reproduction

With the user ROM configured and JDK 21, run from `java/`:

```sh
./gradlew test --tests '*FlameShooterCaveTest' --tests '*EnemyProjectileEventConsumerTest' captureOpeningRoute
```

All three cave runs and nine projectile-consumer tests passed. The opening house replay produced 22 checkpoints and exited to overworld $A2 at (88, 82) with the shield and HP 24. Route SHA-256 was `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.

From the project root with PyBoy 2.8.1, run `python tools/flame-shooter/cave.py /path/to/azle.gbc` for the original-ROM checkpoints.
