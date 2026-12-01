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

The Knight still lacks the ROM's walking, wind-up and iron-ball attack. The bombed-wall handler releases the correct enemy but omits the ROM's debris and wall metatile redraw. The room checks establish leaf acquisition and persistence at the reward checkpoint. Castle traversal, frame-by-frame fight fidelity and a continuous five-leaf route were outside this comparison.
