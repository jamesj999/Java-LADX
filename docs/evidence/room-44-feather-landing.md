# Roc's Feather landing in overworld room $44

The original controlled post-rescue Java replay diverged in room `$44`
when the route changed from `left+b` to `down+b` without an idle frame.
The probe released and pressed B between frames. Java's keyboard event
queue records another press in that case. The ROM keeps B held when its
next joypad sample sees no release. Keeping buttons held across adjacent
rows removes the extra Feather activation. The fresh replay below exercises the original keyboard events through the
production equipment dispatcher.

The room `$44` state comes from checkpoint 854 of the uninterrupted
PyBoy run documented in [the swamp traversal evidence](bowwow-follower-spawn-height.md).
Link has raw position `(94,16)`, zero fractions and speeds, and 32 health.
PyBoy's screen boundary shows frame 183. The Java controlled probe
seeds its clock at 182 because it advances the clock before simulation,
while PyBoy's boundary reports the upcoming CPU frame.

From that state, hold the following inputs with no intermediate idle.
Leave B held across the consecutive rows that contain it.

| Buttons | Frames |
| --- | --- |
| Left | 12 |
| Down | 6 |
| Down+B | 24 |
| Left+B | 24 |
| Down+B | 24 |
| Left | 6 |
| Left+B | 72 |
| Released | 56 |

On CPU frame 225 the original still samples Down+B. In Java, hold that
input one additional frame and shorten the next Left+B segment by one
frame to compare the same game-visible input. From entry through frame
156, before the scroll, both engines agree on raw XY, Z, signed speeds
and XY fractions. Both reach room `$43` at `(148,73)`, with 32 health.
Their scroll preparation and in-flight scroll positions still differ.

## Ground physics on the landing frame

CPU hooks show a separate discrepancy in the implementation. The
original applies pit ground physics at `$02:4588` on landing, then again
through the regular grounded pass at `$02:7587`–`$02:75BD`. At the
natural room-`$44` landing on CPU frame 233, both calls to `$02:7657`
increment the slipping counter. The frame is outside the position
adjustment phase. Link steps off the pit on the next frame, so that
crossing's coordinates do not expose the missing pass.

For the controlled position check, seed the room-`$44` boundary counter
to 182 so landing runs on CPU frame 232. At this phase the ROM samples Left one
frame earlier with the original route timing. To compare the position
adjustment with equivalent input, hold Down+B for 25 frames in PyBoy and
23 frames of Left+B after it. Its effective Down+B lasts 26 frames, which
is the matching Java duration. The landing samples the normal pit
(`$E8`, physics `$50`) at raw `(80,55)` and runs two position adjustments.
The CPU hook records the combined result `(82,57)` and slipping count
2. Java now runs both passes, with the second sampling from the first
pass's updated position.

Additional controlled PyBoy runs inject frame 232, zero XY speed and
fraction, Z1, vertical velocity `$F0`, and the airborne flag. The
regressions use the same offsets relative to the test room's pit.

| Raw starting position in room `$44` | Raw position after landing | Result |
| --- | --- | --- |
| `80,55` | `82,57` | Escapes west to `77,58` after ten Left frames |
| `84,60` | `86,65` | Second adjustment starts the fall |
| `87,63` | `87,66` | The grounded adjustment still runs after the landing adjustment starts the fall |

The ROM chooses the top-down landing call below raw Y `$88`. The
subsequent grounded pass depends on the caller's motion path. Side-view
motion has its own landing path. A second start on the landing frame
keeps a single fall sound, matching the original's single wave-SFX
register.

## Slipping across consecutive pits

The shifted-phase run crosses grass after the first landing and later
lands on a second pit. Grass returns at `$02:78D7` before the default
ground handler clears `wPitSlippingCounter` at `$02:77A3`. The same
dispatcher gives the ordinary, shallow-water and raft paths their
source reset behavior, while the spike, conveyor and submerged-current
paths can return earlier. Finishing the fall also leaves the reset
to the next default ground update.

Before this correction, Java's unconditional reset when re-entering a
pit made it use the faster two-frame movement gate for longer. At
local frame 143, the ROM already has a slipping count of 25 and holds
horizontal motion before the scheduled pull. Java had moved one pixel
farther left. The [default ground dispatcher](../../java/src/main/java/linksawakening/physics/PhysicsFlags.java)
now serves both the slipping reset and the cracked-floor handler. After
the correction all 225 observed samples through local frame 224
match on raw position, speeds, Z, and XY fractions in the shifted-phase
comparison. Both engines are falling at `(38,84)` at the final sample.
The isolated focused run passed 64 tests covering Link airborne and pit
behavior, cracked floors, and follower spawn and scroll behavior.

## Fresh replay of the missed west exit, 2026-12-01

The [1,190-row route and capture commands](bottle-grotto-entrance-torches.md#native-replay)
use English DX v1.0 (ROM SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`).
The combined route SHA-256 is
`bcfc1ddf568c9f80db05e4cc7eb1755c22d1c7ef6f178214d306c0a6a91b35e0`.
The same bytes were used in every fresh run, including the existing ROM input
overrides. Checkpoints below are one-based and positions are raw Link X,Y.

On the recorded rescue revision `ea23905c`, the two fresh Java captures
(first unmodified, then with the equipment/input correction alone) agree on
all 85,924 trace rows preceding checkpoint 916's first frame. Link is on
the ground at the end of 915. When Left+B becomes Down+B, the capture
releases and presses B with no intervening frame. Previously Link jumped
again on frame 85924 (Z 2, velocity 30). At this frame both Java versions
reach (68,55), but the corrected one stays grounded, as PyBoy does on this
leg. The ROM computes new presses from consecutive joypad samples at
`$00:2879–2880`; item dispatch checks the resulting B/A edges at
`$00:124B` and `$00:125E`. Equipment now treats two held samples as a
continuous hold. A sampled release rearms the next press, and the host
input queue still records short taps.

| Checkpoint | Original Java on ea23905c | Corrected Java on ea23905c | Fresh PyBoy 2.8.1 |
| ---: | --- | --- | --- |
| 911 | $44 (94,15) | $44 (94,15) | $44 (94,16) |
| 916 | $44 (68,78), Z 13 | $44 (68,72), Z 0 | $44 (69,73), Z 0 |
| 917 | $44 (67,84) | $44 (63,72) | $44 (64,73) |
| 918 | $44 (54,97) | $43 (149,72) | $43 (148,73) |
| 979 | — | $01:$36 (80,124), 28 health | $01:$36 (80,124), 28 health |
| 1037 | — | $01:$38 (36,25), 4 health | $01:$38 (57,104), 28 health |
| 1038 | — | $01:$33 (36,128), 4 health | $01:$38 (57,90), 28 health |

The corrected historical run and PyBoy agree on room through checkpoint
1037. Java completes 1087 and dies on frame 96612 in Bottle Grotto
`$01:$33`. PyBoy completes all 1190. The one-pixel coordinate differences
at the west exit and the later dungeon encounter remain open.

| Full per-frame trace | SHA-256 |
| --- | --- |
| Java ea23905c, original | `ba39d45a95538550c11f7ccb354e95fdd8936fb4454f0ac56d2f6e1ae57b35c1` |
| Java ea23905c, corrected | `baf3158e8b21d8297052057ecf5aabea4e0e7f452d37798b7e86b70de68a3e94` |
| PyBoy, 102,019 frames | `a147806334b499958f6cb4fa66abc04adc9fc425e0cfb36e1c7e862757777569` |

### Assigned revision 510a833e

Fresh Java on this revision dies earlier, during checkpoint 160 in
overworld `$42` at (68,90), frame 20452. The before/after per-frame traces
are byte-identical (SHA-256
`3b990497d185fc3201251ebc740cef9cffe6ec8be574751f25d2e3d2599e651c`).
This blocks uninterrupted verification of the swamp on this revision.

A controlled session on the corrected build starts in `$35` at (104,80),
clock 240, with 32 health, sword on A, Feather on B, BowWow following,
first instrument flags 3 and the heart piece in `$44` already collected.
Using the original swamp rows with the capture's release/press events,
it reproduces the corrected historical positions at 911, 916, 917 and
918, then crosses into `$42` at (149,48) at 922. An initial probe that
omitted the collected heart piece opened its pickup dialog at 916.

The 37 equipment, input, Feather and pit tests passed. The ROM-backed
full check ran 3,154 tests with one unrelated failure. The world-field
visibility test flags the three captured arrays in `SavedRoomStatusView`'s
anonymous implementation. Spotless passed.

### Integrated develop, fresh rescue through the Witch

On `44f033f1`, the unchanged 1,190-row replay reproduced the assigned
revision's entire trace and death. Two comparisons explain different parts
of the failure.

* **First difference from the recorded Java revision.** The traces on
  `ea23905c` and integrated develop agree through frame 18295. During
  checkpoint 140 in cave `$0A:$AB`, integrated Link reached Y57 on frame
  18296 while the recorded Link was still at Y58. Both eventually reached
  (120,48), one frame apart. On leaving the cave, the two Java runs had
  12 health but different Moblin positions. At 158 the recorded run entered
  `$42` at (88,128) with 8 health. Integrated entered at (68,128) with 4.
* **Earlier mismatch against the ROM.** A fresh PyBoy prefix with read-only
  hooks observed the checkpoint 103 tall-grass cut in `$80` at frame 12913.
  Object `$0A` takes the same drop gate as bush `$5C`
  (`$00:1629–1637`, `$00:167C–1691`). The ROM consumed a random byte
  there even though it spawned no item. The stairs-bush exclusion also
  comes after that draw. Java had skipped the draw for all grass cuts.
  The shared seed feeds subsequent enemy movement. With the corrected
  gate, Java's first changed Link trace row is frame 13456 in `$70`:
  (104,88) with zero speed, previously (105,89) with recoil speed
  (+18,+10). It later finishes checkpoint 112 with four more health.
  The existing rupee-only item implementation and host scanline policy
  still limit drop and enemy parity.

The native block hook at `$03:5198` on frame 18241 saw the initialized
block at (120,48), inertia zero. The handler's cached initialization
status returns at `$03:7F78`. On frame 18242, the first active dispatch
moved the slot to (120,47), but the contact check at `$03:5269` still
used (120,48) and restored Link to Y58. On frame 18250 it still restored
Link; on 18251 Link advanced to Y57. Java now gives initialization its own
dispatch, uses the cached block position for contact, and preserves signed
half-pixel integration for all 33 active updates. The block-only diagnostic
died during checkpoint 156 in `$52`. Correcting the missed grass draw as
well took the uninterrupted replay through the Witch and back to `$43`.

The route, ROM and PyBoy trace hashes are the ones recorded above. Use the
same capture commands and count checkpoints from one. Coordinates below are
raw, followed by health in eighth-hearts.

| Checkpoint | Room | Integrated baseline | Corrected integrated | PyBoy 2.8.1 |
| ---: | --- | --- | --- | --- |
| 112 | `$62` | (120,88) / 12 | (120,88) / 16 | (120,88) / 24 |
| 140 | `$0A:$AB` | (120,48) / 12 | (120,48) / 16 | (120,48) / 24 |
| 155 | `$52` from `$62` | (56,128) / 12 | (56,128) / 12 | (56,127) / 20 |
| 158 | `$42` from `$52` | (68,128) / 4 | (85,128) / 12 | (89,127) / 20 |
| 160 | `$42` | died at (68,90) | (85,88) / 12 | (91,88) / 20 |
| 163 | `$43` east from `$42` | — | (10,56) / 12 | (11,56) / 20 |
| 180 | Witch's hut `$0E:$A2` | — | (80,124) / 8 | (80,124) / 20 |
| 209 | `$43` west from `$44` | — | (149,96) / 8 | (148,96) / 20 |
| 210 | `$43` | — | (109,95) / 8 | (104,96) / 20 |

| Fresh Java per-frame trace | SHA-256 |
| --- | --- |
| Integrated baseline, 159 completed | `3b990497d185fc3201251ebc740cef9cffe6ec8be574751f25d2e3d2599e651c` |
| Block timing diagnostic, 155 completed | `f8ac964edf573f7377661c66fbaee11787bb23b816956b1a849afe595ae4f1ce` |
| Committed changes, 210 completed | `5a70e8c7ecc9aca67bf5ceb4854fd11e7c0e972493bdb368f342180fd8239aaf` |

**Next blocker.** At 210 the corrected Java Moblins are at (71,64) and
(80,98); PyBoy has (40,64) and (66,96). Row 211 holds Up+B to Y44.
Java takes two four-unit hits, with health subtraction starting on frames
26088 and 26168, and dies on frame 26174 at (124,58) with 19 powder.
PyBoy finishes the row at (104,44) with 20 health. The return approach
and its enemy contact are the next comparison point.

A separate experiment also retained the scroll joypad sample
(`$00:281E`) and corrected the roaming enemy's wall-collision countdown
write (`$03:58DE–58EC`). It reached Tail Cave and died during 364
(trace SHA-256 `425a64a88587a976419af3085053dd10b23d69fabea3cdccca85501e72329b67`),
but the existing Key Cavern replay no longer revealed its first chest.
Those experimental changes are excluded from the committed replay.

The committed build passed the ROM-backed Gradle `spotlessApply check`
with 3,168 tests passed and one skipped. The block regressions exercise
the initialization tick, cached contact edge, 33 moving ticks, settlement,
slot release and room-event effects. All route inputs retain their original bytes.

## Airborne contact with the west screen edge

An exploratory fresh Java swamp run steered Link to the west edge of room
`$43` during a Feather jump. In the old engine he reached raw X−17 and
entered the next screen only after landing. The ROM’s transition routine
compares unsigned position bytes at `$02:6C99–6CB1`. At the horizontal
edge it restores the saved X and clears horizontal speed. The common path
at `$02:6D5C` restores both saved integer coordinates. If Link is airborne
in a top-down room, `$02:6D81–6D85` takes the rejection path at `$02:6E0C`,
which clears both speeds and the collision-ignore countdown. The position
copies preserve the current fractional accumulators.

A controlled PyBoy probe replayed the rescue and swamp route and, on a
room-`$43` airborne call to `$02:6C99`, set raw X to 3, saved X to 4,
and vertical speed to 16. On PyBoy frame 88836 the hook at `$02:6D85`
read (4,73), airborne 1 and speeds (0,16). At `$02:6E12` the position
was still (4,73), both speeds were zero and the ignore countdown was zero.
This probe changed registers in RAM. The separate uninterrupted traversal
below used only buttons.

Java now restores the saved pixel coordinates when the ordinary top-down
airborne check rejects the transition. The game-loop regression stages Link
at (4,73) in the real room with the Feather on B. Holding Left+B keeps him
at X4 through the first 24 airborne frames and then takes him into `$42`.
The ledge-fall handler at `$02:4960–49C7` handles movement separately. An
initial implementation also restored coordinates during that handler and
blocked the cliff descent into the Angler’s Tunnel approach. The final
implementation preserves the descent, including the saved-game route.

### Fresh rescue through Bottle Grotto’s first key

On the corrected engine the first changed XY in the previous fresh recording
is a Feather jump at the east edge of overworld `$60`, frame 74899. Java
holds X155 while the previous build reached X156. The old Moblin King
inputs then miss the fight and Link dies. The updated rescue rows dodge
the charge and attack the stunned King on the new phase. The ROM still
uses its original buttons. At checkpoint 899 both engines stand at
(104,80) outside the hideout with BowWow. Java has 12 health and PyBoy
has 32. Rescue route SHA-256
`3ab2a3b03815d98c895d2dfe4e42f9dcf86b474f72216b152916966a5d0ea7c3`.

The swamp extension records a Java approach through the Moblins in
`$43` and around the rocks in `$42`. Merely applying the engine fix
and replaying the old swamp inputs still left Java in `$43` at 979.
The revised rows use the sword while moving left, walk up to Y50, and
cross west. In `$42` they descend from X116, then move west across the
lower path. At checkpoint 922 Java enters `$42` at (149,50) and PyBoy
at (148,49). The rooms agree at all 80 swamp checkpoints. At 979 both
are in Bottle Grotto `$01:$36` at (80,124) with 28 health and 18 powder.
The 979-row route SHA-256 is
`903c0dc841cc4b7c46637e035ee6f17cd716d38a4118d77d838a436a52a7ba2d`.

The [full dungeon comparison](bottle-grotto-entrance-torches.md#native-replay)
uses the same three downstream dungeon extensions. Both fresh runs light
the torches, enter `$32` at (10,74) at 998 with 16 powder, and enter
`$33` with one small key at 1009. Java reaches `$38` at 1015 with 28
health. At 1036 Java is at (55,25) with two health while PyBoy is at
(57,104). Java dies during checkpoint 1037, frame 92844, at (56,25).
PyBoy completes all 1190 rows and collects the Bracelet. These runs use
only buttons from a fresh game. The animations, enemy trajectories and
damage timing can differ even when the checkpoint rooms agree.

| Capture | SHA-256 |
| --- | --- |
| 1190-row route | `98d7be10ff379f2d27823e5407a71bf5565354d2098fc4c727c3640d90fd26e0` |
| Java frame trace through death | `8b9f78686ba8961fa64b01abe8072f3554a25a42fba02df17e2d8def2fd78522` |
| PyBoy frame trace | `a147806334b499958f6cb4fa66abc04adc9fc425e0cfb36e1c7e862757777569` |

The entire PyBoy frame trace matches the earlier original-ROM recording.
