# Marin's Ballad lesson

## Original game

PyBoy ran English DX v1.0 from a fresh boot. For each trial the opening-house
warp was redirected to the outdoor room, the old entity slots were cleared,
and Link was given an Ocarina, a sword and Tarin progression value 2. The
Animal Village trial also set the trade item to 7, the walrus room status
bits 0x30 and the Marin-in-Animal-Village byte at $DB74 to 1. Once the
destination loaded, Link was placed 15 pixels below Marin facing up. A
started the conversation and was pulsed for five frames every thirteen
frames while a dialog was open. Neither trial wrote to the lesson state,
song flags or performance timer.

| Measured event | Mabe ($92) | Animal Village ($DC) |
|---|---:|---:|
| Marin's loaded position | (40, 80) | (88, 64) |
| Dialog $004 opens | 0 | 0 |
| Performance enters state 2 | 218 | 217 |
| Dialog $016 opens | 2,243 | 2,242 |
| Choice accepted, state 4 | 2,544 | 2,544 |
| Reward dialog $013 opens | 2,664 | 2,664 |
| Song mask becomes 4, selection 0 | 2,927 | 2,927 |
| Final dialog at award | $014 | $193 |

Frames are relative to the first talk input. In both rooms the interval
from entering state 2 to the choice dialog was 2,025 ticks. The mask was
still zero when the reward dialog closed at frame 2,920. Bank 05 in
`src/code/entities/05_marin.asm` handles both performances. This capture
covers acceptance in the original game from the stated setups.

## Java gameplay

The production-session test starts in each outdoor room with the sword, an
Ocarina on B, Tarin flag 2, and Manbo's Mambo already learned. In Animal
Village it also sets the saved Marin location byte. Link starts south of
Marin, walks up, and speaks using A. In Mabe the test refuses the first
performance, reads $015, and hears the lesson again. In both rooms accepting
leads to $013 while the song mask is still 2. The award then changes it to
6, selects song 0, and opens the location-specific final dialog. Pressing B
afterwards starts Ocarina playback. The Mabe test carries that earned song
to a staged Egg exterior with eight instruments, opens the shell, and walks
into room $08:$70. Both lessons check Link’s playing pose during the duet.
The original-ROM run above used an empty
song mask. Travel to Marin, complete lesson-frame comparisons, and waveform
comparisons were outside these two checks.

The 22-checkpoint opening replay retained Java state-trace SHA-256
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.
The combined Java route through Kanalet also completed all 2,016 checkpoints
from a fresh game, reaching Richard at (104,47) after 170,027 frames. Its
input SHA-256 was `3c47b3560f30f84e3659578152a3518e3f6e76a72bf70516abfcba51cbda5083`
and state-trace SHA-256 was `1e2a408a6f06f19e442f2ba5363c30a70b203c4bc55124e3a1f2e1d7ce6ab2a1`.
The route and total duration matched the earlier Kanalet recording. The first
different trace row was frame 133,584 inside room $10:$A6. All map and room
transitions occurred on the same frames.

## Fresh Java route from the Dream Shrine

From develop at `8d0fda40`, append the
[187 controller segments](../../tools/key-cavern/fresh-marin-ballad-java.tsv)
to the full [fresh Dream Shrine recording](dream-shrine.md#fresh-file-ocarina-and-return-to-mabe).
The handoff is outside the shrine in overworld `$83` at (40,66), with the
earned Ocarina in backpack slot 6 (zero-based) and the song mask clear.

Link recruits Marin in `$F5` and takes the upper beach back west. After
Game Over in `$C3`, Continue returns him to the shrine exterior with both
the Ocarina and Marin. He crosses Ukuku Prairie and takes the tunnel into
Animal Village, then approaches the walrus from `$FC`. After the splash
and the bunny's call, Marin leaves the party. Link walks back to `$DC`
and speaks to her from (88,76). The route ends after her final lesson
dialog closes.

```sh
cat "$out/java-dream-ocarina.tsv" tools/key-cavern/fresh-marin-ballad-java.tsv \
  > "$out/java-marin-ballad.tsv"
(cd java && ./gradlew captureOpeningRoute -PopeningAllowContinue=true \
  -PopeningRoute="$out/java-marin-ballad.tsv" -PopeningOutput="$out/java-marin-ballad")
```

| Checkpoint | Observation |
| ---: | --- |
| 3953 | Outside the Dream Shrine with item `$09` and song mask `$00`. |
| 4001 | The beach conversation returns to `$F5` with dialog `$01F` and the follower flag set. |
| 4036 | Continue returns Link to `$83` with 40 health and Marin following. |
| 4123 | Room `$FD` has status `$A0`. Marin's village flag is set and the follower flag is clear. |
| 4129 | Marin is in `$DC` at (88,64). |
| 4136–4140 | The lesson opens `$004`, then presents `$016` and `$013`. The song mask changes from `$00` to `$04`, with song index 0 and the Ocarina still in slot 6. |

Read-only diagnostics checked inventory, song selection and the Marin and
walrus progression fields during a separate replay of these same inputs.
The original-ROM evidence above covers the staged lesson.

The stock Java capture completed 4,140 checkpoints in 287,917 frames and
ended in `$DC` at (88,76) with 36 health. Its first 254,787 frame rows
matched the verified Dream Shrine trace byte for byte.

| Recording | SHA-256 |
| --- | --- |
| Dream Shrine input through the handoff | `aff9d8daccfcb7e6e9fc4d1fb6974ccb07b6a4413bb42d26a3d070511494760f` |
| Dream Shrine trace through the handoff | `14167daca8ee37815a796720c62a5795afeefca88e8b128ec137f1aa17c75921` |
| Ballad suffix | `6860b47513ff50395c5d22cf07723f2ffbe528bf31120a353b668439bbd943b8` |
| Full controller input | `74e157963570e395124ec24a0f587cdfa8557bec3fbf2111bb66c6801d75b57d` |
| Full Java frame trace | `f681f86cd3846f69c26991d8c1c4f6e196c5433eb52258eab637bdf1126d51e6` |
