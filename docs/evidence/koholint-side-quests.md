# Crazy Tracy and Mad Batter

Crazy Tracy is entity `$7B` in indoor map/room `$0E/$AD`. The entrance is in overworld room `$45`. The entrance, interior and entity list are at `09:57B9`, `0B:67FC` and `16:5009`. The handler reads the head and body OAM at `06:5E63` and the medicine OAM at `06:5E93`.

- The greeting (`06:5F30`, dialog `$017`) latches bit 0 of `wPieceOfPowerKillCount` (`$D415`). The second interaction offers dialogs `$018/$019` for the even/odd prices of 28/42. It uses `$01C` when `wHasMedicine` (`$DB0D`) is already set.
- The sale handler (`06:5F91`) uses `$01B` for insufficient funds and `$01D` for a declined offer. `wPurchasedMedicineCount` (`$DB75`) wraps modulo eight. At count seven, the quote still follows kill parity, but the price table (`06:5F89`) charges 7 after discount dialog `$01E`. A sale sets medicine and opens `$01A`, starts the `$20`-tick item pose and requests the treasure jingle. The bonus handler (`06:6025`) queues a full heal and opens `$19A` if Link is injured.
- The lethal damage path (`02:63A3–63BC`) tests `wHealth` (`$DB5A`) and consumes one medicine, sets one heart immediately, queues another 16 hearts of healing and sets invincibility to `$A0`. The test drives this path with enemy contact after saving and restoring medicine.

The three Mad Batter entrances use map `$1F`. Forest overworld room `$52` enters `$E1` (`09:5AE2` → `0A:726E`), the bay's `$E6` enters `$E0` (`1A:5836` → `0A:7215`), and the mountains' `$04` enters `$E2` (`09:438B` → `0A:72C1`). All three interior entity lists share `16:4C46` and place entity `$CA` at column four, row three.

- Powder collision (`03:7668–767F`, from the sprinkle handler at `18:7966`) wakes the dormant entity. The scene reads OAM at `18:5090`, `18:50BB` and `18:5110`, with background flash palettes from `24:7A77`.
- Every cave begins with the same offer order in `18:4F90–4FC4`. After dialog `$0E1`, it offers powder, bombs or arrows (`$0E2–$0E4`), skipping completed upgrades. Declining advances to the next available offer.
- At `18:5004–5051`, the scene opens `$0E5`, writes capacities of 40/60/60 to `$DB76–$DB78` and refills the selected ammunition (`$DB4C` powder, `$DB4D` bombs, `$DB45` arrows). The powder upgrade restores the inventory item and clears toadstool ownership. After departure it sets the room's `$20` bit (`18:5076`, `18:7FB9`).

The [headless session tests](../../java/src/test/java/linksawakening/app/CrazyTracyAndMadBatterTest.java) load rooms and dialogs from `$ROM`, use gameplay buttons to select offers and sprinkle powder, write and reopen SRAM, and check inventory quantities and the three room flags. They stage room entry and initial resources directly. No emulator frame comparison was performed.
