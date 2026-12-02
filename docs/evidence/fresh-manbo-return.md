# Fresh Manbo refusal to the rapids

## Production warp selection and fresh replay

The prototype selected the position-matched record for multi-warp
overworld stairs. The production change uses the same ROM lookup for
those stairs with the engine's existing tile coordinate conversion.
A staircase whose tile has no decoded record stays armed. Indoor stairs
use record zero, as the fade handler does at `$00:18B3`.

The earlier divergence also occurred in `$2B`. The first D4 entrance
already used the door at `$14` and reached `$03:$7A`. The key-drop replay
later exited D4, walked right from (72,51), and triggered the staircase
near (99,51). Stock Java sent it back to D4. The retimed
[key-drop suffix](../../tools/key-cavern/fresh-angler-key-drop-java.tsv)
walks Up through the door from (72,51), then walks right to X84 and
waits for the existing entrance sequence. The rest of the route uses
the recorded controls.

PyBoy ran English DX v1.0 with the house exit redirected to stage
`Overworld2BAlt` (status `$D82B = $90`). The ROM loaded both entrance
positions, `14 26`, and both destination records. Ordinary movement
after staging produced these arrivals:

| Staged position | Input | First destination and spawn |
|---|---|---|
| (72,51), no Flippers | Up | `$03:$7A` at (80,124) |
| (94,51), no Flippers | Right | `$1F:$E9` at (40,32) |
| (104,67), Flippers | Up | `$1F:$E9` at (40,32) |

Rebuild the full Surf Harp route using the retimed key-drop suffix,
then append the Manbo approach and stair probe. The hashes in the
earlier sections describe the historical recordings.

| Retimed recording | SHA-256 |
|---|---|
| Surf Harp prefix | `dbf8d557277439f808c2302470c2b27b23229a2e65b10a54b1c6a753de866a2a` |
| Through Manbo's refusal | `278ab4a492e38a62291da679f0b99b0714548c5e03efba900ae56154a6e031d0` |
| Through the stair probe | `591b1c3dcf0ff14437c29d81ce89261aaf9749fb512e0660c5daecad085a1b25` |
| Java frame trace | `2cfc1eb7405675ef1d56a63de1e185ec4f85c0219cfc8b7894103b99beaa7c33` |

`OpeningRouteCapture` completed 6,337 checkpoints in 519,676 frames.
It entered D4 at frames 369,039 and 371,071 and reached
`$1F:$E9` at (40,32) on frame 507,555. Against the 506,208-frame
stock refusal trace, exactly 243 rows differ, covering frames
371,026–371,268 in the retimed D4 re-entry. The remaining shared
rows, including the Surf Harp award and Manbo refusal, match byte
for byte. The stair probe ends at (132,80) in `$38` with 40 health
units and the earned inventory.

## Historical probes on bfa41023

The [river probe](../../tools/key-cavern/fresh-manbo-rapids-probe-java.tsv)
continues the [fresh Manbo refusal](fresh-manbo-approach.md) on
`f0fe6c7d`. Link leaves the cave by ordinary input and keeps his seven
hearts, flippers, Surf Harp, trade item `$07`, and inventory. He has
Pegasus Boots and sword equipped and backpack bytes
`03 04 0C 02 0B 0A 00 00 00 00`.

## River exits

From `$2C` at (76,67), swim north to Y≈47 before turning east. This
passes above the walled pit at cell `$35`. The macro expands over
rows 3–6, while the eastbound water corridor is on row 2. The earlier
eastward stop at (76,67) was at the pit wall and did not bound the
upper channel.

| Room | Result |
|---|---|
| `$2D` | Upper channel reaches (101,44) and continues east to `$2E`. |
| `$2E` | Centering on X72 above the south edge opens the scroll into `$3E`. The upper channel also continues into `$2F`. |
| `$3E` | Upper basin stops at Y64. The row-4 strip beginning at cell `$42` is `$CA`, solid in the overworld physics table. Repeated swimming and diving inputs do not cross it. The flanking walls bound X to 36–76 along that approach. |
| `$2F` | Swimming south down the east channel stops at (134,96). Solid `$CA` at cells `$57` and `$68` pinch the channel. Left, down-left with swim strokes and down-right with dive inputs leave Link at Y96. |

The regular banks around `$28`–`$2C` use solid objects such as
`$2B`, `$2C`, `$2D`, `$38` and `$3A`. The lower beach or grass
behind a cliff is a separate surface. The ROM gives `$43` and `$4A`
the special down-only overworld ledge flag. These solid banks do not
use that flag. The layout and physics references are
`Overworld28`–`Overworld2F`, `Overworld3E`,
`WalledPitObjectOffsets` and `OverworldObjectPhysicFlags`.

## Reproduction

Assemble the refusal prefix as documented in the
[fresh Manbo evidence](fresh-manbo-approach.md).

```sh
out=/tmp/manbo-return
mkdir -p "$out"
cat /tmp/surf-clear/surf-harp.tsv \
  tools/key-cavern/fresh-angler-manbo-approach-java.tsv \
  tools/key-cavern/fresh-manbo-rapids-probe-java.tsv > "$out/rapids.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/rapids.tsv" \
  -PopeningOutput="$out/rapids")
```

| Input | SHA-256 |
|---|---|
| Refusal prefix | `59381ddc695ac7b81f41fde4f865a214954f3e3766f862f07385be19ae726626` |
| Rapids suffix | `47e4431fe6b090793913ee2bc8c8d36e6f16ae655ca010bf16b2c977e8827d7c` |
| Combined route | `c2bb37c538d1796a147295d084ea02d54aac89812193b185d0f94916b7deb310` |

Stock `OpeningRouteCapture` completed 6,308 checkpoints over 511,134
frames. Its first 506,208 trace rows match the documented stock Manbo
capture byte for byte. Trace SHA-256 is
`fbdeb69f4ff34199e7d6e1db07ebf3776804cc00d52b43a56cf981ca62ea975b`.

## Alternate staircase

The drained `Overworld2BAlt` has two warp records. The door at cell
`$14` leads to `$03:$7A` at (80,124). The `$C6` staircase at cell
`$26` leads to `$1F:$E9` at (40,32). From the refusal, the first
five controls in the [stair probe](../../tools/key-cavern/fresh-manbo-stair-probe-java.tsv)
reach cell `$26` from the river.
Stock Java incorrectly sends Link into `$03:$7A`.

The ROM staircase trigger at `$02:5560` starts the shared fade.
For overworld warps, `$00:18B5–18DE` matches Link's tile
`((Y - 8) & $F0) | (X >> 4)` against the warp positions before
selecting the corresponding record. Indoor fades keep warp zero.
A local prototype applied that selection for multi-warp overworld
stairs in `RoomTransitionController.pollStaircaseWarp`. The variant
enabled immediately after the refusal enters `$1F:$E9` with the
earned file intact. Enabling it from frame zero changes checkpoint
4,613 of the stock prefix from D4 to `$1F:$E9`. The unchanged
recording then fails at checkpoint 4,753 on `up room=0x6f 0`.
The prototype was kept out of production pending a replacement
for that earlier crossing.

`IndoorsAE9` has a return stair at cell `$12` to `$2B` at
(104,48), plus an east scroll at Y80 to `IndoorsAEA`. At
(60,80) in `$EA`, walking stops at the hookshot target `$A7`
in cell `$44`, with pit `$AE` in cell `$45`. The file lacks
the Hookshot. Equipping Roc's Feather on B and jumping during a
Pegasus Boots dash crosses the gap. The stair at cell `$68`
returns Link to `$2D` at (88,80), on the dry shelf south of the
river. From there a feather jump clears the congested shelf and
Link reaches `$3D`, then walks west through `$3C`, `$3B`,
`$3A` and `$39`.

Two westward approaches from the footpath were tested:

- The stairs at X24 in `$39` return to the southern shelf in `$29`.
  Going west enters `$28` at (149,102). The shelf stops Link near
  (100,99) against the solid `$2F` strip at `$65–$67` and at
  (100,90) against the north bank at `$55–$57`. The earlier route
  can descend into this area from the west, but the reverse
  approach stops below the bank.
- Returning to `$39` and walking west at Y43 reaches the east
  enclosure in `$38`. Walking or jumping west at Y43 stops at
  X116 beside the solid `$37` column at `$16–$36`. Up stops
  at (116,26), and down stops at (116,64) above the `$3C` corner
  at `$47`. Moving east to X136 allows southward movement to
  Y80, where the `$2F` bank at `$58–$59` blocks the lower
  river. A westward feather jump stops at (132,80). This test
  ends with 40 health units and the earned inventory intact.

The prototype controls start after the same 506,208-frame refusal.
They require the corrected warp selection from that point forward.
The diagnostic run ended at elapsed frame 519,676. Its probe suffix
SHA-256 is
`46320ff5e3722f8fe1b8987a83e87266ce3cee132835bda0aae5f002af631948`.
The refusal prefix plus this suffix hashes to
`a79900a5b6fabebcdc2934fc5511a0a817037d2c4e8575f7e6ddfdab6c2e8fcb`.
The file records the elapsed durations of the blocked direction holds.
The [Dream Shrine route](dream-shrine.md) remains independently
verified. Neither branch of this fresh replay reached Mabe or the
Ocarina.
