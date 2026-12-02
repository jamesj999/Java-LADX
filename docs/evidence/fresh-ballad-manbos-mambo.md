# Fresh Ballad replay through Manbo’s first warp

From develop `94f50002`, the [Mambo suffix](../../tools/key-cavern/fresh-ballad-manbos-mambo-java.tsv)
continues the [Surf Harp capture](fresh-ballad-d4-interior.md#surf-harp-from-the-44-health-flippers-handoff).
Link starts in map `$03`, room `$62`, with 56 health, earned
Flippers, the Ocarina in backpack slot 6, and Ballad selected
(song mask `$04`, index 0). The controller dismisses the award and
hint dialogs and takes the instrument exit to `$2B` at (72,34).
Link swims west into `$2A`, then north into Manbo’s cave
(map `$0A`, room `$FD`) at (11,48).

Manbo stops Link at (47,48) for invitation `$185`. Advancing the
lesson and award dialogs sets song mask `$06` and selects index 1.
Link swims left out of the cave and surfaces at (104,48) in `$2A`.
He equips the Ocarina on B using the inventory menu. His first use
of Mambo takes him to Manbo’s Pond in overworld room `$45` at
(56,96), with 56 health. The Java replay uses controller inputs
from a fresh file throughout.

## Original ROM comparison

The [PyBoy probe](../../tools/anglers-tunnel/manbo.py) uses English
DX v1.0, SHA-256
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
It redirects the opening house exit to room `$62` at (80,88),
stages prior dungeon progression, inventory, health, Flippers and
Ballad, and puts the Ocarina on B before the pickup. From there it
uses controller inputs to collect the Harp, exit the dungeon, reach
and learn from Manbo, return to the cave threshold and play Mambo.
The staged inventory skips the Java equipment swap, and each engine
uses its own movement and dialog timing.

Both runs reached the same instrument exit, cave entry, invitation
position, cave return point and pond destination. The probe saw
dialogs `$185`, `$187` and `$188` in order, with Ballad alone
still learned when the award dialog opened. The ROM writes index 1
and adds the Mambo flag in [Manbo’s final lesson state](../../LADX-Disassembly/src/code/entities/18_manbo_and_fishes.asm#L254).
The Java [lesson handler](../../java/src/main/java/linksawakening/world/entity/handler/ManboHandler.java#L74)
checks the Ocarina in inventory for acceptance and awards the song
after the dialog. The exit coordinates come from
[IndoorsA62](../../LADX-Disassembly/src/data/rooms/indoors_a.asm#L2762),
and the Java [warp resolver](../../java/src/main/java/linksawakening/world/room/ManboWarpResolver.java#L48)
uses the outdoor destination written by the ROM's
[TeleportToManboPond](../../LADX-Disassembly/src/code/bank14.asm#L867).
The route required no gameplay
code change. The comparison covers these checkpoints through first
use, with animation, audio and frame-by-frame timing outside scope.

## Reproduction

Set `ROM` to the local ROM, `out` to a local output directory and
`harp_route` to the assembled full Surf Harp input.

```sh
cat "$harp_route" tools/key-cavern/fresh-ballad-manbos-mambo-java.tsv > "$out/full.tsv"
(cd java && ./gradlew captureOpeningRoute -Pla.rom="$ROM" \
  -PopeningAllowContinue=true -PopeningRoute="$out/full.tsv" -PopeningOutput="$out/stock")
/tmp/ladx-dungeon-py312/bin/python tools/anglers-tunnel/manbo.py --rom "$ROM"
```

Stock `OpeningRouteCapture` completed 5,729 checkpoints across 487,535
frames. The full input retains the Surf Harp recording byte for byte
and the first 481,368 stock trace rows exactly match the supplied
Surf Harp capture. Read-only Java diagnostics confirmed the Flippers,
the song flags and selection after the lesson, and Ocarina item
`$09` on B before playback. Capture output stays local.

| Zero-based stock frame | Milestone |
| ---: | --- |
| 481,367 | Surf Harp handoff in `$62` at (76,59) |
| 482,914 | Instrument exit to `$2B` at (72,34) |
| 483,548 | West river crossing into `$2A` |
| 483,744 | Manbo’s cave entry at (11,48) |
| 483,929 | Invitation at (47,48) |
| 485,974 | Mambo award dialog opens |
| 486,599 | Cave exit to `$2A` at (104,48) |
| 487,380 | First destination frame in `$45` at (56,96) |
| 487,534 | Final settled frame at Manbo’s Pond |

| Recording | SHA-256 |
| --- | --- |
| Surf Harp input prefix | `0a6f066a3a829fd5449871638fffdaabda4291bd5c72872b4c07463262e6331d` |
| Surf Harp trace prefix | `596717b1c9ad0cfad3cb228bdd99eb13154bcd46340868934d7309fecb52bd5f` |
| Mambo controller suffix | `c4861645495e3fcdac48d6ae7bcbc643868ce1b9b3e1f27387977011c423c604` |
| Full controller input | `6ebaea09f604679d37c29dec2ca3f332e76a2ea3361dae8c3030837a42883b26` |
| Full stock Java frame trace | `1d86e1a303cd4b3bd2e223c6948d7c6c3323fc89f277f92f25e14b6760d002ad` |
