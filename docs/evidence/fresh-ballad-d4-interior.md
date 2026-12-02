# Connected Ballad replay through three Angler’s Tunnel keys

On develop `6f5713eb`, the [controller suffix](../../tools/key-cavern/fresh-ballad-d4-three-keys-java.tsv)
extends the fresh [Ballad-to-D4 replay](angler-key-waterfall.md#fresh-java-route-from-marins-ballad-to-d4).
Link enters map `$03`, room `$7A` with four health units, Pegasus Boots,
the Ocarina in backpack slot 6 and Ballad selected. The new inputs use
two normal Continues. They keep the earned equipment, Ocarina and song
mask `$04`, as observed through read-only Java diagnostics.

After the first Continue, the inventory swaps restore Boots on A and
Feather on B for the map and east-bank jump. In `$71`, Link bombs the
cracked block, pushes the adjacent block east and opens the chest from
(119,72). He crosses `$6B` by jumping to the east bank, then uses a bomb
to reach the chest in `$65`. The return through `$70` uses the last of
his health. The second Continue retains both keys and restores 40
health units.

With sword and shield equipped, Link clears the enemies in `$77`,
walks around the block via Y96 and crosses the east shutter at Y82.
The first direct approach to the south door of `$78` died while enemies
were still active. The recorded branch clears the enemies that keep
the shutter closed, then goes south at X80. Sword and Feather take
Link through `$7B` to the third key chest at (74,90). The replay ends
at (80,16) with 36 health units and all three keys.

## Return from room `$7B`

A subsequent Java probe held Up for 2,000 frames from the replay's
endpoint. Link stayed at (80,16) in `$7B`. The established earlier route
used Continue after dying in this room with four health units. The
connected file reached the room with 36 health, and the earlier death
inputs did not produce a Continue on this file. The fourth key,
Flippers and Surf Harp remain open on the connected replay.

The [PyBoy comparison script](../../tools/anglers-tunnel/compare.py)
ran against English DX v1.0, ROM SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
It confirmed the map and first chest key and completed its separate
Flippers, basement, Thwomp, Nightmare Key and Surf Harp checkpoints.
The script creates a new file in memory, redirects the house exit and
stages equipment and health. Individual later checks also stage
progression where required.

Using the same script's `staged_room` helper with warp
`[1, 3, 0x7b, 80, 16]`, the original ROM crossed north to `$78`
at (80,69) after holding Up for 240 frames. This is a local comparison
of the return movement with a staged entry and inventory. The Java
failure was observed after the connected chest pickup. The comparison
leaves open whether entry history or collision behavior accounts
for the divergence.

## Reproduction

Assemble `java-ballad-to-d4.tsv` as described in the Ballad-to-D4
evidence above, then run the stock capture. Keep the output local.

```sh
cat "$out/java-ballad-to-d4.tsv" tools/key-cavern/fresh-ballad-d4-three-keys-java.tsv \
  > "$out/java-ballad-d4-three-keys.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-ballad-d4-three-keys.tsv" \
  -PopeningOutput="$out/java-ballad-d4-three-keys")
/tmp/ladx-dungeon-py312/bin/python tools/anglers-tunnel/compare.py --rom "$ROM"
```

Stock `OpeningRouteCapture` completed 4,817 checkpoints across 389,608
frames. The first 373,596 trace rows match the supplied D4 entrance
capture byte for byte. The one-key and two-key stock captures were
also exact prefixes through frames 380,983 and 386,637, respectively.

| Zero-based trace frame | Milestone |
| ---: | --- |
| 378,654 | Map in `$6A` at (24,106) |
| 380,883 | First small key in `$71` at (119,72) |
| 382,987 | Second small key in `$65` at (89,58) |
| 385,595 | Continue in `$7A` with both keys |
| 386,734 | East shutter crossing into `$78` |
| 388,537 | South shutter crossing into `$7B` |
| 389,189 | Third small key in `$7B` at (74,90) |
| 389,607 | End of capture in `$7B` at (80,16) |

| Recording | SHA-256 |
| --- | --- |
| D4 entrance input prefix | `b88dc2de6011a681f874f2809cec21fb4e91a1edb251f5a97ccfdf8a9fc68401` |
| D4 entrance trace prefix | `cacda460b975f58010408550fd6552efa395648fb601987b65c33c5ffbe9c036` |
| Three-key suffix | `49ddb48bc015923cb8ee389a97b0efc93de32cfee1bd0259268beb60d345912a` |
| Full controller input | `8d5be11749d671720ecc816dd6f103e9aa22e3e568189e192b290d8404676ca4` |
| Full Java frame trace | `c505055126b5f8cf59e2f5f881d7b00fb05125d57e6b2f32064d0dee9e45c8e2` |

## The $7B return shutter on develop `47946b98`

The third chest leaves four Water Tektites alive. The north doorway at
cell `$04` is macro `$F0` in [IndoorsA7B](../../LADX-Disassembly/src/data/rooms/indoors_a.asm#L3533).
`DungeonEventsTable[$7B]` contains `$21` (kill all enemies, open locked
doors). Bank `$14:58D1–58EF` loads that value. The
[door event](../../LADX-Disassembly/src/code/events.asm#L181) closes the
shutter after Link enters the interior bounds at `$02:5E7B`. The trigger
at `$02:5FFC` waits for every entity that counts toward the clear.
The Water Tektites count. The chest flag `$10` and north-door flag
`$04` are independent.

In Java, the connected handoff has room-status bytes `$8E` for `$78`
and `$90` for `$7B`, shutter mask `$01`, closed doorway objects
`$35/$36`, and three small keys. Holding Up for 240 frames leaves
Link at (80,16) with those values intact.

The English DX v1.0 PyBoy comparison used the existing
[`staged_room` helper](../../tools/anglers-tunnel/compare.py). A warp
directly to `$7B` at (80,16) starts outside the closure window. Its
status is `$84`, the doorway objects are `$43/$44`, and the room
event has yet to close the door. Holding Up crosses into `$78`.
A second probe warped to `$78` at (80,124) and held Down for 95
frames, scrolling into `$7B` and letting the shutter close.
After 150 idle frames it had `$8E/$80` in the same room-status bytes
and `$35/$36` at the doorway, with event `$21` and `wC190=1`.

For the chest comparison, the second probe equipped sword on A and
Feather on B via `$DB00/$DB01` in `$78`. After the scroll and the 150
idle frames, it staged 36 health units, the D4 map in `$DB25/$DBCC`,
and two keys in `$DB29/$DBD0`. It set Link to (74,88) facing up.
A one-frame A press opened the chest. The probe waited 160 frames
and advanced the dialog with fourteen two-frame B presses, each
followed by 30 idle frames. The actual award set `$DB29=3` and
`$D97B=$90`. The `$D978=$8E` status and door objects `$35/$36` persisted.
Staging Link at (80,16) with default motion and holding Up for 240
frames then left him at (80,16) in `$7B` with three keys, 36 health
units and the same flags. The staged ROM comparison matches the
Java handoff's position, key count and gate state.

The connected Java solution uses sword and Feather to defeat the four
Tektites. The last is reached by jumping east across the upper lane and
swinging down from X139. The shutter opens, `$7B` status becomes `$94`,
and Link scrolls north with all three keys and 36 health units.
The shared gameplay code required no change.

## Fourth key and attempted return toward Flippers

The [controller suffix](../../tools/key-cavern/fresh-ballad-d4-fourth-key-java.tsv)
starts at the three-key endpoint. It opens the east lock in `$78`, uses
a dash-jump across the lower lane and another north along X140 in
`$79`, and spends the second key at the north door. The last of the
original three keys opens the block in `$6A`. From `$69`, the route
takes the south passage through `$6F → $74 → $73 → $72`, jumps north
to `$6D`, then crosses `$67` into the fourth chest room `$68`.
The fresh file keeps Ballad selected throughout.

The fourth key is awarded at (43,58), with 16 health units. Two return
approaches follow the pickup.

- The direct east attempt uses the lower lane, Feather jumps and bombs
  near the cracked block. Link reaches (60,112) but never crosses the
  obstruction into the east half of `$68`. Enemy contact takes the
  remaining health. Continue retains the key and restores 40 health.
- The alternate route clears the east shutter in `$77` with sword and
  shield. Link enters `$78` at (10,82) with 24 health. The Boots and
  Feather jump across the lower lane reaches X140 with 12 health.
  Beetle recoil pushes Link north of the east exit as he tries to
  realign. Holding Right with the beetles still active ends at (140,58)
  with zero health. The final Continue returns to `$7A` with the fourth
  key and 40 health.

The recorded blocker is the return through `$78` with the beetles active
after Continue. The earlier crossing from `$7B` reached the east exit at
Y103 with the beetles already cleared. The connected file has yet to
reach Cue Ball or collect Flippers.

### Reproduction

Use the full three-key input assembled above. The suffix includes the
fixed holds that preserve the timing of failed lane and combat attempts.

```sh
cat "$out/java-ballad-d4-three-keys.tsv" \
  tools/key-cavern/fresh-ballad-d4-fourth-key-java.tsv \
  > "$out/java-ballad-d4-fourth-key.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-ballad-d4-fourth-key.tsv" \
  -PopeningOutput="$out/java-ballad-d4-fourth-key")
```

Stock `OpeningRouteCapture` completed 5,141 checkpoints across
411,769 frames. All 389,608 rows of the supplied three-key trace match
byte for byte. The separate 404,897-frame capture through the fourth
key also matches the corresponding prefix of the final capture.
`RoomTransitionDoorsTest` and `AnglersTunnelEntranceTest` passed all
nine tests with the same ROM.

| Zero-based frame | Milestone |
| ---: | --- |
| 394,078 | Return north from `$7B` to `$78`, three keys held |
| 396,288 | East lock in `$78`, two keys held |
| 398,092 | North lock in `$79`, one key held |
| 398,939 | Key block in `$6A`, zero keys held |
| 401,753 | Enter `$69` |
| 404,628 | Fourth key awarded in `$68` |
| 405,672 | Direct east attempt ends at zero health in `$68` |
| 405,919 | Continue in `$7A` retains the fourth key |
| 409,030 | Alternate approach enters `$78` from `$77` |
| 409,774 | Eastward attempt ends at zero health in `$78` |
| 411,768 | Final checkpoint at (80,124) in `$7A` with one key and 40 health |

| Recording | SHA-256 |
| --- | --- |
| Fourth-key continuation suffix | `2ba24d7c88c1fcb69153e513f798638ab83ffa3346824381eb3c8f26a3c57bd3` |
| Full controller input | `a5574c54ab68442583ba0de45dd0289c9aa2413c5194a71823cb3b363399305a` |
| Full stock Java frame trace | `de3d213dfb67a82ce69d93efbaa392e43474012557f449872fb842e5a2b7aad3` |

## Flippers from the fourth-key Continue

The [Flippers suffix](../../tools/key-cavern/fresh-ballad-d4-flippers-java.tsv)
extends the stock fourth-key replay from develop `e53dec90`. It starts in
`$7A` at (80,124) with 40 health, one key, Boots on A, Feather on B and
Ballad selected. The replay uses the inventory menu to equip items from
the saved file. All Java progress starts from a fresh game and is earned
with controller inputs.

In `$77`, sword and shield clear the east shutter. In `$78`, the Boots
and Feather cross the lower lane. At (139,112), Link turns up to Y103
before the trailing beetles reach him, then exits east with 16 health.
In `$79`, the same gear jumps from the lower lane and up the east edge.
The fixed Down hold preserves the timing of the approach at Y104.
Link crosses `$75` and `$70`, then spends the remaining key on the block
in `$6A`. An exploratory sword-and-Feather attempt through the west lane
died to the Sword Moblin. The recorded branch raises the shield for the
west crossing and follows the upper wall of `$69` to Cue Ball.

The Cue Ball fight reuses the earlier fresh route's setup at (103,115)
and its four-frame sword presses with eleven-frame gaps. Link enters
with four health and keeps it until Cue Ball's fairy restores 48.
He avoids the return warp along the east side, equips the Power Bracelet
in `$61` and pulls the handle. In `$60`, he goes around the east wall
through Y106, moves to X72 and approaches the chest from below. The
capture ends on dialog `$9C` with 44 health. A read-only replay of the
full controller input confirmed the Flippers progression flag.

A separate PyBoy probe used English DX v1.0 and a redirected house exit
to stage `$6A` at (88,126), with 12 health, one key and the entry gear.
After 70 Up frames, both engines reached (88,90) and started clearing
the key block. The probe matched those local entry conditions. The
house warp and staging did not reproduce the connected enemy timing.
The room layout and key block are defined in
[IndoorsA6A](../../LADX-Disassembly/src/data/rooms/indoors_a.asm#L2970).
The shield input resolved the observed routing failure without an engine
change.

Append the suffix to the full fourth-key input assembled above.

```sh
cat "$out/java-ballad-d4-fourth-key.tsv" tools/key-cavern/fresh-ballad-d4-flippers-java.tsv \
  > "$out/java-ballad-d4-flippers.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-ballad-d4-flippers.tsv" \
  -PopeningOutput="$out/java-ballad-d4-flippers")
```

Stock `OpeningRouteCapture` completed 5,405 checkpoints across 423,278
frames. The full input preserves the original controller prefix byte
for byte. The first 411,769 stock trace rows also match the fourth-key
capture byte for byte, including the final `$7A` handoff.

| Zero-based stock frame | Milestone |
| ---: | --- |
| 411,900 | Enter `$77` with 40 health |
| 414,865 | Enter `$78` with 24 health |
| 415,327 | Exit east into `$79` with 16 health |
| 418,419 | Enter `$6A` with the remaining key |
| 419,377 | Enter Cue Ball's room `$64` with four health and zero keys |
| 421,445 | Enter the handle room `$61` after refilling to 48 health |
| 422,495 | Enter Flippers room `$60` |
| 423,277 | Flippers reward actor and pickup dialog at (72,58), 44 health |

| Recording | SHA-256 |
| --- | --- |
| Flippers continuation suffix | `f31f2ef82b01323199cd35eee05cabb7bb3b43a437eb695a89cba1183c563379` |
| Full controller input | `0fdb28b8f54b00029beaf273ecdb426d710ceec6fc40acd1a41b4ea202d4ba4a` |
| Full stock Java frame trace | `a1efd00111bfcb3ad4de87e05f0fcf0b2400effe144383d6e72bb68baae38612` |

## Surf Harp from the 44-health Flippers handoff

The [Surf Harp suffix](../../tools/key-cavern/fresh-ballad-d4-surf-harp-java.tsv)
extends the Flippers capture from develop `dc12f522` using controller
inputs and two normal Continues. Link clears the Zols and Gels in
`$69` to drop the key, then uses Roc’s Feather and Flippers to reach
and collect it in `$7C`. The hidden glints in `$67` require
(88,64), (120,48), (120,80), (40,80), (40,48) on this file. Sword
swings clear the Keese that interrupted the initial crossings.

Link rides the Thwomp, opens the Nightmare Key chest in `$76`, and
returns east from `$72` at Y52 after the Y32 and Y41 approaches stall.
The basement key opens the block in `$6E`. Two Feather jumps along
Y42 reach X116 in `$6C`, where Link turns south into the approach to
the Nightmare Door. An exploratory Angler Fish attempt reached one boss
HP before Link died. The recorded fight strikes left as the lure
returns from the dash, then swims right and turns the sword toward the
lure for the last hit. Link collects the heart container and leaves
through `$EF` and `$66`. Read-only diagnostics at the award showed
Flippers, the earned equipment including the Ocarina, Ballad song
mask `$04` with selection 0, and instrument progression `$03`.

The [PyBoy checkpoints](../../tools/anglers-tunnel/compare.py) ran on
English DX v1.0 and confirmed the basement key, key block, Thwomp ride,
Nightmare Key and Surf Harp pickup in isolated rooms. The script
redirects the house exit and stages inventory, health and relevant
progression. The [glint probe](dungeon-puzzle-entities.md#anglers-tunnel-glint-sequences)
with selector 0 and staged tile entries confirmed the five positions
above and the staircase write at cell `$18`. These ROM checks cover
individual milestones. The connected Ballad route and the Angler Fish
fight inputs were verified in Java.

Append the suffix to the full Flippers input assembled above.

```sh
cat "$out/java-ballad-d4-flippers.tsv" tools/key-cavern/fresh-ballad-d4-surf-harp-java.tsv \
  > "$out/java-ballad-d4-surf-harp.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/java-ballad-d4-surf-harp.tsv" \
  -PopeningOutput="$out/java-ballad-d4-surf-harp")
/tmp/ladx-dungeon-py312/bin/python tools/anglers-tunnel/compare.py --rom "$ROM"
```

Stock `OpeningRouteCapture` completed 5,709 checkpoints across 481,368
frames. The full input retains the Flippers input byte for byte, and
all 423,278 stock trace rows through the Flippers handoff match.

| Zero-based stock frame | Milestone |
| ---: | --- |
| 439,161 | Basement key collected in `$7C` |
| 449,579 | Descend the hidden glint stairs into `$1F` |
| 450,405 / 450,505 | Board the Thwomp at (82,81) and ride to (82,32) |
| 450,806 | Nightmare Key awarded in `$76` |
| 464,758 | Basement key spent in `$6E` |
| 473,927 | Cross the Nightmare Door into `$66` |
| 478,468 | Enter Angler Fish’s arena at (84,15) with 12 health |
| 479,661 | Angler Fish dying, Link at 8 health |
| 480,101 | Heart capacity is seven after the pickup |
| 481,201 / 481,367 | Award dialog starts and settles on “You've got the Surf Harp!” at 56 health |

| Recording | SHA-256 |
| --- | --- |
| Surf Harp suffix | `422743021e4065629b0f4dfe0130b995fa35d3e61182f0c1c4221653d43db30e` |
| Full controller input | `0a6f066a3a829fd5449871638fffdaabda4291bd5c72872b4c07463262e6331d` |
| Full stock Java frame trace | `596717b1c9ad0cfad3cb228bdd99eb13154bcd46340868934d7309fecb52bd5f` |
