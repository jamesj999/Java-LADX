# Dungeon traps and enemies source audit

This audit records source locations and existing engine behavior. It adds no
entity implementations or ROM data.

## Handler and room references

The [handler table](../../LADX-Disassembly/src/code/entities/_handlers.asm#L58)
supplies the entry labels. All 19 addresses match the local `azle.sym` from
the same disassembly revision. The rooms below are indexed from the disassembly's
[Overworld](../../LADX-Disassembly/src/data/entities/overworld.asm),
[Indoors A](../../LADX-Disassembly/src/data/entities/indoors_a.asm),
[Indoors B](../../LADX-Disassembly/src/data/entities/indoors_b.asm) and
[Color Dungeon](../../LADX-Disassembly/src/data/entities/color_dungeon.asm)
entity streams. Room numbers and bank addresses are hexadecimal.

| Type | Bank and entry label | Room table and IDs |
| --- | --- | --- |
| `$2A` Laser | [04:6C61 LaserEntityHandler](../../LADX-Disassembly/src/code/entities/04_laser.asm#L44) | Indoors A CB. Indoors B 03, 04, 1F, 20, 21, 25, 40, 53, 56 |
| `$2B` Laser Beam | [15:75D6 LaserBeamEntityHandler](../../LADX-Disassembly/src/code/entities/15_laser_beam.asm#L7) | Spawned by Laser |
| `$E2` Flame Shooter | [15:4D43 FlameShooterEntityHandler](../../LADX-Disassembly/src/code/entities/15_flame_shooter.asm#L10) | Indoors A EE |
| `$9E` Fireball Shooter | [07:711C FireballShooterEntityHandler](../../LADX-Disassembly/src/code/entities/07_fireball_shooter.asm#L4) | Indoors A 15, 60, 68, 89, 99, B9, CC, D0. Indoors B 08, 10, 1B, 5E, B7 |
| `$52` Tractor Device | [04:6824 TractorDeviceEntityHandler](../../LADX-Disassembly/src/code/entities/04_tractordevice.asm#L19) | Indoors A 26, CA. Indoors B 5C |
| `$53` Reverse Tractor Device | [04:6824 ReversedTractorDeviceEntityHandler](../../LADX-Disassembly/src/code/entities/04_tractordevice.asm#L20) | Indoors A 53 |
| `$51` Knight | [04:69AE KnightEntityHandler](../../LADX-Disassembly/src/code/entities/04_knight.asm#L1) | Indoors B C6 |
| `$91` Anti-Kirby | [06:423A AntiKirbyEntityHandler](../../LADX-Disassembly/src/code/entities/06_anti_kirby.asm#L1) | Indoors B 01, 04 |
| `$BD` Vire | [18:69FC VireEntityHandler](../../LADX-Disassembly/src/code/entities/18_vire.asm#L2) | Indoors B 3A, 4A, 4C, 57 |
| `$F3` Hopper | [36:5FA2 HopperEntityHandler](../../LADX-Disassembly/src/code/entities/bank36.asm#L5268) | Color Dungeon 0B, 14 |
| `$F2` Flying Hopper Bombs | [36:5FA2 FlyingHopperBombsEntityHandler](../../LADX-Disassembly/src/code/entities/bank36.asm#L5267) | Color Dungeon 0B, 0D, 10 |
| `$B2` Beetle Spawner | [15:750D BeetleSpawnerEntityHandler](../../LADX-Disassembly/src/code/entities/15_beetle_spawner.asm#L1) | Overworld 89 |
| `$F9` Hardhit Beetle | [36:4CB6 HardhitBeetleEntityHandler](../../LADX-Disassembly/src/code/entities/bank36.asm#L2202) | Color Dungeon 00 |
| `$F5` Bouncing Boulder | [36:5B5E BouncingBoulderEntityHandler](../../LADX-Disassembly/src/code/entities/bank36.asm#L4547) | Spawned at runtime in the Color Dungeon. Spawning contexts occur in rooms 00, 03, and 0C |
| `$A8` Wrecking Ball | [07:6007 WreckingBallEntityHandler](../../LADX-Disassembly/src/code/entities/07_wreckingball.asm#L5) | Eagle's Tower room 16 on fresh progress. The room loader uses the saved ball location |
| `$32` Iron Mask's Mask | [03:5B88 IronMasksMaskEntityHandler](../../LADX-Disassembly/src/code/entities/bank3.asm#L3053) | Spawned when Link removes the mask from Iron Mask. Indoors A 63 is one parent room |
| `$D8` Thwomp | [19:57B4 ThwompEntityHandler](../../LADX-Disassembly/src/code/entities/19_thwimp_thwomp.asm#L342) | Indoors A 1E, 1F |
| `$D9` Rammable Thwomp | [19:558B ThwompRammableEntityHandler](../../LADX-Disassembly/src/code/entities/19_thwimp_thwomp.asm#L10) | Indoors A AA |
| `$D7` Thwimp | [19:56C5 ThwimpEntityHandler](../../LADX-Disassembly/src/code/entities/19_thwimp_thwomp.asm#L201) | Indoors A DC, DD |

The Beetle Spawner's child uses type `$B2` too. Hardhit Beetle has a separate
handler and room entry.
[Child spawn](../../LADX-Disassembly/src/code/entities/15_beetle_spawner.asm#L27)

## Production integration findings

- `RoomLoader` reads ROM entity streams. `RoomLoadCoordinator` passes the
  loaded snapshot and ROM collaborators to `RoomEntityRuntimeBuilder`.
  `EntityRoomInitialization` installs the handler families and initializes
  the room slots.
  [RoomLoader](../../java/src/main/java/linksawakening/world/room/RoomLoader.java#L203),
  [RoomLoadCoordinator](../../java/src/main/java/linksawakening/world/room/RoomLoadCoordinator.java#L349),
  [EntityRoomInitialization](../../java/src/main/java/linksawakening/world/entity/EntityRoomInitialization.java#L95)
- The laser parent, sensor and beam already tick in `EntitySlotPipeline`.
  Registry support alone is an incomplete inventory of implemented behavior.
  [Laser dispatch](../../java/src/main/java/linksawakening/world/entity/EntitySlotPipeline.java#L914)
- `IronMaskHandler` registers the living enemy, type `$24`. The existing
  hookshot path already spawns type `$32` as a separate entity. The
  disassembly gives the detached mask its own handler for presentation and
  item-grab processing.
  [IronMaskHandler](../../java/src/main/java/linksawakening/world/entity/handler/IronMaskHandler.java#L14),
  [Hookshot spawn](../../java/src/main/java/linksawakening/world/entity/EntityProjectileController.java#L571),
  [Detached mask handler](../../LADX-Disassembly/src/code/entities/bank3.asm#L3053)
- The Wrecking Ball depends on persistent room state and an explicit load-time
  spawn. Reading the room's entity stream alone will miss it.
  [Saved location default](../../LADX-Disassembly/src/code/bank1.asm#L377),
  [Room loader spawn](../../LADX-Disassembly/src/code/bank0.asm#L7375)

## Verification scope

The room references come from static source inspection. No new tests,
production room replays or emulator comparisons were added for this audit.
With `LA_ROM` set to English DX v1.0, `./gradlew spotlessApply` passed.
The existing `EntityRuntimeLasersTest`, `IronMaskRuntimeTest`, and
`EntityRuntimeHookshotTest` passed all 10 focused tests. The full
`./gradlew test` gate passed 3,118 tests, with zero failures and one skipped
OpenAL live test.
