# Dream Shrine and Ocarina

## Playable route

The ROM-backed `DreamShrineTest` starts a headless game, resets the debug player's inventory and progression, and stages Link in Mabe room `$83` at ROM coordinates (40,110). He has six full hearts, the level-one sword on A, the level-one Power Bracelet on B, and Pegasus Boots in the first backpack slot. He has no Ocarina or songs. Tarin’s story flag starts at 2 for the return visit to Marin. This is the only teleport. All subsequent movement, item changes, interactions and dialogue use normal game buttons.

| Checkpoint | What the Java session verifies |
| --- | --- |
| Mabe approach | Walking up stops at Y=106 with rock `$20` still in cell `$52`. Holding B and pulling back lifts it. Throwing it clears the approach. |
| Bedside, map `$13`, room `$AA` | Walk up the steps, then press right into the bed. The sleep sequence takes control at (88,68), runs the wave and releases Link in `$CE`. |
| Dream circuit | Equip the boots through Start and B. Dash left, then north through `$BE`, east through `$BF`, and south through `$CF` with the sword equipped. Dash west through the `$4E` crystal in cell `$61`. Its replacement is floor `$0D`. |
| Ocarina | Climb the two stairways in `$CE` to the chest in `$BE`. A opens it, dialog `$096` appears, and the Ocarina enters inventory. |
| Return | Walk south to `$CE`, drop down the center ledge and leave through the dream doorway. Link wakes in `$AA` at (72,72). The bedside room's door returns him to Mabe at (40,66) with the Ocarina, the chest-open bit set and all song flags clear. |

## Original-ROM checkpoints

PyBoy 2.8.1 ran the local English DX v1.0 ROM, MD5 `07c211479386825042efb4ad31bb525f`, in CGB mode with volatile save RAM. Each probe redirected the opening-house exit and staged equipment before applying the listed controls. The ROM evidence samples three sections. The Java test joins them in one session.

- **Approach and bed.** In `$83`, Up stopped at (40,106). Holding the bracelet button and reversing direction set `wIsCarryingLiftedObject` to 1. Throw and Up led to `$AA` at (80,124). At the bedside, Right started entity `$83` state 1. Link settled at (88,68). State 2 selected `wTransitionGfx=1`, followed by arrival in `$CE` at (80,124). The disassembly gives the proximity, facing and collision gates at `$15:7D01`, sleep countdown `$A0`, and warp writes at `$15:7E3D`. The render loop ends the wave at logical frame `$C0`.
- **Crystal.** Starting at (132,112) in `$CF` with sword on A and boots on B, holding Left+B set the running byte to `$20` and extended the blade (sword animation 5). At frame 62 the rock remained `$4E` and Link was at X=42. At frame 72 it was `$0D` and Link had passed it at X=22. The equipped-sword check is at `$00:1189`. The dash collision at `$02:7342` calls the indoor floor reveal and spawns rock debris.
- **Chest to Mabe.** A fresh entry into `$BE` at (136,124) placed Link below the chest with an empty B slot. Up and A opened dialog `$096` at (136,122). Inventory gained item `$09`, room status `$DABE` became `$90`, and song flags stayed zero. After closing the dialog, Down into `$CE`, Left to X=76 and Down returned Link to the bedside at (72,72). Down again returned him to `$83` at (40,66), with the same inventory and room-status bytes.

The evidence covers progression, representative emulator states and the original warp destinations. Sleep lighting, palette timing, individual mimic trajectories and framebuffer parity throughout the shrine were outside the comparison. Marin's teaching and the new-game route to the staged equipment are separate work.

## Opening regression

The existing `captureOpeningRoute` replay completed all 22 checkpoints of `tools/opening/house-route.tsv` (SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`). All 22 checkpoint PNGs were byte-identical to a replay of the starting commit `a589a30a` using the same ROM. The final state was overworld `$A2`, (88,82), shield level 1 and health 24. Captures stayed local.

The ROM-enabled Gradle `check` passed, including formatting, compilation and both focused shrine checks. The default suite reported 3,256 passing tests and one skipped.


## From the chest to Marin

The same Java run continues from the shrine door. Link equips the bracelet
through the inventory screen, lifts the respawned rock from the north and
throws it. He walks south into room 93, west into 92, and around the statue
to Marin. Speaking with A opens dialog 004. He hears the performance, accepts
at 016, reads 013 and receives the Ballad at 014 with mask 4 and selection 0.
Every input from the blocked shrine approach to the learned song is a
controller input. The original-ROM comparisons sample the shrine and lesson
separately. [Lesson timing and original-ROM setup](marin-ballad.md)

## Fresh-file Ocarina and return to Mabe

After Sea Lily’s Bell and the chef’s Pineapple, the shore recording passes
through Mabe before recruiting Marin. The [Dream Shrine branch](../../tools/key-cavern/fresh-dream-ocarina-java.tsv)
starts at the first westward entry into room $83 on that visit. Link has one
heart, a sword, a Bracelet and Pegasus Boots earned during the fresh game.
He comes back through $93 to approach the rock from the south, lifts it with
the Bracelet, and sleeps in the bed. The first circuit attempt ends in Game
Over in $BE. Continue returns him to $CE with five hearts and the Boots
equipped on B. Charging the Boots before holding Right and then Down carries
him past the northern and eastern mimics. In $CF he lines up at Y=112 and
dashes west through the crystal. He opens the $BE chest, sees dialog $096
and wakes up in Mabe carrying the Ocarina. A read-only inventory check
after the exit found item $09 in backpack slot 6 (zero-based), with the sword
on A and Boots on B. This branch ends before a song lesson.

Reproduce using the full route through the Bell exit from the
[fresh shore route](marin-walrus.md#fresh-java-travel-from-animal-village).
Append the Honeycomb and Pineapple suffixes, followed by the shore suffix
through its first `left room=0x83 4` line, inclusive. Append the 52 Dream
Shrine commands and use `captureOpeningRoute` with `-PopeningAllowContinue=true`.
The full input SHA-256 is
`aff9d8daccfcb7e6e9fc4d1fb6974ccb07b6a4413bb42d26a3d070511494760f`.
The suffix SHA-256 is
`92fc305b12289570b9b049e123e00de3a0c7db57f6e94010aec72345ec46cde3`.
Original-ROM comparisons above cover separately staged portions of the
shrine. The fresh route uses Java from file creation with ordinary controls.

Stock Java capture completed 3,953 checkpoints in 254,787 frames. The
first 250,031 frame rows matched the prior recording through the $83
handoff byte for byte. The full trace SHA-256 is
`14167daca8ee37815a796720c62a5795afeefca88e8b128ec137f1aa17c75921`.
On the final frame Link stood at (40,66) in $83 with six full hearts.
