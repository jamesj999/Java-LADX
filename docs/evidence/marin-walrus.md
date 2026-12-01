# Marin at Toronbo Shores and the sleeping walrus

English DX v1.0, MD5 `07c211479386825042efb4ad31bb525f`. Room and dialog IDs below are hexadecimal. The dependency on the outdoor Marin work is the saved location on `Progression`. The journey reads it at the shore and sets it when the bunny starts the departure. The village's placed Marin and song lesson come from develop commit `7aff5499`.

## Original-ROM observations

Two PyBoy trials started from the opening house, redirected its door warp, and staged equipment and story bytes before the destination loaded. Both used sword level 1, Tarin flag 2 and trade item 7. The shore trial entered F5 at (88,50) without Marin following and pressed Down for 25 frames. The walrus trial started separately in FC at (140,72) with Marin following, then held Right until the offer. Dialogs advanced with five-frame A presses every 13 frames. The trials left entity states, timers, choices and earned flags to the game.

| Checkpoint | Frame from start of that approach |
| --- | ---: |
| F5 opens the invitation, 1D5 | 33 |
| Beach story opens 1D8, 1D9, 1DA, 1DB and 1DC | 952, 1905, 2724, 2948, 3117 |
| 1DC closes / DB73 becomes 1 / joining dialog 01F opens | 3389 / 3437 / 3581 |
| FC scrolls into FD / Marin offers to sing, 1E1 | 16 / 167 |
| Offer closes / walrus disappears and 1E2 opens | 437 / 1585 |
| 1E2 closes / FD gains bit 20 | 1750 / 1751 |
| Bunny calls with 1E3 / Marin replies with 1E5 | 1954 / 2143 |
| DB74 becomes 1 / DB73 becomes 0 | 2339 / 2495 |

The relevant source routines are `MarinAtTheShoreEntityHandler`, the bank 01 `MarinBeach` dialog handlers, `MarinAsFollowerHandler`, `WalrusEntityHandler` and `BunnyCallingMarinEntityHandler`. The walrus singing and dance timers are 50 and C0 slow ticks. The original took 1,148 frames from offer closure to 1E2 and 156 from the location write to Marin leaving the screen.

## Java gameplay

`MarinJourneyRomTest` runs the production headless session against the supplied ROM. It walks into the shore trigger, answers seven dialogs, walks in both directions and jumps with Roc's Feather. It checks the follower's delayed position, facing, height and first sprite sheet (8F). The test then stages the FC approach while retaining the recruited follower. It walks through the FD boundary, refuses, leaves and returns, accepts, waits through the performance and answers the bunny. It walks east through the former obstruction into FE.

From accepting the second walrus offer to the splash dialog, Java took 1,147 frames and the original took 1,148. Start during the song left inventory closed. Both runs recorded the village byte while the follower flag was still set.

The save chord and Save & Quit write a temporary slot. The test reopens the file, checks DB73, DB74 and FD bit 20, loads the slot through file selection, and visits FD and DC. The sleeping actor is gone from FD and Marin is at (88,64) in DC. A separate trial verifies that trade item 6 hides shore Marin, the sleeping walrus blocks a solo approach and answers A with 1E0, and declining the shore invitation leaves Marin available on a later visit.

The opening replay used `tools/opening/house-route.tsv`, SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`. All 22 checkpoints completed. The last trace sample was frame 2958, overworld A2 at (88,82), shield level 1, outside transitions.

## Coverage limits

The shore conversation uses the ordinary room view and a shortened lead-in. The original has a separate scrolling beach cinematic. The walrus sequence reproduces the song, dance, splash, dialogs and exit. Sleep bubbles, the airborne shadow, bunny hops, post-clear walrus encounters and special follower reactions are outside this route. The observations compare dialogs and progression states. They do not establish pixel or audio parity, or continuous travel from a new game to the desert.
