# Mabe Village shared engine changes

This branch adds buffered rupee debits and preserves a confirmed dialog choice
through the closing animation.

## Source checks

- `UpdateRupeesCount` at `02:6209` runs on even frames with an empty
  draw-command buffer. The delay advances only on those frames. Credits run
  before debits. Both use the wave-channel request `$05`.
- The debit buffer is binary and the displayed count is decimal in Java.
  On an eligible tick, a zero count leaves the display alone and drains the
  buffer by one step. A debit step larger than a positive count clears both.
  The original calculates the step in an 8-bit accumulator before capping it
  at nine. For example, the step goes from one at a buffer of 8192 to zero
  at 8191. A credit reaching exactly 999 retains its remaining buffer until
  the next credit step overflows the count.
- The shop's affordability check at `04:7A18–7A20` compares the price against
  the displayed count. The Java wallet exposes that count independently of the
  queued debit and leaves purchase decisions to its callers.
- The main save range is `$D800–$DB7F`. The displayed count at `$DB5D–$DB5E`
  falls inside it. The two buffers at `$DB8F–$DB92` and the delay at `$C3CE`
  are outside the main and DX ranges. The original load at `01:5332–533B`
  explicitly clears both buffers. Java uses the existing save format and
  clears the pending wallet state during load, initialization, and debug edits.
- The choice handler at `00:2793` dispatches A to `UpdateDialogState`. It
  sets the closing state `$0E` and leaves `wDialogAskSelectionIndex` intact.
  Java now leaves the choice prompt as soon as it starts to close.

## Verification

The ROM-free tests cover the debit cadence, pending draw gate, wave request,
credit-before-debit order, zero balance, underflow, accumulator overflow,
save round-trip, and the dialog's closing state. The `@RequiresRom` headless
test loads the Tool Shop through the production room loader (map `$10`, room
`$A1`). It injects the wallet balance, debit, dialog prompt, and frame parity,
then sends normal button edges and checks the count and confirmed choice.

`spotlessApply` passed. The focused run had 49 passes, zero failures, and
zero skips. The full ROM-enabled `./gradlew test` run had 3,125 passes,
zero failures, and one skip for the opt-in live OpenAL test.

PyBoy 2.8.1 ran the unmodified English DX 1.0 routines from ROM
MD5 `07c211479386825042efb4ad31bb525f`. The local probe injected the program
counter, return address, bank, and WRAM or HRAM inputs. A return breakpoint
captured the outputs. Ten wallet calls checked odd-frame and pending-draw
gating, delay, BCD borrow, zero balance, underflow, simultaneous credits and
debits, and the 8-bit step wrap. Three dialog dispatches checked directional
selection, A priority in the ROM, and retention of the index in state `$0E`.
The Java test exercises successive button edges. These were routine-level
state checks with no frame, audio, or end-to-end route comparison.

## Remaining work

All requested entity handlers remain unregistered: `$4D`, `$4F`, `$54`,
`$7B`, `$76`, `$85`, `$78`, `$70`, `$73`, `$75`, `$74`, `$80`,
`$C0`, and `$44`. Purchases, stealing, minigames, resident dialog routing,
quest rewards, and their save flags and music remain unverified.

The gameplay resource phase uses the existing dialog tile-transfer signal for
pending draw commands. The engine's HUD uses live count rendering, so there
is no shared hardware-style draw queue for every source of BG updates.
