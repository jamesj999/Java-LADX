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
