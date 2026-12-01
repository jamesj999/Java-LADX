# Mabe Town Tool Shop theft

The shop entrance in overworld room `$93` leads to map `$0E`, room `$A1`, at
`($50,$7C)`. Its south door returns Link to `$93` at `($48,$62)`.

| Event | Disassembly | Java and PyBoy observations |
| --- | --- | --- |
| Seen with merchandise | Bank 04 samples the direction every frame without a sword, or when `hFrameCounter & $5F == 0` with a sword. At `04:78AF`, left and down stop Link in default motion at Y ≥ `$7B`. | The owner saw Link carry the shovel toward the exit. Link stayed inside at Y `$79` with the shovel in hand and dialog `$2F`. |
| Unseen exit | `00:1870–1896` calls the bank 04 award table at `04:7A5F`, increments `$DB46` and `$DB6E`, and sets photo bit 6. `00:1A12–1A20` opens dialog `$36`. | With the owner looking up, Link walked through the door. He owned the shovel outside. His 37 rupees and zero debit were intact. Both flags became 1. |
| Return | `04:77F8–7838` moves the owner to `($50,$40)` and walks Link to Y `$74`. `04:7AED–7B53` starts the beam after `$38`, clears medicine, writes `$FF` to the health debit and waits for both zero health and an expired `$C0` countdown. | Link could not walk out during the beam. Health reached zero before pass-out. The pending flag cleared and the thief flag stayed at 1. Continue returned Link to a stocked shop with the bow on the first shelf. |
| Name and ordinary sales | The name-token printer selects the thief string at `00:25F3–2608`. Purchases call the same award table after the bank 04 checks and debit. | Java exercised the configured dialog printer after Continue. PyBoy substituted a name-bearing dialog ID at the normal greeting's open call and observed the five decoded letters, **THIEF**. The file-name bytes stayed intact. Buying a shield reduced the remaining 37 rupees to 17. |

## Reproduction and scope

Run the ROM-backed `ShopPurchaseRomTest` from `java/` and
`python tools/shop/theft.py /path/to/azle.gbc` from the repository root.
The staged tests position Link at the shelf and on either approach to the
door. Button input drives item pickup, both exit attempts, re-entry, dialog
advance, death and Continue. The Java test also round-trips the pending flag,
thief count and photo byte through the SRAM codec. Its three ordinary-purchase
cases exercise all six reachable merchandise types.

The local emulator was PyBoy 2.8.1 with English DX v1.0 ROM MD5
`07c211479386825042efb4ad31bb525f`. The shop comparison covers dialog,
positions, inventory, wallet, flags, countdown milestones and the death
outcome. The beam uses the ROM object palette, alternating background palettes
and bank 18 sprite lists. Its individual pixels and audio waveform were not
compared.

The separate controls-only opening replay used `tools/opening/house-route.tsv`,
SHA-256 `e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.
Both runs completed 22 checkpoints, finishing in `$A2` at (88,82) with the
shield and 24 health. The Java state trace SHA-256 was
`58565839226a6f7532af1d267747c7be3566ebfb92b4a4e7873480fe4526332b`.
Eight checkpoint images matched exactly at RGB555 precision. The largest
difference was 356 of 23,040 pixels at the house exit.

The ROM-enabled Gradle `spotlessApply check` passed with 3,238 tests passed
and one skipped. An initial save regression exposed a write that replaced the
existing photo byte. The corrected write preserves previously collected
photos and the original regression passes. A separate test-only commit
replaced wildcard imports in two trade tests to satisfy the existing
explicit-import check.
