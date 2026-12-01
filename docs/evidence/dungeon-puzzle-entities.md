# Dungeon puzzle entity inventory

The audit followed all 800 room entity pointers in the English DX v1.0 ROM
(MD5 `07c211479386825042efb4ad31bb525f`). The four pointer tables start
at `$16:4000`, `$16:4200`, `$16:4400`, and `$16:4600`.
For each room, the scan read the type byte of each two-byte definition up to
the `$FF` terminator. All 59 definitions for the requested types matched the
[disassembly entity lists](../../LADX-Disassembly/src/data/entities) by type
and room.
Room IDs below refer to the entity pointer tables. A multiplier gives the
number of definitions in that list.

| Type | Handler source | Static room entries |
| --- | --- | --- |
| `$06` Pushed block | `03_pushed_block.asm` | Runtime spawn |
| `$45` Boulders | `15_boulders.asm` | Overworld `$14`, `$15` |
| `$46` Moving block, left top | `15_moving_block.asm` | Indoors A `$61`, Indoors B `$16` |
| `$47` Moving block, left bottom | `15_moving_block.asm` | Indoors A `$61`, Indoors B `$16` |
| `$48` Moving block, bottom left | `15_moving_block.asm` | Indoors A `$61` |
| `$49` Moving block, bottom right | `15_moving_block.asm` | Indoors A `$61` |
| `$64` South Face Shrine door | `18_south_face_shrine_door.asm` | None |
| `$69` Moving block mover | `18_moving_block_mover.asm` | Indoors A `$61`, Indoors B `$16` |
| `$8A` Tile glint shown | `bank36.asm`, shared entry at `$36:6E1F` | Indoors A `$63` |
| `$8B` Tile glint hidden | `bank36.asm`, shared entry at `$36:6E1F` | Indoors A `$67` |
| `$8C`, `$8D` Raisable blocks | `06_raisable_block_unused.asm` | None |
| `$97` Divable water | `19_divable_water.asm` | Overworld `$D9` ×2, `$EA` |
| `$9A` Flying tiles | `07_flying_tiles_spawner.asm` | Indoors A `$C3`, `$D6`, Indoors B `$13` |
| `$9D` Liftable statue | `19_liftable_statue.asm` | Indoors A `$B2` ×2, `$BB`, `$BD` ×2, `$C2`, `$C8`, `$C9`, `$CE` ×2, `$CF`, `$D0` ×2, `$D5` ×2 |
| `$A7` Smashable pillar | `07_smashablepillar.asm` | Indoors B `$14`, `$15`, `$18`, `$19` |
| `$B1` Hole filler | `07_holefiller.asm` | Indoors B `$32`, `$4D`, `$50`, `$5A` |
| `$E7` Kanalet Castle gate switch | `15_kanalet_castle_gate_switch.asm` | Indoors B `$C3` |
| `$EF` Red rotoswitch | `36_rotoswitch.asm` | Color Dungeon `$08`, `$0A` ×4, `$0F` ×2 |
| `$F0` Yellow rotoswitch | `36_rotoswitch.asm` | Color Dungeon `$08` |
| `$F1` Blue rotoswitch | `36_rotoswitch.asm` | Color Dungeon `$08` ×2, `$0A` ×5, `$0F` ×2 |

The [dispatch table](../../LADX-Disassembly/src/code/entities/_handlers.asm)
marks both raisable block entries unused. It maps the two glint types to
consecutive labels at the same address. The Angler’s Tunnel cascade routine
at `$1A:7111` is called from the Master Stalfos handler. Using the keyhole
in Overworld `$2B` spawns type `$5F` and sets the private state that selects
the cascade path in that handler.

## Pushed block runtime path

In the disassembly, the object collision route in bank `$02` reaches the
`$06` spawn at `$02:53FB`. `EntityInitPushedBlock` at `$03:516E`
checks background collision after the initial movement dispatch and queues
the rumble on success. `PushedBlockEntityHandler` at `$03:5249`
handles moving contact and settlement. The native source also has branches
for overworld tombstones, including room `$77`, and for indoor room `$C7`.

The room object streams contain explicit pushable-block entries in the
following indoor rooms. These are candidates for runtime spawns based on
object data. They do not establish that every block can move from its
initial location.

- Indoors A `$04`, `$07`, `$27`, `$2F`, `$46`, `$49`, `$4C`, `$50`, `$68`, `$6A`, `$6C`, `$6E`, `$71`, `$81`, `$87`, `$8C`, `$91`, `$94`, `$B7`, `$CB`, `$EA`, `$F0`.
- Indoors B `$14`, `$15`, `$18`, `$1C`, `$24`, `$29`, `$2E`, `$40`, `$47`, `$48`, `$49`, `$4D`, `$4F`, `$50`, `$7D`, `$95`, `$AB`, `$B7`, `$BD`, `$C7`, `$C8`, `$CD`, `$DF`, `$EB`, `$F2`, `$F4`, `$F7`.
- Color Dungeon `$02`.

Java's existing indoor push enters through `RoomDoorInteractions`, which
allocates a transient entity and replaces the source object after a successful
push. `RoomPuzzleController` advances the entity, uses
`EntityBackgroundMechanics.resolvePushedBlockLinkContact` to request Link
position restoration on collision, and releases the slot after settlement.
The Tail Cave `$04` test now checks release of the same slot that held the
moving block, alongside its existing assertions for settlement, shutter
changes, and sound order. The test supplies position, direction and collision
bits directly to the room interaction API. Bottle Grotto `$2F` already has
production room tests for the two-block staircase trigger.

With `LA_ROM` set to the English DX v1.0 ROM, `./gradlew spotlessApply`
completed and the focused room test class passed all 48 tests.
The full `./gradlew test` gate reported 3,118 passed and one skipped.

This change adds test coverage and source evidence. Gameplay for the other
entities, native tombstone and `$C7` paths, and emulator comparisons remain
outstanding.
