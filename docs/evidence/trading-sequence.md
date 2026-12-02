# Trading sequence groundwork

The reviewed change `500f8fdc` adds two guards to the shared dialog controller.
An active choice suspends text reveal and emits the break sound once on entry.
The closing animation preserves the selection that the player confirmed.
The current branch took the change by fast-forward.

## ROM comparison

The supplied ROM matched the English DX v1.0 checksum. The bank `$00`
dialog dispatch entries and annotated instructions were checked directly
against the ROM. In the disassembly's `src/code/home/dialog.asm`, choice entry
at `$2595` sets state `$0D` and queues the break sound. The state dispatch
sends later frames to `DialogChoiceHandler` at `$2793`. A confirmation goes
through `UpdateDialogState` at `$2496` and enters the world dialog's closing
state `$0E` before the directional-input branch can run. The choice and
closing states use different handlers.

The byte comparison involved no emulator session or state injection. The eight
existing `DialogEmulatorParityTest` cases matched 928 previously captured
opening-dialog frames. The existing comparison uses ordinary emulator inputs
and supplies initial animation clocks to the Java capture. Those frames do
not cover a choice prompt. No new PyBoy capture was made.

## Regression checks

- The new ROM-free `DialogControllerTest` case uses synthetic text and checks
  for one break sound, a valid selection change, and preservation of the
  confirmed selection through the timed close.
- `SaveRoundTripTest` now seeds the existing trade slot and checks it in the
  written save and after a fresh session restores that save. The slot value is
  injected into the live player state so this checks persistence independently
  of how an item is awarded.
- `./gradlew spotlessApply` passed. With `LA_ROM` set to the supplied ROM, the
  focused run of `DialogControllerTest`, `GameplayDialogIntegrationTest`,
  `SaveRoundTripTest` and `DialogEmulatorParityTest` passed 56 tests with
  zero failures and zero skips.
- The full ROM-enabled `./gradlew test` run passed 3,119 tests with zero
  failures. The one skip was the opt-in live OpenAL test.

## Remaining scope

The entity roster, exchanges, resident hooks, bridge event, capacity upgrades,
item-get presentation and production-room trade tests remain open. This change
covers choice input and text timing. Choice-marker rendering during closing was
outside the comparison.

## Fishing hook to mermaid scale

The English DX v1.0 route starts with flippers and the fishing hook ($0B).
A B-button dive at (104, 48) in overworld EA enters side-view map 0F,
room F5. Indoor B's entity list places the fisherman ($B8) there.
Overworld C9 places the mermaid ($B7) at (120, 80).

| Handler | Dialog and progression checkpoints |
| --- | --- |
| Fisherman, bank 07, $44B0–$4593 | Before the hook he opens $1E7. The hook opens $1E8. Refusal opens $1EA and retains the hook. Acceptance sets the exchanging byte and opens $1E9. The $D0 countdown ends with $1EB. After another $20 ticks he casts entity $54, writes necklace $0C and requests the trade tile upload. Later trade slots select $1ED on the ordinary branch. |
| Flying catch, bank 04, $5F5C–$5F95 | The catch travels toward Link with initial Z speed $20. On landing it clears the exchanging byte and creates the ordinary $AF item at Link. That item plays the obtain music, follows Link's held pose, opens $1EC and sets bit $20 in indoor B room F5 after the dialog. |
| Mermaid, bank 07, $4750–$48FC | At the surface the necklace opens $1F2. Other items select $1F0. Diving nearby triggers $1F1 and she resurfaces at an alternate X. Refusal opens $1F4 and retains the necklace. Acceptance starts a $C0 countdown, submerges Link and opens $1F3 at $70. At zero she writes scale $0D, requests its tiles and creates $AF directly at Link. |
| Held scale, bank 07, $5545–$5624 | The C9 presentation places the item 12 pixels above Link. The item opens $1F5 and sets bit $20 in overworld room C9. The mermaid jumps away. On a return visit the completed room suppresses another exchange. The statue's existing input check requires $0D. |

The ROM-backed Java gameplay check carries the same trade slot through both
exchanges, including both refusals. It positions Link on the raft after the
dive and loads C9 separately. It checks the flying catch, both held-item
variants and Link's $6C pose, writes the earned scale and both room flags to
temporary SRAM, reopens the save, and restores gameplay. The chain ends there.

A separate PyBoy check used the same ROM with fresh SRAM. It redirected the
house door to EA, seeded the hook and flippers, dived with B, and positioned
Link on the raft. A second run redirected the door to C9 with the necklace.
Both used A-button input for the trades. The ROM produced the accepted dialog
sequences above. On the fisherman trace, frames 471, 922, 988 and 1226 from
the talk input respectively set exchanging, wrote the necklace, cleared
exchanging and set the room flag. On the mermaid trace, frames 581 and 932
wrote the scale and set the room flag. Dialog advance inputs affect these
frame numbers. The comparison covered the sequence of state changes.

The approach from the bridge landing to the raft and the trip back to C9
remain outside this assisted route. The fisherman's later photo branch,
the mermaid's post-statue appearance, and the fisherman's music tempo change
are unimplemented here. Frame-by-frame sprite and sound parity remain
unverified.

The ROM-enabled Gradle `check` passed 3,169 tests. The opt-in live OpenAL
test was skipped. The opening house route completed all 22 checkpoints,
ending in A2 at (88, 82) with the shield. The route file
`tools/opening/house-route.tsv` had SHA-256
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.

## Winning the Yoshi Doll from a fresh game

Append the [Trendy Game inputs](../../tools/opening/trendy-yoshi-doll-extension.tsv)
to the [BowWow homecoming recording](bottle-grotto-entrance-torches.md#returning-bowwow-to-mabe-village).
Both fresh games walk to the shop in overworld room $B3, pay the owner ten
rupees, operate the two controls, collect the doll and leave. The extension
uses one different directional input to align Link with the shop entrance.
All controls from the doorway through collection are shared.

| Checkpoint | Java and PyBoy |
|---|---|
| 1545 | Room $0F:$A0 with owner at (136,112), stationary doll at (88,62) and five moving prizes |
| 1550 | Link operates the horizontal control at X=40 |
| 1551 | After the vertical control and automatic return, the doll is at (24,96) in both games |
| 1553 | Link at (24,99), trading-item entity $AF at (24,83), reward pose active |
| 1557 | Back outside the shop at (88,82), BowWow at home, 40 health |

Bank 04's stock routine loads six more $4F entities into slots 14 down to 9.
It reads the initial prize coordinates partly from its own jump table. The
crane checks the grip at countdown $50, returns to (24,22), and releases the
prize into the chute. Only walking into the landed doll sets the trade byte
to 1 and starts the standard item presentation. [Trendy Game handler](../../LADX-Disassembly/src/code/entities/04_trendy.asm).

A separate PyBoy run staged entry, forty rupees, and Link's positions at the
owner, control panel and chute. It observed dialogs $03B and $03C, a grip at
(88,38), the doll landing while the trade byte was still zero, then dialog
$044 with trade item 1 and thirty rupees remaining. The Java room test paid
from a balance of ten, collected the doll by walking, and reopened the room
to check that the doll stayed off the belt. Separate interactions checked
refusal and an insufficient balance. [Production-room tests](../../java/src/test/java/linksawakening/app/TrendyGameRomTest.java).

At 1553 the Java reward dialog had begun and the ROM dialog had yet to open.
The moving prizes also occupied different positions after the turn. The
recording establishes the doll award. Other prize payouts, exact graphics,
palette and audio timing have no equivalent end-to-end comparison here.
Marin's special turn at the crane remains unimplemented.

| Recording | SHA-256 |
|---|---|
| Combined route | `c8e579c658ef580f2dabb0d74614a49854d14aa6df0a1663d0930ea9dda3b96c` |
| Java frame trace | `dbda8660123ba03cd8c59f884e8e8b30c138d2336789091bfa1f30acb0ba5fc0` |
| PyBoy frame trace | `4830f1f2477d066eded451d3c2c3f86454c2ca015f75faa93589add8678acccf` |

## Trading the Yoshi Doll for the Ribbon

Append the [Papahl house inputs](../../tools/opening/papahl-ribbon-extension.tsv)
to the Trendy Game route. Both games start from fresh RAM. After a return visit
to the crane shop, Link approaches room $82 from the east, enters the right
door of the house ($10:$A6) and walks around the furniture to speak to Mamasha
from her left. The route uses two different movement rows on the way to the
house. Both games use the same controls inside.

| Checkpoint | Java | English DX v1.0 in PyBoy |
|---|---|---|
| 1586 | Offer open, Link at (30,64) | Offer open at (29,64) |
| 1588 | Ribbon presentation at (30,48) | Ribbon presentation at (29,51) |
| 1591 | Outside in $82 at (120,82), 36 health | Same position, 40 health |

At $18:4E76 the placed mother ($74) checks the current trade item. Accepting
the doll stores item 2 before opening $128. Closing that dialog spawns the
usual trading-item actor ($AF) for the Ribbon presentation and $129. Refusal
opens $127 and leaves item 1 in inventory. The mother draws two three-sprite
rectangles from the supplied ROM and switches between them as the frame counter
advances. [Original handler](../../LADX-Disassembly/src/code/entities/18_papahls_wife.asm).

A separate PyBoy run staged the house, inventory and starting position. It
observed $12B, $128 and $129 in order and finished with trade item 2. The
Java room test also checked refusal, the inventory change during $128 and the
$12C greeting after re-entry. The fresh captures verify passage through the
house and the item presentation. They do not establish frame or audio parity.
[Production-room test](../../java/src/test/java/linksawakening/app/TradeSequenceRomTest.java).

| Recording | SHA-256 |
|---|---|
| Combined route | `5699a68153a187833c80ee3c0dcbcdba1432d737db426a66d9a56951b60fa718` |
| Java frame trace | `c746b2b95b65d921e4abfe73c852bfd31a59ff70a085696138ed74262be70c1c` |
| PyBoy frame trace | `6454df0d236cb3a7b8616d4f18e70dc656c067cb61a809abc9fe46e6287d96a8` |

### From Papahl’s house to YipYip

Appending [these 14 input segments](../../tools/opening/yipyip-approach-extension.tsv)
to the Ribbon route takes Link from overworld room $82 to the annex in $A1.
At checkpoint 1605 Java and PyBoy both entered indoor room $12:$B2 at (80,124).
Java had 36 health and PyBoy had 40. YipYip’s position differed on entry,
at (72,80) in Java and (104,78) in PyBoy on develop revision `9e6cbedd`.
The recorded segment ends at the doorway before the trade.

### YipYip’s Dog Food exchange in the original game

The [nine further inputs](../../tools/opening/yipyip-trade-extension.tsv) complete
the trade from the annex doorway in the original English DX v1.0 game. The run
started from a fresh game. A read-only observer sampled the dialog and trade
item every frame inside the annex.

| Checkpoint | Capture frame | Observed change |
|---|---:|---|
| 1609 | 135223 | YipYip offers the exchange in dialog $181. Link still holds item 2, the Ribbon. |
| 1611 | 135746 | After acceptance, item 3, Dog Food, appears in inventory and dialog $183 opens. |
| 1612 | 135969 | The raised item opens dialog $182. It closes at frame 136119. |
| 1614 | 136810 | Link is back in overworld $A1 at (88,66) with 40 health. |

The inventory write and reward sequence follow
[YipYipState2Handler and YipYipState3Handler](../../LADX-Disassembly/src/code/entities/06_yip_yip.asm).
The initial ROM-only combined route SHA-256 was `1996c8bda5fad13673beda786bafbdd41b7dd4d08a62262a51bdfc0b370c2cf5`.
The PyBoy frame trace SHA-256 is `95446e7035ad3daddad0ea1a8d67f0dc6c70fac43996173f2300b692fd8848c8`.

## Bananas to stick at Kanalet Castle

Overworld room $7B places Kiki ($AD) and the stick pickup ($AF). Before this
change, the pickup already checked the bridge flag and handled the held-item
dialog. Kiki had no exchange handler, and the object loader left $D8/$D9/$DA
in the moat after loading a completed room. A second runtime created during
follower synchronization also lost the pickup's view of the saved flag.

The comparison used a user-supplied English DX v1.0 ROM (MD5
`07c211479386825042efb4ad31bb525f`). Java staged Link and the bananas in
the production room. PyBoy redirected the opening house exit to $7B, seeded
bananas and placed Link facing Kiki. Frame numbers below count from the
PyBoy talk input and include time spent advancing dialogs.

| Checkpoint | PyBoy frame | Java observation |
|---|---:|---|
| Offer and acceptance | 0, 305 | $165 offers the bananas. Refusing opens $161 and retains item 4. Accepting reaches $162. |
| Builders arrive | 519–711 | Seven helpers join Kiki. |
| Planks appear | 807, 871, 935 | The top-left BG tile becomes $0C in rows 1, 3, 2 of column 4. All three collision cells become $DB with the first draw. |
| Construction finishes | 1007, 1011 | Trade item 5 precedes the $163 completion dialog. Room bit $10 enables the placed stick, with exchanging set. |
| Stick collected | 1231, 1422 | Touch opens $164. After dismissal, exchanging clears and room bit $20 records collection. |

The PyBoy run walked north from ROM position (72,82) to $6B and returned
south. All three collision objects and all three deck tiles survived re-entry.
Java walked the same crossing without flippers, saved to temporary SRAM,
reopened the save, and crossed again. Kiki and the collected stick stayed
absent. The three physical cells are RAM offsets $D725/$D735/$D745. The
room loader reproduces them from status bit 4 using bank 00 at $3331–3345.
[Construction script](../../LADX-Disassembly/src/code/entities/07_kiki.asm)
and [production-room test](../../java/src/test/java/linksawakening/app/TradeSequenceRomTest.java).

The comparison covers dialog order, builder count, tile changes, collision,
pickup and persistence. Individual monkey trajectories, sprite pixels and
audio timing were not compared frame by frame. The handler requests the build
track and both jingles. Kiki's dialog sound override and the ROM's write to
the default-music latch remain unimplemented.

The focused trading and BowWow regressions cover 15 tests. The opening house
replay reached all 22 checkpoints and ended in $A2 at (88,82) with the shield.
Route SHA-256 was `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
Java frame trace SHA-256 was `58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

## Dog Food to Bananas from a fresh game

Append the [coastal route](../../tools/opening/sale-bananas-extension.tsv) after
YipYip’s exchange. In English DX v1.0, the 30 input segments take Link from
Mabe Village through Toronbo Shores into Sale’s house in $E3. He talks to
Sale across the counter, accepts the exchange and walks back out with 40 health
at (72,48) on checkpoint 1644. The recording uses buttons throughout.

| Capture frame | Original-ROM observation |
|---|---|
| 139482 | Sale opens the Dog Food offer, dialog $1C7. |
| 139899 | Accepting opens $1C8. Link still has Dog Food. |
| 140179 | Sale opens $1CA during the meal. |
| 140529 | The trade item changes from 3 to 4, Bananas. |
| 140618 | The raised Bananas open $1CB. |
| 140824 | Saved room $FE changes from $81 to $A1 after the presentation. |

The original [Sale handler](../../LADX-Disassembly/src/code/entities/19_bananas_schule_sale.asm)
writes the new inventory value before spawning the raised trading item.
The initial ROM-only combined route SHA-256 was `5007d6a9a260ca3deacc5a811cf61757c2856d63e934a5bc1772db6b2b537e7c`.
The PyBoy frame trace SHA-256 is `db31a884fa2a5458ff0390bbb8dd93cc43eb8f784aab20b6862232ff7109c7ed`.

## Ribbon to Dog Food in Mabe

Both indoor rooms place entity `$78`. Bank $06 uses room `$B2` for the annex
exchange. The pet in Madam MeowMeow's main house uses the bark dialog. The
wandering speed table and both sprite-pair tables are read from the supplied
English DX v1.0 ROM. [Bank 06 handler](../../LADX-Disassembly/src/code/entities/06_yip_yip.asm).

| Staged checkpoint | Java and PyBoy |
|---|---|
| Main house `$10:$A7`, Ribbon | The pet hops, turns toward Link and opens `$023`. The plain pair table at `$06:59A8` supplies its speaking poses. The Ribbon stays in inventory. |
| Annex `$12:$B2`, Yoshi Doll | A opens `$180`. The pet uses the plain pair table. |
| Annex, Ribbon, No | `$181 → $184`. The Ribbon remains and the held-item actor stays absent. |
| Annex, Ribbon, Yes | `$181 → $183 → $182`. Acceptance changes the trade byte to Dog Food (`$03`) and requests its tiles. After `$183` closes, `$AF` spawns at Link. The reward uses Link pose `$6C` and leaves the pet's mouth pose steady. Reward completion writes bit `$20` to indoor B room `$B2`. |
| Annex, Bananas | A opens `$180` and the pet still wears the ribbon, using table `$06:59C8`. Java exercised this after reloading the room with the trade's room flag already set. |

The Java test loaded the real rooms, staged the trade byte and placed Link
11 pixels right and below the pet, facing right. The PyBoy probe started
with fresh SRAM and redirected the opening-house exit to each target room.
It staged the same relative talk position and put Roc's Feather on A.
After two frames for the pet to set the NPC item-use context, A talked
without jumping. Java also tested the Feather on A. Both used ordinary
button input for the conversations. PyBoy read the bank 06 pair-table
pointer and variant at `RenderActiveEntitySpritesPair`; the Java checks
observed its selected ROM definition and animation state.
[Production-room tests](../../java/src/test/java/linksawakening/app/YipYipRomTest.java).

In the accepted PyBoy run, `$183` opened at frame 499, `$AF` appeared at
frame 611 at Link's position (65, 102), and `$182` opened at frame 700.
Frames are relative to the talk press and depend on dialog advance inputs.
The comparison covers actor and inventory state, sprite-pair selection
and dialog order. Exact wandering trajectories, full framebuffer and
audio timing remain unverified. The Java A-button gate covers equipped
items dispatched by the equipment controller. A fresh B press still swings the sword in talk range. Bank $00:$1327
then gates the held pose on the NPC context for either button. The Java
equipment test checks that holding B across the range boundary starts charging
and that releasing beside the NPC lowers a charged sword without a spin.

In PyBoy, Link and the B sword were staged next to the moving main-house pet.
With B held continuously, the swing ended at frame 14. The hold instruction
at $00:$1337 first ran at frame 103, after YipYip left talking range. Charge
reached 37 at frame 139. In the same room starting away from the pet, the
hold instruction ran at frame 15 and charge reached its maximum of 40.
A preliminary Java change renewed any held sword from idle and blocked the
Witch interaction after checkpoint 188. Limiting renewal to a hold suppressed
by NPC talk restored the full 1687-checkpoint prairie trace byte for byte.

The focused Gradle run passed all 40 tests, covering the two pet rooms,
existing trade and BowWow flows, warp entrances, dialog input, equipment
and session allocation. Spotless and exact ROM symbol checks passed.

The existing [opening house inputs](../../tools/opening/house-route.tsv)
completed all 22 checkpoints. Both runs ended in overworld `$A2` at
(88, 82) with the shield and 24 health. Java's state trace matched the
previous local Java capture byte for byte. The unmasked Java/PyBoy
RGB555 comparison matched eight checkpoints exactly, with a worst
difference of 356 pixels out of 23,040. This opening route does not visit
either pet.

| Recording | SHA-256 |
|---|---|
| Opening inputs | `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142` |
| Java opening state trace | `58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b` |
| PyBoy opening state trace | `56e6cb7f4c7958349df7df8a69d39739dcee7c1e3b6a5103c5a363c52da0e77f` |
| Staged PyBoy text trace | `5fd2bc0f53aab400230e8cc8e90a39541f2ec927524f0568476b4ab99028771a` |

## Fresh-game comparison through Sale’s doorway

With the placed YipYip handler on develop, Java and the ROM both leave the
annex at checkpoint 1614 in $A1 at (88,66) with Dog Food. At checkpoint
1613 the Java recording pulses A while walking left to finish a further
greeting. The ROM uses the original left input. The combined route through
the annex exit now has SHA-256 `705f5c8224219c25125c160f1189e6e1c71dc01a1eb5e9682b060dc542e69307`.
The Java frame trace SHA-256 is `48a2dd5b868293f77c3b78ddb680e543b96a723fb8ba3f7449f1a2ac85e89be2`.

The first 25 coastal segments then take both games to indoor room $10:$FE at
(80,124), checkpoint 1639. Java arrived with 36 health and the ROM with 40.
A read-only inventory inspection in Java confirmed trade item 3 on entry.
The updated route including all 30 coastal segments has SHA-256
`a868b044c7c3322a464e7dcdd3400327164886ec847fcf351d001c3919b943bd`.

## Sale’s beach-house exchange

The English DX v1.0 ROM matched MD5 `07c211479386825042efb4ad31bb525f`.
Hold Up from ROM coordinates (72, 48) in overworld $E3 to use the beach
door. Both Java and PyBoy follow the $10:$FE warp and load Sale at (120, 64).
The Java test stages Link at (120, 78) facing Up and gives him Dog Food.
It drives the conversation, choice, reward and inventory through ordinary
button input. [Beach-house room](../../LADX-Disassembly/src/data/rooms/indoors_b.asm) ·
[Production-room tests](../../java/src/test/java/linksawakening/app/SaleTradeRomTest.java)

| Checkpoint | Dialog and trade state observed in Java and PyBoy |
|---|---|
| No Dog Food | $1C6. The original trade item stays in inventory. |
| Refuse the offer | $1C7 → $1C9. Dog Food remains and Sale can offer again. |
| Accept the offer | $1C7 → $1C8, then the can launches at (118, 64). Dog Food remains through $1CA. |
| Receive the reward | Bananas replace Dog Food after $1CA closes. Entity $AF presents the item with $1CB. |
| Finish the reward | The saved room byte gains $20 after $1CB closes. An immediate conversation opens $1CC. With the completion bit loaded into live room status, Sale opens $1CD. |

The [bank $19 handler](../../LADX-Disassembly/src/code/entities/19_bananas_schule_sale.asm)
starts a $C0 countdown when the accepted reply closes. At $08, it opens
$1CA and decrements the counter to $07. The counter pauses for the dialog
and finishes before the trade byte changes from 3 to 4. The
[bank $07 reward handler](../../LADX-Disassembly/src/code/entities/07_tradingitem.asm)
writes only the saved room byte after the item presentation. The Java
test checks the saved bit during and after the reward, movement and inventory
lockout during the handoff, the changed dialog after a room reload, and
inventory access when the sequence has finished. The first inventory
reopen check sampled at frame 48 during the fade. It now uses the existing
session check’s 60-frame allowance. All 65 focused regressions passed.

The PyBoy 2.8.1 probe used fresh in-memory SRAM and redirected the starting
house exit to $E3 at (72, 48). It entered $FE with Up and staged the same
talk position and facing. The accepted run advanced open dialogs with
A pulses every 14 frames. From the initial talk input, frame 471 launched
the can, 655 opened $1CA, 953 wrote Bananas and spawned $AF, 1042 opened
$1CB, and 1226 set the saved flag. A further talk input opened $1CC
without a room reload. A staged live room flag selected $1CD in the
separate follow-up probe. These absolute frame numbers reflect the probe's
dialog inputs.

The RGB555 comparison used matching presentation phases and excluded the
HUD. The idle seller and shelf crop matched at all 2,170 pixels, and the
held Bananas and seller crop matched at all 2,220 pixels. PyBoy staged
the current trade tiles from the ROM at OBJ tile $9A, matching the upload
that follows the preceding trade. The best sampled can-toss crop still
differed at 31 of 1,408 pixels. Exact animation cadence and audio timing
remain unverified. The independent $CD branches for the outdoor
decorations and the alternate indoor actor are outside this exchange.

The opening house replay completed all 22 checkpoints in both runtimes,
ending outside in $A2 at (88, 82) with the shield. At checkpoint 21,
Java had X=75 and PyBoy had X=76. The unmasked opening framebuffer
comparison matched 8 of 22 checkpoints, with a maximum difference of
356 pixels. The accepted exchange comparisons above use the staged room
checkpoints.

| Recording | SHA-256 |
|---|---|
| [Opening route](../../tools/opening/house-route.tsv) | `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142` |
| Java opening frame trace | `58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b` |
| PyBoy opening frame trace | `56e6cb7f4c7958349df7df8a69d39739dcee7c1e3b6a5103c5a363c52da0e77f` |
| PyBoy staged exchange log | `354ecc83b419455b4834cf834f622731af3055f19921827a5acace11ad7a34e5` |

## Tarin’s stick-to-honeycomb exchange

PyBoy ran the English DX v1.0 ROM from a fresh game. The opening house
exit was redirected to overworld $87 with trade item 5 and the third
instrument collected. Link was positioned below Tarin for the A-button
interaction. Both actors came from the room entity stream. Java used the
same prerequisites and production room loader.

| Checkpoint | PyBoy and Java observations |
|---|---|
| Refuse, then talk again | $1C0 offers the stick. Refusal opens $1C2 and retains item 5 with exchange byte 0. Tarin offers again. |
| Accept | Item 5 remains held. The exchange byte becomes 2 and room bit $40 is set. |
| Strike and chase | Tarin reaches (93,70). Five bees join the circling bee. The swarm follows Tarin west and the hive falls to (80,72). |
| Return before pickup | Tarin stays absent. The fallen comb is available. |
| Touch and return again | Contact changes the trade item to 6, clears the exchange byte and starts the held-item sequence. Dialog $1C1 precedes the room bit $20 write. Both actors stay absent on return. |

PyBoy crossed west into $86 and back with directional inputs before and after
collection. The observed $87 saved byte progressed from $80 to $C0 to $E0.
Java reloaded $87 through the gameplay teleport and also checked that Tarin
was absent before the third instrument. The comparison covers gameplay
checkpoints. Individual sprite pixels, bee trajectories and audio timing
were outside the comparison.

The opening house replay matched the existing 22-checkpoint Java trace and
ended in $A2 at (88,82) with the shield. Route SHA-256
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`,
trace SHA-256 `58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

### Fresh Java pickup after the Bell

On local develop at `f0884dc8`, the [fresh Bell exit](key-cavern-fresh-handoff.md#fresh-file-return-from-the-bell)
ends in $B5 with the stick earned at Kiki’s bridge. Append the
[36 controller segments](../../tools/key-cavern/fresh-honeycomb-java.tsv)
to that full input. Equip Roc’s Feather on B, jump the gaps in $B6 and
$B7, and cross $A7, $A8 and $98. Take the stairs west into $97 and
enter Tarin’s room from the south.

```sh
cat "$out/java-bell-exit.tsv" tools/key-cavern/fresh-honeycomb-java.tsv > "$out/java-honeycomb.tsv"
(cd java && ./gradlew captureOpeningRoute -PopeningAllowContinue=true \
  -PopeningRoute="$out/java-honeycomb.tsv" -PopeningOutput="$out/java-honeycomb")
```

The stock Java capture and a read-only inspection of the same controller
replay give these checkpoints. The stock run uses the English DX v1.0 ROM
and starts a new game. It completes 3,757 checkpoints over 234,594 frames.
The first 231,697 frame rows match the verified Bell exit trace byte for
byte.

| Checkpoint | Fresh Java observation |
| ---: | --- |
| 3748 | Enter $87 with the stick (item 5), exchange byte 0 and room status $80. Tarin and the hanging hive are present. |
| 3751 | A opens Tarin’s offer from (96,104). |
| 3752 | Accepting leaves item 5 held, sets exchange byte 2 and changes room status to $C0. |
| 3753 | Tarin and the bees are gone. The fallen comb is at (80,72). |
| 3755 | Contact at Link’s position (80,78) starts the held-item sequence. The trade slot becomes item 6 and the exchange byte clears. |
| 3757 | The honeycomb dialog is dismissed and the award settles with room status $E0. Link has 48 health. |

The staged Java and PyBoy comparison above covers the same offer,
acceptance, comb drop and pickup transitions. The fresh run stops after
the award sequence in $87. Refusal, room re-entry and the swarm’s timing
are covered separately by the staged evidence.

| Recording | SHA-256 |
| --- | --- |
| Honeycomb suffix | `29df819268b640fa4a1ed73776a66071c2d8c069466fbfbcf0454614c35f383d` |
| Full controller input | `9d37488639ab3601d7bdb9dae41d8f3bdce7d04373579775c79bd4d66a80118c` |
| Full Java frame trace | `fd9749047aa1685441ffde6a048689ba38c32ff6638721f42238fcef9a9a2939` |

### Fresh Java trade for the Pineapple

From local develop at `cdcb7a89`, append the
[74 controller segments](../../tools/key-cavern/fresh-pineapple-java.tsv)
to the full Honeycomb input above. The recording leaves $87 west through
$86 and loops through Ukuku Prairie to reach $AA via $88, $89, $99 and
$A9. Link cuts the bush over the stairs in $AA, walks from $11:$D0 to
$11:$D1, and uses the earned Pegasus Boots to break the rocks. From the
$AB exit, he walks south through $BB and $CB, then through $CC and $DC to
the chef’s door in $DD.

```sh
cat "$out/java-honeycomb.tsv" tools/key-cavern/fresh-pineapple-java.tsv > "$out/java-pineapple.tsv"
(cd java && ./gradlew captureOpeningRoute -PopeningAllowContinue=true \
  -PopeningRoute="$out/java-pineapple.tsv" -PopeningOutput="$out/java-pineapple")
```

The stock capture starts a new game with English DX v1.0 and uses
controller input throughout. It completed 3,831 checkpoints over 242,815
frames. The first 234,594 frame rows matched the verified Honeycomb trace
byte for byte. Read-only inspection of the same inputs checks the trade
slot and the saved room byte.

| Checkpoint | Fresh Java observation |
| ---: | --- |
| 3757 | In $87 with the earned Honeycomb (item $06) and 48 health. |
| 3803 | Enter $11:$D0 via the stairs in $AA at (40,64). |
| 3808 | Exit the passage in $AB with the Honeycomb still held. |
| 3824 | Enter the chef’s house ($10:$D7) via the door in $DD. The chef ($B5) is at (88,48). |
| 3827 | Talk to the chef from (76,72) and open the exchange offer. |
| 3829 | Item $07 and held-item actor $AF are present during the Pineapple reward dialog. |
| 3831 | The reward has settled. $AF is gone, the exchange byte is zero and the saved room byte has changed from $81 to $A1. Link has 12 health and the chef’s follow-up dialog is open. |

Separate staged PyBoy runs with English DX v1.0 verified the bush stairs
and Boots dash through the passage, and then the walk from $DD into the
chef’s house and the exchange from (76,72). In the chef trial the
dialog sequence was $1CF, $1D0, $1D2, the trade slot became $07 and the
saved room byte became $A1. The existing
[staged Java test](../../java/src/test/java/linksawakening/app/TradeSequenceRomTest.java)
also checks refusal and confirms the room flag after the follow-up dialog.
That focused ROM-enabled test passed.
The PyBoy runs staged their starting room and inventory.
Fresh end-to-end ROM travel, frame-aligned audiovisual parity and travel
after the award remain unverified.

| Recording | SHA-256 |
| --- | --- |
| Pineapple suffix | `1349d6d3f0cffe5ea19ab9cbbe3a88fd2b67aea0064900d4518bd3504a7aa67a` |
| Full controller input | `3a9f1f28790f654fd4c8e1e1cfe93205808817cb8f04ab35ad45ce3be8d64d85` |
| Full Java frame trace | `35e377d2fecbd38ba545af124b50c5b0e13a64f82e18b5cea012a78aa41d8774` |

## From Sale’s house to Ukuku Prairie

On integrated develop, the fresh Java route completes Sale’s exchange with the
same inputs as the original game. Both leave the house with Bananas at (72,48)
in $E3 on checkpoint 1644. A read-only Java inventory inspection found item
3 during the initial dialog and item 4 at checkpoint 1642 after the meal.

The [43 return segments](../../tools/opening/ukuku-prairie-extension.tsv) follow
the shore west and climb back through Mabe Village. In $94, Link uses the Power
Bracelet to pull a boulder east of the village out of the path. Both games
carry it to (113,42) at checkpoint 1685 and throw it before crossing east. In
$95 at checkpoint 1687, Java has (10,42) and 28 health, and the original ROM
has (11,42) and 40 health. Both replays start from a fresh game.

| Recording through checkpoint 1687 | SHA-256 |
|---|---|
| Combined route | `6e317e1a1589cc8285fd4da32d728a023e036e255a10ad0ba992b648cdfd7719` |
| Java frame trace | `91bc427ea64e0244d368d91ea74111a3af5556d1945f04479d2790fd936c3a10` |
| PyBoy frame trace | `86dccd6217b59173c0b82eb7c4cd0923f2a7b04baa2609bae587c5c17eb4ede7` |

## Fresh crossing of Kiki’s bridge

Append the [43 bridge segments](../../tools/opening/kiki-bridge-extension.tsv)
to the checkpoint 1687 Ukuku Prairie recording above. Java and PyBoy 2.8.1
each replayed the combined route from a new game. The suffix uses the same
button and target columns on both engines. The prefix retains its recorded
engine-specific controls.

From $95, walk south through $A5 and $B5, turn east from $C5 to $C6, and
follow the southern path across $D6 to $D7. The eastern side of $D7 leads
north through $C7 and $B7 to $A7. Turn east to $A8, north through $98 to
$88, then east into $89. From there, go north to $79 and east through $7A
to Kiki in $7B. At the south bank, line up at (72,112) and face north.

| Checkpoint | Fresh Java and original-ROM observations |
|---:|---|
| 1722 | Enter $7B with Bananas (item 4). The three bridge cells are $D8/$D9/$DA. |
| 1726 | A opens Kiki’s offer. The ROM dialog is $165. |
| 1727 | After accepting and advancing the dialogs, all three collision cells are $DB. The trade slot holds item 5, room $7B status is $90 and the exchange flag is 1. |
| 1728 | Walking north triggers the placed stick’s pickup dialog at (72,58) on both engines. The ROM dialog is $164. |
| 1729 | After dismissal, the stick remains in the trade slot, $7B status is $B0 and the exchange flag is 0. |
| 1730 | Walking north enters $6B. Java finishes at (72,128) with 28 health. The ROM finishes at (72,127) with 36 health. |

Room staging was used separately to inspect the ROM’s terrain while planning
the southern path. Both final captures walked every room with the recorded
inputs. The [staged Kiki comparison](#bananas-to-stick-at-kanalet-castle)
covers refusal and bridge persistence after re-entry.

| Recording | SHA-256 |
|---|---|
| Bridge suffix | `575352857e17e20b0dbb112d78250ec793e94dfe8e276971ca6d207c0dd11ea0` |
| Combined input through 1730 | `85434dc5be7e7284b53c8c42b3dcd8f674f73bc052da1ecad70e82d62a03e31e` |
| Java frame trace | `9bb1309badd91bc04b303ec571766bfbd2ab3f3a995cd1be06a32744b8e2740f` |
| PyBoy frame trace | `8a99f508a733a23101870891fe09e652772db65a51c722749b5594d49e651392` |

The focused Java bridge construction, pickup and persistence test passed.
The 22-checkpoint opening-house regression reproduced Java frame trace
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

## Grandma Ulrira’s Broom for the Fishing Hook

Overworld room $B1 places entity $75 at (120,96). Room $CD places the same
type at (104,96). On first dispatch, Grandma keeps the $B1 placement until
bit $02 of instrument 5 is set, then keeps the $CD placement. Before the
Broom she uses $15A in Mabe and $15B in Animal Village. The Broom opens
$15C in either location. A kidnapped BowWow takes precedence and opens
$178. The Hook and later items select $15F. [Bank 18 handler](../../LADX-Disassembly/src/code/entities/18_grandma_ulrira.asm).

The original-game comparison used fresh SRAM in PyBoy with the user-supplied
English DX v1.0 ROM (MD5 `07c211479386825042efb4ad31bb525f`). It seeded
the story bytes and redirected the opening-house door to the left of each
placement. All conversation, movement and re-entry after arrival used buttons.
Refusing in $B1 opened $159 and retained the Broom. The accepted $CD trace
counted frames from the A press, with dialog advance every 14 frames.

| PyBoy frame | Original-game observation |
|---:|---|
| 0 | Offer $15C opens with Broom $0A. |
| 247 | Consent sets exchanging to 1. The trade slot still holds the Broom. |
| 375 | After 128 ticks, the trade slot becomes Hook $0B and $15D opens. A Start press during the wait leaves the countdown running. |
| 667 | Closing $15D clears exchanging and creates the trading-item actor $AF. |
| 756 | The held Hook opens $15E. |
| 1016 | The item disappears and the saved room byte for $CD gains bit $20. |

A read-only probe at the pair renderer saw Grandma’s body tables $18:4CFB
and $18:4D07 at the placed position. During the exchange it saw the item
pair $18:4D13 at (100,82), four pixels left and fourteen above her. Link
walked south into $DD, returned north to $CD, and heard $15F.

The Java room tests cover both placements and greetings, the kidnapped
branch, refusal followed by consent, the 127th and 128th countdown ticks,
the held item, room completion and the same walk out and back. A separate
staged entry above the raft in $0F:$F5 retained the earned Hook. Link landed,
faced the fisherman and completed $1E8 → $1E9 → $1EB → $1EC with button
input. The test ended with Necklace $0C and bit $20 in indoor B room $F5.
Travel from Animal Village to the raft, the photographer cameo, and
frame-by-frame pixel and audio parity are outside this comparison.
[Gameplay checks](../../java/src/test/java/linksawakening/app/GrandmaUlriraRomTest.java).

The opening house replay reached all 22 checkpoints, ending in $A2 at
(88,82) with the shield and 24 health. Its input SHA-256 was
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
The Java state trace SHA-256 matched the previous opening capture at
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

## Christine’s Hibiscus for the Letter

Indoor B room $D9 places the shared Mr. Write actor ($76). Its bank $03
initializer shifts X by eight, placing Christine at (112,80), and selects
track $37 when Link owns a sword. Her bank $18 handler draws four body
sprites and a pair at offset (+24,+8). It switches the pair when the trade
slot reaches the Letter. [Initialization](../../LADX-Disassembly/src/code/entities/bank3.asm)
and [exchange handler](../../LADX-Disassembly/src/code/entities/18_mr_write.asm).

The Java gameplay test stages the Hibiscus, sword and Link at (40,80) in
overworld $CD. The PyBoy run used English DX v1.0 with fresh SRAM, seeded
the Hibiscus and redirected the opening-house exit to the same position.
From there, both used Up to enter $10:$D9, walked up and right to Christine,
refused, spoke again, accepted and completed the reward using buttons.
The separate Java check for the earlier-item greeting ($166) stages an
indoor position and a Pineapple. [Production-room checks](../../java/src/test/java/linksawakening/app/ChristineTradeRomTest.java).

| Checkpoint | Observed in Java and PyBoy |
|---|---|
| Refuse | $167 → $169. Link keeps the Hibiscus and can ask again. |
| Accept | $167 → $168. Link still has the Hibiscus during the reply. |
| Receive | After the reply closes, the trade slot becomes $09 and actor $AF presents the Letter with $16A. |
| Finish | After $16A closes, $AF disappears and saved room $D9 gains bit $20. Facing Christine and pressing A opens $16B. |

With dialogue advances pulsed every 14 frames, the accepted PyBoy run
wrote the Letter and spawned $AF at frame 723 from the talk input, opened
$16A at 812, and changed the saved room byte from $81 to $A1 at 960.
The exchange byte stayed zero. RGB555 comparisons of Christine’s 16×32
body at screen (104,64) and the 16×16 decoration at (128,72) matched all
768 pixels at each of two facing-left checkpoints, before and after the
trade. The decoration changed at 88 pixels. These samples cover Christine
and the decoration. The other room resident, full-room animation, audio
timing and a fresh route from Papahl were outside the comparison.

The separate Java opening replay completed 22 checkpoints and ended in
$A2 at (88,82) with the shield and 24 health. Input SHA-256 was
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
The Java state trace matched the existing opening baseline at
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.

## Mr. Write’s Letter for the Broom

Both runs staged Link outside the house in overworld $30 at (120,52) with
the Letter ($09). Java used the debug session with the production room loader.
PyBoy 2.8.1 used English DX v1.0 and fresh in-memory SRAM, seeded the Letter,
cleared the opening-room actors and redirected its exit to $30. From the
exterior onward both used buttons, including the real door, the approach
to the desk, and the walk out and back. Dialog advancement and choice
selection were automated. PyBoy restored the staged encounter to exercise
direct acceptance separately.

| Checkpoint | Java and original ROM |
|---|---|
| Enter and talk | Map $10, room $A8 loads entity $76 at (80,64), including its initializer’s eight-pixel X shift. Facing up and pressing A opens $134. |
| Open the Letter | The full-screen photograph stays visible until dismissed. B and Start each returned to the room and opened offer $135. |
| Refuse | The second choice opens $137 with the Letter still held. Refusing again repeats $137. |
| Accept | The first choice at either $135 or $137 awards Broom $0A. The held-item dialog is $136. The saved indoor B room byte gains bit $20 after that dialog closes. |
| Talk again | In the same visit Mr. Write says $138. Walking out into $30 and back through the door loads his return dialog $139 with the Broom still held. |

The settled 160×144 photograph matched across the entire framebuffer.
SHA-256 of the row-major RGB channels reduced to five bits each was
`1a506781c28f7957695aa53a19a5c42b9761f9589440ede55a7ffc78b96f752f`.
The Java test compares the rendered frame to this PyBoy digest. Graphics,
map, attributes and palettes come from the supplied ROM. Fade timing,
room-wide sprite parity and audio were outside the comparison.
[Java interaction test](../../java/src/test/java/linksawakening/app/MrWriteTradeRomTest.java).

The separate fresh opening replay reached all 22 checkpoints in Java and
PyBoy, ending in $A2 at (88,82) with the shield and 24 health. Route SHA-256
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`,
Java trace `58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`,
PyBoy trace `56e6cb7f4c7958349df7df8a69d39739dcee7c1e3b6a5103c5a363c52da0e77f`.
Fresh travel to Mr. Write and acquisition of the incoming Letter were outside
the route.

After integrating Christine and Mr. Write, the shared trade interaction reserves A
while Link faces a nearby speaker. Replaying the fresh bridge route with this input
handling reached checkpoint 1730 in room $6B at (72,128) with 28 health. The Java
frame trace SHA-256 is `23f1262b7e170deb8556c95905d28df664b2aaac3b413bb1ab1a0129a4ad6b99`.
The earlier Java trace had SHA-256
`9bb1309badd91bc04b303ec571766bfbd2ab3f3a995cd1be06a32744b8e2740f`
and reached the same checkpoint with the same position and health.

## Goriya's boomerang exchange

The beach wall in overworld room $F4 opens under a bomb. Its doorway enters
$1F:$F5. At $00:318F–31A3 the Magnifying Lens selects `IndoorsAF5Alt`,
including the counter at cells $24 and $25. The bank 19 masked mimic handler
branches to the trader on map $1F. At $19:45EC–45FB the trader disappears
without the Lens or while the previous trade pickup is still in progress.

At $19:4626–4690, facing Goriya and pressing A opens the offer. $19:4690–46E6
checks the B-button slot. Accepting a shovel writes its ID to the saved byte
$DB7D and puts the boomerang on B. $19:46E7–472A searches the 12 inventory slots
when returning the item. $19:4747–4795 presents the reward and opens its dialog
when the 128-tick countdown reaches 8.

| Staged English DX v1.0 check | Java and PyBoy outcome |
| --- | --- |
| Bomb the beach wall and walk through | The wall changed from $BA to $E1. Link entered $F5, found the counter and opened $221 by facing Goriya and pressing A. |
| Decline the offer | Dialog $223. The equipped item stayed in place. |
| Offer the sword | Dialog $227. The sword stayed on B. |
| Offer the shovel | B changed from $0B to $0D and $DB7D became $0B. The reward dialog was $224. |
| Return a boomerang stored in slot 5 | The return offer was $225. Slot 5 received the shovel, $DB7D became $0D and the reward dialog was $226. |

The PyBoy beach check redirected the opening-house exit to $F4 at (24,52)
with three bombs and the Lens. Up for 24 frames, B, retreat down, and right
to X=25 lined Link up with the entrance. Inside, six frames right and 67
up reached (76,64) facing the counter. The separate PyBoy transaction checks
placed Link 22 pixels south of Goriya. After Link accepted, the reward dialog
appeared 120 frames after the inventory writes on both exchanges.
The Java transaction threw the acquired boomerang with B, moved it to
slot 5 and reopened the save from disk before trading back.
[Production gameplay tests](../../java/src/test/java/linksawakening/app/GoriyaTradeRomTest.java)

The 22-checkpoint house route (SHA-256
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`)
ended at (88,82) in $A2 with the shield and 24 health. Its Java frame trace
matched `58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.
Fresh travel from the mermaid statue to the beach and frame-aligned audiovisual
comparisons remain unverified.
