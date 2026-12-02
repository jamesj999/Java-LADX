# Angler Key and the waterfall

Upward contact with the keyhole in overworld room `$2B` checks `wHasAnglerKey` at `$02:6FE3`. Without the key the ROM opens dialog `$232`. With it, the ROM retains the key, sets bit 4 of `wOverworldRoomStatus[$2B]`, and spawns entity `$5F` with private state 4 equal to `$FF`.

The cascade handler at `$07:696A` blocks movement, plays the unlock sound, queues track `$4C`, then starts noise `$1D` and the horizontal shake. After a 128-frame delay it drains ten tile rows. Each row alternates two ROM draw commands for 32 frames. The CGB commands at `$1A:7111` supply both tile IDs and attributes. Each pair of tile rows shares a five-object collision update. The final handler clears the shake and resumes room music.

## Observed milestones

The PyBoy trace starts a new file, redirects the house exit to the real keyhole room, and presses Up from ROM coordinates `($48,$68)`. Both key cases start from the same emulator state. Frames are relative to successful contact.

| Frame | PyBoy observation |
| ---: | --- |
| 0 | Without the key, dialog table 2, index `$32`, status `$80`. With the key, status `$90`, key count 1, movement blocked. |
| 40, 41 | Cascade entity advances to states 2 and 3. |
| 169 | First tile row starts. |
| 233 | Tile row 3 starts. Collision object at location `$14` changes from waterfall `$E9` to door `$E1`. |
| 297 | Tile row 5 starts. Location `$26` changes from `$0E` to stairs `$C6`. |
| 457 | Tenth tile row starts. |
| 489 | Cascade entity removed, `wC167` cleared, key count still 1. |

Both the room-stream loader at `$00:3201` and the overlay loader at `$20:6DF6` use the lower room's status for rooms `$1B` and `$2B`. The locked stream has no entrance warp. The alternate lower stream supplies the door warp at `$14` and a separate stair warp at `$26`.

For the approach, the PyBoy probe copies the observed status into its house setup and redirects the exit to `$1B` at `($48,$58)`. Down crosses the drained ledge into `$2B`. Up enters indoor map `$03`, room `$7A`. A separate run scrolled east into `$2C` after unlocking, returned west into `$2B`, and confirmed the reloaded D4 warp destination `($50,$7C)`.

The Java integration test stages Link at the keyhole, checks refusal and timed collision changes, then stages Link on the upper approach. Movement input carries Link through both room transitions. It writes the active slot in D4, opens that file in a fresh game session, verifies the retained key, and repeats the cliff and entrance crossings. Comparison covers room objects, progression, timing milestones and warp destinations. Framebuffer and audio comparisons were outside this trace.

## Reproduction

Run `python tools/angler-key/milestones.py /path/to/azle.gbc` with PyBoy 2.8.1. The tested English DX v1.0 ROM SHA-256 was `c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`. The [probe and input route](../../tools/angler-key/milestones.py) SHA-256 was `663f6647e4a012f6e45ac37f2952e01f0b8629ca608ae5fbb64a6309dd239975`.

From `java/`, run `./gradlew -Pla.rom=/path/to/azle.gbc test --tests '*AnglersTunnelEntranceTest'` for the actual-room save and reopen check.

## Earning the key in Yarna Desert

Overworld room CE places actor 87. Bank 06 at 55E8–59A4 drives the sand
warning, the head's flight towards (88,80), the diving arc, sand particles,
and six body segments sampled from the last 256 head positions. The head
checks weapon and body collision above ground during flight. The six trailing
segments have no independent health. Death starts countdowns of 96 and 207
ticks and produces key actor 30, sprite variant 2. Bank 03 at 5CEA sends a
grounded key at the quicksand center to indoor A room F8.

The English DX v1.0 PyBoy probe redirected the opening-house exit to CE,
equipped a level-one sword on B, and gave Link 14 hearts. It repositioned
Link for attacks and collection, pulsed the sword and advanced dialogs, and
left enemy health, timers, RNG and key flags under ROM control.

| Emulator frame after the staged exit input | Observation |
|---:|---|
| 107 | Intro dialog 0DA. Boss health 8. |
| 276 / 300 | Sand warning at (88,112), then first emergence. |
| 307–379 | Four sword hits reduce health to 4 during the first arc. |
| 613 / 703 | Second emergence, then the eighth hit kills the boss at (75,87), height 17. |
| 1431 | In cave F8, the key opens dialog 0A3. Angler Key count is 1 and overworld CE status is 90. |

Run `python tools/angler-key/desert-fight.py /path/to/azle.gbc` to reproduce.
The Java production-room test uses a staged sword, health and assisted Link
positioning. It observes the sand particles, the trailing segments, all eight
one-point hits, and the Angler Key award. In the same session it then places
Link at the waterfall keyhole. Holding Up starts the opening and retains the
earned key. The two fights use different positions and inputs. The staged test covers the keyhole separately from the fresh route below.

## Fresh Java route from the walrus to the Angler Key

At base commit `a3e4a338`, append the
[245 controller segments](../../tools/key-cavern/fresh-angler-key-java.tsv)
to the verified [fresh Marin desert route](marin-walrus.md#fresh-java-escort-and-desert-entry).
From $FE, Link walks north through $EE and $DE, lining up at x=72 for
the opening into $CE. A Leever hit in $DE takes health from 36 to 32.

```sh
cat "$out/java-marin-desert.tsv" tools/key-cavern/fresh-angler-key-java.tsv \
  > "$out/java-angler-key.tsv"
(cd java && ./gradlew captureOpeningRoute -PopeningAllowContinue=true \
  -PopeningRoute="$out/java-angler-key.tsv" -PopeningOutput="$out/java-angler-key")
```

The stock English DX v1.0 capture completed 4,244 checkpoints over 270,171
frames. Its first 267,648 frame rows match the prior desert entry capture byte
for byte. The intro opens at trace frame 268232 and pickup occurs on the last
frame, 270170. Frame indices are zero-based.

| Checkpoint | Fresh Java observation |
| ---: | --- |
| 4001–4002 | Enter $EE and $DE at (88,128). |
| 4005 | Enter $CE at (72,128). Lanmola (actor $87) is active. |
| 4006–4007 | Dialog $0DA opens and reveals “Annoyance! You are only getting”. The next page completes the line with “in the way!” |
| 4244 | Pick up the Angler Key in overworld $CE at (87,81). Dialog $0A3 opens, key count becomes 1 and room status is $90. Link has 16 health. |

Read-only diagnostics at desert entry, the intro and pickup found the same
level-one sword on A, Pegasus Boots on B, and the same subscreen slots (Power Bracelet, Roc’s
Feather, Magic Powder, Bombs, Shovel and Shield). Magic Powder remained
at 19 and the trade slot held the Pineapple ($07). Marin’s village flag
stayed set, the follower flag stayed clear and $FD status was $A0. A local
driver used read-only observations of the boss to find the fight inputs.
It recorded eight one-point sword hits. The saved TSV replays fixed controller
inputs from a new file.

The reward dropped within reach in $CE. The earlier staged PyBoy trial
picked it up in cave $F8 after the center swallowed it. The two runs
confirm the intro and award dialogs and final room status. The desert segment
ends at pickup. The continuation below starts from that pickup and
leaves the cave recovery and frame-aligned audiovisual comparison
outside its scope.

| Recording | SHA-256 |
| --- | --- |
| Java Angler Key suffix | `6280fbf22bd99b4bd5f761f7179cbf624a30671b3f9cf8d79acfba80d5b8616d` |
| Full Java controller input | `a9251c8bfd48cf531094f21a66e23f71d1df223e89cf31a63e3bfd701301f6d1` |
| Full Java frame trace | `0cc69f52ebe13e9a0b92226951e1729ac96e8d635080411aea2c1c708c44102d` |

## Fresh Java route from Yarna Desert to D4

On base `3ec9fd22`, append the
[323 controller segments](../../tools/key-cavern/fresh-angler-entrance-java.tsv)
to the full fresh Java Angler Key recording above. The continuation starts
with the pickup dialog open in `$CE`. Link returns through Animal Village
and the `$11:$D1–$D0` passage, crosses Ukuku Prairie and the forest, and
approaches the keyhole from the west. Up opens the keyhole in `$2B` and a
500-frame release lets the drain finish. Link returns west, climbs to the
mountain cave in `$17`, solves its block-and-crystal passage with the
sword, and uses the earned Pegasus Boots to pass the crystals between
`$0A:$BB` and `$0A:$BC`. From `$18`, he crosses the shallow stream in
`$19–$1B`, drops into the drained `$2B`, and enters D4. The recording
retains the exploratory button holds and the first exit and re-entry at
`$18`, so it includes several long pauses at obstacles.

```sh
cat "$out/java-angler-key.tsv" tools/key-cavern/fresh-angler-entrance-java.tsv \
  > "$out/java-angler-entrance.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom=/path/to/azle.gbc \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-angler-entrance.tsv" \
  -PopeningOutput="$out/java-angler-entrance")
```

The stock English DX v1.0 run completed 4,567 checkpoints over 369,088
frames. The first 270,171 frame rows match the Angler Key pickup trace
byte for byte. The Continue flag allows the existing recovery inputs
in that prefix. The continuation from key pickup reaches D4 without a
Game Over.

| Recording | SHA-256 |
| --- | --- |
| Java D4 entrance suffix | `d50998b240a8ea1a57372da915388877a46e75c0cc0b722218ed8c7e727294ef` |
| Full Java controller input | `04e172dbcd4f6a37ba83a9e31d3461070e1c1451e724a5c2a98eff7b532109a4` |
| Full Java frame trace | `70b5e080754aa08afecb959017ab8bcc0ee2b0741868814c39f10432ff34832f` |

A read-only Java replay of the same inputs checked the key count and the
live collision objects. The waterfall sequence starts on zero-based
trace frame 343399, which is elapsed frame zero below. Link had the earned key on arrival at `$2B`,
and the key count remained one through opening, draining, and entry.

| Elapsed Java frames | Fresh Java observation | Existing staged PyBoy observation |
| ---: | --- | --- |
| 0 | Up at (72,106) sets `$2B` status from `$80` to `$90`. | Status changes from `$80` to `$90` on contact. |
| 169 | Object `$04` changes from `$E9` to `$D6`. | First drain row starts at 169. |
| 233 | Object `$14` changes from `$E9` to the door `$E1`. | Door appears at 233. |
| 297 | Object `$26` changes from `$0E` to stairs `$C6`. | Stairs appear at 297. |
| 490 | Java clears the opening sequence. | The cascade actor and movement lock clear at 489. |

The Java run entered the drained cliff room at (10,89), crossed south
into `$2B` at x=72 and entered map `$03`, room `$7A` at (80,124)
on trace frame 369039. The final checkpoint at frame 369087 had 8 health. The staged comparison covers the door and stair mutations,
opening duration and the same entrance destination. The original-ROM
overworld journey, frame-aligned images and audio, save/reopen on this
fresh route, and the dungeon interior remain outside this recording.

## Fresh Java route from Marin’s Ballad to D4

On develop at `337b1b0c`, append the
[381 controller segments](../../tools/key-cavern/fresh-ballad-to-d4-java.tsv)
to the full [fresh Ballad recording](marin-ballad.md#fresh-java-route-from-the-dream-shrine)
from `cfd75acd`. Start in Animal Village at `$DC (88,76)` with the
earned Ocarina, Ballad selected, and 36 health.

```sh
cat "$out/java-marin-ballad.tsv" tools/key-cavern/fresh-ballad-to-d4-java.tsv \
  > "$out/java-ballad-to-d4.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom=/path/to/azle.gbc \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-ballad-to-d4.tsv" \
  -PopeningOutput="$out/java-ballad-to-d4")
```

The TSV uses direction and button holds, with `*` pulsing a button for
8 frames every 24 frames. The opening capture also supports holds until
room, position, or dialog checkpoints. Link goes south through `$FC`,
passes the cleared walrus, and walks north from `$FE` to Lanmola in `$CE`.
Pulsed A advances the intro and the recorded sword strikes deal eight
one-point hits. Link picks up the key above ground. He returns west through
the village tunnel, takes the forest route into Tal Tal Heights, and uses
sword attacks around the liftable rocks in `$25` and `$28`. Up at the keyhole opens the waterfall, followed by a 500-frame
release. The route climbs via `$17`, uses the Boots to pass the crystals
between `$0A:$BB` and `$0A:$BC`, and drops from `$1B` into the drained
`$2B`. It retains several prolonged holds from the earlier entrance route.

| Zero-based frame | Observation |
| ---: | --- |
| 287916 | Ballad handoff in `$DC`. |
| 290932 | Key pickup at `$CE (97,80)`. Dialog `$0A3` opens, Angler Key count becomes 1, and room status becomes `$90`. |
| 347887 | Up at `$2B (72,106)` opens the waterfall and changes status from `$80` to `$90`. |
| 348056 / 348120 / 348184 | The first row changes, the door appears, and the lower stairs appear at +169, +233, and +297 frames. |
| 348377 | The sequence clears at +490 frames. |
| 373547 | Link enters `$03:$7A (80,124)` with 4 health. |

A read-only replay verified the key count of 1 at D4, Ocarina item
`$09` in backpack slot 6 (zero-based), and song mask `$04` with selection
0. The continuation uses no Continue after the Ballad handoff. The
Continue flag permits recovery inputs in the existing prefix.

The Java replay using the English DX v1.0 ROM completed 4,521 checkpoints over 373,596
frames. The first 287,917 rows match the supplied stock Ballad trace
byte for byte.

| Recording | SHA-256 |
| --- | --- |
| Ballad prefix controller input | `74e157963570e395124ec24a0f587cdfa8557bec3fbf2111bb66c6801d75b57d` |
| Ballad prefix frame trace | `f681f86cd3846f69c26991d8c1c4f6e196c5433eb52258eab637bdf1126d51e6` |
| Ballad-to-D4 suffix | `dda4daf76c85fad6f4360cd5bad7681babe8048c6815bd3f30c0b24dec8f09c6` |
| Full controller input | `b88dc2de6011a681f874f2809cec21fb4e91a1edb251f5a97ccfdf8a9fc68401` |
| Full Java frame trace | `cacda460b975f58010408550fd6552efa395648fb601987b65c33c5ffbe9c036` |

The five ROM-backed tests in `MarinBalladRomTest`, `DesertLanmolaTest`,
and `AnglersTunnelEntranceTest` passed. The staged PyBoy 2.8.1 waterfall
probe reproduced the no-key refusal, drain milestones, movement release
at +489, and the same D4 destination.

The [connected D4 interior replay](fresh-ballad-d4-interior.md) extends
this recording through the dungeon map and three chest keys.
