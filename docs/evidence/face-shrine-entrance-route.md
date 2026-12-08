# Face Shrine entrance and Powerful Bracelet route

## Connected route through the statue basement

Both current replays lower the C8 crystal with player input, earn the
Powerful Bracelet in CE, and use it to open the east route. They clear
the flying tiles, bomb the CC wall and enter Smasher's room in C5.

On English DX v1.0, each replay defeats Smasher with four ball throws,
then uses the earned Bracelet to lift the statue covering the stairs in BD.
Roc's Feather carries Link through DB and DA to C3, bypassing the earlier
BB dead end. The replay inputs after entrance staging perform these actions
without RAM edits.

| Checkpoint | Java route frame | ROM route frame |
|---|---:|---:|
| C5 fourth ball hit | 23711 | 23324 |
| BD arrival check | 24460 | 23789 |
| BD statue lifted | 24579 | 23927 |
| DB arrival check | 24682 | 24028 |
| DA arrival check | 24935 | 24281 |
| C3 arrival check at (24,32) | 25323 | 24616 |

An earlier Java trial reached C5 but missed its first ball throw. The updated
Java recording follows the ball with normal movement and presses the Bracelet
at contact. Read-only actor positions guided the choice of inputs. The
connected test replays fixed buttons and observes Smasher's HP at 8, 6, 4,
2 and 0. The lift, ladder crossing and C3 arrival use the same session.
Both engines arrive with 64 health units. The ROM recording ends at C3.

- Java route through BA SHA-256 `d88f8b396263e2b28fcef8dd8bbd47839c1b317e305b5f0d70ab98f854114c20`
- Current ROM route SHA-256 `ac97a52125114d4267fbe8a882e751f555719adad9b5d5bdd194e9463128d011`

## Java flying-tile key and westward branch

The Java replay continues in the same session. Link equips the shield on B
through the inventory and holds it through the C3 wave. He takes damage
during the wave and finishes it with 46 health. He re-equips Roc's Feather,
jumps toward the dropped key, then falls through a floor gap and returns
from DA by ladder with the key retained. Two jumps across C3's north lane
bring him to the northeast key block. The key opens the block and Link
takes the north exit into BB.

| Java frame | Checkpoint |
|---:|---|
| 26805 | C3 wave cleared, shield equipped and key drop present |
| 27059 | C3 key collected, Feather back on B |
| 27495 | C3 key block replaced with floor and key count back to zero |
| 27595 | Entered BB from C3 |
| 27830 | Lifted the BB statue with the earned Powerful Bracelet |
| 28032 | Entered BA after throwing the statue at BB's west shutter |

## BA horse-piece shutters

The Java replay continues from the BB statue entrance with the earned
Powerful Bracelet on A. Link clears the pot on BA's east side, then lifts
and throws each horse piece. One upright piece leaves the shutters closed.
The first pair fails and tips back down. Link lifts and throws both pieces
again, lands both upright, and stops in BA with both doorways open.

| Java frame | Checkpoint |
|---:|---|
| 28492 | First horse piece lifted |
| 28499 | First horse piece airborne |
| 28579 | First horse piece upright, west shutter closed |
| 28631 | Second horse piece lifted |
| 28638 | Second horse piece airborne |
| 28723 | Failed pair tipped down, west shutter closed |
| 28854 | First piece upright after retry, west shutter closed |
| 28894 | Second piece lifted for retry |
| 28986 | Both pieces upright, both shutters fully open |

The English DX v1.0 ROM confirms both outcomes with controller input from
a staged BA entry at (141,64) with the Powerful Bracelet on A. After the
first piece settled upright in state 3, the second throw produced a failed
pair. Delaying that throw by one frame produced two state-4 upright pieces
and changed the four shutter tiles from `39 3A 3B 3C` to `09 0A 0B 0C`.
The original ROM comparison covers the BA puzzle locally. The connected
Java route covers progression to BA and both shutter outcomes. Throw
trajectories and RNG timing were compared at state checkpoints only, and
landing positions differed between the two recordings.

The implementation follows `EntityInitHorsePiece` in `code/entities/bank3.asm`
for the initial prone variants, the horse-specific throw setup in
`code/bank14.asm`, and `code/entities/07_horse_piece.asm` for tumbling,
bounces, the failed-pair delay, and trigger $0C. The sprite recipe reads
the five tile and attribute pairs from the user's ROM.

Reproduce the local original-ROM check from the repository root with
`python tools/face-shrine/horse-pieces.py --rom /path/to/azle.gbc` in a Python
environment with PyBoy. Run the connected replay with `FaceShrineRouteTest`
as shown below. The next section records the continuation from those shutters.

## Connected route from BA to the C6 key block

The Java recording continues from the solved BA puzzle with controller
input. Link pulls a pot out of the west corridor, takes the B9 stairs,
crosses DC and DD, and clears BF using bombs and a thrown pot. He takes the
north exit into B7, moves the block under the floating bombs, and jumps to
collect the ten-bomb refill. He returns through BF, feeds three bombs to
each Dodongo Snake in C7 and takes the west shutter into C6. The recording
includes missed bombs and the use of the medicine staged at the start.

| Java frame | Checkpoint |
|---:|---|
| 30485 | B9 from BA |
| 30819 | DC at (24,19) |
| 31285 | DD |
| 31916 | BF from the basement |
| 35199 | B7 floating bombs collected |
| 36122 | Both Dodongo Snakes active in C7 |
| 38212 | Both Dodongo Snakes defeated |
| 38438 | C6 entered from C7 |
| 38720 | Hookshot reaches the C6 west platform at (56,47) |
| 39063 | C6 key block remains closed at (36,34), with zero Small Keys |

The C6 approach exposed a Hookshot collision error. Before the fix,
the chain retracted on the near ledge and left Link at (137,48).
PyBoy traced the shot across object $24 with physics $D1, then across
object $23 with physics $D0, and onto the $A6 anchor. The ROM's
`SpawnPlayerProjectile` at $00:147E writes the shot direction to the
thrown-direction table and initializes the ledge timer to one. Java now
initializes the same fields. Both engines land at (56,47) and reach the
closed key block at (36,34) on the same C6 inputs.

The connected recording spent the BE chest key on the CC gate and the C3
drop on the C3 key block. It stops at the next locked block in C6. The ROM
event table lists B4's kill-all Small Key drop ($81), and the entity table
places two Wizrobes there. That recording ends there. The B4 branch below collects the drop and reaches the same block with a key.

## B4 Wizrobe key branch

`b4-java.tsv` forks from the existing entrance inputs immediately after
`crystal-restored` at input frame 8271. Link keeps the 50 rupees and earned
Powerful Bracelet. He uses a delayed bomb at C8 to change the crystal state,
takes the west branch through C1 and C0, and uses the upper route from B3
through B9, BA and BB to reach B4. Controller inputs kill both Wizrobes,
collect the key and return to BB with one Small Key.

| Java input frame | Checkpoint |
|---:|---|
| 13191 | On the upper corridor in BB |
| 13453 | Two Wizrobes in B4 |
| 14171 | Both Wizrobes cleared and the key is at (40,60) |
| 14242 | B4 key collected |
| 14438 | Back in BB with one Small Key and 50 rupees |

The English DX v1.0 ROM verifier starts separately at B4 (24,111) with
Bombs equipped. It kills the same two Wizrobes, observes the $30 drop at
(40,60) and collects it. Java spent three bombs including a miss. The
staged ROM inputs spent two bombs.

The staged ROM verifier also starts in C6 at (28,34) with one Small Key.
Controller inputs spend it on block $11, changing the tile from $DE to $0D,
then continue north through BE to B6 and throw a pot at the Nightmare Key
chest. The verifier checks the block tile, both Small Key counters, the B6
chest and both Nightmare Key flags.

The Java B4 branch TSV SHA-256 is
`bb6585a0bd01bcadd0367a4b25c565dc64e58a51e154b53fd7197466657ad4da`.

## Controller return from BB through C0 to C1

The Java B4 route continues from BB at (24,23) with one Small Key, Bombs
and Roc's Feather equipped, and zero bombs. Controller inputs take the
upper corridor through BA and B9 back to B3, collect the bomb refill and
strike the B3 crystal so Link can cross B2. Link goes through B8 to C0
and throws a bomb south over the raised row to the crystal at (24,112).
This return uses the earned inventory and position throughout.

| Java input frame | Checkpoint |
|---:|---|
| 17868 | Sword hit in B3 sets the switch state to 2 |
| 19523 | Link enters C0 with the B4 key and switch state 2 |
| 20820 | One released bomb is active near the C0 crystal |
| 20932 | The crystal remains at state 2 before the blast |
| 20948 | The blast has changed the switch state to 0 |
| 21039 | Link is in C1 at (10,80) with one Small Key and switch state 0 |

On baseline `8a0d0ace`, state was 0 at frame 20932 and 2 at frame 20948.
The Java trace recorded a generic throw hit as the bomb passed (20,103),
then a blast hit from (20,116). English DX group $22 resolves throw
damage type $0B to 2 and bomb damage type $07 to 1. Both can set the
$18 flash and $0A ignore-hits countdown through bank $03:$73B6. The generic
projectile collision checks the target's ignore-hits timer. Bomb damage
checks targets once at fuse $12 and uses the separate explosion collision
routine at $03:$77D9, which checks hitbox flags directly.

The release routine at $14:$53A3 keeps bombs active, resets the fuse to $A0
and sets the thrown velocities. Java now does the same, so the bomb moves
under its own handler and skips the generic thrown-object contact and room
triggers. Bomb pickup uses the small hitbox at the bomb's visual position
($03:$4E35 and $03:$6C72), which lets the airborne bomb move away when the
throw button is held. The crystal still consumes each valid hit's flash
and starts the room animation when idle.

For the staged English DX v1.0 comparison, start in C0 with Link at
(23,63), the Powerful Bracelet on A, Bombs on B, and switch state 2 at
`$D6FB`. The following inputs place, lift and throw a single bomb and
let it expire while Link stays in C0. The bomb reached (22,116).
A hook at $03:$71C0 recorded one damage call to the crystal at input
frame 240, type $07, with zero prior ignore-hits frames. The timer was $09
after the crystal handler ran that frame and reached zero at frame 249.
The switch changed to 0 at frame 242 and stayed there through the 100 idle frames. In a second trial with the final right input extended
to 85 frames, Link entered C1 with switch state 0.

```text
down 1
b 1
none 22
b 1
none 24
down 1
b 1
none 45
down 1
b 3
right 112
down 16
right 14
none 100
```

## Connected B4 key spend in C6

The earlier Java return went north from C1 and entered B9 from the south
at (124,121). The wall stopped Link at (124,114), and a staged English DX
v1.0 replay reproduced that stop with the same Feather inputs. The
verified entrance-to-stairs recording comes west through BA's horse-piece
shutter and arrives in B9 at (122,67). That doorway leads to the floor
above the stairs. A Java trial through B8 instead entered the raised west
lane at (29,50), where the wall blocked movement toward the stairs.

The connected B4 replay now exits C1 to the south, returns to C8, and
follows the east wing to BE and CC. The BE chest takes the Small Key count
from one to two, and the CC gate takes it back to one. The replay beats
Smasher with four ball throws and takes the BD stairs to C3. The C3 drop
and key block repeat the same two-to-one accounting. From BB, Link opens
BA's shutters, takes the west doorway at mid-room height, and reaches the
B9 stairs.

| Java input frame | Checkpoint |
|---:|---|
| 21241 | Returned to C8 from C1 with one Small Key |
| 29652 | BE chest opened, two Small Keys |
| 33096 | Entered CC through its gate with one Small Key |
| 34165 | Fourth ball hit defeated Smasher |
| 37943 | C3 key block opened, one Small Key |
| 41386 | BA horse-piece shutters open |
| 41555 | Entered B9 from BA at (121,67) |
| 41890 | Entered DC at (24,19) with one Small Key |
| 42356 | Reached DD |
| 42987 | Climbed out into BF |
| 46167 | Collected the ten-bomb refill in B7 |
| 49484 | Both C7 Dodongo Snakes defeated |
| 49727 | Entered C6 through C7's west shutter |
| 50009 | Hookshot reached the west platform at (56,47) on the revised input |
| 50462 | At the closed C6 block at (36,32), with one Small Key |
| 50494 | Tile $11 changed from $DE to $0D and the key count returned to zero |

The Java replay uses fixed controller inputs after the D4 entrance setup
through the C6 unlock. The ROM evidence for B4 pickup and C6 key
spend remains the separate staged checks above. The connected continuation
through BA, the basement, and the unlock was replayed in Java.

- Current Java return TSV SHA-256 `481117ff0f9acaff8f8d93c0ceaea0da42e3c3426c1d0fc825037dc02cd57f59`
- Java basement continuation through the unlock (previous input) SHA-256 `6dcc9c8f954f931826d7404494617e05539658583b3547f8e0aca3112f1689a2`

## Connected Nightmare Key in B6

After spending the B4 key, Link is still at (36,32) in C6. Walking left
12 frames lines him up with the north exit. He passes through BE and enters
B6 at (24,121) by frame 50,859 with the chest closed. Using the inventory
menu, he equips the Powerful Bracelet on A, clears two pots from the west
approach, and throws a third north at the chest. At frame 51,639 the chest
at cell $23 is open ($A1) and the Nightmare Key flag is 1. The same Java
session runs from the staged Face Shrine entrance through the award. The
original-ROM chest and door checks below use separate starts.

The extended basement controller input at commit `8ca837fa` had SHA-256
`2e7c0a70279eeef464e6ab783567fafdfe38e2c2a0545c8d818c15e5a4d8a35a`.

## Original return attempt from the earned key

The Java replay closes the B6 award dialog, swims west and returns south
through BE and C6. It enters CD with an empty bomb bag, uses the Powerful
Bracelet on the pot at cell $17, and collects the bomb at (120,32).
A round trip through C6 confirms that the pickup stays gone on CD re-entry.

| Java frame | Checkpoint |
| ---: | --- |
| 53248 | Back in BE with the earned Nightmare Key |
| 53423 | Back in C6 |
| 55175 | Entered CD by the southern water lane |
| 56663 | Collected one bomb under the CD pot |
| 57450 | Re-entered CD with one bomb and the pickup still absent |
| 58239 | Entered D1 from CD with four Wizrobes and one bomb |
| 59249 | Stopped at D1's west shutter at (20,80), with two Wizrobes and zero bombs |

The single blast defeats the middle two Wizrobes. The west shutter still
has tiles $39/$3A, and held Left leaves Link in D1. This was the ammo blocker for the original recording.

The fixed return input is `nightmare-return-java.tsv` with SHA-256
`d707e9109af5e074c624ad3f0fd112a6704ad53c12f7380269b81293a7a4a9d3`.
The room sequence follows `MapLayout5` in `data/maps/layouts.asm`.
The CD room stream places the pot at $17 and `IndoorsACDEntities`
places the bomb beneath it. The D1 room stream defines the west shutter
at $40 and `IndoorsAD1Entities` places the four Wizrobes.

## Connected D1 clear, BD refill and CA-to-CB crossing

The revised C7 inputs replace four A presses with one idle frame each.
The resulting fight places seven bombs instead of ten and clears both
Dodongos on the same checkpoint frame. B7 originally supplied ten bombs
from empty. A separate controller probe backtracked from C7 through BF to
B7 after the Dodongos and found the floating pickup still absent. BF
still had its bomb at (24,32), which the probe did not collect. The CC
bomb at (40,80) remained under its pot during the return attempts. Link
did collect the heart beneath the opposite pot.

| Java frame | Checkpoint | Bombs |
| ---: | --- | ---: |
| 46167 | B7 floating pickup | 10 |
| 49484 | Both C7 Dodongos defeated | 3 |
| 51639 | B6 chest awards the Nightmare Key | 3 |
| 55175 | CD arrival after one bomb was placed during the C6 inventory and water-lane sequence | 2 |
| 56663 | Lifted the CD pot and collected its bomb | 3 |
| 56970 | Returned to D1 with four Wizrobes | 3 |
| 58126 | All four Wizrobes defeated after one miss and two blasts that each caught a pair | 0 |
| 58507 | Crossed the west shutter into D0 | 0 |
| 59284 | Collected the CC heart after lifting the east pot | 0 |
| 61133 | Jumped with Roc's Feather to collect the BD floating refill | 10 |
| 62230 | Reached CA from C3 with the Nightmare Key and 10 health units | 10 |
| 62730 | All four hiding Zols gone after sword attacks, with 6 health units | 10 |
| 63657 | Crossed CA’s east shutter into CB with 2 health units and the Wizrobe active | 10 |

The dungeon layout and room streams give C6 exits to BE, CD and C7.
There is no west doorway from C6 to C5. The replay takes D1 west to D0,
returns north through the previously opened CC gate and bombed wall, then
uses the Smasher warp round trip to cross C5 and reach BD. The BD basement
stairs lead through DB and DA back to C3. Link takes C3's south exit to CA.

The shorter return from CC through C5 preserves four more quarter-hearts
than the previous pot detour. In CA, the sword route kills all four hiding
Zols. The east door’s object at $59 still reads $3B at frame 62730, so the
replay confirms the shutter by crossing it into CB after the door delay.
CB was the blocker in that recording. From the saved endpoint, equip bombs
on A by opening the menu (Start 8, idle 90), moving right three slots
(one frame each, separated by one idle frame), pressing A for one frame
and closing it (idle 8, Start 8, idle 60). Right+B 63, Right 30, Up+B 38,
Right 39 and A 1 place a bomb at (91,60). Up+B 24 and Right 22 leave
Link at zero health by frame 63995 with the Wizrobe and bomb still active.
Stopping 13 frames earlier on the approach, planting at (78,60), and
retreating left also ended at zero health. A west-side approach and a bomb
placed farther west at (44,57) likewise failed to clear the Wizrobe.
An alternate CA exit attempt also lost four health units to the tractor.

PyBoy on English DX v1.0 confirmed the corresponding outcomes using local
staged snapshots. In CA, a sword clear left the tractor active and changed
the east shutter objects to $0B/$0C. Right 40, Down+Right 55, Right 70,
idle 65, Down+Right 10, Right 100 and idle 65 crossed to CB.
A separately staged CB run with Feather on A, bombs on B and the Nightmare
Key used two bombs, killed the Wizrobe and opened the north doorway to
$43/$44. The inputs were Right 32, B+Up 8, A+Up 48, Right 24, B+Right 48,
A+Right 32, B+Left 32, A+Right 24, B+Right 128 and B+Up 48. From its clear checkpoint at (19,104), A+Up 36, Right 18,
A+Up 26, Right 82, Up 33, Left 38, Up 115 and idle 65 reached C4.
Up 100 and idle 65 reached BC with Facade ($5A) active. The staged ROM
runs establish room outcomes, with no end-to-end ROM replay from the D6
entrance through these rooms. The saved Java route ends at CB arrival.

Local CA and CB clear snapshots have SHA-256
`67896cd1c7dc23b06dbef04221765754b70a5d65e07a5f05bb2ed5a240a6e76e` and
`36627b792d214b33bf8e129e800b6f4325081430a026b213f9f7e45c71237344`.

The relevant ROM sources are `MapLayout5`, the room streams `IndoorsACA`
and `IndoorsACB`, and the B7, BF, BD, CC and CD entity streams. BD's
floating source at (72,64) grants ten bombs by the same variant rule as
B7. D1's floating item has variant five and grants arrows.

`FaceShrineRouteTest` replays these inputs from the existing staged
entrance in one Java session. The focused class passed all three tests. Input hashes use SHA-256.

- `entrance-java.tsv` `33d371914b167262b79bd32e42f5b679181b791d37dce0e611c04b9c12d03f3a`
- `b4-java.tsv` `bb6585a0bd01bcadd0367a4b25c565dc64e58a51e154b53fd7197466657ad4da`
- `b4-return-java.tsv` `481117ff0f9acaff8f8d93c0ceaea0da42e3c3426c1d0fc825037dc02cd57f59`
- `b4-basement-java.tsv` `96187981e11142fe4a550012873470aac2b8901872c7f954240cf3e39d36c40d`
- `nightmare-ammo-java.tsv` `1b4048c160b2a7bba33bab40dc128a7c1d09f461a50fbec49362fdda0534abe1`

The PyBoy verifier was rerun on English DX v1.0. It confirmed the staged
B4 drop, the C6 key spend and controller route to the B6 award, and the
separately staged C4-to-BC entry. There is no matching original-ROM
recording for the revised C7 bomb budget or the CD–D1–BD–CA continuation.

## Connected CB clear and Facade arena entry

`tools/face-shrine/facade-arena-java.tsv` continues directly from the
existing CB arrival with the earned Nightmare Key, ten bombs and two health
units (a quarter-heart). The staged original-ROM controls guided the pit
crossings. Java keeps Roc's Feather on B and equips bombs on A. After the
menu closes, idle 90 more frames, then Right+B 63, Right 30, Up+B 38,
Right 2 and A 1 place a bomb at (70,60). Down+B 46 and Left 35 retreat
over the pit. After idle 115 the blast has cleared the Wizrobe. The laser
is still active.

From (27,106) the replay uses the west approach to the middle lane, then
circles the east block and jumps from (134,68) around its upper corner.
The TSV records each chord and frame count. Link aligns at x=80, crosses
north into C4 and walks up between the sparks to open the Nightmare door.

| Java frame | Checkpoint |
| ---: | --- |
| 64062 | Bomb at (70,60), with nine bombs left |
| 64258 | Wizrobe cleared, Link at (27,106) |
| 64858 | C4 arrival at (80,112), door objects $A4/$A5 |
| 65038 | C4 Nightmare door open, objects $43/$44 |
| 65167 | BC arena at (80,115), Facade ($5A) active at 18 HP, two health units and nine bombs |

An earlier-health probe branched at `return-be`. Down 85, Right 10,
A 3, Left+A 24, idle 1, A 1, Right 40, A 3, Left+A 24, idle 1,
A 1 and Right 44 lifted the two pots and collected BE's heart. Health
rose from 40 to 46 after two units of contact damage and eight units of
healing. Left 70 rejoined the south lane. Reusing the later inputs changed
the positions and bomb budget by CC, where the heart approach no longer
lined up. The completed recording uses the original branch with no BE
detour or Continue.

`FaceShrineRouteTest` verifies this single Java session from the staged
D4 entrance through arena entry, then through the fight and award below.
The ROM comparison above uses separately staged room runs.
The continuation's SHA-256 is
`be0e48ca97300b8715e69564b1601106bc640525895b77e1dc18891b7dbb4fdb`.

## Connected Facade clear and Coral Triangle award

The controller input continues from frame 65167 with Bombs on A and
Roc's Feather on B. Link places the first three bombs at (80,70) during
the reveal, advances the opening dialog, then spaces the final two blasts
around Facade's hiding phase. After the fourth placement he steps sideways
after each tile aims. An earlier trial moved north from (107,73) after the
fourth hit and died with Facade at 2 HP. Moving left at that point avoided
the tile from (120,112). The successful fight uses five bombs and retains
the original quarter-heart through the heart drop. The BE heart detour and
gameplay Continue were unnecessary.

| Java frame | Checkpoint |
| ---: | --- |
| 65370 | First blast, 14 HP |
| 65531 | Second blast, 10 HP |
| 65694 | Third blast, 6 HP |
| 66198 | Fourth blast, 2 HP |
| 66487 | Fifth blast, 0 HP and Facade dying |
| 67433 | Heart Container at (80,72) |
| 67688 | Heart collected, nine maximum hearts and BC status $AC, including the visited and heart flags |
| 67836 | North exit crosses into B5 |
| 68166 | Coral Triangle awarded, B5 visited and instrument flags ($90) and dialog $105 |

The replay stops when the instrument is awarded, with four bombs left.
The staged original-ROM fight used health replenishment and different
bomb timing. It establishes the five-hit damage sequence, heart drop and
B5 award, as documented in [Face Shrine encounters](face-shrine-encounters.md).
The reveal and hazard timing used to plan the Java inputs follows the
state handlers in `code/entities/04_facade.asm`. The connected route
was verified in Java from the existing D4 setup. No production mechanics
changed.

- `facade-fight-java.tsv` SHA-256 `6fc2b6e0302f0e645c43cd10bef6dfc9c91c6831f97ab975762a2b627933f170`

## Staged B6 reward, C4 door and BC entry

The B6 event byte is $0D. `EntityCheckThrowAtTriggers` at $03:5438 opens the
chest at $23 when a thrown object collides with closed chest object $A0.
Java uses the existing chest item spawn and award path for this collision.
From a staged B6 entry at (56,74) with the Powerful Bracelet, inputs lift a
pot, turn north, and throw it at the chest. Both engines change $A0 to $A1
and award the Nightmare Key. The original-ROM run confirms both the
current dungeon flag at $DBCF and the persistent one at $DB32.

The Java test dismisses the B6 reward dialog and stages a warp to C4 in
the same session with the earned key. The PyBoy door check starts separately
in C4 and stages the key flags. From (80,112), both use 90 frames of north
input and 90 idle frames. Both change the north door tiles from `A4 A5`
to `43 44` in C4. A further 64 frames of Up and 65 idle frames cross
into BC and load Facade. The BC entity stream places Facade as $5A.
The separate assisted fight, heart and instrument checks are recorded in
[Face Shrine encounters](face-shrine-encounters.md).

Run the staged ROM checks with
`python tools/face-shrine/nightmare-key.py --rom /path/to/azle.gbc` in a
Python environment with PyBoy. `FaceShrineRouteTest` covers the connected
Java inputs in `entrance-java.tsv` and the separate staged B6 and C4 sequence.
The extended Java TSV SHA-256 is
`33d371914b167262b79bd32e42f5b679181b791d37dce0e611c04b9c12d03f3a`.

## Earlier BB approach


The route starts at map $05, room $D4, with Link at ROM coordinates (80,124).
The $8C overworld room warp in `data/rooms/overworld_b.asm` supplies this destination.
Link opens the 50-rupee chest in $CF, returns through $D3, and takes the west
corridor of $CF through $C9 and $C8. He bombs the east wall of $C1 and enters $C2.

In $C2, Link equips the sword and clears the four hiding Zols. The room event
reveals stairs at $18, leading to $D9. Link uses Roc's Feather and the ladders
to cross $D9 and $D8 to $D2. After clearing two Wizrobes and a Mini-Moldorm
with bombs, he takes the north shutter into $CE. The chest at $11 grants
bracelet level two. Link equips it, lifts and throws both statues in the
middle passage, and exits north into $C8.

## Setup and assistance

Both runs stage a fresh session with the five previous instrument flags, the
Face Key, Flippers, Hookshot, level-one sword, shield and bracelet, Bombs on A,
Roc's Feather on B, Boots, Ocarina, Magic Powder, eight full hearts, one dose of
medicine, ten bombs and the optional Blue Tunic. Java loads the production warp
destination. The original-ROM verifier redirects Marin's house exit before
walking through it.

Both recordings retain the integrated start through $C2. At the `lower-blocks`
checkpoint, after Link arrives in $D2 by controller input, the verifier asserts
crystal state zero and sets it to two. This supplies the state normally set
by striking the $C8 crystal before going into the basement. The raised blocks
around the $D2 staircase otherwise enclose Link. Java synchronizes the collision
view through its test fixture. PyBoy writes only `wSwitchBlocksState` at $D6FB.
The fights, chest, pickup, inventory swaps, lifts and all room crossings after
entrance use controller input. The return through $C8 uses a sword strike to
restore crystal state zero in both runs.

| Checkpoint | Java frame | Original ROM frame | Observation |
| --- | ---: | ---: | --- |
| $D3 arrival | 311 | 311 | Three Wizrobes |
| $D3 cleared | 530 | 530 | Bomb opens the north shutter |
| $CF chest | 1166 | 1063 | Chest opened and the wallet counted up to 50 |
| $C8 | 2031 | 1863 | Arrived via $CF's west corridor |
| $C2 | 2972 | 2786 | Entered through the bombed wall |
| $D9 | 3913 | 3757 | Took the stairs revealed by clearing $C2 |
| $D8 | 4571 | 4391 | Crossed the east basement room |
| $D2 | 5114 | 4934 | Arrived from the basement and applied the crystal-state assist |
| $D2 north shutter | 6195 | 6007 | Cleared the room |
| $CE arrival | 6360 | 6157 | Chest still closed and bracelet at level one |
| $CE chest | 6735 | 6512 | Chest opened and bracelet advanced to level two |
| $CE statue | 7421 | 7316 | Verified a statue in lifted status |
| $CE passage cleared | 7593 | 7453 | Both statue obstacles removed |
| $C8 return | 7793 | 7653 | Crossed the passage and exited north |
| $C8 crystal restored | 8501 | 8361 | Sword strike reset the block state |
| $C1 | 8709 | 8569 | Returned to the west hall |
| $B9 | 9839 | 9071 | Reached the north hall |
| $BA | 10309 | 9541 | Entered the lower corridor |
| $BB | 10512 | 9744 | Crossed the east edge of $BA below the shutter |
| $BB south boundary | 11097 | 10329 | Link stopped at (100,120) |

Both routes tested the lower corridor in $BB. After 160 frames of south
input, Link stayed at (100,120). The route to $C3 remains unresolved from
that approach. These replays ended before Smasher, Facade or the instrument.

The Java entrance originally crashed when Wizrobe states zero and one used
the hidden sprite byte $FF. The integrated route already includes the fix that
keeps the normalized value -1 stable.

At the $CE chest, one Java action press opened the chest and placed a bomb.
The ROM used the press on the chest, leaving the bomb count intact. The Java
input router now consumes the opening edge when its button has Bombs equipped.
The chest handler in `07_chest_with_item.asm` sets the interaction movement
block and clears the sword animation. The route asserts that the actual $CE
chest opens and the bomb count stays constant.

At $BA, Java applied the east shutter bit to the entire edge and clamped
Link to X=152. The ROM's `CheckPositionForMapTransition` reaches the
horizontal transition at X=$9C. `Data_002_5BF4` places the two shutter
halves at the decoded location and the row immediately below it. Java now
limits the horizontal clamp to those rows. The route crosses below the
shutter into $BB.

The basement comparison showed moving giant bubbles in the ROM and static
bubble positions in Java. Both routes crossed with different contact and
movement timings.

Reproduce the ROM replay from the repository root with
`/tmp/ladx-dungeon-py312/bin/python tools/face-shrine/entrance.py --rom /path/to/azle.gbc`.
From `java/`, run `./gradlew test --rerun --tests '*FaceShrineRouteTest' -Pla.rom=/path/to/azle.gbc`.
The English DX v1.0 ROM SHA-256 was
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
- entrance-java.tsv SHA-256 `9c933ec245a718bdb91ecc8a83eddfa270f20540a6bf37d18a5b835cfb4b2573`
- entrance-rom.tsv SHA-256 `b3c8c984aab9b84bb4d3210051eebe446cb10529ab9efb483cd9f5ec805762e7`

## Fresh-file C6 key block and B6 Nightmare Key

The [controller suffix](../../tools/key-cavern/fresh-face-shrine-nightmare-key-java.tsv)
starts on the [fresh-file BE Small Key award](catfish-maw-route.md#fresh-file-c7-clear-and-be-small-key)
at frame 824,307 with 18 bombs and 48 health. A direct return from BE
put Link in C6's water lane, where the Hookshot stopped at the west ledge.
The recorded route uses Manbo's Mambo in BE to return to D4 with the key.

Link takes the Smasher warp to C5, jumps for the replenished BD bombs,
and takes the basement through C3 to BB and BA. Landing both horse pieces
upright opens BA. The B9 stairs lead to BF, where playing the Ballad of
the Wind Fish clears the three Pols Voices and opens both shutters.
The two Dodongos return on C7 re-entry. Link spends nine bombs, including
three missed placements, and the fairies restore him to full health.

From C7, Link Hookshots across C6 from (137,48) to (56,47). He spends
the BE key at C6 cell `$11`, takes the west corridor north through BE,
and enters B6 at (24,121). He clears two pots from the approach and
throws a third north at the chest from (56,76). The replay stops on
the frame the Nightmare Key flag changes to one.

| Frame | Fresh Java checkpoint | Health | Bombs |
| ---: | --- | ---: | ---: |
| 824,307 | BE Small Key award at (104,42) | 48 | 18 |
| 825,486 | Manbo's Mambo returns Link to D4 with the key | 44 | 18 |
| 826,166 | BD floating bomb refill collected | 44 | 28 |
| 830,397 | Both BA shutters open | 48 | 28 |
| 833,024 | Ballad clears the BF Pols Voices and both shutters open | 28 | 28 |
| 833,509 | Both Dodongos are active in C7 | 28 | 28 |
| 835,229 | Both Dodongos are gone and both C7 shutters are open | 64 | 19 |
| 835,694 | Hookshot reaches the west C6 platform at (56,47) | 64 | 19 |
| 836,179 | C6 block changes from `$DE` to `$0D` and the Small Key count drops to zero | 64 | 19 |
| 836,544 | B6 arrival at (24,121), chest `$23` still `$A0` | 60 | 19 |
| 836,971 | Chest changes to `$A1` and awards the Nightmare Key | 60 | 19 |

Set `be_key_route` to the complete input through frame 824,307,
`ROM` to the local English DX v1.0 ROM, and `out` to a local output
directory.

```sh
cat "$be_key_route" tools/key-cavern/fresh-face-shrine-nightmare-key-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stock")
```

The suffix adds 244 fixed controller commands over 12,664 frames.
Stock `OpeningRouteCapture` completed 11,171 checkpoints and 836,971
frames. The full input preserves the BE recording byte for byte, and
the first 824,307 trace rows match the preceding stock capture. The
stock trace matches the discovery trace through the award. Read-only
discovery diagnostics supplied bomb counts and room object states.
The [staged original-ROM check](../../tools/face-shrine/nightmare-key.py)
covers the C6 block and B6 chest with separate inputs.

| Recording | SHA-256 |
| --- | --- |
| Full Java input prefix through frame 824,307 | `e112bd31b3c6c9a4583ee3f8b95a103033e6584225d8d8c7b40a4318c6432f04` |
| Stock Java trace prefix through frame 824,307 | `dea761adc5401f001ff1a6b9812c7036da082f27d420878ab95801bdb698cf09` |
| B6 Nightmare Key input suffix | `f00e700e0f00160d04fa01c933f63101281bfa31ee5456a098b0d98c2cd82962` |
| Full Java input | `97aa393ccbcac6bbc393d829b2819281985bf273bcfa18049ac9125174c1b2b6` |
| Full stock Java trace | `f90aa12ecf422aa2fdf3c2517b498a9527a2b6e1957d5cd9ed30ea9e70fa204a` |

## Fresh-file Facade clear and Coral Triangle

The [controller suffix](../../tools/key-cavern/fresh-face-shrine-coral-triangle-java.tsv)
appends to the complete Java input from `00eb2ac7` at frame 836,971 with
the B6 Nightmare Key, 60 health units and 19 bombs. Link plays Manbo’s
Mambo in B6, takes the Smasher warp from D4 to C5, and jumps for the
floating bombs in BD. He moves the stair statue and crosses DB and DA
to C3, then takes the south exit into CA.

The first CA clear opens the east shutter, but the tractor pulls Link onto
the D4 warp. The recording keeps that detour. Link repeats the basement
crossing, clears CA again and follows the east wall south to the shutter.
The [staged arena approach](../../tools/face-shrine/facade-arena-java.tsv)
and [joined Nightmare door route](../../java/src/test/resources/catfish-maw/face-shrine-nightmare-door.txt)
guide the CB bomb placement and pit crossings. Link uses the earned key
at C4, enters BC with Bombs on A and Roc’s Feather on B, and follows the
[joined fight timing](../../java/src/test/resources/catfish-maw/face-shrine-facade.txt)
for five placements. After collecting the heart, he walks north into B5
and stops as the award dialog opens.

| Frame | Fresh Java checkpoint | Health | Bombs |
| ---: | --- | ---: | ---: |
| 836,971 | B6 Nightmare Key awarded at (56,76) | 60 | 19 |
| 838,992 | Manbo’s Mambo settles in D4 with the Nightmare Key | 60 | 19 |
| 839,695 | First BD refill collected | 60 | 29 |
| 842,393 | CA tractor warp returns Link to D4 | 48 | 29 |
| 843,142 | Second BD refill brings the bomb count to its cap | 48 | 30 |
| 845,185 | CB reached through CA’s east shutter | 36 | 30 |
| 845,793 | One bomb clears the CB Wizrobe | 36 | 29 |
| 846,329 | C4 reached at (80,112) | 36 | 29 |
| 846,646 | C4 north door is open with tiles `$43/$44`, previously `$A4/$A5` | 32 | 29 |
| 846,676 | BC doorway crossed with Facade at (80,72) | 32 | 29 |
| 848,224 | Fifth bomb leaves Facade dying | 16 | 24 |
| 849,110 | Heart Container at (80,72) | 16 | 24 |
| 849,315 | Heart collected, nine maximum hearts and BC status `$AC` | 50 | 24 |
| 849,624 | Coral Triangle awarded in B5, status `$90` and dialog `$105` | 72 | 24 |

Set `b6_key_route` to the full input through frame 836,971, `ROM` to
the local English DX v1.0 ROM, and `out` to a local output directory.

```sh
cat "$b6_key_route" tools/key-cavern/fresh-face-shrine-coral-triangle-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stock")
```

The suffix adds 273 fixed controller commands over 12,653 frames. Stock
`OpeningRouteCapture` completed 11,444 checkpoints and 849,624 frames.
The full input preserves the B6 recording byte for byte. The first
836,971 trace rows match the B6 stock trace byte for byte, and the full
stock trace matches the discovery trace. Read-only discovery diagnostics
recorded the bomb counts, door tiles and award status. The instrument
exit and an original-ROM replay of this input were outside the
verification scope.

| Recording | SHA-256 |
| --- | --- |
| Full Java input prefix through frame 836,971 | `97aa393ccbcac6bbc393d829b2819281985bf273bcfa18049ac9125174c1b2b6` |
| Stock Java trace prefix through frame 836,971 | `f90aa12ecf422aa2fdf3c2517b498a9527a2b6e1957d5cd9ed30ea9e70fa204a` |
| Coral Triangle input suffix | `34f43d6048f3f3f8d1a0a7543e92209e617a31253486f8e31720af363f1627d7` |
| Full Java input | `795ac238e6535a28a7feaba45c4adf3055234988f0e9d78dcaea0b550027231f` |
| Full stock Java trace | `4299832eb21740457c341498d01837437911aa1f764265c8a6a81ec78b82d0d7` |

## Fresh-file Coral Triangle exit and paid Frog’s Song lesson

The controller suffix starts at the Coral Triangle pickup in `e466432a`
with 111 rupees, 72 health, the Ballad of the Wind Fish and Manbo’s Mambo. The instrument dialogs and cutscene
take Link to overworld `$00:$8C` at (56,64). Link re-enters Face Shrine
and reprises the Smasher warp and lower B9 basement approach to BF.
Playing the Ballad clears the Pols Voices. Link takes the north door,
lifts the pots along the alternating block rows in B7, and enters B1.
[Controller suffix](../../tools/key-cavern/fresh-mamu-java.tsv)

The earlier funding evidence records 100 rupees in C9 and verifies the
200-rupee Catfish’s Maw chest via the upper seam. Both chest flags were clear in the fresh file. C9
alone would leave Link 89 rupees short. The B1 chest was also unopened
and its ROM-table reward was enough by itself. Link opened it from
(40,58) without changing the crystal switch. The chest bit changed
from clear to set and the wallet settled at 311.
[Joined-route funding evidence](catfish-maw-route.md#face-shrine-funds-for-mamu)

Link uses Manbo’s Mambo from B1 and walks out through the shrine entrance.
An outdoor performance returns him to Manbo’s Pond. He crosses Ukuku
Prairie to A4 and joins the funded Maze approach,
including the Boots and Feather jump south over B4’s pits. The first Maze
attempt ends after sign three when the D4 pit crossing and the north-side
detour exhaust Link’s health. A normal Continue brings him back to the pond
with 40 health and all 311 rupees. On the second pass, a Hookshot pull
followed by a southward Feather jump and a left turn lands Link below the
pits on the west side of D4. Link reads the rest of the signs in order and
uses the sword to clear Zols, collecting three dropped rupees along the way.
[Joined-route Maze evidence](catfish-maw-route.md#heart-detour-and-the-funded-lesson)

| Frame | Fresh Java checkpoint | Health | Rupees |
| ---: | --- | ---: | ---: |
| 849,624 | Coral Triangle pickup in B5 | 72 | 111 |
| 852,323 | Normal instrument exit to `$00:$8C` (56,64) | 72 | 111 |
| 861,492 | Ballad clears BF and opens both shutters | 52 | 111 |
| 862,068 | North door from BF enters B7 | 52 | 111 |
| 863,163 | B1 arrival via B7 | 36 | 111 |
| 863,783 | B1 chest award settled, chest bit `$10` set | 36 | 311 |
| 866,279 | Manbo’s Pond after leaving Face Shrine | 36 | 311 |
| 872,565 | Normal Continue at the pond after the first Maze attempt | 40 | 311 |
| 877,684 | Hookshot and Feather land west of the D4 pits at (52,112) | 28 | 311 |
| 882,512 | Fourteenth sign gives the success dialog | 8 | 314 |
| 882,960 | Revealed stairs lead to Mamu’s room `$11:$FB` | 8 | 314 |
| 884,133 | Paid the 300-rupee lesson fee | 8 | 14 |
| 886,549 | All three songs learned, Frog’s Song selected at index 2 | 8 | 14 |

The replay stops on Mamu’s farewell dialog `$E0` after the learned mask
changes from `$06` to `$07`.

Set `coral_route` to the full Java input through frame 849,624, `ROM` to the
local English DX v1.0 ROM and `out` to a local output directory.

```sh
cat "$coral_route" tools/key-cavern/fresh-mamu-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stock")
```

The suffix adds 587 fixed controller commands over 36,925 frames. Stock
`OpeningRouteCapture` completed 12,031 checkpoints and 886,549 frames.
The full input and the first 849,624 stock trace rows match the Coral
Triangle input and trace byte for byte. The full stock trace matches the
discovery trace. The wallet, chest bit and Ocarina flags were read from
the live discovery session. Verification covers this Java replay.

| Recording | SHA-256 |
| --- | --- |
| Full Java input prefix through frame 849,624 | `795ac238e6535a28a7feaba45c4adf3055234988f0e9d78dcaea0b550027231f` |
| Stock Java trace prefix through frame 849,624 | `4299832eb21740457c341498d01837437911aa1f764265c8a6a81ec78b82d0d7` |
| Mamu input suffix | `c3d5886a9b24c6e1282f02165ee6f3cdea09e15b91be4677e44e5e37371df448` |
| Full Java input | `a34dbb802b2c6f3019e6982fc682b245d22a465ef42c26ec30f7593eff382df5` |
| Full stock Java trace | `049cd6a5195758501337ab97172c0a5f8ee1e3e47ecd7e6dee65eeb9268a162a` |

## Fresh-file rooster revival and Bird Key

The controller suffix starts on Mamu’s farewell in `ed891940` at frame
886,549 with eight health, all three songs, Frog’s Song selected and
14 rupees. Link exits to the Signpost Maze and plays Manbo’s Mambo.
The first forest attempt ends in `$42` and the southwest retry ends in
`$72`. Both use the normal Game Over Continue. From the pond, Link
then crosses Ukuku Prairie and reaches Mabe through `$A2`. The
recording retains both forest attempts.
[Controller suffix](../../tools/key-cavern/fresh-mamu-to-bird-key-java.tsv)
[Funded revival route](catfish-maw-route.md#funded-lesson-through-the-mabe-grave-exit)

Link pushes Mabe’s vane, plays Frog’s Song from (88,91) and dismisses
the revival dialog. He lifts the rooster with the Powerful Bracelet and
releases it before leaving the grave. With the follower active, he plays
Mambo again and uses the funded approach over the `$44` pits and through
`$25` to the `$17` cave entrance. Inside, he uses the east walking lane
of `$B6` and cuts the `$B7` crystal with the sword. A Feather jump
reaches the enclosed shelf through `$BB`. Link re-enters and dashes with
the Boots to the eastern exit through `$BC`.
[Funded mountain route](catfish-maw-route.md#funded-grave-exit-through-the-bird-key)

The waterfall is still running. Link swims east to the `$1C` ladder and
flies over the `$0B` bridge with the rooster, preserving his last four
health. He enters the cave from `$0A`, flies through `$7D`, `$7B`
and `$7A`, releases the rooster and walks up to collect the key.

| Frame | Fresh Java checkpoint | Health |
| ---: | --- | ---: |
| 887,279 | Mamu’s exit to `$00:$D4 (136,48)` | 8 |
| 890,494 | First Continue returns to the pond after `$42` | 40 |
| 893,910 | Second Continue returns to `$00:$45 (56,96)` after `$72` | 40 |
| 900,100 | Mabe reached at `$00:$92 (20,128)` | 32 |
| 900,656 | Vane moves, setting village bit `$20`, and stairs lead to `$1F:$F4` | 32 |
| 902,324 | Revival dialog `$16D` in `$1F:$E4` | 32 |
| 902,729 / 902,853 | Grave bit `$20` and follower flag set, then rooster lifted at (88,79) with Link at height 20 | 32 |
| 903,196 | Grave exit to `$00:$92 (88,82)` with the rooster following | 32 |
| 908,538 | Mountain cave entrance at `$0A:$B6 (80,124)` | 28 |
| 909,035 / 909,060 | `$B7` crystal at cell `$25` changes from `$DD` to `$0D` | 28 |
| 910,588 / 911,423 | The `$BB` and `$BC` exits reach `$18 (104,18)` and `$18 (136,18)` | 4 |
| 913,830 / 914,429 | Ladder reaches `$0C (53,128)`, then the rooster carries Link across `$0B` to (24,103) | 4 |
| 914,786 | Bird Key cave entered at `$0A:$7E (96,124)` | 4 |
| 916,987 | Bird Key count reaches one, `$7A` collection bit `$10` is set, and award dialog `$A5` is open at `$0A:$7A (74,59)` | 4 |

The rooster is active, the learned song mask is `$07`, the wallet still
holds 14 rupees, and waterfall drain bit `$10` in `$2B` is clear at
the award checkpoint. The milestone frames are end-of-command checkpoints.
Read-only discovery diagnostics supplied item counts, status bits, dialog
IDs and follower state.

Set `mamu_route` to the full input from `ed891940` through frame
886,549, `ROM` to the local English DX v1.0 ROM, and `out` to a
local output directory.

```sh
cat "$mamu_route" tools/key-cavern/fresh-mamu-to-bird-key-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stock")
```

The suffix adds 551 fixed controller commands over 30,438 frames. Stock
`OpeningRouteCapture` completed 12,582 checkpoints and 916,987 frames.
The full input preserves the input through Mamu’s lesson byte for byte,
and the first 886,549 stock trace rows match the Mamu capture. The full
stock trace matches the discovery trace byte for byte.

| Recording | SHA-256 |
| --- | --- |
| Full Java input prefix through frame 886,549 | `a34dbb802b2c6f3019e6982fc682b245d22a465ef42c26ec30f7593eff382df5` |
| Stock Java trace prefix through frame 886,549 | `049cd6a5195758501337ab97172c0a5f8ee1e3e47ecd7e6dee65eeb9268a162a` |
| Bird Key input suffix | `566dbb1156c763bac20ccaffa967efa467a9ea100aab7dd9955a09e9e39f1dbb` |
| Full Java input | `119e6c58d79c0be69bcb6c844c12a58c618b1e690c5bfd5b29dbb779559937af` |
| Full stock Java trace | `c773eb624ba5a1713002a4bbb2457fcab9807cc72bb04e618a5d38f57757500c` |

The original-ROM village comparison uses its own staged start with the
Bracelet, Ocarina and Frog’s Song already available. It covers the vane,
revival, lift and grave exit. The room-`$17` driver also stages the
rooster and equipment. With PyBoy 2.8.1, both variants verify the crystal
cut and `$18` exits. The drained variant reaches the award at (68,58).
The undrained variant crosses the waterfall and ladder to `$0C` and
reaches the westbound approach at `$0A` before taking a separate
Hookshot route. The fresh-file Continues and the connected undrained
route through the award are Java evidence.
[Staged village comparison](catfish-maw-route.md#funded-lesson-through-the-mabe-grave-exit)
[Staged mountain driver](../../tools/rooster/bird-key-from-room-17.py)

With PyBoy 2.9.0, both staged variants reached `$BA` at the
`$B9` routing assertion. The project pins 2.8.1 for the comparison.

## Fresh-file Bird Key through Eagle’s Tower entry

The suffix starts at frame 916,987 in `46279123` with the Bird Key
award dialog open, four health, and the rooster active. It follows the
funded route out of the key cave and east over the `$0B` bridge.
[Controller suffix](../../tools/key-cavern/fresh-bird-key-to-eagles-tower-java.tsv)
[Funded directions](catfish-maw-route.md#funded-bird-key-pickup-through-eagles-tower-entry)

The first attempt at the `$F9` seam ends in Game Over after Link releases
the rooster beside the fish. After Continue, the east scroll leads to
`$F6`. Link runs out of health while trying the lanes there, uses Continue
to return to `$F9`, and exits to the western shelf of `$1D`. Re-entering
through the cave door and moving right as he releases the rooster takes
Link into `$FA`. The recording retains these attempts and Continues.

Link follows the funded cave route from the eastern shelf, taking the
four-health pit hit at the `$86→$87` seam and lifting the rooster again.
Contact with the Tektite at the northeast door of `$1F` forces another
Continue. On the retry, Link releases the rooster at the lower door and
walks into `$8C`. The route through `$8D`, `$9A` and `$8E` reaches the
tower ridge. Link pulls and throws the rock with the Powerful Bracelet,
pushes into the keyhole, and climbs the opened ladder.

| Frame | Fresh Java checkpoint | Health |
| ---: | --- | ---: |
| 916,987 | Bird Key award in `$0A:$7A (74,59)` with the rooster active | 4 |
| 920,685 | Leaves the key cave at overworld `$0A (120,112)` | 4 |
| 923,717 / 924,515 | First Continue at `$F9 (32,124)`, then the east scroll lands in `$F6 (10,26)` | 40 |
| 927,407 / 928,344 | Leaves `$F9` at the western shelf of `$1D (24,48)`, then re-enters and crosses east to `$FA (10,26)` | 40 |
| 929,003 | Reaches the eastern shelf of `$1D (120,80)` with the rooster active | 40 |
| 933,722 | Airborne with the rooster at `$0A:$87 (92,131)` after the pit hit | 36 |
| 936,603 | Enters `$0A:$8C (94,96)` after the Tektite retry | 40 |
| 937,462 | Reaches the tower ridge at overworld `$0F (72,80)` | 36 |
| 937,958 | At overworld `$0E (36,97)`, with rock `$20` at cell `$51`, keyhole `$54` at `$41`, and layout bit `$10` clear | 36 |
| 938,753 | At `(24,90)` after opening the tower. Bit `$10` is set, cell `$25` is door `$E1`, and cells `$35` and `$45` are ladder `$77`. | 36 |
| 939,200 / 939,386 | Title visible, then dismissed, in indoor `$06:$0E (80,124)` | 36 |

At entry, the Bird Key count is one, the opened layout and rooster flag
persist, and the rooster entity is absent indoors. The waterfall drain
bit `$10` in `$2B` stays clear. The recording ends in the entrance room.
The listed frames are end-of-command checkpoints. The item count, flags,
and layout cells were read from live diagnostics during discovery.
[Original follower loader](../../LADX-Disassembly/src/code/bank1.asm#L2052)

Set `bird_route` to the full input from `46279123` through frame 916,987,
`ROM` to the local English DX v1.0 ROM, and `out` to a local output
directory. The capture used the unmodified `OpeningRouteCapture` and
engine sources from `46279123` compiled privately with JDK 21 while the
shared build was in use.

```sh
cat "$bird_route" tools/key-cavern/fresh-bird-key-to-eagles-tower-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stock")
```

The suffix adds 393 fixed controller commands over 22,399 frames.
Stock capture completed 12,975 checkpoints and 939,386 frames. The full
input preserves the previous input byte for byte, and the first 916,987
stock trace rows match the Bird Key capture. The full stock trace matches
the discovery trace byte for byte.

| Recording | SHA-256 |
| --- | --- |
| Full Java input prefix through frame 916,987 | `119e6c58d79c0be69bcb6c844c12a58c618b1e690c5bfd5b29dbb779559937af` |
| Stock Java trace prefix through frame 916,987 | `c773eb624ba5a1713002a4bbb2457fcab9807cc72bb04e618a5d38f57757500c` |
| Eagle’s Tower input suffix | `bea045cad05ec120e80db61158d04070c2e7bf0cd2f68cfc4e13f7da83bf699d` |
| Full Java input | `68f7e090abc2b4b7f6004dd611e1e116c561ecdc0d98419cb52c58fe0d02e9db` |
| Full stock Java trace | `479d1a61bf2e63b5c0f33cf97e6cf84d6fe31d8649208d0b26ae7af5af807e1b` |

The existing PyBoy 2.8.1 comparison starts staged in room `$17` with
equipment and follower state supplied. With the waterfall drained, it
checks the award, the `$7E` exit and the eastern shelf of `$1D` using
different inputs and health. Its undrained branch takes the westbound
Hookshot route from `$0A`. The separate staged D7 comparison starts
inside the dungeon. The connected undrained return, Continues, keyhole
opening and title dismissal are verified by this Java replay.
[Staged mountain comparison](eagles-tower-encounters.md#bird-key-cave-exit-through-eagles-tower-entry)
[Staged D7 comparison](eagles-tower-entrance-route.md)

## Fresh-file Eagle’s Tower entry through the Mirror Shield

The controller suffix continues the fresh Java file from `4d58e538` at
frame 939,386. Link starts in `$06:$0E (80,124)` with the title dismissed,
36 health,
the level-one shield, earned gear and the rooster flag. The suffix uses
ordinary controls and follows the funded route through the timed gate,
the first-floor crystal and the chest approach.
[Controller suffix](../../tools/eagles-tower/fresh-mirror-shield-java.tsv)
[Funded route](catfish-maw-route.md#funded-eagles-tower-entry-through-the-mirror-shield)

After the first Game Over, Link defeats the two Like Likes with the
sword and spends their Small Key on the north door in `$10`. He tries
the Hookshot and a thrown bomb from the north side of the wall in
`$1A`, then pulls the handle in `$16`, crosses to `$15`, and drops
to the first floor. He strikes the `$08` crystal with the Hookshot
from the west aisle and returns upstairs
through `$03`. The first return through the spike hall ends in a second
Game Over. Continue retains the opened north door and resets the
crystal. On the retry, Link uses Roc’s Feather to cross the entrance
hall without damage, repeats the crystal detour, and uses the Pegasus
Boots on the return through the east side of the hall.

| Frame | Fresh Java checkpoint | Health |
| ---: | --- | ---: |
| 939,386 | Dismissed title at the tower entrance in `$06:$0E` | 36 |
| 942,085 | First Continue at the tower entrance | 40 |
| 943,156 | Collects the Small Key in `$10 (40,60)` | 4 |
| 943,537 / 943,690 | Spends the key to reach `$0C` and takes the stairs to the closed chest in `$1A` | 12 |
| 946,939 | Crosses the lowered blocks on the west side of `$08` after hitting the crystal | 12 |
| 949,299 | Second Continue at the tower entrance | 40 |
| 952,162 | Walks onto the lowered blocks in `$08 (6,96)` after striking the crystal again | 40 |
| 953,533 | Lands in `$0B (40,64)` on the return from upstairs | 36 |
| 954,901 / 955,210 | Returns to the closed chest landing `(104,48)` and Hookshots across to `(72,47)` | 24 |
| 955,254 | Opens the Mirror Shield chest in `$1A (56,58)` | 24 |

The final A press changes cell `$23` from `$A0` to `$A1`, raises the
shield level from 1 to 2 and spawns the chest item entity. The recording
ends on that press, during the item lift and before the award dialog.
Frames in the table count completed updates. The stock trace uses
zero-based row indices, so the award is on row 955,253.

Set `d7_route` to the full fresh input from `4d58e538` through frame
939,386, `ROM` to the local English DX v1.0 ROM, and `out` to a local
output directory.

```sh
cat "$d7_route" tools/eagles-tower/fresh-mirror-shield-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stock")
```

The suffix adds 270 fixed commands over 15,868 frames. The stock
`OpeningRouteCapture` and engine were compiled from committed develop
`31642bd4` with JDK 21 in a private directory. Stock capture completed
13,245 checkpoints and 955,254 frames. The input prefix and the first
939,386 stock trace rows match the previous capture byte for byte. The
full stock trace also matches the discovery trace from `4d58e538` byte
for byte.

| Recording | SHA-256 |
| --- | --- |
| Full Java input prefix through frame 939,386 | `68f7e090abc2b4b7f6004dd611e1e116c561ecdc0d98419cb52c58fe0d02e9db` |
| Stock Java trace prefix through frame 939,386 | `479d1a61bf2e63b5c0f33cf97e6cf84d6fe31d8649208d0b26ae7af5af807e1b` |
| Mirror Shield input suffix | `abfd1ffef4a6d902c68205a256b9cfd166fb2dcbb286b4b36da1560c7299e2b4` |
| Full Java input | `b7521e8141e34568493f3679ee96594533e9655d2347f90d7935880a6ee3e040` |
| Full stock Java trace | `899aedf57e4a1e54adcd26652585986b3dc6ad9fc143fd3985d79cd3f71eda68` |

The original-ROM comparison uses its own staged start and verifies the
Hookshot crossing and chest award.
[Staged Mirror Shield comparison](eagles-tower-entrance-route.md#mirror-shield-pickup-in-1a)

## Fresh-file Eagle’s Tower collapse through the Organ exit

The controller suffixes continue from the Mirror Shield chest in
`$06:$1A` at frame 955,254 with 24 health and the level-two shield.
The collapse recording retains the exploratory inputs through the
first pillar and the return to the tile room. Link shields through the
returning tiles, retrieves the ball in `$14`, pushes the block into the pit,
and carries the ball to `$19`. The third pillar finishes breaking during
Link’s Game Over sequence. Continue retains the pillar flags and the ball.
[Collapse inputs](../../tools/eagles-tower/fresh-collapse-java.tsv)

Link restores the first-floor crystal setting, drops the ball onto the lower
floor of `$1D`, and throws it north across the barrier in `$1C`. Matching the
three cards reveals a chest. Link leaves it closed and returns through
`$1B`, `$17` and the tile room. Two bombs open the south passages in
`$14` and `$18`. The chest anchors a Hookshot crossing back to the ball,
which Link carries north for the final pillar throw.

After the collapse, Link uses Continue and restores the crystal setting in
`$08`. He crosses Hinox’s room, uses a bomb to switch the crystal in `$1D`,
and reaches the relocated upper floor. Link defeats Grim Creeper’s bats
with the sword and pushes the two blocks in `$24` to reveal the key chest.
After opening the Nightmare door, he falls through the pit in `$2B`.
Mambo returns him to the entrance. The recording keeps the spike-hall
Game Over and Continue, followed by a return through the miniboss warp.
[Organ exit inputs](../../tools/eagles-tower/fresh-organ-exit-java.tsv)

For the first three Eagle hits, Link draws low passes toward the ladder,
climbs below the flight line and fires the Hookshot upward. He lands three
more upward shots from the platform during the wind, dive and wind phases.
The fight costs no health. Link catches the falling Heart Container at
x=72 and descends the ladder to the passage to `$2C`. The Organ and hint
dialogs lead to the normal instrument warp to the tower’s overworld entrance.

| Frame | Fresh Java checkpoint | Health |
| ---: | --- | ---: |
| 955,254 | Mirror Shield pickup in `$1A (56,58)` | 24 |
| 965,856 | First pillar breaks in `$15`, with room bit `$20` set | 28 |
| 969,566 | Original exploratory suffix ends in `$13 (80,111)` with the ball parked in `$14` | 12 |
| 971,552 | Second pillar breaks in `$14`, with room bit `$20` set | 8 |
| 973,184 | Third pillar breaks in `$19`, with room bit `$20` set | 0 |
| 990,800 | Ball settled north of the card-room barrier at (89,11) in `$1C` | 24 |
| 992,264 / 995,556 | The card match reveals chest `$A0` at cell `$28` in `$1C`. It is still closed on return through both bomb passages. | 16 / 12 |
| 996,352 | Fourth pillar counted in `$18 (84,112)` | 6 |
| 996,384 / 996,907 | ROM-backed exterior collapse cinematic starts, then returns to the room | 4 |
| 996,939 | D7 collapse bit `$04` and the fourth room bit `$20` commit | 4 |
| 997,000 / 997,483 | Collapse suffix ends in `$18`, then Continue restores health at the entrance with all four pillar flags intact | 4 / 40 |
| 1,004,532 | Settles at the relocated stair landing in `$2A (136,32)` | 24 |
| 1,005,386 | Grim Creeper’s intro `$26` opens in `$28` | 24 |
| 1,006,538 / 1,006,555 / 1,007,040 | The last bat is gone and the clear bit `$20` sets. The shutters finish opening, then Grim Creeper despawns. | 24 |
| 1,008,107 | Both blocks placed and the key chest appears at `$24` cell `$28` | 24 |
| 1,008,618 | Opens the chest at (136,58). Current and persistent D7 Nightmare Key flags are set, and room `$24` gains chest bit `$10`. | 24 |
| 1,012,182 / 1,012,317 | Opens the Nightmare door in `$2D`, setting north-door bit `$04`, then reaches `$2B` | 12 |
| 1,015,181 / 1,015,356 | Continue in `$0E`, then the miniboss warp reaches `$28` with the key and open door retained | 40 |
| 1,017,694 | Rooftop `$E8` with the rider’s intro `$BA` open, Hookshot on A and Mirror Shield on B | 32 |
| 1,019,081 / 1,019,401 / 1,019,721 | First three Hookshot hits reduce Evil Eagle to 10, 8 and 6 HP | 32 |
| 1,020,053 / 1,020,375 / 1,020,679 | Last three hits reduce Evil Eagle to 4, 2 and 0 HP. Defeat dialog `$B9` opens on the final hit. | 32 |
| 1,021,674 / 1,021,769 | Heart Container raises capacity to ten hearts and sets clear bit `$20` in `$E8`, then health finishes refilling | 32 / 80 |
| 1,022,766 / 1,023,928 | Organ award dialog `$106` and hint `$156` in `$2C`. D7 flags are `$07` and the rooster still follows. | 80 |
| 1,024,392 | Organ entity unloads and the rooster flag clears in `$2C` before the warp | 80 |
| 1,024,544 | Settled in overworld `$0E (88,50)` with the Organ, Mirror Shield, four pillar flags and D7 flags `$07` | 80 |

Frames count completed updates. The stock trace uses zero-based row indices.
Read-only discovery diagnostics supplied entity HP, inventory, room bits,
chest cells and the follower flag. At the exit, Link keeps the
Mirror Shield, level-two Bracelet, Flippers, Bird Key, Hookshot, Sword,
Bombs, Pegasus Boots, Roc’s Feather, Ocarina, Shovel and Magic Powder.
The Hookshot is on A and the Mirror Shield is on B. Link has 26 bombs,
all three songs learned (`$07`), Mambo selected, 19 rupees and zero Small
Keys. The D7 Nightmare Key flag remains set and overworld `$0E` status
is `$90`.

Set `mirror_route` to the complete input through frame 955,254 from the
preceding section, `ROM` to the local English DX v1.0 ROM, and `out` to a
local output directory.

```sh
cat "$mirror_route" tools/eagles-tower/fresh-collapse-java.tsv \
  tools/eagles-tower/fresh-organ-exit-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stock")
```

The two suffixes add 684 and 523 fixed controller commands over 41,746
and 27,544 frames. Stock `OpeningRouteCapture` completed 14,452 checkpoints
and 1,024,544 frames with the normal Continue allowed. The full input
preserves the Mirror Shield input byte for byte, and its first 939,386
and 955,254 stock trace rows match the tower entry and Mirror Shield
captures. The first 997,000 rows also match the standalone collapse
capture. The 69,291 rows from the Mirror Shield pickup through the exit
match the corresponding discovery samples byte for byte. The earlier
original-ROM comparisons used separate staged starts and inputs.
[Staged Eagle’s Tower comparison](eagles-tower-entrance-route.md#fourth-pillar-and-tower-collapse)

| Recording | SHA-256 |
| --- | --- |
| Full Java input prefix through frame 939,386 | `68f7e090abc2b4b7f6004dd611e1e116c561ecdc0d98419cb52c58fe0d02e9db` |
| Stock Java trace prefix through frame 939,386 | `479d1a61bf2e63b5c0f33cf97e6cf84d6fe31d8649208d0b26ae7af5af807e1b` |
| Full Java input prefix through frame 955,254 | `b7521e8141e34568493f3679ee96594533e9655d2347f90d7935880a6ee3e040` |
| Stock Java trace prefix through frame 955,254 | `899aedf57e4a1e54adcd26652585986b3dc6ad9fc143fd3985d79cd3f71eda68` |
| Collapse input suffix | `a8faeaa7a2078c9462591537719bae987b36187dbc2fa99564ce5c790b3b623a` |
| Organ exit input suffix | `657564429a572e09444a96d2b10754449bea7f7d68cdbd138c4feffd5c1c2d8b` |
| Full Java input | `4891052cc8de9ce4615c21ae90daad4285a91299a5ec4a461ac62a15e45ca1f7` |
| Stock Java trace prefix through frame 997,000 | `dd4d29c5e85ab9202a458034413eec411cc177d6e3196815c749ad5d07652b2d` |
| Full stock Java trace | `f4c1a10ef6cb7a25aea2b3f09d3b31ffc845846dca74cc5a29cdb9b456774731` |

<details>
<summary>Assemble the Mirror Shield prefix from the checked-in inputs</summary>

Run this from the repository root in Bash. It leaves `out` and
`mirror_route` set for the replay above.

```bash
out=$(mktemp -d)
k=tools/key-cavern
{
  (
    cd tools/opening
    cat bowwow-rescue-route.tsv \
      {bowwow-swamp-rom,bottle-grotto-torches-rom,bottle-grotto-first-key-rom,bottle-grotto-bracelet-rom}-extension.tsv \
      bottle-grotto-{nightmare-key,genie-approach,genie-fight}-extension.tsv \
      {bowwow-homecoming,trendy-yoshi-doll,papahl-ribbon,yipyip-approach,yipyip-trade,sale-bananas,ukuku-prairie,kiki-bridge}-extension.tsv \
      kanalet-leaves-java-extension.tsv slime-key-java-extension.tsv
  )
  sed '/^#/d' "$k/fresh-handoff-java.tsv"
  awk '!/^#/ && NF && ++n <= 32 {print $1, $2, 0}' "$k/entrance.tsv"
  sed '/^#/d' "$k/fresh-room-51-java-probe.tsv"
  cat "$k"/fresh-{continue,boots}-java.tsv
  sed '/^#/d' "$k/fresh-post-nightmare-java.tsv"
  cat "$k"/fresh-{pairodd,key-blocks,bell,bell-exit,honeycomb,pineapple}-java.tsv
  head -n 73 "$k/fresh-marin-shore-java.tsv"
  cat "$k"/fresh-{dream-ocarina,marin-ballad,ballad-to-d4}-java.tsv \
    "$k"/fresh-ballad-d4-{three-keys,fourth-key,flippers,surf-harp}-java.tsv \
    "$k"/fresh-{ballad-manbos-mambo,ballad-ghost-d5}-java.tsv \
    "$k"/fresh-catfish-maw-{stocked,hookshot,nightmare-key}-java.tsv
  head -n 413 "$k/fresh-catfish-maw-small-key-and-slime-eel-java.tsv"
  cat "$k"/fresh-catfish-maw-slime-eel-award-java.tsv \
    "$k"/fresh-southern-face-shrine-{ruins,key}-java.tsv \
    "$k"/fresh-face-shrine-{entrance,bracelet,smasher,be-key,nightmare-key,coral-triangle}-java.tsv \
    "$k"/fresh-{mamu,mamu-to-bird-key,bird-key-to-eagles-tower}-java.tsv
} > "$out/d7.tsv"
mirror_route="$out/mirror.tsv"
cat "$out/d7.tsv" tools/eagles-tower/fresh-mirror-shield-java.tsv > "$mirror_route"
shasum -a 256 "$out/d7.tsv" "$mirror_route"
```

</details>
