# Fresh-file Angler’s Tunnel through the key-drop event

On develop `60fdf12b`, the fresh Java route earns the map and three chest
keys, spends them on the approach to room `$69`, and triggers the key-drop
event. The stock capture then crosses the flooded south passage to room
`$72` with half a heart. A second route reaches the basement approach in
`$7D` via the stairs in `$6A`. The basement key pickup and Flippers remain
open.

The recovered [first-key recording](../../tools/key-cavern/fresh-angler-first-key-java.tsv)
is retained byte for byte. Its prior stock capture earned the first key
before blocking on the later `right+a* room=0x78` target. The two runs below
use the alternate first-key route recovered from the prior controller
recordings. Append the [key-drop suffix](../../tools/key-cavern/fresh-angler-key-drop-java.tsv)
and then either branch to the [full fresh D4 entrance
recording](angler-key-waterfall.md#fresh-java-route-from-yarna-desert-to-d4).

| Zero-based Java trace frame | Room | Milestone |
|---:|:---:|---|
| 369039 | 7A | Enter D4 |
| 372732 | 6A | Map acquired |
| 384485 | 71 | First chest key at (119,72) |
| 394013 | 65 | Second chest key at (89,58) |
| 402994 | 7B | Third chest key at (74,90) |
| 410526 | 6A | Third key spent at the key block |
| 414099 | 69 | Stock checkpoint shows key actor `$30` at (40,60) after clearing the room |
| 415705 | 72 | South passage ends at (100,106), 4 health units and zero keys |

## Basement approach

The [basement attempt](../../tools/key-cavern/fresh-angler-basement-attempt-java.tsv)
branches immediately after clearing `$69`. It walks east along the top
bank to `$6A`, approaches the stairs from the south, and enters `$7D`
at (136,16) with 4 health units (first seen at frame 414356). Holding Left enters the flooded passage, where Link dies in `$7D` at frame 414464, at (83,112).
The stock capture times out at the `room=0x7c` target.
This is a reproducible blocker for this approach at the available health.
The separate south passage crosses `$74 → $73 → $72`. A diagnostic Boots
and Feather jump reached `$6D`, where a westward attempt lost the remaining
health. Neither attempt established an engine defect that prevents a
different route to Flippers.

## Original ROM observations

The repository's [staged ROM script](../../tools/anglers-tunnel/compare.py)
ran with PyBoy 2.8.1 under Python 3.12 on English DX v1.0. Its independent entrance
run reached the map in `$6A` and the first chest key in `$71` at (120,74).
The staged basement key settled at (56,117) in `$7C` with the source event
set. The staged chest in `$60` awarded Flippers at (76,58).
A further staged `$7D` warp at (136,16), with the source event set and no
Flippers, remained in `$7D` after 180 frames of repeated Left input and
dropped from 64 to 52 health units. The Java and ROM runs use different
starting health and actor timing. The side-view water handler at
`$02:692B` checks Flippers before allowing swimming, so the key appearing
in the basement is a separate milestone from collecting it.

The current Java staged `AnglersTunnelRouteTest` also reproduces the prior
failure at its second-key checkpoint. The saved sequence expects `$65`
and remains in `$6B`. The fresh run above reaches `$65` and earns the
second key with different inputs.

## Reproduction

```sh
cat "$out/java-angler-entrance.tsv" tools/key-cavern/fresh-angler-key-drop-java.tsv \
  tools/key-cavern/fresh-angler-south-passage-java.tsv \
  > "$out/java-angler-interior.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-angler-interior.tsv" \
  -PopeningOutput="$out/java-angler-interior")
python tools/anglers-tunnel/compare.py --rom "$ROM"
```

For the basement attempt, replace `fresh-angler-south-passage-java.tsv`
with `fresh-angler-basement-attempt-java.tsv`. The stock capture writes a partial frame trace when it hits the
room target timeout. Controller inputs start at file creation in both
cases. Capture frames were kept outside the repository.

| Recording | SHA-256 |
|---|---|
| Full entrance input | `04e172dbcd4f6a37ba83a9e31d3461070e1c1451e724a5c2a98eff7b532109a4` |
| Recovered first-key suffix | `4a2bfb5a1830370dd1b97a1dee3185345326c2d42f1ca79af1db1da07babf9d5` |
| Key-drop suffix | `4221cde553bbe1e58766dfd59695d03f8b10a4e93920edd5c849e442643dcd98` |
| South-passage suffix | `09406f5c2b6637b720fad102c42ac92a411aa5dd2f538b42c8aaf16b64e6dbd0` |
| Full south-passage input | `607c7bbc125bc798509486c7b419f1d7b6bee37b86cc6d0774f4101b2ebe33b4` |
| South-passage trace, 415,706 frames and 5,645 checkpoints | `f8f7f28ef069889dd84c0599d37c375cfb82241216605afc2f8dc196fc2171c3` |
| Basement-attempt suffix | `4209805dac8cda397c91f09a67c1e8b38b3247ef779ada8da4e96a30fb31f0bc` |
| Full basement-attempt input | `90db25d6d3fd638805d7d06ece81accc7563d7578df26f4cdc03b8c157fb5df0` |
| Basement-attempt partial trace, 416,401 frames | `11bcf9461c3e1bce44047ef139d8750776fa59a3c68f1e7dd13ebdfc80a602f8` |

## Dry route to Cue Ball on develop `52b5457e`

Append the [Cue Ball attempt](../../tools/key-cavern/fresh-angler-cue-ball-attempt-java.tsv)
to the full south-passage input. From `$72`, a Pegasus Boots and Feather
jump reaches `$6D`. Two Feather jumps past the enemies and a turn onto the
north path lead to `$67` and the fourth small-key chest in `$68`. Link earns
the key at (43,58) with half a heart. The route leaves the flooded basement
for after Flippers.

Link dies to enemies after opening the chest and retains the fourth key
through the normal Continue menu. A first attempt at the lower east shutter in `$77`
ends in another Game Over. After Continue, Link equips the shield and sword
to clear the beetles and Zol and take the opened shutter. From `$78` he
uses the Boots and Feather across to `$79`, then goes north through `$75`.
In `$70` he clears the gels before the northward dash-jump to `$6A`.
He reenters `$69` along the top bank and spends the fourth key on the
north door into `$64`.

Link enters Cue Ball's room with 12 health units. The recorded fight
faces up at (83,111) and uses the four-frame sword presses and eleven-frame
gaps from the [staged D4 controls](anglers-tunnel-interior-route.md).
Cue Ball reaches the south leg of its patrol and starts spinning near
Link. Link loses the remaining health in `$64` with Cue Ball still active.
A separate timing probe from (103,115) landed a hit but lost eight of the
12 health units during the first south-leg pass. The recorded failure
establishes where the controller route stops. A Cue Ball defeat and the
Flippers pickup remain open.

```sh
cat "$out/java-angler-interior.tsv" tools/key-cavern/fresh-angler-cue-ball-attempt-java.tsv \
  > "$out/java-angler-cue-ball.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-angler-cue-ball.tsv" \
  -PopeningOutput="$out/java-angler-cue-ball")
```

The stock Java capture reproduced the original 415,706-frame south-passage
trace byte for byte, then completed 5,809 total input checkpoints before
reporting `Route ended before Link continued`. The rows below use zero-based
trace frame numbers.

| Frame | Room | Observation |
|---:|:---:|---|
| 415,705 | 72 | South-passage handoff, (100,106), 4 health units |
| 416,368 | 68 | Fourth chest key acquired |
| 416,877 / 419,254 | 7A | Continue restores health and retains the key |
| 420,798 | 78 | East shutter crossing after clearing the enemies in 77 |
| 423,746 | 69 | Fourth key spent at the north door |
| 423,769 | 64 | Cue Ball room entered with 12 health units |
| 424,010–424,024 | 64 | Link loses one health unit every two frames at (83,111) during the first spin |
| 424,108 | 64 | Health reaches zero at (83,111) with Cue Ball still active at (92,103) |

`java-angler-interior.tsv` is the full south-passage input from the
reproduction section above.

| Recording | SHA-256 |
|---|---|
| Cue Ball attempt suffix | `9d558ce6a187e1af9d607b3265c62c11468199fe13f4b0f354f2e7e437e5ebfe` |
| Full fresh Cue Ball attempt | `5c5261db9b5940f9d416b8489facedb1f8086637dd25fc971d0e1ccc82a460e8` |
| Stock partial trace, 424,109 frames | `f00affd5ff9fa208cf807527292cabed344ae29b64874e06ee143598b2f8a890` |
