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
earned key. The two fights use different positions and inputs. A continuous
route from the walrus to the waterfall and frame-aligned audiovisual
comparisons remain unverified.
