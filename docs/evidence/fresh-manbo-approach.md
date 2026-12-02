# Fresh Surf Harp file at Manbo’s cave

The [Manbo approach](../../tools/key-cavern/fresh-angler-manbo-approach-java.tsv)
continues the full [fresh Surf Harp recording](fresh-anglers-tunnel.md#fresh-surf-harp-clear-on-develop-876941f9)
from develop `db286269`. Link closes the instrument award and the bay hint.
The instrument warp returns him to overworld `$2B` at (72,34). He swims west
to `$2A`, turns north into side-view map `$0A`, room `$FD`, and approaches
Manbo. After the invitation `$185`, Manbo says Link has no Ocarina in
dialog `$18A`. This is the endpoint of the recording.

Read-only inspection at the refusal found Pegasus Boots and sword on A and B,
with backpack bytes `03 04 0C 02 0B 0A 00 00 00 00`. These match the Surf
Harp handoff. The Ocarina is item `$09`. Link still has 56 health units and
seven heart containers, with flippers, trade item `$07`, and the D4
instrument progress byte `$03`. The replay uses controller inputs on the
same fresh file, with no inventory edits, teleports or additional Continue.

The [earlier Manbo comparison](d4-d5-bosses.md#learning-manbos-mambo-and-returning-to-the-pond)
used staged river starts in the original ROM and Java. Overworld `$2A`
contains the `$02:$0A:$FD` warp to (11,48), and the first cave warp returns
to (104,48) in `$2A`. The missing-instrument branch agrees with the handler
in bank `$18`. The [Dream Shrine evidence](dream-shrine.md) also uses staged
starts. It covers the Ocarina pickup separately from this fresh file.

## Reproduction

Use the full Surf Harp input assembled by the linked reproduction above,
or the existing local copy at `/tmp/surf-clear/surf-harp.tsv`.

```sh
out=/tmp/surf-clear/mambo
mkdir -p "$out"
cat /tmp/surf-clear/surf-harp.tsv \
  tools/key-cavern/fresh-angler-manbo-approach-java.tsv > "$out/recorded.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/recorded.tsv" \
  -PopeningOutput="$out/recorded-capture")
```

| Recording | SHA-256 |
|---|---|
| Full Surf Harp input | `2c2e41c15843c66232e3b18a5641d305db78ca46bf8ba5ea9398c748aeddeced` |
| Manbo approach suffix | `941961a0591657e265a5ddfe77361492b15260bf59826d644c4c95b46b05aa29` |
| Full input with documented suffix | `59381ddc695ac7b81f41fde4f865a214954f3e3766f862f07385be19ae726626` |

Stock `OpeningRouteCapture` ran all 6,281 checkpoints over 506,208
frames using English DX v1.0 (MD5 `07c211479386825042efb4ad31bb525f`).
The first 503,326 trace rows match the previous Surf Harp capture byte
for byte. The input used for stock capture had SHA-256
`fbdd225c33451f3b21e981ec128056392c55170eb6bddd14cdb08474a62ee990`.
The two comment lines in the committed suffix are the only difference.
The full stock trace SHA-256 is
`f7f5f676479abdd929be03df221121bd70f44b49f4fc0a3f0dcfd0892c4345ef`.

| Zero-based frame | Room | Checkpoint |
|---:|:---:|---|
| 503,325 | 62 | Preserved Surf Harp endpoint |
| 504,327 | 62 | Bay hint opens |
| 504,874 | 2B | First overworld frame at (72,34) |
| 505,506 | 2A | First frame in Manbo’s river room |
| 505,703 | FD | Cave entry at (11,48) |
| 505,889 | FD | Invitation opens at (47,48) |
| 506,207 | FD | Final frame with the missing-Ocarina response |

## Fresh-file blocker on the way to Mabe

The cave exit works by normal input. With the refusal open, append
`left+a* room=0x2a 60` and `down 30 0`. The first segment places Link at
(104,48) in `$2A`, and the second places him in the river at (104,65).
These input probes start independently from that point.

West toward the highlands, the channel ends against the bank in `$28`.
At (84,67), Down does not gain position. Moving north reaches (84,42),
where Up+Left still hits the bank.

```text
left+a* room=0x29 4
left+a* room=0x28 4
left+a* 220 0
down 120 0
up 120 0
left+up 120 0
```

East toward the rapids, both rightward inputs stop at (76,67) in `$2C`,
before the authored walled-pit macro in cell `$35`. Moving to X40 and
swimming down reaches the cliff edge at (36,80).

```text
right+a* room=0x2b 4
right+a* room=0x2c 4
right+a* 220 0
right+b* 220 0
left x=40 1
down 120 0
```

Additional probes reached the cliff at (52,80) in `$29` above `$39`,
and a Roc’s Feather jump from the Angler’s Tunnel doorway in `$2B`
ended in the river. Save and Quit could open from the button chord, but
stock `initializeHeadlessNewGame()` starts without a selected save slot
and `SaveCoordinator.saveCurrentPlayerState()` skips persistence in that
case. That path could not preserve this recording’s inventory for a
reload. These are bounds on the attempted routes. A fresh-file connection
to the Dream Shrine remains open.

The [follow-up replay](fresh-manbo-return.md) passes north of the `$2C` pit
and tests the rapids and the alternate `$2B` staircase.
