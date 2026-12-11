# Color Dungeon cemetery entrance

Both runs started in overworld room `$77` at ROM coordinates `(88,50)`
with a Power Bracelet and no follower. The Java test used a single debug
teleport and eight hearts to absorb Ghini hits while realigning. The PyBoy
2.8.1 run staged the same position through a redirected house exit in the
user's English DX v1.0 ROM (MD5 `07c211479386825042efb4ad31bb525f`).
Only controller input and idle frames followed staging.

Before the fix, holding Down left `$C5` at the first stone's cell `$35`.
Both final runs cleared cells `$35,$33,$13,$15,$17` in that order, settled
the stones as `$C4` at `$45,$32,$03,$16,$07`, and revealed stairs `$C6`
at `$17`. The ROM's four warp position slots read `$17,$15,$33,$35`.
The fifth door record replaces slot zero as the counter wraps at
[`$00:33A8`](../../LADX-Disassembly/src/code/bank0.asm#L6345).
Both runs arrived in map `$FF`, room `$12`, at `(80,92)` with the two
entrance guards. The check compares terrain, warp data and arrival state.
Ghini movement and frame timing differed.

The [Java route](../../java/src/test/java/linksawakening/app/ColorDungeonEntranceTest.java)
ran 986 frames. The ROM route used 120 idle frames and then
`down 75, left 16, down 19, left 75, left 12, up 100, wait 40, up 16,
right 86, wait 40, down 19, right 48, up 73, wait 42`, with one additional
release frame after each direction hold. SHA-256 hashes use one lowercase
button name or `wait` per frame, each followed by LF.

| Route | SHA-256 |
| --- | --- |
| Java | `00edf734585955da972a8f09e6d843b79397dbc84afa06ab7da1c2ac97b21af3` |
| ROM | `0113a1408a68d24b407b907f217b3164b9c69f766bddf5cee2ba63ebde6d0946` |

## Color Dungeon interior and Fairy Queen

The [Java interior test](../../java/src/test/java/linksawakening/app/ColorDungeonInteriorTest.java)
starts in `$FF:$12` at `(80,92)` with a level-2 sword, Roc's Feather, a
level-1 Power Bracelet, Magic Powder, Bombs, and fourteen hearts. Dungeon
items and room completion flags start empty. The route follows room
adjacency from [`MapLayout11` at `$14:44E0`](../../LADX-Disassembly/src/data/maps/layouts.asm#L124).
The reward tables are
[`ColorDungeonEventsTable` at `$14:4200`](../../LADX-Disassembly/src/data/events/dungeons.asm#L39)
and [`ColorDungeonRoomChestsTable` at `$14:4860`](../../LADX-Disassembly/src/data/chests/color_dungeon.asm#L7).

| Java checkpoint | Observed outcome |
| --- | --- |
| `$FF:$12` | Both guardian answers accepted. Room status bit `$10` set and north passage traversed. |
| `$FF:$0F`, `$FF:$11` | Rotoswitch chest gives Compass. Sword, bracelet and throws seat the two Color Shells for the Stone Beak. |
| `$FF:$08 → $09 → $03` | Rotoswitch Small Key opens the north door in `$09`. Powder and sword hits defeat Giant Buzz Blob. |
| `$FF:$02` | Three-block passage opened and Nightmare Key collected. |
| `$FF:$14 → $10 → $0C` | Chest Small Key opens the north door in `$10`. Avalaunch defeated. |
| `$FF:$07 → $05` | Four Color Shells seated. The resulting Small Key opens the west door in `$05`. |
| `$FF:$04 → $00 → $01` | Crystal switch toggled, Nightmare Door opened, Hardhit Beetle defeated, and the east shutter traversed. Boss room status bit `$20` is set for all three bosses. |
| `$FF:$01 → $00:$77` | Red Mail `01`, live Link OBJ colors from `$21:5528`, doubled level-1 sword damage against a red Color Ghoul in the combat lookup, cemetery arrival `($78,$2E)`, and tunic plus palette restored from SRAM. |
| Staged `$FF:$01` revisit | Declining Red reopens the choice. Choosing Blue writes `02`, uses live OBJ colors from `$21:5530`, and reduces eight incoming damage units to four through the damage application path. A second staged entry with Blue equipped switches to Red. |

The connected Java route uses controller input after entrance staging and
follows the live door, combat, item and warp handlers. Color Shell throws
use the generic stunned lift at
[`$03:4E35`](../../LADX-Disassembly/src/code/entities/bank3.asm#L1245)
and the Color Dungeon fall branch at
[`$03:4CCD`](../../LADX-Disassembly/src/code/entities/bank3.asm#L1009).
The focused Blue check stages the chamber twice and retains the earned tunic
between entries.

The Java input hashes use one line per advanced frame, including idle after
staging. Button names are lowercase, simultaneous buttons are sorted and
joined with `+`, and idle frames use `wait`. Lines end with LF.

| Java route | Frames | SHA-256 |
| --- | ---: | --- |
| Connected Red Mail | 20,555 | `83ed64d9e693e94cb1c4d5d918affc8179143d14e89bebae72dc0c07a5b7d123` |
| Focused Blue Mail and revisit | 3,593 | `f567c984d56496e291654a667c041cc8ab5e239a9634a06ac74fb0fe737002ff` |

The Fairy Queen is entity `$84` in
[`ColorDungeon01Entities` at `$16:5667`](../../LADX-Disassembly/src/data/entities/color_dungeon.asm#L7).
The Big Fairy dispatcher at
[`$06:70A7`](../../LADX-Disassembly/src/code/entities/06_big_fairy.asm#L18)
branches to the Color Dungeon routine at `$36:505F`. The approach and A-button
check is at `$36:50E4`. The dialog sequence offers `$268`, confirms Red with
`$25D` or Blue with `$2AE`, and offers `$25C` again after declining. The
confirmed sequence opens `$26B`, writes `wTunicType` at `$36:52C4`
(`$DC0F`), displays `$25B` for Red or `$25A` for Blue, then opens `$26C`.
The exit is the first warp in [`ColorDungeon01` at `$0A:7BBE`](../../LADX-Disassembly/src/data/rooms/color_dungeon.asm#L10),
with record bytes `E0 00 77 78 2E`.
[Bank `$36` reward states](../../LADX-Disassembly/src/code/entities/bank36.asm#L2844)
and [DX dialog text](../../LADX-Disassembly/src/text/dialog_dx.asm#L71).

### PyBoy reward probe

Run the [focused probe](../../tools/color-dungeon/fairy-queen-probe.py) with
`python3 tools/color-dungeon/fairy-queen-probe.py "$ROM"` and PyBoy 2.8.1.
The English DX v1.0 ROM starts from a fresh cartridge session for each case.
The probe stages Link at `$FF:$01 (72,72)` through a redirected house exit and
sets the starting tunic before loading the chamber. Controller input advances
the actual reward dialog and exit. The hook at `$36:52C7` reads `$DC0F`
immediately after the write, once per case.

| Starting tunic | Choice | `$DC0F` at `$36:52C7` | Exit bytes `DBA5 FFF7 FFF6 FF98 FF99 DC0F` |
| --- | --- | --- | --- |
| `00` | Red | `01` | `00 00 77 78 2E 01` |
| `00` | Blue | `02` | `00 00 77 78 2E 02` |
| `01` | Blue | `02` | `00 00 77 78 2E 02` |
| `02` | Red | `01` | `00 00 77 78 2E 01` |

The emulator probe covers dialog, tunic writes and exit coordinates. The
interior route, damage effects, submitted OBJ palettes and save persistence
are Java checks. The Java transformation uses the got-item pose, treasure
jingle and OBJ palette changes. The ROM's tunic prop and background tile
wipe remain outside the comparison.
