# Reconstruction status

Open source Java 21 preservation/research engine; users supply their own ROM.
Never commit or distribute ROMs or extracted original assets.

## Implemented and verified scope

From the opening house, Java and PyBoy collect the Full Moon Cello, rescue
BowWow, and reach Hinox in Bottle Grotto with 20 health. Both defeat Hinox,
collect his Fairy and obtain the Power Bracelet. They then throw a pot at the
crystal switch and solve the ordered fight for the Nightmare Key. Both ride the weighted
platforms and cross the pit with the Feather. Both stun and throw Genie's bottle three times, defeat the released Genie,
collect the Conch Horn and return to overworld room `$24` at (56,34) with
five full hearts and BowWow. Both then take BowWow home to Mabe Village and
leave Madam’s house with 40 health at checkpoint 1534. The recordings use
separate combat inputs.
[Fresh route and comparison](evidence/bottle-grotto-entrance-torches.md#returning-bowwow-to-mabe-village)

Both games then win the Yoshi Doll in the Trendy Game and leave the shop at
checkpoint 1557. They trade it for the Ribbon and leave Papahl’s house at
checkpoint 1591. [Ribbon exchange](evidence/trading-sequence.md#trading-the-yoshi-doll-for-the-ribbon). [Crane controls and comparison](evidence/trading-sequence.md#winning-the-yoshi-doll-from-a-fresh-game)

Both games trade the earned Ribbon for Dog Food and leave Madam MeowMeow’s annex
at checkpoint 1614. They reach Sale’s house on Toronbo Shores at checkpoint
1639. Both accept the Bananas and leave at checkpoint 1644. The bracelet then clears
the boulder on the way into Ukuku Prairie at checkpoint 1687.
[Coastal return and prairie entrance](evidence/trading-sequence.md#from-sales-house-to-ukuku-prairie)
[Fresh-game replay](evidence/trading-sequence.md#fresh-game-comparison-through-sales-doorway)
[Room and dialog checkpoints](evidence/trading-sequence.md#ribbon-to-dog-food-in-mabe)

Both fresh games take the southern prairie path to Kiki, build the bridge,
collect the stick and cross to the north bank in $6B at checkpoint 1730.
[Route inputs and crossing evidence](evidence/trading-sequence.md#fresh-crossing-of-kikis-bridge)

The fresh routes continue through all five Golden Leaves and Richard’s handoff.
Both games obtain the shovel from the shop, dig up the Slime Key in Pothole
Field and enter Key Cavern at (80,124). Java reaches the title dialog at
checkpoint 2229 and PyBoy at 2194.
[Pothole Field and D3 entry](evidence/pothole-field-slime-key.md)
[Castle route and checkpoints](evidence/kanalet-golden-leaves.md)

The fresh-file Java route continues through all four key blocks, the
Nightmare door, Slime Eye and the heart container. Stock capture ends
at the Sea Lily’s Bell award. [Fresh-file Key Cavern checkpoints](evidence/key-cavern-fresh-handoff.md#fresh-file-sea-lilys-bell)

- Graphics: ROM-driven intro/menu scenes, overworld objects, GBC overlays,
  palettes, tilesets, animated tiles and entity/OAM rendering.
- `MAP_CAVE_B` (`$0A`) warps save the destination's `wIndoorRoom` layout
  index for Continue and file reload, following
  [bank0.asm `$00:190F–$00:19D8`](../LADX-Disassembly/src/code/bank0.asm#L2860).
  Java verifies `$F9 → $FA` by east scroll and `$B9 → $BA` by stairs after
  Continue. In PyBoy 2.8.1, entering `$F9` from a staged `$1D` approach set
  `wIndoorRoom` and `wSpawnLocationData+5` to `$16`. A right input from the
  staged east seam reached `$FA` with `$17` and `$16`, respectively.
  The [earlier Eagle’s Tower fresh-file prefix](../tools/key-cavern/fresh-bird-key-to-eagles-tower-java.tsv)
  predates the fix and relies on the stale `$F9 → $F6` scroll in the input
  segment starting at frame 924,415, with `$F6` recorded at
  [checkpoint 924,515](evidence/face-shrine-entrance-route.md#fresh-file-bird-key-through-eagles-tower-entry).
- The earlier [899-checkpoint rescue](evidence/rescue-forest-approach.md) runs from
  the opening house through the beach sword, forest, Tail Key, Tail Cave,
  Full Moon Cello and Moblin Hideout. Both engines finish in overworld
  `$35` at (104,80) with BowWow. Java has 12 health and the ROM has 32. The route records
  separate controller inputs where the fights and movement diverge.
- Focused Tail Cave comparisons cover [chest-room Sparks](evidence/tail-cave-chest-sparks.md),
  [side-view Goombas](evidence/tail-cave-goomba-patrol.md), [Spike Traps](evidence/tail-cave-spike-traps.md),
  [Rolling Bones](evidence/tail-cave-rolling-bones.md) and [Moldorm](evidence/tail-cave-moldorm.md).
  [Pit-edge movement](evidence/pit-edge-movement.md) covers escape, pull cadence
  and the centered fall.
- BowWow's chain OAM (`$05:4253`) and tether movement (`$05:43FE`) are
  implemented. A [fresh 1,190-checkpoint ROM run](evidence/bottle-grotto-entrance-torches.md)
  crosses Goponga Swamp, opens Bottle Grotto, defeats Hinox and both Boo
  Buddies, and collects the Power Bracelet. Correcting a repeated Feather press on the
  rescue revision moves the first post-rescue room mismatch on this route
  from checkpoint 918 to 1038. With a controlled swamp start Java clears the flowers, opens the
  dungeon and reaches Hinox. A separate controlled Boo Buddy encounter
  awards the Bracelet. The [Feather crossing](evidence/room-44-feather-landing.md)
  and [BowWow spawn height](evidence/bowwow-follower-spawn-height.md) have
  separate comparisons.
- The [beach contact comparison](evidence/leever-contact-recoil.md) covers
  shield, sword and body responses. [Enemy recoil](evidence/beach-enemy-recoil.md)
  and [room allocation](evidence/room-entity-initialization.md) have
  frame-by-frame checks on the beach crossings.
- From a [controlled Key Cavern entrance](evidence/key-cavern-entrance-controls.md),
  the same 2,503 input frames earn and spend the first small key in both
  engines. With separate combat inputs, both earn and spend the second key
  and take the stairs to `$02:$4D` at (72,80). Both collect a bomb in
  `$4A`. From there both defeat the Dodongo Snakes, enter the Boots room from the west,
  obtain the Boots and jump both pits with the previously earned Feather to
  collect the Nightmare Key. Both return across the pits and earn the
  small keys in `$4D` and `$48`. Separate Java and ROM inputs continue
  through all four key blocks, the Thwomp passage, Slime Eye and Sea
  Lily’s Bell.
- [Slime Eye](evidence/slime-eye-controls.md) is connected through the production
  engine. A directly initialized D3 encounter completes with normal buttons
  only after setup, including both halves and heart collection. Live ROM
  checkpoints exposed and verified specific sword/boots/recoil/death corrections.
  Live trajectories, damage and pictures still differ. Earlier
  [fixed-pose and injected-handler comparisons](evidence/slime-eye-half-motion.md)
  remain scoped to those encounters.
- The [Seashell Mansion](evidence/seashell-mansion.md) awards bonus shells at exact counts of
  five and ten and reveals the Level-2 Sword at twenty or more. ROM-backed tests cover
  room flags, the SRAM upgrade, sword damage tiers and the full-health beam.
- The fresh-file Java replay carries the Angler Key from Yarna Desert to
  the waterfall in overworld `$2B`, then crosses the drained cliff from `$1B`
  and enters Angler’s Tunnel. A staged Java test also verifies the cliff and
  entrance after reopening the save.
  [Waterfall and entry evidence](evidence/angler-key-waterfall.md#fresh-java-route-from-yarna-desert-to-d4)
- The fresh-file Java replay defeats Cue Ball with 12 health units, pulls
  the handle in `$61`, and collects the Flippers from the chest in `$60`.
  [Fresh D4 checkpoints](evidence/fresh-anglers-tunnel.md#fresh-flippers-route-on-develop-26216295)
- The continuation recovers the basement key, solves the hidden glints,
  rides the Thwomp, earns the Nightmare Key and reaches Angler Fish.
  The fresh route defeats Angler Fish, collects the heart container and earns
  the Surf Harp. The visible glints in `$63` remain open.
  [Fresh Surf Harp clear](evidence/fresh-anglers-tunnel.md#fresh-surf-harp-clear-on-develop-876941f9)
- The same fresh file returns to the overworld and reaches Manbo’s cave. Manbo refuses because the file lacks the Ocarina. [Fresh Manbo approach and river probes](evidence/fresh-manbo-approach.md)
- From a staged post-D4 start, Java and the original ROM take the ghost through the house and back to its grave using Manbo’s Mambo. Both continue from the grave to the lakeshore, dive through both tunnel rooms, and enter D5 at (80,124). [Ghost escort and D5 entrance checkpoints](evidence/ghost-escort.md)
- A staged D4 entrance replay earns four small keys and the Flippers, defeats
  Cue Ball, and solves both glint rooms. Link rides the Thwomp to the ladder
  and earns the Nightmare Key, defeats Angler Fish and collects the Surf Harp.
  [Route and original-ROM checkpoints](evidence/anglers-tunnel-interior-route.md)
- From the D5 entrance, a Java controller replay defeats all four Master
  Stalfos encounters. After the third victory in $84, Link uses Continue and
  crosses the western side-view passage to $81, then enters $80 and collects
  the Hookshot. The same replay opens the Nightmare door, lands eight core
  hits on Slime Eel, collects the heart container, and earns the Wind Marimba
  in $82. [Catfish’s Maw route](evidence/catfish-maw-route.md#connected-heart-container-and-wind-marimba)
  The same Java session takes the instrument exit, swims back through the
  tunnel, and crosses the eastern ruins to Southern Face Shrine $16:$8F.
  [Connected shrine approach](evidence/catfish-maw-route.md#connected-instrument-exit-and-southern-face-shrine-entry)
- From the D6 entrance, Java and the ROM clear the three Wizrobes in $D3,
  open the 50-rupee chest, earn the Powerful Bracelet, and defeat Smasher
  en route to $C3. Java continues through the flying-tile key and the $BB
  statue shutter, then opens the $BA shutters by landing both horse pieces
  upright. The connected Java route spends the B4 small key in C6, earns the
  Nightmare Key in B6, clears D1's return shutter, and refills to ten bombs
  in BD. Link then enters Facade’s arena with a quarter-heart and nine bombs,
  defeats Facade with five bombs, collects the heart, and earns the Coral
  Triangle in B5 at frame 68,166. The ROM fight comparison uses a staged start. [Face Shrine route](evidence/face-shrine-entrance-route.md)
- Controlled D4/D5 fights reach the heart rewards for Angler Fish and Slime
  Eel. The same room runtime handles Cue Ball, paired Ghomas, and all four
  Master Stalfos encounters through the hookshot reward. All three dive
  entrances from the overworld accept B-button input and reach the
  destination selected by the ROM. [Encounter and dive evidence](evidence/d4-d5-bosses.md)
- Both Angler’s Tunnel glint rooms accept the four ROM patterns. A
  controlled Java route solves the hidden sequence and takes the stairs to
  `$03:$1F`. [Puzzle and world-load evidence](evidence/dungeon-puzzle-entities.md#anglers-tunnel-glint-sequences)
- A fresh-file branch visits the Dream Shrine after the chef’s Pineapple. Link
  opens the route with the earned Bracelet, clears the mimic circuit with the
  Boots, and returns to Mabe with the Ocarina. [Fresh replay and ROM checkpoints](evidence/dream-shrine.md#fresh-file-ocarina-and-return-to-mabe)
- From a prepared river approach in `$2A`, Java and PyBoy enter Manbo’s
  cave, learn the Mambo, swim out and play it to reach the pond in `$45`.
  [Lesson and return route](evidence/d4-d5-bosses.md#learning-manbos-mambo-and-returning-to-the-pond)
- Reading the fourteen Signpost Maze clues opens the staircase to Mamu.
  The crossing between signs five and six and the walk from the final
  sign into the cave used matching inputs in Java and PyBoy.
  [Maze checkpoints](evidence/eagles-tower-encounters.md#signpost-maze-entrance-to-mamu)
- Mamu teaches the Frog’s Song for 300 rupees in room `$11:$FB`.
  The connected D5/D6 replay spends its earned rupees, plays Mambo to
  reach the pond and uses the earned Powerful Bracelet and Frog’s Song
  to revive and lift the rooster. It leaves the grave with the follower
  active and 58 rupees.
  [Funded revival evidence](evidence/catfish-maw-route.md#funded-lesson-through-the-mabe-grave-exit)
  The Java suffix continues from that grave exit through the Tal Tal caves
  and collects the Bird Key with the rooster still active.
  [Funded Bird Key replay](evidence/catfish-maw-route.md#funded-grave-exit-through-the-bird-key)
- From a prepared Mabe Village approach, Link can push the weathervane,
  enter the grave, revive the rooster with the Frog’s Song and lift it.
  A separate run stages the rooster at the Tal Tal cave approach and
  follows the real door through to Bird Key pickup in Java and PyBoy.
  Both runs return to the eastern shelf of $1D. Java continues through
  the mountain caves, opens Eagle’s Tower with the earned key and
  enters D7 with the rooster follower flag retained.
  [Mountain route evidence](evidence/eagles-tower-encounters.md#bird-key-cave-exit-through-eagles-tower-entry)
- The connected Eagle’s Tower replays defeat Grim Creeper, open the
  Nightmare door, defeat Evil Eagle and collect the Organ of Evening Calm.
  The joined Java replay also collects the Mirror Shield after collapse and
  retains it through the instrument warp to the overworld.
  [Controller routes and checkpoints](evidence/eagles-tower-entrance-route.md#mirror-shield-through-the-instrument-exit)
- On the approach to Turtle Rock, the raised Mirror Shield splits the cave
  flames and lets Link reach the cave exit with full health. Both engines
  continue west to Turtle Rock and wake the head with the Frog’s Song. A lowered
  shield or raised level-one shield takes 20 damage on first contact.
  [Tal Tal cave comparison](evidence/tal-tal-flame-shooter.md)
- From the Turtle Rock entrance, controller runs in both engines defeat Vire in room
  `$57` and verify the clear on re-entry. [Vire replay](evidence/turtle-rock-encounters.md#vire-at-the-first-junction)
- The connected Turtle Rock replays from staged entrances earn the Magic
  Rod, light the torch room, and collect the Nightmare Key. Both return
  through the ice passages, open the Nightmare door, defeat Hot Head and
  collect the Thunder Drum.
  [Java checkpoints](evidence/turtle-rock-encounters.md#connected-java-thunder-drum-award)
  [Original-ROM checkpoints](evidence/turtle-rock-encounters.md#continuous-rom-route-from-magic-rod-to-thunder-drum)
  Both dismiss the instrument dialogs and exit to the Turtle Rock exterior.
  A separate Java run adds the earlier instruments and learned Ocarina
  songs at the D8 entrance, earns the Drum, then travels via Manbo’s Pond
  to play the Ballad and enter the live Egg doorway.
  [Exit and Egg entry checkpoints](evidence/turtle-rock-encounters.md#thunder-drum-exit-and-connected-egg-entry)
- In Turtle Rock, connected Java and PyBoy controller replays defeat Blaino
  and activate the miniboss warp. Taking his late uppercut sends Link back to
  entrance room `$5D`.
  [Fight checkpoints](evidence/turtle-rock-encounters.md#connected-java-blaino-defeat)
- Marin teaches the Ballad in Mabe and Animal Village. After the Mabe lesson,
  a Java gameplay check carries the earned song to a staged Egg exterior with
  eight instruments, opens the shell and enters the maze’s first room.
  [Lesson and replay evidence](evidence/marin-ballad.md)
  [Original Egg performance comparison](evidence/egg-song.md)
- In the Southern Face Shrine, twelve arrow hits defeat the Armos Knight. Java
  uses the earned Face Key to raise and enter D6 from staged northern approaches.
  [Shrine route and original-ROM comparison](evidence/face-shrine-encounters.md#southern-face-shrine-and-the-face-key)
  The fresh-file Java replay defeats the Knight with Pegasus Boots and
  sword spins, takes the Face Key through the eastern shore and Hookshot
  passage, raises the shrine, and enters D6. It clears the D3 Wizrobes and
  collects the 50-rupee chest in CF. It refills bombs in B3, uses a normal
  Continue, and earns the Powerful Bracelet in CE.
  [Fresh Face Key replay](evidence/catfish-maw-route.md#fresh-file-face-key-pickup)
  [Fresh D6 entrance](evidence/catfish-maw-route.md#fresh-file-face-shrine-entrance)
  [Fresh Powerful Bracelet pickup](evidence/catfish-maw-route.md#fresh-file-powerful-bracelet-pickup)
  The fresh continuation earns and spends the B4 and C3 Small Keys,
  defeats Smasher, opens the BA shutters and clears the BF Pols Voices.
  After Continue, Link returns through the Smasher warp, clears both C7
  Dodongos and collects the BE Small Key.
  [Fresh Smasher and C7 replay](evidence/catfish-maw-route.md#fresh-file-smasher-defeat-and-approach-to-the-dodongos)
  [Fresh BE Small Key replay](evidence/catfish-maw-route.md#fresh-file-c7-clear-and-be-small-key)
- One Java controller route connects the Knight fight, Face Key, both torches,
  mural and the owl outside. PyBoy confirms the mural picture and owl dialog.
  [Mural route and PyBoy checkpoints](evidence/face-shrine-encounters.md#reading-the-ancient-mural)
- In Yarna Desert, eight level-one sword hits defeat Lanmola. Java uses the
  earned Angler Key at the staged waterfall approach.
  [Fight, reward and keyhole evidence](evidence/angler-key-waterfall.md#earning-the-key-in-yarna-desert)
- From a staged opened Egg, normal controls solve the repeating maze and reach the
  Nightmare arena. Java and PyBoy completed all four patterns. Java also followed
  the arrows read in the library after reopening a save.
  [Maze and pit checkpoints](evidence/final-nightmare.md#open-egg-to-the-nightmare-arena)
- The [Final Nightmare encounter](evidence/final-nightmare.md) runs in the Egg arena.
  The connected D8 controller route opens the Egg, solves the maze, defeats
  all six shadows, climbs the stairs and reaches THE END.
  [Connected ending checkpoints](evidence/final-nightmare.md#dethl-defeat-through-the-end)
  The isolated Java encounter check clears all six shadows and reaches the stairs.
  PyBoy checkpoints cover the pit warp, transformations, stairs and credits handoff.
  The [playable Egg ending](evidence/egg-ending.md) runs from the stairs through the
  Owl, Wind Fish, instrument performance, sea awakening and staff roll to THE END and the conditional deathless epilogue.
- The Mabe shop supports buying all six normal items. Chef bear and Papahl advance their
  trades from prepared inventories. Kiki accepts bananas and leaves a stick on the
  [persistent Kanalet Castle bridge](evidence/trading-sequence.md#bananas-to-stick-at-kanalet-castle).
  Tarin borrows the stick in $87 and leaves a [collectable honeycomb](evidence/trading-sequence.md#tarins-stick-to-honeycomb-exchange).
  [Grandma Ulrira trades the Broom for the Fishing Hook](evidence/trading-sequence.md#grandma-ulriras-broom-for-the-fishing-hook).
  The bridge fisherman accepts that Hook for the necklace, and the mermaid awards the statue’s scale.
  [Bridge and mermaid checkpoints](evidence/trading-sequence.md#fishing-hook-to-mermaid-scale)
  The statue exposes the route to the magnifying lens. With the lens, Link can
  [trade for the boomerang and recover the offered item](evidence/trading-sequence.md#goriyas-boomerang-exchange). [Shop checks](../java/src/test/java/linksawakening/app/ShopPurchaseRomTest.java)
  and [trading checks](../java/src/test/java/linksawakening/app/TradeSequenceRomTest.java)
  cover these interactions.
- [Crazy Tracy and Mad Batter](evidence/koholint-side-quests.md#crazy-tracy-and-mad-batter) support medicine purchases, lethal-hit revival, and all three powder-triggered ammunition upgrades with saved capacities and room flags.
- [Fishing Pond](evidence/koholint-side-quests.md#fishing-pond) is playable through the live ROM actor adapter. Controller tests cover paid entry, casting and reeling, both reward sizes, the saved one-time Piece of Heart and return to Mabe Village.
- [Raft Shop and Rapids Ride](evidence/koholint-side-quests.md#raft-shop) are playable through the live raft handler, ROM current tables and existing floating pickups. Controller tests cover payment, boarding, room scrolls through `$4E`, a Feather pickup and dock dismount. The side-quest evidence records the tested route and presentation limits.
- The fresh-file Java replay continues from the Sea Lily’s Bell through Marin’s
  recruitment and the walrus to Yarna Desert.
  [Escort checkpoints](evidence/marin-walrus.md#fresh-java-escort-and-desert-entry)
- Fresh-file continuation is verified from Face Shrine’s BE Small Key through
  the B6 Nightmare Key and Coral Triangle, Mamu’s paid Frog’s Song lesson,
  Bird Key cave and pickup, Eagle’s Tower entry, Mirror Shield pickup,
  four-pillar collapse, Grim Creeper, Nightmare Key, Evil Eagle, and the
  Organ of Evening Calm exit to overworld `$0E` (14,452 checkpoints over
  1,024,544 frames).
  [B6 and Coral Triangle](evidence/face-shrine-entrance-route.md#fresh-file-c6-key-block-and-b6-nightmare-key)
  [Coral Triangle and Mamu lesson](evidence/face-shrine-entrance-route.md#fresh-file-coral-triangle-exit-and-paid-frogs-song-lesson)
  [Bird Key](evidence/face-shrine-entrance-route.md#fresh-file-rooster-revival-and-bird-key)
  [Tower entry](evidence/face-shrine-entrance-route.md#fresh-file-bird-key-through-eagles-tower-entry)
  [Mirror Shield](evidence/face-shrine-entrance-route.md#fresh-file-eagles-tower-entry-through-the-mirror-shield)
  [Collapse through Organ exit](evidence/face-shrine-entrance-route.md#fresh-file-eagles-tower-collapse-through-the-organ-exit)
- The fresh-file chain continues from the Organ exit through Turtle Rock
  entry (1,038,992), Gibdo key and Bow (1,093,839), Blaino defeat (1,153,637),
  Magic Rod, Hot Head and Thunder Drum exit (1,194,688), Wind Fish’s Egg, all
  six Final Nightmare shadows and `THE END`: 21,507 checkpoints over
  1,240,384 frames, verified with stock `OpeningRouteCapture`.
  [Turtle Rock entry](evidence/turtle-rock-encounters.md#fresh-file-organ-exit-through-turtle-rock-entry)
  [Gibdo key and Bow](evidence/turtle-rock-encounters.md#fresh-file-gibdo-key-and-bow)
  [Blaino defeat](evidence/turtle-rock-encounters.md#fresh-file-bow-through-blaino-defeat)
  [Thunder Drum exit](evidence/turtle-rock-encounters.md#fresh-file-blaino-defeat-through-thunder-drum-exit)
  [Final Nightmare and THE END](evidence/final-nightmare.md#fresh-file-thunder-drum-exit-through-the-end)
- The funded branch continues from Bird Key through Eagle’s Tower entry,
  Mirror Shield, four-pillar collapse, Nightmare Key, Organ exit, Turtle
  Rock entry, Magic Rod, Hot Head, Thunder Drum exit, Tarin’s restoration,
  Marin’s Ballad, Face Shrine’s Coral Triangle, Wind Fish’s Egg, Final
  Nightmare, and `THE END`.
  [Funded tower continuation](evidence/catfish-maw-route.md#funded-bird-key-pickup-through-eagles-tower-entry)
  [Mirror Shield and collapse](evidence/catfish-maw-route.md#funded-eagles-tower-entry-through-the-mirror-shield)
  [Nightmare Key](evidence/catfish-maw-route.md#funded-tower-collapse-through-the-nightmare-key)
  [Organ exit](evidence/catfish-maw-route.md#funded-nightmare-key-through-the-organ-exit)
  [Turtle Rock entry](evidence/catfish-maw-route.md#funded-organ-exit-through-turtle-rock-entry)
  [Turtle Rock and Thunder Drum exit](evidence/catfish-maw-route.md#funded-turtle-rock-to-the-thunder-drum-exit)
  [Coral Triangle and Egg entry](evidence/catfish-maw-route.md#coral-triangle-and-the-wind-fishs-egg)
  [Final Nightmare and THE END](evidence/catfish-maw-route.md#final-nightmare-and-the-end)
- The Color Dungeon is verified from the cemetery tombstone puzzle through
  the guardian quiz, key and chest puzzles, three boss encounters and the
  Fairy Queen exit. Java verifies both tunics, switching and Red Mail save
  persistence. PyBoy confirms the reward writes and cemetery warp.
  [Color Dungeon entrance and interior evidence](evidence/color-dungeon-entrance.md)
- [Scroll landing and grass movement](evidence/overworld-scroll-entry.md) have
  controlled source evidence for preserved entry coordinates/fractions and
  world-frame slowdown timing. The [grass overlay](evidence/link-grass-overlay.md)
  matches one aligned right-entry frame at RGB555 precision. Link body tile and
  attribute uploads now follow [gameplay VBlank transfer priority](evidence/link-body-vblank.md).
- Audio Milestone 4.1 covers bipolar DACs, NR51 stereo routing, NR50 gain,
  and independent CGB high-pass filters. The 4,000-frame intro/title probe
  aligns the first Java update with PyBoy tick 89 and matches all 17 noise
  requests. Java mean DC drops from 11,295.496 to 0.053 PCM16 units per side.
  Java emits 3,200,000 sample frames at the engine's 60 Hz and PyBoy emits
  3,212,423. Register traffic and waveform differences remain.
  [Aligned intro measurements](intro-audio-validation.md#milestone-41--dac-filter-and-frame-origin)
  [Audio guide](audio-engine-guide.md)
- Audio Milestone 4.2 covers shared jingle, wave, and noise ownership,
  ROM-priority dispatch, and the measured zero-pace CGB envelope live
  writes. Across three controlled music-plus-SFX scenarios, Java matched
  97 selected writes from PyBoy 2.8.1, including the first resumed note on
  each channel. Wave RAM is restored on the next eligible music event.
  Broader register and PCM parity remain open.
  [Channel handoff and envelope evidence](intro-audio-validation.md#milestone-42-shared-channel-handoff-and-cgb-envelope-writes)
- Milestone 5.2 measured four ROM graphics requests each for the house exit,
  forest cave entry and Tail Cave entry. PyBoy 2.8.1 showed 15, 17 and 16
  display ticks with the counter held, respectively. The candidate Java
  clock matched those aligned deltas and audio continued through the holds.
  The change was withdrawn after 43 extended replay failures and three
  default regressions. The Rolling Bones fresh-game route still fails in
  room `$52` and remains in `knownGapTest`.
  [Load-frame measurements and regression results](evidence/frame-counter-load.md)

## Pending

- Source RNG consumption cadence and hardware LY inputs, live combat/position
  timing, follower behavior, complete reward/presentation comparisons, audio
  parity gaps, and integration of the measured `hFrameCounter` load-frame
  pause with the controller replays.
- Dynamic ROM OAM allocation; see [rendering](RENDERING.md).

## How verification works

Use [BUILDING.md](BUILDING.md) for tests and emulator capture/comparison tools.
ROM tests use `@RequiresRom` and `TestRom`; ROM-free tests run independently. The
Gradle verification tasks include `test`, `romFreeTest`, `routeReplayTest` and
`fullTest`.
Opening routes replay normal buttons from a fresh game in Java and PyBoy.
Record route hashes, checkpoints, state and RGB555 comparison regions. Explicit
input overrides, setup injection, clock alignment and timing differences must
be disclosed. Region parity and engine-internal compositor parity do not imply
whole-scene or emulator parity. Failed captures retain observations and do not
produce a completion manifest.

The [dated log](archive/history/reconstruction-log.md) remains historical evidence,
including the earlier successful rescue and its then-current limitations.
Current evidence pages are indexed in [README.md](README.md). Local
captures may no longer exist. This status page does not rewrite those records.
