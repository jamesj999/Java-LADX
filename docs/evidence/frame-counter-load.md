# Milestone 5.2 frame-counter load trace

The original English DX v1.0 ROM checks `wTilesetToLoad` and `wBGMapToLoad`
at `$00:0206–0211`. A request takes `.loadRequestedGfx`, runs
`LoadRequestedGfx` and the applicable audio steps, and jumps to the frame
wait at `$00:023A`. This bypasses the `hFrameCounter` increment at
`$00:024D` and the normal gameplay dispatch.
[`render_loop.asm`](../../LADX-Disassembly/src/code/home/render_loop.asm)

`LinkMotionMapFadeOutHandler` sets the destination map and room and resets
the world subtype to 0. `GameplayWorldLoad0Handler` queues the inventory
BG map `$02` outdoors, the extra clouds map `$09` in non-dungeon interiors,
or the minimap `$07` in ordinary dungeons. The next three requests come from
`GameplayWorldLoadRoomHandler` (tileset `$07` outdoors or `$06` indoors),
`GameplayWorldSelectTilesetHandler` (room-specific tileset `$09`), and
`GameplayWorldLoadRoomTilemapHandler` (room tilemap `$01`).
`LoadRequestedGfx` handles one request and clears both request bytes.
Ordinary scrolling uses the separate incremental tile-transfer path.
[`bank0.asm`](../../LADX-Disassembly/src/code/bank0.asm),
[`world_handler.asm`](../../LADX-Disassembly/src/code/world_handler.asm),
[`interrupts.asm`](../../LADX-Disassembly/src/code/home/interrupts.asm)

## PyBoy 2.8.1 and Java

The ROM trace used the shared button route and its ROM input overrides
through Tail Cave's entrance.
The forest target `$0A:$BD` is entered from overworld room `$62`. Room `$80`
is an earlier waypoint. Tick 0 is the first emulator observation with the
destination room ID. Each interval ends at the first observation after
`GameplayWorldLoad6Handler`. Counter values are hexadecimal.

| Warp | PyBoy tick 0 → end | BG map, tilesets | PyBoy ticks with zero delta | Candidate Java |
| --- | --- | --- | --- | --- |
| House `$10:$A3 → $00:$A2` | 2860 → 2886, `$53 → $5E` | `$02`, `$07/$09/$01` | 15 at offsets 2–4, 6–11, 13–14, 19–22 | `$53 → $5E`, same 26 deltas |
| Cave `$00:$62 → $0A:$BD` | 15322 → 15350, `$ED → $F8` | `$09`, `$06/$09/$01` | 17 at offsets 2–4, 6–13, 15–16, 21–24 | `$ED → $F8`, same 28 deltas |
| Tail Cave `$00:$D3 → $00:$17` (indoor) | 38024 → 38051, `$DF → $EA` | `$07`, `$06/$09/$01` | 16 at offsets 2–3, 5–12, 14–15, 20–23 | `$DF → $EA`, same 27 deltas |

All three windows advance the byte by 11. Each contains four executions
of `.loadRequestedGfx`. The room setup can span an emulator tick before
the tileset hook fires, and the room-specific request shares an observed
tick with a counter increment. Four CPU calls therefore give 15–17
zero-delta display ticks in these windows. Cycle timing at other destinations
and other starting phases remains open.

Three focused Java cases staged Link at the approach, walked through a
real ROM-backed warp and aligned the counter at the Java room replacement.
All three matched every measured delta and continued to emit audio on held
ticks. This establishes the relative load cadence for the sampled warps.
Java still uses its own synchronous room replacement and existing
transition duration. The aligned comparisons provide no absolute
cross-engine counter origin or whole-route parity.

## Regression result

The candidate failed 3 of 3,372 default tests and 43 of 52 extended route
tests across 10 classes. Twenty-four of the route failures share the Catfish's
Maw entrance replay, which was still in room `$9F` at the waypoint for
`$95`. Eight Turtle Rock cases reached `$5D` at the `bothkeys` checkpoint
for `$5A`. The other route failures covered the Key Cavern, Face Shrine,
Eagle's Tower and Signpost/Mamu replays. The default regressions were the
two Rooster routes and the Angler's Tunnel entrance route.

The known-gap case stops at `up+a*+b y=32 4` in room `$52`. Its diagnostic
prints room 82 in decimal. The Java baseline trace stayed at X=40, with
Y oscillating between 114 and 131 during the approach. PyBoy reached Y=32
at X=36 with 12 health on that segment. Under the candidate, Java lost all
health in the same room at (106,81), counter `$D5`. The runtime candidate
was withdrawn at the agreed fixture stop point. The existing route stays
in `knownGapTest`.

## Reproduce the ROM trace

Use the pinned [tool dependencies](../../tools/requirements.txt) and set
`ROM` to the user-supplied English DX v1.0 image. From the repository root:

```sh
mkdir -p java/build/frame-counter-load
head -n 309 tools/opening/tail-cave-warp-route.tsv > java/build/frame-counter-load/prefix.tsv
python tools/opening/capture.py --rom "$ROM" --body-trace-from 22 \
  --route java/build/frame-counter-load/prefix.tsv \
  --output java/build/frame-counter-load
```

The [full route](../../tools/opening/tail-cave-warp-route.tsv) has SHA-256
`7516e7d1d09a7d703ac6a87e99915cc5bed98153037db1f1b751f99e3abc1678`.
The 303-checkpoint prefix has SHA-256
`7d9d785056f5b6d50ef66fad2348021474fe72feadfc0ca1b360de1e467e9e2d`.
Read the `screen_counter` column and the `22f` load, `24d` increment and
`4513` WorldLoad6 events in `emulator-body.tsv`. The final two fields of
each CPU event are the tileset and BG map request bytes. Keep the output
local because capture also writes ROM-derived frames.
