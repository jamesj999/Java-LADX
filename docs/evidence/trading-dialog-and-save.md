# Trading dialog and save groundwork

The shared dialog controller now queues `DIALOG_BREAK` once when a choice
appears and preserves the confirmed selection through the closing animation.
The existing entity frame input continues to carry that selection. The source
reference is bank `$00`'s `DialogChoiceHandler` in `code/home/dialog.asm`,
which exits the choice state when A is pressed.

The ROM-free `DialogControllerTest` exercises an ordinary choice and its timed
close. The ROM-backed `SaveRoundTripTest` seeds a nonzero trade-slot value in
the live player state and checks it in the written save and after starting a
fresh game session. Both the gameplay save paths and the game-over save paths
are covered. The injected slot value gives evidence for persistence only.
With `LA_ROM` set to the English DX v1.0 ROM, `./gradlew spotlessApply`
and the 31 focused tests passed. The full `./gradlew test` run reported
3,119 passed, zero failed, and one opt-in live audio test skipped.

## Existing code and source audit

The existing quest inventory reads the trade slot from player progression.
`SaveSlotCodec` and `PlayerSaveLoader` already write and restore that field.
The source reads and writes `wTradeSequenceItem`. In Java, player
initialization, save loading, and the debug menu update the live field.

The bank `$18` `PapahlsWifeEntityHandler` awards the ribbon. Java's
`MadamMeowmeowHandler` concerns BowWow's return and healing. Richard's bank
`$06` handler and its Java counterpart concern Golden Leaves and dungeon
access. The bank `$05` Witch and its Java counterpart handle the separate
toadstool and powder exchange. `MrWriteEntityHandler` in bank `$18` contains
both the letter and broom branches for Christine and Mr. Write respectively.

The trading chain, NPC interactions, capacity upgrades, and trade-specific
item-get presentation remain open. Verification used Java tests and static
source inspection.
