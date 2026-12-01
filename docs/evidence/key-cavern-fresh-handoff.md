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
