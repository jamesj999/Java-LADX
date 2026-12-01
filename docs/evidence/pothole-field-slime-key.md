# Richard to the Key Cavern entrance from a fresh game

The [Java inputs](../../tools/opening/slime-key-java-extension.tsv) and
[original-ROM inputs](../../tools/opening/slime-key-rom-extension.tsv) extend
the [verified Richard handoffs](kanalet-golden-leaves.md#fresh-original-rom-route-and-richard-handoff).
Each final capture played continuously from a fresh game through the first room
of Key Cavern. Each stopped at (80,124) in map `02`, room `52`, with the
“Level 3-- Key Cavern” dialog open. Close the dialog to continue the dungeon.
The sword is on A, Roc’s Feather is on B, and the shovel and Power Bracelet are
in inventory.

| Event | Java checkpoint / elapsed frames | English DX v1.0 checkpoint / elapsed frames |
|---|---:|---:|
| Richard handoff complete, leaf counter `FF` | 2016 / 170027 | 1980 / 167943 |
| Leave Mabe shop carrying the shovel | 2065 / 173193 | 2026 / 171079 |
| Reach villa passage `11:D8` | 2103 / 176046 | 2063 / 173841 |
| Emerge in Pothole Field `C6` at (56,80) | 2117 / 177165 | 2076 / 175059 |
| Collect the Slime Key and open its dialog | 2146 / 179322 | 2111 / 177298 |
| Unlock D3 in `B5` at (104,106) | 2194 / 183649 | 2159 / 181583 |
| Enter `02:52`, with zero dungeon keys | 2229 / 185864 | 2194 / 183768 |

Neither handoff has a shovel. These routes use the ordinary shoplifting exit
in Mabe, which sets the thief count to 1. They return to Richard’s villa, push
the cabinet, take the east fork in the underground passage and emerge south
of the owl. Link cuts bushes and uses the Feather to cross the pit in `D7`.
He approaches the owl from the east, clears the bush, and digs west from
(135,48). The reward changes the counter from `FF` to `06` and overworld
`C6` status from `80` to `90`. The ROM opens dialog `0A2`.

Link retraces the field and passage to the villa, then walks to the keyhole
from the south. Pressing Up changes overworld `B5` status from `80` to `90`.
After the rumble he circles east of the field and approaches the dungeon
across the pond, jumping in `B7` and `B6`. The final Up enters the opened
doorway. Entrance health was 8 eighth-hearts in Java and 36 in PyBoy.
The comparison covers controller progression, room state, rewards and the
entrance warp. Combat timing, enemy movement and health pickups differ between runs.

## Collision correction

Before the fix, digging west in Java sent the Slime Key from X=120 to X=85,
inside the west cliff. Link stopped at X=100 and could not collect it.
In the original ROM the revealed key settled at (98,48), where it could be
collected. The ROM sets the slot’s options to `0A` on reveal at `03:623B`.
The wall test at `03:7C91` reads the current slot’s no-wall-collision bit.
Java already updated the slot on reveal, but its wall resolver used the
entity type’s ROM default. It now reads the live slot value with the ROM
default as fallback. The room regression stages the shovel hole, keeps Link at the dig coordinates
and checks the resting key against the ROM.
[ROM handler and collision routine](../../LADX-Disassembly/src/code/entities/bank3.asm) ·
[Room regression](../../java/src/test/java/linksawakening/world/room/RoomStoryPersistenceTest.java)

The keyhole compares the counter with `06` at `02:7002` and records event
bit `10` at `02:702C`. The warp in overworld `B5` specifies map `02`,
room `52`, destination (80,124).
[Keyhole code](../../LADX-Disassembly/src/code/bank2.asm) ·
[Overworld room records](../../LADX-Disassembly/src/data/rooms/overworld_b.asm)

## Replay and hashes

PyBoy 2.8.1 used English DX v1.0 with SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
The final runs used the opening capture drivers with image output suppressed
and additional read-only checkpoint observations. Exploration used local
snapshots to try button sequences. The final runs used no snapshots,
state writes, debug warps or inventory grants.

| SHA-256 | Java | Original ROM |
|---|---|---|
| New suffix | `2d0f72ec978ff5ed01484d642498eb4cda334bf4f80af3992f1d173074b226d2` | `40949ad74950864e8e8edabfcdc924ff298b41be5d8f7be1742082fadfa4a22d` |
| Full controller input | `71a7afe08d01ea92c75d11e088309f689f9f76322fbb689f9113e97db844e7d2` | `fc16255d805608c267dc7b699985da7450347792f2b5ee5dc03a124641dc6d18` |
| Full frame trace | `b98d364ab7a7734460ca8fab25ed317e2e2f3b222ed326fe1d2b30c96cda37db` | `630dde3f77ee1b2fdb26a45ad02e77f3c7e907a3ef327358afe55be79677984a` |

The ROM trace through Richard matches the earlier handoff hash. On the
supplied Java checkout with the five cherry-picks, the 170027 frames through
Richard hash to `1e2a408a6f06f19e442f2ba5363c30a70b203c4bc55124e3a1f2e1d7ce6ab2a1`.
That prefix is byte-identical before and after the wall fix. The earlier
Richard branch recorded a different Java trace on its own base. The input
bytes, handoff frame, room, Link position and leaf counter match.

The following Bash commands rebuild both inputs from the repository root.
Use the local ROM location specified in [BUILDING.md](../BUILDING.md) for
the stock capture drivers. Keep their output local.

```bash
out=$(mktemp -d)
(
  cd tools/opening
  cat bowwow-rescue-route.tsv \
      {bowwow-swamp-rom,bottle-grotto-torches-rom,bottle-grotto-first-key-rom,bottle-grotto-bracelet-rom}-extension.tsv \
      bottle-grotto-{nightmare-key,genie-approach,genie-fight}-extension.tsv \
      {bowwow-homecoming,trendy-yoshi-doll,papahl-ribbon,yipyip-approach,yipyip-trade,sale-bananas,ukuku-prairie,kiki-bridge}-extension.tsv \
      > "$out/kiki.tsv"
  for engine in java rom; do
    cat "$out/kiki.tsv" "kanalet-leaves-$engine-extension.tsv" \
        "slime-key-$engine-extension.tsv" > "$out/$engine.tsv"
  done
)
sha256sum "$out"/{java,rom}.tsv
python tools/opening/capture.py --route "$out/rom.tsv" --output "$out/pyboy"
(cd java && ./gradlew captureOpeningRoute -PopeningRoute="$out/java.tsv" -PopeningOutput="$out/java")
```

ROM-backed checks passed for the Pothole Field resting position, pickup
handlers, background collision resolution and the existing Key Cavern entrance
route regression.

The integrated develop build at `d9ba1585` replayed the same Java recording
through checkpoint 2229, including the Dream Shrine, shore follower and
desert boss changes. The final state was room 02:52 at (80,124), health 8,
title dialog open. The complete state trace had SHA-256
`b98d364ab7a7734460ca8fab25ed317e2e2f3b222ed326fe1d2b30c96cda37db`.

The [fresh-file D3 handoff](key-cavern-fresh-handoff.md) opens the entrance
shutter on `2730b347` and records the room `$51` replay blocker.
