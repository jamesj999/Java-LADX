# From the Egg stairs to the final display

The Final Nightmare stairs write gameplay mode $01, subtype $00. The session
then transfers input to EndingScreen. Subtype 1 fades the outgoing Egg room.
Subtype 2 runs the stairs, Owl speech, Wind Fish apparition and dialogs, the
instruments and their Koholint views, and the water fade. The final noise delay
expires at subtype 3, subscene 0. The next tick continues from the resulting white frame
with the same scene memory.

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

## Sea, staff roll and final display

The session passes both BCD bytes of the current player's death count to
$DB57–$DB58 on entry. Bank $17 reads them during the roll and again at THE END.
The nonzero branch holds at 9/1. A deathless run continues through the Marin
portrait and gull to the final message at 9/6. The ROM selects sprite height
through LCDC, splits the sea close-up at scanline 66, and transfers the final
letter tiles from bank $38 to $9000–$92FF with three CGB DMA requests.

Both session runs start at the staged post-battle stairs described above and
advance the dialogs with A. After the white frame the test only advances time
until the final display, then presses and releases A and checks the frame again
360 ticks later. The second run uses 100 deaths so the high BCD byte alone
selects the nonzero branch. Both runs retain their incoming death count.

The following captures use the supplied PyBoy driver with rendering enabled.
For the nonzero comparison the high death-count byte was set at staged credits
entry. No later scene or timer writes were used. Frames are paired by ticks
since entering the indicated subscene. The last column compares whole frames
after reducing RGB channels to five bits.

| View | Subtype/subscene | Age | PyBoy frame | Unequal pixels / 23,040 |
| --- | --- | ---: | ---: | ---: |
| Link at sea | 3/3 | 220 | 8,626 | 0 |
| Sun above | 4/3 | 220 | 9,022 | 209 |
| Sea close-up | 5/2 | 100 | 9,293 | 310 |
| Link seated on the log | 6/3 | 220 | 10,445 | 0 |
| Link's face | 7/4 | 220 | 12,065 | 0 |
| Early staff roll | 8/3 | 1,800 | 14,385 | 52 |
| Late staff roll | 8/5 | 220 | 18,543 | 0 |
| Nonzero-death THE END | 9/1 | 220 | 21,208 | 0 |
| Deathless epilogue | 9/2 | 650 | 21,785 | 98 |
| Deathless final message | 9/6 | 220 | 22,706 | 0 |

Relative to the white handoff, the deathless Java run reached subtype 8 at
tick 4,322, subtype 9 at 12,732 and 9/6 at 14,311. The corresponding PyBoy
intervals were 4,351, 12,769 and 14,360 frames. The Java runner completes
graphics loads synchronously between ticks. The observed timing and moving
frame differences remain. These checks cover selected graphics, scene
ordering and terminal behavior on English DX 1.0. They do not measure audio
waveforms or every intermediate frame.

## Opening regression

The opening-route input SHA-256 was
e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142.
All 22 captured PNGs and the Java state trace matched the preceding Christine
baseline byte for byte. The route finished in room $A2 at (88, 82) with shield
level 1 and health 24.
