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
