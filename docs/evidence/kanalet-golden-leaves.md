# Kanalet Castle Golden Leaves

All five sources awarded a leaf in staged English DX v1.0 room sessions. Each session loaded the ROM room, exercised the source, collected the dropped entity by Link contact, and checked the resulting count, dialog and saved room bit. The tests staged the previous count from zero through four and placed sword hitboxes at live enemies. The sources can be visited in any order.

| Room | Source exercised | Result and corrections |
| --- | --- | --- |
| Overworld `58` | Lift a room rock with the level-one bracelet, throw it toward the tree, strike the awakened Crow. | Existing takeoff and death drop worked. |
| Overworld `5A` | Strike the Mad Bomber after it emerges. | Existing hole selection and death drop worked. Restricted body/sword collision to state 3, where the ROM calls its damage handler. |
| Indoors B `14:D2` | Defeat the two Moblins and Zol family while leaving the Anti-Fairy alive. | Existing room event `81` produced the falling leaf at X/Y/Z `28/3C/70`. |
| Indoors B `14:C5` | Bomb the left wall and defeat the Sword Moblin it releases. | Only wall load order zero passes the leaf to its child. Corrected the implementation and the prior test which awarded a leaf from both walls. The right wall can still release an ordinary Sword Moblin after the room is completed. |
| Indoors B `14:C6` | Strike the Knight's body through terminal death. | Its existing forced drop worked from a staged dying state. Added its ROM body sprites, sword/contact collision dispatch and shared recoil so the live Knight can be defeated. |

Every source uses pickup entity `3C`. Previously, contact sent it into the bracelet lift state. The reward tests that manually set its countdown missed this break. Contact now leaves it active, queues obtain-item music, sets the item-get lock and transition to `68`, and holds it above Link. At `10` the handler advances the count, sets saved source-room bit `10` and opens dialog `0E8` for leaves one through four or `0E9` for leaf five.

## Source and emulator checkpoints

Used the user-supplied ROM with MD5 `07c211479386825042efb4ad31bb525f` and LADX-Disassembly `b68a5de1`. Source records are in `data/entities/overworld.asm`, `data/entities/indoors_b.asm` and `data/events/dungeons.asm`. Relevant handlers are `CrowEntityHandler`, `MadBomberState3Handler`, `KanaletBombableWallEntityHandler`, `KnightEntityHandler`, the drop effect at `02:5425`, `PickToadstoolOrDungeonKey` and `HidingSlimeKeyEntityHandler`.

PyBoy loaded each indoor room through a staged house exit. In C5 the two wall slots held (load order, drop) of (FF,3C) and (01,00). Setting their hit countdowns released two type-14 children carrying 3C and 00 respectively. In C6 the active Knight had load order FF and drop 3C.

In D2, clearing the three qualifying enemy slots left the Anti-Fairy active and spawned 3C in slot 15. After two ticks the leaf was at 28/3C/6F. With four leaves staged, contact with the landed pickup set its timer to 68. At contact +88 frames PyBoy reported timer 0F, five leaves, saved D2 status 90 (previously 80) and dialog E9. Java reached the reward at contact +88 for all five sources.

## Regression scope

46 focused tests passed across KanaletLeafRoomTest, EntityRuntimeKanaletTest, CrowRuntimeTest, BomberSpawnTest, EntityRuntimePickupsTest and RoomSessionStoryTest. The house opening replay matched the pre-change replay byte for byte across the trace and checkpoint captures. The route reported 22 checkpoints and finished outdoors in A2 at (88,82) with shield level one. Route SHA-256 was `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`; state trace SHA-256 was `58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

At the time of this capture the bombed-wall handler released the correct enemy but omitted the debris and metatile redraw. The room checks establish leaf acquisition and persistence at the reward checkpoint. Castle traversal, frame-by-frame fight fidelity and a continuous five-leaf route were outside this comparison.

## C6 terrestrial Knight follow-up

The implementation follows bank 04 from `KnightEntityHandler` through `KnightAttackingHandler` and `RenderKnightAndHandleIronBall`, including the 4.4 fixed-point radius at `04:6E1D`. The walking and wind-up angles use the ROM tables. The outward ball checks Link and his equipment at the ball position before the handler restores the body position for recoil, sword damage and movement. A shield or sword deflection takes the Knight-specific branch at `03:6F04`. A solid object instead reverses the radial speed at `04:6C0F`. The room uses the existing forced leaf drop and pickup persistence.

Both staged fights started Link at ROM coordinates (104,80), with four leaves, a level-one sword on A and 128 eighth-hearts. The C6 loader placed the full-health Knight at (104,48). Java entered through the debug warp. PyBoy ran the English DX v1.0 ROM identified above, with the house exit staged to map 14, room C6. Its frame zero was 52 ticks after pressing Down to enter that warp. After setup, both fights used buttons alone. At frame 155 the driver began walking toward the live Knight on the axis of greatest distance, with vertical priority on ties. It tapped A every 22 frames when within 22 pixels on each axis, then walked to the drop.

| Checkpoint | Java game loop | PyBoy |
| --- | --- | --- |
| First downward swing | The test matched all seven OAM tuples at full extension. | Frame 24 entered wind-up with timer 40. Frame 65 entered attack with radial speed 56. At frame 92 the body was at (104,48), ball at (104,98), links at (105,60), (106,72), (107,84). |
| Recovery and walking | Link took damage from the unguarded swing. The Knight walked south before the first A input. | Frame 122 returned to walking with timer 16. By frame 150 the Knight had moved south to Y=50. |
| Shield, separate run | Facing up with B held turned the first swing back at 16 pixels. Link recoiled to Y=92, with both actors at starting health. | One Up tick on frame 32, shield on B from frame 34. The deflection handler ran at frame 70 with radius 16 and speed 46. By frame 75 the radius was zero. Link reached Y=92. |
| Body hits and defeat | Eight one-point hits. Leaf in slot 15 at frame 489. | Eight one-point hits. Death at frame 469, leaf in slot 15 at frame 502. |
| Fifth leaf | Contact at frame 513. Five leaves and dialog at frame 600. C6 event bit 10 suppressed the Knight on reload. | Contact at frame 527. Five leaves and dialog E9 at frame 615. C6 status changed from 88 to 98. |

The attack comparison uses shadow OAM and Java's generated sprite entries. At the apex the tile sequence was `74 76 78 78 24 24 24` with attributes `02 02 02 22 00 00 00`. Fight clocks and contact histories diverged. Link finished with 72 eighth-hearts in Java and 88 in PyBoy. The full Java game loop also ticks the leaf countdown on its pickup frame, ending that frame at `67` and awarding the leaf 87 frames later. PyBoy ended contact at `68` and awarded it 88 frames later. The earlier room-level test above runs collection after the entity tick.

41 focused tests passed across the Kanalet and sword filters. The 22-checkpoint house-opening replay matched the pre-Knight captures and traces byte for byte, including the route and state-trace hashes above.

## Fresh original-ROM route and Richard handoff

Append the [PyBoy controller suffix](../../tools/opening/kanalet-leaves-rom-extension.tsv)
to the [fresh Kiki bridge route](trading-sequence.md#fresh-crossing-of-kikis-bridge)
ending at checkpoint 1730. PyBoy 2.8.1 replayed all 1980 checkpoints from empty
in-memory cartridge RAM on English DX v1.0. The 250 new segments use controller
inputs. Room and position targets read live state to end a button hold.
Pathfinding branched from local snapshots to try movements and combat timing.
The final replay used no snapshots, warps, inventory grants or memory writes.

| Checkpoint | Room | Observed result |
|---:|---|---|
| 1773 | Overworld `58` | Threw a rock toward the tree, struck the Crow and collected leaf 1. |
| 1806 | Overworld `5A` | Defeated the Mad Bomber and collected leaf 2. |
| 1830 | `14:D2` | Cleared both Moblins and the Zol family. The Anti-Fairy survived. Collected leaf 3. |
| 1889 | `14:C6` | Took bombs and a recovery heart from beneath pots in D6. Threw a pot at its north shutter, entered the Knight's arena and collected leaf 4. |
| 1920 | `14:C5` | Bombed the left wall, defeated its Sword Moblin and collected leaf 5. |
| 1979–1980 | `10:C7` | After opening the castle gate in C3, returned via the southern prairie. Richard accepted the leaves in dialog `13D`, set the count to `FF` and moved to (88,32). |

Each of the first four rewards opened dialog `0E8`. The fifth opened `0E9`.
The five source-room status bytes at the fifth reward were `90/90/90/98/90`
in the order above. The Slime Key was outside this route.

| SHA-256 | Recording |
|---|---|
| `85434dc5be7e7284b53c8c42b3dcd8f674f73bc052da1ecad70e82d62a03e31e` | Shared 1730-checkpoint input prefix |
| `427d4b423bd820c213a9678ea9bf0b2146a24cb196f39b333eb14058ace99ee7` | PyBoy suffix |
| `ea00f70a470fed97645d81a9329c52d57eebfe831a4f812448e4bf05ff54f2e8` | Full PyBoy input |
| `10379f225efe178824111caeab5e99377f70e9f13d3ed89348e6d3006bc0e39b` | Full PyBoy frame trace |

## Fresh Java route and Richard handoff

Append the [286 Java controller segments](../../tools/opening/kanalet-leaves-java-extension.tsv)
to the same 1730-checkpoint prefix. Combat inputs differ between engines. Both
routes take the leaves in the same order and visit Richard through the opened
castle gate. The Java route equips the feather for the Mad Bomber and the
return across the prairie. It uses the bracelet to uncover the bomb in D6 and
throws a pot at the north shutter to reach the Knight.

| Event | Java checkpoint | PyBoy checkpoint |
|---|---:|---:|
| Crow in overworld 58 | 1783 | 1773 |
| Mad Bomber in overworld 5A | 1835 | 1806 |
| Guard room 14:D2 | 1856 | 1830 |
| Ball and Chain Soldier in 14:C6 | 1925 | 1889 |
| Left bombable wall's Sword Moblin in 14:C5 | 1959 | 1920 |
| Richard accepts the leaves in 10:C7, count FF | 2015 | 1979 |

Four Java changes affected the path.

- Cutting the bush in 4A now exposes its live staircase and warp. Re-entering restores the staircase from the room status as in the overworld object loader at 00:3361.
- Climbing the ladders in 1F:EB and EC now takes the room warp at ROM Y below 2C, following 02:6C7D.
- Warp loads clear the floor-switch latch at C1CB. Previously the Tail Cave switch could start the castle gate cutscene upon entering C3. The ROM clears lower WRAM at 01:442B. Adjacent room scrolls preserve the latch.
- The lower four pixels of dungeon doorway tiles BB/BC trigger the warp on collision, following 02:749B–74A9. Previously walking south out of D5 scrolled into unrelated room E5. The corrected route exits into overworld 59 and enters D6 through the other balcony door.

The Java pathfinding runs used snapshots to try controller sequences. The final
Java recording starts a new game and runs the selected inputs continuously.
Both captures used the opening capture tools with image output suppressed and
extra read-only observations. Neither final route used staged rooms, inventory
grants or injected combat hits. After the handoff Link stood at (104,47) in
Java and (105,47) in PyBoy. Richard ended at (103,32) in Java and (88,32) in
PyBoy. The handoff completed in both engines. The route ends before the villa
passage and the Slime Key.

| SHA-256 | Java recording |
|---|---|
| `60b5cea6aadfc4834fb15458d1219d907d04b42f18fcebc79a6a0f38afbfb73d` | Java suffix |
| `3c47b3560f30f84e3659578152a3518e3f6e76a72bf70516abfcba51cbda5083` | Full Java input |
| `2744b0b0b0a1a0986796dc872a79a352ce5647fdd44467f7f0fe4d602ec78b8c` | Full Java frame trace |

The fresh Java recording finished at checkpoint 2016 after 170027 frames.
ROM-backed regression checks passed for bush interaction, object parsing,
room transition boundaries and doors, dungeon puzzle entities and the five
Kanalet leaf sources.

### Destroyed castle wall in C5

On English DX v1.0, a PyBoy probe entered castle room C5 and set the left wall’s
hit countdown. After two ticks, cell $32 had changed from $90 to $91. Slot 14
held the rock debris actor ($05), slot 15 held the Sword Moblin ($14) carrying
the leaf, and the right wall remained active. This probe staged the hit.
The Java room regression places a bomb by the left wall, collects the Moblin’s
leaf, and checks the four redrawn background tiles and the intact right wall.

Bank $07:71C5–7246 spawns the Moblin, calls SmashRock, and replaces the room
object. Both indoor metatile tables map $91 to tiles $08–$0B. Java uses the
existing rock-smash animation and redraws the replacement from the user’s ROM.
The comparison covers the object, background tile IDs and spawned actors.
