# From the Egg stairs to the sea

The Final Nightmare stairs write gameplay mode $01, subtype $00. The session
then transfers input to EndingScreen. Subtype 1 fades the outgoing Egg room.
Subtype 2 runs the stairs, Owl speech, Wind Fish apparition and dialogs, the
instruments and their Koholint views, and the water fade. The final noise delay
expires at subtype 3, subscene 0. The screen holds the resulting white frame
and retains scene memory for the next handler.

The scene calls the original EndCreditsHandler, LoadRequestedGfx, dialog,
entity and VBlank routines through the project's ROM routine runner. The
renderer reads the resulting two VRAM banks, OAM, CGB palettes and line scroll.
Source references are src/code/credits.asm and the loaders it calls in
LADX-Disassembly revision b68a5de1. The English DX 1.0 reference ROM SHA-256
is c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60.

## Gameplay entry and reference frames

EggEndingSessionTest enters indoor B room $74 and prepares the post-battle
stairs beneath Link. It then steps GameSession through the normal stairs
trigger, climb and screen transfer. It waits on the Owl's first page before
advancing with A. The test checks dialogs $0CF, $0D0 and $0D2 in order, music
$59 and $3F, requests in the wave, noise and jingle channels, eight whole-frame
RGBA regression hashes, and the white frame at the handoff.

The original-ROM trace starts directly in credits mode. A copy of the supplied
trace driver recorded reference pixels without writing memory after setup.
The following whole-frame comparisons use 160 × 144 RGB555 pixels. Java ticks
are relative to the production credits entry. Reference frames are relative
to the staged entry and are paired by scene and animation phase. Dialog input,
loader timing and the incoming frame counter differ between runs.

| View | Java tick | Reference frame | Unequal pixels / 23,040 |
| --- | ---: | ---: | ---: |
| Stair climb | 291 | 296 | 1,508 |
| Owl speech | 936 | 941 | 96 |
| Wind Fish materializing | 2,881 | 2,702 | 4,182 |
| Wind Fish floating | 2,972 | 2,762 | 94 |
| Instruments | 5,222 | 5,139 | 553 |
| Koholint performance view | 5,397 | 5,314 | 954 |
| Water | 7,659 | 7,601 | 118 |
| Scrolling water fade | 7,960 | 7,902 | 4,865 |

The materializing Wind Fish differences occupy the upper 80 scanlines, where
the line wave and bob are active. The water fade advances four pixels per
frame. These moving views have the largest observed differences. The checks
establish scene progression and representative graphics. Exact scroll and
sprite phase throughout the sequence and audio waveform equality remain
unverified.

In the supplied original trace the first dialog opens at 883, the next at
2,822 and the last at 4,685. The instruments appear at 4,994, the Koholint
views begin at 5,154 and the final noise wait begins at 7,934. Subtype 3 is
ready at 8,126. The supplied trace log SHA-256 is
22f71aad91fa28993210f4d3e6c8f121bd094d4444f48cc7a65702b58e6f11a7.

## Opening regression

The opening-route input SHA-256 was
e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142.
All 22 captured PNGs and the Java state trace matched the preceding Christine
baseline byte for byte. The route finished in room $A2 at (88, 82) with shield
level 1 and health 24.
