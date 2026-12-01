# Face Shrine entrance route

The route starts at map $05, room $D4, with Link at ROM coordinates (80,124).
The $8C overworld room warp in `data/rooms/overworld_b.asm` supplies this destination.
The first reward on this route is the 50-rupee chest in $CF, listed in
`data/chests/indoors_a.asm`. After opening it, the route returns through $D3 and
takes the separate northwest passage through the west side of $CF. It crosses
$C9 and $C8, then bombs the east wall of $C1 and enters $C2. The next objective
is to clear $C2 and reveal the stairs on the way to the Powerful Bracelet in
$CE. The recorded route ends at $C2 with the level-one bracelet still equipped
in inventory.

Both runs stage a fresh session with the five previous instrument flags, the
Face Key, Flippers, Hookshot, level-one sword, shield and bracelet, Bombs on A,
Roc's Feather on B, Boots, Ocarina, Magic Powder, eight full hearts, one dose of
medicine, ten bombs and the optional Blue Tunic. The Java harness loads the
production destination through the normal warp loader. The original-ROM
driver redirects Marin's house exit before walking through it. After arrival,
both runs use controller inputs exclusively. The recordings include different
dialog and movement timings.

| Checkpoint | Original ROM frame | Observation |
| --- | ---: | --- |
| $D3 arrival | 311 | Three Wizrobes and a closed north shutter |
| $D3 cleared | 530 | One bomb killed all three and opened the north shutter |
| $CF chest | 1063 | Chest opened and the wallet began counting up to 50 rupees |
| $C8 | 1863 | Reached the crystal-switch room via $CF's west corridor |
| $C2 | 2786 | Entered through the bombed wall, wallet at 50 and health at 60 eighth-hearts |

The Java route initially crashed during the Wizrobe appearance cycle.
`06_wizrobe.asm` writes $FF to hide its sprite in states 0 and 1. Java maps that
byte to -1, but its normalizer converted an already-normalized -1 back to 255
on a frame that retained the previous variant. Keeping the hidden value stable
lets the normal room update proceed through the bomb and shutter sequence.

Reproduce from the repository root with
`/tmp/ladx-dungeon-py312/bin/python tools/face-shrine/entrance.py --rom /path/to/azle.gbc`.
From `java/`, run `./gradlew test --rerun --tests '*FaceShrineRouteTest' -Pla.rom=/path/to/azle.gbc`.
The ROM run used English DX v1.0, SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.

- Java input SHA-256 `018412e9267255afb99615d73fc3e7405d03d9f88f2cc98232a8e03e7bd16af1`
- ROM input SHA-256 `9eee483ecafa213c2dec549d7c357e44baec979cf62f4640417a161ff533108a`
