# Fresh-file Key Cavern handoff on 2730b347

The [Slime Key replay](pothole-field-slime-key.md) reaches the Key Cavern
entrance from a fresh file. The controller continuation dismisses the title,
equips the earned Power Bracelet on B, lifts a pot and throws it into the
north shutter. This connects the fresh file to the first combat room of the
[previously verified staged route](key-cavern-entrance-controls.md).

Java carried 8 of 40 health units into the dungeon, with the sword on A,
Roc’s Feather on B and backpack items `02 04 0C 03 0B` (bombs, shield,
magic powder, Bracelet and shovel).
The ROM carried 36 of 40 health units, the same equipped items and the same
backpack items in a different order. Equipping the Bracelet preserves the
Feather in the backpack. Both runs use ordinary controller input throughout
the fresh-file recording, including the handoff.

| Checkpoint | Java elapsed frames | English DX v1.0 elapsed frames |
| --- | ---: | ---: |
| Enter `02:52` at (80,124), title dialog open | 185864 | 183768 |
| Bracelet equipped and positioned for the shared entrance route | 186103 | 184374 |
| Pot opened shutter at (72,38) | 186328 | 184599 |
| Scroll into `02:51` settled | 186416 | 184688 |
| After shared 60-frame pause before chest approach | 186970, (105,74), 8 HP | 185242, (90,88), 28 HP |
| Java death before first key | 187459, (110,56), 0 HP | Survived the shared inputs and reached `02:4E` with 24 HP and zero keys |

In Java the two Bouncing Bombites are still active before the chest
approach. The fixed-duration inputs used for the staged clear leave Link
beside a Bombite while the single remaining heart drains. A second uninterrupted fresh-file run tried a different sword approach
and lost that heart at (119,74) after 187053 frames. The ROM runs the same staged
entrance inputs past the fatal Java segment, with different enemy movement
and player position. It also misses the first key and eventually stops
against the northern edge of `02:4E`. This is a replay blocker at low
health in `02:51`, with no demonstrated engine defect or fresh-file Bell clear.
The staged clears begin with 24 health units and their own encounter
initialization.

## Reproduction

Rebuild the fresh-file `java.tsv` and `rom.tsv` using the
[Slime Key commands](pothole-field-slime-key.md#replay-and-hashes).
With the same `out` directory variable, append each handoff and translate the
staged entrance transcript to the opening capture format.

```sh
for engine in java rom; do
  {
    cat "$out/$engine.tsv"
    sed '/^#/d' "tools/key-cavern/fresh-handoff-$engine.tsv"
    awk '!/^#/ && NF {print $1, $2, 0}' tools/key-cavern/entrance.tsv
  } > "$out/$engine-probe.tsv"
done
python tools/opening/capture.py --route "$out/rom-probe.tsv" --output "$out/pyboy-d3"
(cd java && ./gradlew captureOpeningRoute -PopeningRoute="$out/java-probe.tsv" -PopeningOutput="$out/java-d3")
```

The second Java probe replaces entrance input 33 onward (counting only
non-comment input rows) with
[fresh-room-51-java-probe.tsv](../../tools/key-cavern/fresh-room-51-java-probe.tsv).
Capture throws at zero HP and writes the trace through the last surviving
frame. Frame counts in the table are elapsed ticks, one greater than the
zero-based indices in trace rows and death messages.

| SHA-256 | Java | Original ROM (PyBoy 2.8.1) |
| --- | --- | --- |
| Full probe input | `0aedc82d00b94a18d28b8ab7e92042b544125f15a1d39cc041123f529fa0897b` | `fe956afead96f5a1c77c99b389a43177d1431cecd2f0a0475e50fcf47ed5e0c2` |
| Frame trace | `ff57c88d918d106d9ac88474eff5257edf975b5049c96f25b96e94dcca5db708` | `aa697d19332bf10e15429a166d9cf3982c32efcdc9bb6e89bff0b43a2e150639` |

The alternate Java probe input hashes to
`81983a70f1bb3f012d53eaace83ac1d1d53d6fa21f4d62fd0a37e5be849118bd`
and its trace to
`06ad0564331e18bf9fc2301441aaffbe25777d72bce127e47c4e11b455b861e3`.
The ROM SHA-256 is
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.

## Fresh-file Continue and the bomb refill

On develop at `e753d877`, the alternate probe still loses the first heart
in room `$51`. The [controller continuation](../../tools/key-cavern/fresh-continue-java.tsv)
waits for the Game Over menu, presses Up to select **Continue**, then A to
confirm. Link respawns in `$52` with 24 health units out of 40 and retains
his earned gear. The selection and resume are ordinary game actions.
The [ROM's Game Over handler](../../LADX-Disassembly/src/code/game_over.asm)
routes option 2 past the save call, and its
[respawn health table](../../LADX-Disassembly/src/code/bank1.asm) grants
three hearts at this capacity.

All checkpoints below come from one fresh-file Java run. Health is in
eighth-hearts and frame counts are elapsed ticks.

| Elapsed frames | Room | Health | Checkpoint |
| ---: | :--- | ---: | :--- |
| 187053 | `02:51` | 0 | Fatal hit in the alternate probe |
| 187658 | `02:52` | 24 | Continue returned Link to (80,124) |
| 188906 | `02:51` | 16 | Last Bombite gone and first chest revealed |
| 189220 | `02:51` | 16 | First small key collected |
| 189798 | `02:4F` | 16 | All four hiding Zols defeated and shutters open |
| 190584 | `02:54` | 8 | First key spent on the north basement door |
| 190786 | `02:54` | 12 | Heart collected from under the northwest pot |
| 190918 | `02:54` | 12 | Second key collected after throwing that pot through the Moblin and Stalfos |
| 191380 | `02:57` | 12 | Second key spent on the east basement door |
| 192264 | `02:4D` | 12 | Conveyor room stairs reached |
| 192628 | `02:4A` | 20 | Southeast heart and bomb collected |
| 193585 | `02:49` | 16 | Zol and Gels cleared and west shutter open |
| 194061 | `02:44` | 16 | Passed through `$48` toward the refill |
| 194444 | `02:40` | 4 | Entered the refill room after taking damage at the `$44` doorway |
| 195003 | `02:40` | 4 | Jumped with Roc’s Feather and collected the floating refill, bringing the bomb count from 1 to 11 |

This recording stopped at the live refill pickup in `$40`. Closing the
inventory with a 55-frame pause let the Sword Moblin reach Link before he
could jump. Shortening that pause and tapping B during the following frames
collected the refill at (72,58). Extending that successful pickup with
`right 16 0` and `down 46 0` led to a fatal contact at (92,61) on elapsed
frame 195035. The staged route reaches this room with 8 health units and
clears its enemies before equipping the Feather. The fresh continuation
below takes a second Continue after the Moblin hit.
[Room and enemy records](../../LADX-Disassembly/src/data/rooms/indoors_a.asm) ·
[Entity placements](../../LADX-Disassembly/src/data/entities/indoors_a.asm) ·
[Staged D3 route](key-cavern-entrance-controls.md#connected-west-doorway-and-nightmare-key-route)

Rebuild the Java base input as in the [Slime Key replay](pothole-field-slime-key.md#replay-and-hashes).
From the repository root, with the same `out` variable:

```sh
{
  cat "$out/java.tsv"
  sed '/^#/d' tools/key-cavern/fresh-handoff-java.tsv
  awk '!/^#/ && NF && ++n <= 32 {print $1, $2, 0}' tools/key-cavern/entrance.tsv
  sed '/^#/d' tools/key-cavern/fresh-room-51-java-probe.tsv
  cat tools/key-cavern/fresh-continue-java.tsv
} > "$out/java-continue.tsv"
(cd java && ./gradlew captureOpeningRoute -PopeningAllowContinue=true \
  -PopeningRoute="$out/java-continue.tsv" -PopeningOutput="$out/java-continue")
```

The default capture still stops at zero HP. The alternate probe reproduced
its original trace hash through the fatal hit. The opt-in records Game Over
frames and requires Link to be alive at the end. This run used the same
English DX v1.0 ROM identified above. The existing staged emulator route
provides the comparison through the refill.

| SHA-256 | Java |
| --- | --- |
| Continue suffix | `0875842e055f3d021639ac480071fe379567c4c26f5fc02e02f6abe30292b589` |
| Full controller input | `c80fe271ec695927831391c50b08a3707f71863a82e1eb0015a4ff23db5c09b4` |
| Full frame trace | `1e8316e3c94f6c5ad2cee8725bb22234dd05859baf1d47f4827be5484deb81b9` |

## Fresh-file Pegasus Boots

The [Boots continuation](../../tools/key-cavern/fresh-boots-java.tsv)
replays the fatal Moblin hit after the refill, then selects **Continue**
a second time. Link respawns with three hearts and all 11 earned bombs.
He reopens the entrance and clears the Zols again, passes through the
already-unlocked basement doors, and takes the conveyor stairs back to the
upper floor. The heart and bomb in `$4A` bring him back to three hearts
with 12 bombs.

Link clears the Gels in `$49` and enters `$45` through the north shutter.
He takes two hits during the first two feeds and finishes the first
Dodongo with one heart left. Its fairy restores him to five hearts.
Six bombs feed the pair. After the east shutter opens, Link enters
`$46`, pushes the blocks and opens the Pegasus Boots chest.

| Elapsed frames | Room | Health | Checkpoint |
| ---: | :--- | ---: | :--- |
| 195035 | `02:40` | 0 | Fatal Moblin hit after the refill |
| 195637 | `02:52` | 24 | Second Continue with 11 bombs |
| 199025 | `02:49` | 24 | Entered with 12 bombs after the `$4A` pickups |
| 199784 | `02:49` | 24 | Final Gels defeated and shutters open |
| 200052 | `02:45` | 24 | Reached both Dodongos with bombs equipped |
| 200723 | `02:45` | 8 | First Dodongo defeated and fairy present |
| 200855 | `02:45` | 40 | Fairy collected and healing complete |
| 201196 | `02:45` | 40 | Second Dodongo defeated and east shutter open |
| 201370 | `02:46` | 40 | Entered through the west doorway |
| 201918 | `02:46` | 40 | At (72,58) with the Boots in inventory, the item dialog open and six bombs left |

Rebuild `$out/java-continue.tsv` as above, then append the Boots input and
run the stock Java capture from a fresh file.

```sh
cat "$out/java-continue.tsv" tools/key-cavern/fresh-boots-java.tsv > "$out/java-boots.tsv"
(cd java && ./gradlew captureOpeningRoute -PopeningAllowContinue=true \
  -PopeningRoute="$out/java-boots.tsv" -PopeningOutput="$out/java-boots")
```

The single run uses the English DX v1.0 ROM identified above and ordinary
controller input from startup through the item dialog. The original
Boots-only capture completed all 2,647 checkpoints. Its first 195,003
frames match the previous trace through the refill byte for byte. The
hashes below describe the original replay ending at the Boots chest.

| SHA-256 | Java |
| --- | --- |
| Boots suffix | `335b2611c42870cd7a72f26576f79526015be139d0649fea1b739a1d57fda52f` |
| Full controller input | `eab5c61c4a91d6cafffb97b08231368b8064f8de844ed5d1947e64849c70d253` |
| Full frame trace | `8831d884d65b6bbc9d541b7232af296aa8374a2a9eab0543a7f884767d2df721` |

## Fresh-file Nightmare Key and return

The same [Boots continuation](../../tools/key-cavern/fresh-boots-java.tsv)
now continues from the earned Boots dialog. It follows the staged Java route
with inventory cursor inputs adjusted for the fresh file. Link equips the
Boots on A, dashes through the rocks in $46, and bombs the east wall in $4A.
He equips Roc’s Feather on B in $4B and uses both items to cross the two
pits. After opening the Nightmare Key chest in $47, he dismisses the item
dialog and crosses both pits again to return to $4A.

| Elapsed frames | Room | Checkpoint |
| ---: | :--- | --- |
| 202785 | `02:46` | Dashed through the rocks to (124,112) |
| 203501 | `02:4B` | Passed the bombed wall from `$4A` |
| 203806 | `02:4B` | Cleared the horizontal pit at y=66 |
| 203999 | `02:47` | Crossed the vertical pit at x=140 |
| 204141 | `02:47` | Nightmare Key flag set, item dialog open at (140,42) |
| 204367 | `02:47` | Item dialog closed |
| 204931 | `02:4A` | Returned across both pits with the Nightmare Key at (94,67) |

Use the same stock capture command above with the updated TSV. The stock
Java capture completed all 2,726 checkpoints over 204,931 frames. The
continuation starts with five hearts and six bombs and finishes with five
hearts and four bombs. All inputs after fresh start are ordinary controller
actions. This recording ends at the return from the Nightmare Key.

| SHA-256 | Java |
| --- | --- |
| Extended Boots suffix | `cd91328954c896bb4289576f70fd38b2a0c0127987456bbfc6efb2bb21dfa4da` |
| Full controller input | `f258d5a30a127d7027c4f08ea416c553f22e19b53a9c7e8c66e41069b6930775` |
| Full frame trace | `2952c2e5a4747e5e2cc1f71651036dc123cf3d0fb0ad75eb48fd5edd04619248` |

## Fresh-file Zol key and Pairodd room

Append the [post-Nightmare Key inputs](../../tools/key-cavern/fresh-post-nightmare-java.tsv)
to the same fresh-file recording, using the stock Java capture and the same
English DX v1.0 ROM. The first 204,931 frames match the previously verified
return to $4A byte for byte. The continuation uses the earned sword and
Power Bracelet. It adapts the staged route by circling the central platform
in $4D to reach the last Zol, then clears $49 and enters $48 from the east.

```sh
{
  cat "$out/java-boots.tsv"
  sed '/^#/d' tools/key-cavern/fresh-post-nightmare-java.tsv
} > "$out/java-post-nightmare.tsv"
(cd java && ./gradlew captureOpeningRoute -PopeningAllowContinue=true \
  -PopeningRoute="$out/java-post-nightmare.tsv" -PopeningOutput="$out/java-post-nightmare")
```

| Elapsed frames | Room | Health | Small keys | Checkpoint |
| ---: | :--- | ---: | ---: | --- |
| 204931 | `02:4A` | 40 | 0 | Returned with the Nightmare Key at (94,67) |
| 205666 | `02:4D` | 40 | 0 | Entered the five-Zol room |
| 206468 | `02:4D` | 32 | 0 | All five Zols defeated and key on the floor at (40,60) |
| 206539 | `02:4D` | 32 | 1 | Zol key collected |
| 207603 | `02:49` | 28 | 1 | Enemies defeated, west shutter open |
| 207758 | `02:48` | 28 | 1 | Entered the Pairodd room at (116,80) |
| 208873 | `02:48` | 12 | 1 | Both hiding Zols defeated, two Pairodds active |

| SHA-256 | Java |
| --- | --- |
| Post-Nightmare Key suffix with comments removed | `e3e50bd258824ae81417cc5e4db1940b458a8de9117dd7edf2d52fde15cd2983` |
| Full controller input | `a533f3f16269b3643c2a511e95f38faf28bf4a3d45762c52fe1e4f74dd7134aa` |
| Full frame trace | `d3668d4b6d30d22ef63a2adf6a1d8b25d6767eb6fd3f5a0fb81d570fa7198d4f` |

That capture completed all 2,886 checkpoints and ended before the
Pairodd key. The fatal follow-up below records the original stopping point.

To reproduce the fatal follow-up, append these rows to
`java-post-nightmare.tsv` and capture into a separate output directory.
The first Pairodd moves to (104,114). Advancing into sword range destroys
it, but damage drains Link’s remaining health before the second Pairodd
can be defeated. Stopping the approach at y=103 instead of y=112 let Link
defeat the first Pairodd with four health units left in the exploratory
replay. The surviving Pairodd’s projectile then caused another Game Over.

```text
left 20 0
up 28 0
none 20 0
left+a 2 0
right 22 0
down 47 0
none 4 0
a* 78 0
none 18 0
```

Stock capture reached checkpoint 2,895 at elapsed frame 209112 in $48
with zero health, one small key, and one Pairodd still active. It reported
`Route ended before Link continued`. The failed input SHA-256 is
`becaa2b6331952a5059a119e345c415113236efd40a2f1a66798f4abd420186c`.
The failed frame trace SHA-256 is
`e118c9ac267094f6dd6cad06acb21379cd4c251b935a8641583a715e0556e2ed`.

## Fresh-file Pairodd key and northbound return

The [Pairodd continuation](../../tools/key-cavern/fresh-pairodd-java.tsv)
starts at the 12-health handoff in $48 on develop at `6ef9ff94`. Link takes
a hit during the first approach, stops at (104,103), and swings south at the
Pairodd from 11 pixels away. Its heart restores him from 4 to 12 health.
He triggers the second Pairodd’s teleport from (66,58), then approaches
its new position from the west and kills it with the sword. The key drops
at (40,60).

Link then follows the staged route north through $44. A Zol knocks him
west of the doorway and costs eight health units. Link cuts down the
Zol, realigns with the door and reaches $40 with both small keys and the
Nightmare Key. The remaining two small keys and the four key blocks are
beyond this fresh-file checkpoint.

| Elapsed frames | Room | Health | Small keys | Checkpoint |
| ---: | :--- | ---: | ---: | --- |
| 209069 | `02:48` | 4 | 1 | First Pairodd defeated and heart present |
| 209145 | `02:48` | 12 | 1 | Heart healing complete |
| 209334 | `02:48` | 12 | 1 | Second Pairodd dying |
| 209379 | `02:48` | 12 | 1 | Small key on the floor at (40,60) |
| 209566 | `02:48` | 12 | 2 | Pairodd key collected |
| 209808 | `02:44` | 12 | 2 | Northward scroll settled |
| 210264 | `02:40` | 4 | 2 | Northward scroll settled at (80,111) |

Rebuild `$out/java-post-nightmare.tsv` with the preceding commands, then
append this suffix from the repository root and run the stock Java capture
with the same English DX v1.0 ROM.

```sh
cat "$out/java-post-nightmare.tsv" tools/key-cavern/fresh-pairodd-java.tsv > "$out/java-pairodd.tsv"
(cd java && ./gradlew captureOpeningRoute -PopeningAllowContinue=true \
  -PopeningRoute="$out/java-pairodd.tsv" -PopeningOutput="$out/java-pairodd")
```

The stock capture completed 2,918 checkpoints over 210,264 frames.
Its first 208,873 frame rows match the previous capture byte for byte.
This extends the fresh Java route. The [staged Java and ROM runs](key-cavern-entrance-controls.md#java-route-recovery)
provide the comparison for the later dungeon route.

| SHA-256 | Java |
| --- | --- |
| Pairodd suffix | `a988bb4fc54ab72bfe5c00f521309c6aed7e573f1b328592e3fc1f8feeb8e357` |
| Full controller input | `7d83966d6fbdcea51146e03e5d83c0d1fb1a3679bc6c6ce3434743364c285350` |
| Full frame trace | `1ea65f834fe882b95c2b10f4201864deaf65a5da728bb4f87c0468d7c6360cf5` |

## Fresh-file Tractor key, Bombite key and four key blocks

The [key block continuation](../../tools/key-cavern/fresh-key-blocks-java.tsv)
extends the room $40 handoff on `bbaa95ec`. The Sword Moblin takes Link's
remaining half heart. A normal **Continue** respawns Link at the Key Cavern
entrance with 24 health, the two earned small keys and the Nightmare Key.
Link takes the entrance's east door and uses the Pegasus Boots to reach
the Tractor chest in $53.

From $53, the controller route follows the
[staged Bell route](key-cavern-entrance-controls.md#java-route-recovery)
through $45, $46 and $47 to $43. The fresh run lights the Timer Bombites
with the sword and crosses the room before their blasts. In $42, a bomb
opens the west wall and kills the Moblin. Link collects the dropped heart
on the way to $41. He lifts the fairy pot with the Power Bracelet while
one Bouncing Bombite is still active. The fairy restores all five hearts
before Link defeats the last Bombite and collects its key.

Link returns through $42, clears the respawned Timer Bombites in $43 and
follows the staged raised passage to spend all four keys. The recording
ends in $4A at (44,40), beside the side stair approach, with 20 health and
the Nightmare Key. It stops before entering the side-view room.

Rebuild `$out/java-pairodd.tsv` with the preceding commands and append the
suffix from the repository root. Use the same English DX v1.0 ROM and the
stock fresh-file Java capture.

```sh
cat "$out/java-pairodd.tsv" tools/key-cavern/fresh-key-blocks-java.tsv > "$out/java-key-blocks.tsv"
(cd java && ./gradlew captureOpeningRoute -PopeningAllowContinue=true \
  -PopeningRoute="$out/java-key-blocks.tsv" -PopeningOutput="$out/java-key-blocks")
```

The stock capture completed 3,167 checkpoints over 223,201 frames. The
first 210,264 trace rows match the previous Pairodd capture byte for byte.
The frame trace records both key pickups and four individual decrements
at the following positions.

| Elapsed frame | Room | Position | Small keys | Event |
| ---: | :--- | :--- | ---: | --- |
| 211726 | `02:53` | (140,58) | 3 | Tractor chest opened |
| 219317 | `02:41` | (40,71) | 4 | Bouncing Bombite key collected |
| 222696 | `02:49` | (142,58) | 3 | First key block opened |
| 222845 | `02:45` | (142,106) | 2 | Second key block opened |
| 223002 | `02:46` | (28,90) | 1 | Third key block opened |
| 223193 | `02:4A` | (44,32) | 0 | Fourth key block opened |
| 223201 | `02:4A` | (44,40) | 0 | Final checkpoint with 20 health and the Nightmare Key |

| SHA-256 | Java |
| --- | --- |
| Key block suffix | `230dcf14dd06648c8f5ea6f4e2d0264781403d9cc318cf09ef999c75b22f8143` |
| Full controller input | `cb166749d238e3733c1775ea588b03dd5611285f29e57172c1409d9467c0bb02` |
| Full frame trace | `79d2be2929d36144240c4ace1d158a74ebf959803d8ec378211f47538a01bf75` |

## Fresh-file Sea Lily’s Bell

The [Bell continuation](../../tools/key-cavern/fresh-bell-java.tsv) starts
at frame 223201 on `605c25ca` with all four key blocks open and the
Nightmare Key earned. It reuses the [staged Bell route](key-cavern-entrance-controls.md#java-route-recovery)
through the side-view stairs and adapts the equipment swaps to the fresh
file's inventory. Link rams the Thwomp with Pegasus Boots and uses the
Boots and Roc’s Feather to cross the second side-view room.

In $5C, Link kills two Pairodds with the sword, dashes onto the raised
ledge, jumps for the floating refill and kills the last Pairodd with a
westward dash. He crosses the western shutter, dashes past the Keese and
opens the Nightmare door. Sword hits stretch Slime Eye, a Boots charge
splits it, and sword strikes finish both halves. The heart container
raises Link’s maximum from five to six hearts. The route ends at the
Bell award dialog in $59. The suffix uses no Continues.

| Elapsed frames | Room | Health | Checkpoint |
| ---: | :--- | ---: | --- |
| 223435 | `02:AA` | 20 | Side-view stairs entered |
| 223988 | `02:AA` | 20 | Thwomp landed at (88,97) |
| 224625 | `02:5C` | 20 | Pairodd chamber reached |
| 226385 | `02:5C` | 40 | Pairodd shutter open |
| 227348 | `02:5A` | 40 | Nightmare door crossed |
| 228234 | `02:5A` | 28 | Two active Slime Eye halves |
| 228977 | `02:5A` | 28 | Heart container present and both halves gone |
| 229090 | `02:5A` | 28 | Heart container collected, six max hearts |
| 229190 | `02:5A` | 48 | Healing complete |
| 229560 | `02:59` | 48 | Sea Lily’s Bell award dialog |

Rebuild `$out/java-key-blocks.tsv` as above. Append the Bell suffix from
the repository root and run stock Java capture with the same English DX
v1.0 ROM.

```sh
cat "$out/java-key-blocks.tsv" tools/key-cavern/fresh-bell-java.tsv > "$out/java-bell.tsv"
(cd java && ./gradlew captureOpeningRoute -PopeningAllowContinue=true \
  -PopeningRoute="$out/java-bell.tsv" -PopeningOutput="$out/java-bell")
```

The stock capture runs 3,683 checkpoints over 229,560 frames. Its first
223,201 trace rows match the prior fresh-file capture byte for byte.
The stock checkpoint log confirms the boss, heart and Bell dialog, and a
diagnostic run of the same controller inputs reads instrument 3 flags
`$03` at the award. The ROM comparison is the existing staged PyBoy
clear through the same dungeon milestones. The fresh file has different
equipment placement, health and encounter timing, and its new controller
suffix was verified in Java.

| SHA-256 | Java |
| --- | --- |
| Bell suffix | `4ef793a02cf93a06f34f94c9cf3319824a46fd54e22689b9a562c01c08882b71` |
| Full controller input | `2b238b09d227a6741e02a7abb8b4844df987a2d799030073148f092ce316370a` |
| Full frame trace | `ea81772963a891192c587646fe732b3722a8a95a9439a6799f99917a949969de` |

## Fresh-file return from the Bell

Append `tools/key-cavern/fresh-bell-exit-java.tsv` to the full Bell input
and run the same stock capture. The suffix uses the performance wait and
dialog inputs from the existing instrument replay. Link plays the Bell,
dismisses the waterfall hint, and returns to the Key Cavern exterior.
The first overworld trace row has frame index 231130, room B5 and
position (104,34). At checkpoint 3721, the dialog is closed, loading is
complete and Link has 48 health. All 229,560 prior frame rows match the
Bell capture byte for byte. This extension was played in Java.

| SHA-256 | Java |
| --- | --- |
| Exit suffix | `57fd3f0928880f4adae51a79b347f7e261b095c4856882fcf070e5e3b10287bb` |
| Full controller input | `1a7c5544b28b2f946995d76873f37eec47bcbabd9cb16de1fd069000aee17d0b` |
| Full frame trace | `a1e4192a79090404d5af01436e1e6049860be9a8ac248ad4eddeca505250ff71` |
