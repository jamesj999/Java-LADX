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
