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
