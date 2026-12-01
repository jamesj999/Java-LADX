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
