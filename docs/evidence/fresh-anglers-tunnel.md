# Fresh-file Angler’s Tunnel through the key-drop event

The key-drop recording now re-enters D4 through the actual door after
the overworld warp selector correction. The checkpoints and hashes
below record the earlier captures. See the
[retimed fresh replay](fresh-manbo-return.md#production-warp-selection-and-fresh-replay)
for its current verification.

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

## Fresh Flippers route on develop `26216295`

The [Flippers suffix](../../tools/key-cavern/fresh-angler-flippers-java.tsv)
branches after the 40-frame wait immediately following the first entry
into `$64`. All input through that wait is shared with the recorded
Cue Ball attempt. The earlier attempt is retained as a reproduction of
the 12-health failure.

Moving straight up from the entry, fighting from the left at X52, and
facing down from (83,105) each exhausted the 12 health units.
The successful branch moves right from (83,115) to (103,115), faces up
and waits 90 frames before starting four-frame sword presses with
eleven-frame gaps. The earlier strike timing intercepts Cue Ball as it
turns onto the south leg. Link keeps all 12 health units through the
defeat. The miniboss fairy refills him to 48.

The route goes around the east side of the return warp in `$64`, turns
north at X86, and holds Up through the scroll and the moving blocks in
`$61`. At (120,31) it equips the Power Bracelet on B and uses the
staged handle pull. In `$60` the staged chest approach ended near the
east wall with enemies still active. The fresh suffix recovers to X72,
uses intermittent sword presses while approaching Y58, and opens the
chest. The read-only driver showed the Flippers progression flag set and
dialog `$9C` at (72,58), with 20 health units.

### Cue Ball damage

A read-only Java probe of the original failed route observed a single
eight-unit damage enqueue at frame 424,008 and 80 frames of
invincibility. The buffer decayed by one on alternating frames beginning
at 424,010, taking health from 12 to 4. The next enqueue occurred at
424,100, after invincibility expired. The two-frame cadence therefore
reflects buffered application of each hit to gameplay health and the
heart display.

The ROM Cue Ball handler at `$06:4BB4–4BE0` skips collision while Link
is airborne and uses the patrol direction and spin state to select
sword armor before calling the shared collision routine. In a staged
PyBoy run on English DX v1.0, a house-exit warp to `$64` at (83,111)
with 24 health produced the same eight-unit buffer and 80-frame
invincibility on contact. Reading `$DB94`, `$DB5A` and `$DBC7`
showed the buffer drain and health decrease on alternating frames,
from 24 to 16, matching the health update at `$02:6385–6399`. This
comparison covers the damage cadence. The Java route required only
controller input changes.

### Reproduction

With `java-angler-interior.tsv` from the south-passage reproduction above:

```sh
sed -n '/^up room=0x64 0$/{p;n;p;q;};p' \
  tools/key-cavern/fresh-angler-cue-ball-attempt-java.tsv > "$out/java-cue-prefix.tsv"
cat "$out/java-angler-interior.tsv" "$out/java-cue-prefix.tsv" \
  tools/key-cavern/fresh-angler-flippers-java.tsv > "$out/java-angler-flippers.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-angler-flippers.tsv" \
  -PopeningOutput="$out/java-angler-flippers")
```

The stock capture completed all 5,985 checkpoints across 428,447 frames.
Its first 423,848 frame rows match the failed Cue Ball capture byte for
byte. The stock checkpoints show Cue Ball's defeat and fairy spawn at
12 health, the handle crossing, and the chest reward actor at (72,36).

| Zero-based Java trace frame | Room | Observation |
|---:|:---:|---|
| 423,847 | 64 | Shared handoff at (83,115) with 12 health |
| 424,955 | 64 | Cue Ball gone, fairy active, Link still at 12 health |
| 425,837 | 61 | First frame in the handle room |
| 426,764 | 61 | Handle fully pulled at (120,80) |
| 426,895 | 60 | First frame in the Flippers room |
| 428,446 | 60 | Flippers chest reward and dialog at (72,58), 20 health |

| Recording | SHA-256 |
|---|---|
| Cue Ball prefix extracted from the prior attempt | `88c11ab26aece9bdf28d5d16b35f6949d90f381ba90bc4d7aaa23c6460a8d92d` |
| Full shared input through the handoff | `2a6778b478491e10742f0029cc34f11be8af1bfe8c123b7a8aa13a021e15c3a9` |
| Flippers suffix | `31e6e3a9b0ffee52c00036f376a1e167a267149a83700b9fa79478a5ce7f1569` |
| Full fresh Flippers input | `271414f6fafde50bd75f00d61674bb1986a2e47977d0eca19053cdddd3383ee9` |
| Stock Flippers trace | `9d474e5ec2d7ad45e76889b17296ba873148bf8636d4ccb80ac13ba7d80bf559` |

## Fresh route from Flippers to Angler Fish on develop `0abdd440`

Append the [boss attempt](../../tools/key-cavern/fresh-angler-boss-attempt-java.tsv)
to the full Flippers input above. The suffix uses ordinary controller
inputs from the Flippers dialog through the first Angler Fish attempt.
It includes the failed approaches and Continue inputs that lead to the
successful basement and Nightmare Key routes. Fixed 2,001-frame holds
with a one-frame release preserve the timing of exploratory attempts
that ran into a wall or missed a room transition.

After the Flippers award, the south door in `$60` stayed shut while
enemies were active. Continue retained Flippers. The return warp and
the moving-block room provided a way back to `$64`. From there Link
took the east crossing from `$69` into `$6A` and descended its staircase.
Holding Left alone in the basement led to repeated damage near the
floor of `$7D`. Equipping Roc’s Feather on B, jumping and swimming
left, then climbing before the west boundary reached `$7C`. The key
settled at (56,117). Link swam down from the shelf at X116, crossed
underwater and picked it up.

The direct return through `$7D` ended on the spikes. Continue retained
the small key. Link took the lower approach through `$69 → $68 → $67`,
solved the hidden five-tile sequence, and descended the revealed
stairs. The sequence was (40,80), (120,80), (40,48), (120,48), (88,64).
The route reached `$67` from the east, so the visible puzzle in `$63`
remains open on this fresh file.

The Thwomp ride opened the path to the Nightmare Key. A return through
`$72` stalled at the east edge near (140,32), including a Feather
attempt. After Continue, Link reached `$73` via `$69 → $6F → $74`,
stepped on the switch, and used the basement key in `$6E`. He swam
through `$5F → $5E` and climbed into the west side of `$6D`.
In `$6C`, a horizontal dash-jump from Y48 stalled against the
obstacle at X132. A higher Feather approach, then a turn south at
X116, reached the central lane. Link opened the Nightmare Door,
descended through `$EF`, and entered Angler Fish’s arena.

The encounter starts with 20 health units. The first hit after the intro
takes Link to 8. Sword pulses while swimming down and right fail to reach
the lure. A diagonal swim closes the distance, but the second attempt,
repeated B from (65,70) facing right, ends with Link at zero health and
Angler Fish still active. The same input then selects Continue. This is
a reproducible fight failure at the recorded position and timing. The
Surf Harp remains open.

### Original-ROM comparison

The [PyBoy comparison](../../tools/anglers-tunnel/compare.py) uses English
DX v1.0 with isolated rooms reached through a redirected house exit.
The fresh Java and staged ROM inputs start at different points in the
game. The comparisons cover puzzle order, passage motion, enemy
placement and item state.

| Milestone | Fresh Java | Original ROM evidence |
|---|---|---|
| Basement pickup | Key settled at (56,117); one small key at (54,102) | Key settled at (56,117); one small key after swimming left from (116,97), with Flippers staged |
| Hidden glints | Pattern 2 revealed the stairs and Link descended to `$1F` | The staged [four-selector probe](dungeon-puzzle-entities.md#anglers-tunnel-glint-sequences) observed the same pattern and the staircase write at `$18` |
| Thwomp | Bottomed at Y100. Link boarded at (82,81), rose to (82,32) and exited at (40,112) | Bottomed at Y99. Link boarded at (82,81), rose to (83,32) and exited at (40,112) |
| Nightmare Key | Chest awarded the key at (40,42) | Same chest and pickup position |
| Key block | Consumed the basement key in `$6E` at (40,58) | Approached from the south and consumed one staged key in `$6E` |
| Angler Fish | Arena `$FF` loaded actor `$65` at (104,48), then dialog `$B2` | The [staged boss comparison](d4-d5-bosses.md#original-rom-state-comparisons) observed the same initial position, with 10 boss HP |

### Reproduction

Use the full `java-angler-flippers.tsv` from the preceding reproduction.

```sh
cat "$out/java-angler-flippers.tsv" tools/key-cavern/fresh-angler-boss-attempt-java.tsv \
  > "$out/java-angler-boss-attempt.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-angler-boss-attempt.tsv" \
  -PopeningOutput="$out/java-angler-boss-attempt")
python tools/anglers-tunnel/compare.py --rom "$ROM"
```

Stock `OpeningRouteCapture` completed 6,219 checkpoints in 501,712 frames.
All 428,447 frame rows through the Flippers award match the previous
stock capture byte for byte. No gameplay code changed.

| Zero-based frame | Room | Checkpoint |
|---:|:---:|---|
| 442,752 | 7D | Enter the basement from `$6A` |
| 443,779 | 7C | Collect the fallen small key |
| 451,408 | 1F | Descend the hidden glint stairs |
| 452,233 / 452,331 | 1E | Board the Thwomp and ride to Y32 |
| 452,452 | 72 | Exit the ladder at (40,112) |
| 452,634 | 76 | Nightmare Key flag set |
| 468,071 | 6E | Small key count falls to zero at the key block |
| 496,031 | 66 | Enter after unlocking the Nightmare Door |
| 500,416 | FF | Enter Angler Fish’s arena |
| 501,470 | FF | Health reaches zero at (63,76) |
| 501,711 | 7A | Continue ends at the entrance with the Nightmare Key |

| Recording | SHA-256 |
|---|---|
| Boss attempt suffix | `33213d28ceb561c02601e3b345eec0a60e6bd3c651d4751b2d52f56e9f5f5d94` |
| Full input from file creation | `ea7c7fac6b102efd39d5e76b3c1a9f19fca233f24261e745e641bf563490d9ba` |
| Stock frame trace | `793a8b8f1b773fd84d8750319e0909f4a05457b9a1a49f38c809e17e9a13b120` |

## Fresh Surf Harp clear on develop `876941f9`

The [Surf Harp recording](../../tools/key-cavern/fresh-angler-surf-harp-java.tsv)
branches immediately after the first `down room=0xff 0` segment. Link
starts the branch at (84,15) with 20 health units, Pegasus Boots on A
and the level-one sword on B. All earlier inputs, including the
Continues, are preserved. The branch uses ordinary controller inputs
and requires no additional Continue.

The [staged Java clear](anglers-tunnel-interior-route.md) supplied the
four-frame sword presses and thirteen-frame gaps. Its eight-heart
capacity, blue tunic and medicine were staging choices. On the fresh
file, a first probe took Angler Fish from 10 HP to 5 HP by swinging
right from X68–79 as the lure crossed Link's height. Link lost 12
health units before those hits and died when the fish charged across
his lane. The successful route moves down and left after the intro
and turns right for the rising lure. It lands two hits before Link
takes four units of damage. Subsequent approaches restore sword
range after recoil. The route stays above the body during the charge
and lands the last two hits as the lure comes back to the right.
Link has 16 health units when the fish dies.

Read-only Java diagnostics tracked the room-authored actor's HP
and position, distinguishing it from spawned actors with the same
type. The lure is 16 pixels up and left of the body. The English DX
v1.0 ROM and handler at `$05:56C7–56E9` use that offset and hitbox
entry zero for sword collision, then restore the actor position and
configure body hitbox `$14` for contact. The new recording uses that
geometry and changes no mechanics. The isolated original-ROM Surf
Harp pickup in the staged comparison remains separate from this
fresh Java fight.

Link collects the heart container near X100, swims back through
`$EF` and `$66`, and approaches the instrument at X80 in `$62`.
The visible glints in `$63` remain open on this route.

### Reproduction

Use the full `java-angler-flippers.tsv` assembled above.

```sh
sed -n '/^down room=0xff 0$/{p;q;};p' \
  tools/key-cavern/fresh-angler-boss-attempt-java.tsv > "$out/java-angler-arena-prefix.tsv"
cat "$out/java-angler-flippers.tsv" "$out/java-angler-arena-prefix.tsv" \
  tools/key-cavern/fresh-angler-surf-harp-java.tsv > "$out/java-angler-surf-harp.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-angler-surf-harp.tsv" \
  -PopeningOutput="$out/java-angler-surf-harp")
```

| Recording | SHA-256 |
|---|---|
| Full input through the shared arena handoff | `b0f3f7ba2f20bbf8d9c7c9ff3ae9e9a148af440745d3e2c16421d8ed0fa577b9` |
| Stock trace through the shared arena handoff | `1fd56f873612582f3b0b5c0ab7459b1519e869c174b0707032af538026c96427` |
| Surf Harp suffix | `8709d184de27f0fb3fe474906bff83ba0e553b48e57da8b7121ba5dbeb72c5ee` |
| Full Surf Harp input | `2c2e41c15843c66232e3b18a5641d305db78ca46bf8ba5ea9398c748aeddeced` |
| Full stock trace | `397636e6b4434c450272df170962481d5b9376fc14b42e16e955f5366ebe0d74` |

Stock `OpeningRouteCapture` completed 6,269 checkpoints across 503,326
frames. The first 500,452 trace rows match the prior stock attempt byte
for byte. The read-only replay also observed dungeon instrument flags
change from `$01` to `$03` by the award dialog in `$62`.

| Zero-based frame | Room | Observation |
|---:|:---:|---|
| 500,416 | FF | First arena frame at (84,15) |
| 500,451 | FF | Shared handoff, 20 health units |
| 500,853 | FF | Diagnostic checkpoint, two sword hits and 20 health units |
| 501,593 | FF | Defeat checkpoint, Angler Fish at zero HP and Link at 16 health units |
| 501,850 | FF | Heart container active at (100,38) |
| 502,201 | FF | Heart capacity increases to seven |
| 502,518 | EF | First frame back in the ladder passage |
| 502,832 | 66 | First frame back in the Nightmare Door room |
| 502,953 | 62 | First frame in the instrument room |
| 503,159 | 62 | Surf Harp dialog starts at (80,59) |
| 503,325 | 62 | Stock capture ends with “You've got the Surf Harp!” and 56 health units |
