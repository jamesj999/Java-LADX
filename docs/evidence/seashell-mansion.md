# Seashell Mansion and Level-2 Sword

The English DX v1.0 overworld room `$8A` warps into side-view map
`$10`, room `$E9`, at ROM coordinates `($08,$70)`. Its room data
is at `0B:772B` and its entity list at `16:512F` places entity `$CF`.
Link starts the count at `X >= $3C` (`19:7241`). The Mansion's
horizontal exit returns to room `$8A` (`02:6D2B`).

| Shell count | Result | ROM reference |
| --- | --- | --- |
| Below 5 | The Spirit introduces the Mansion at `X >= $18`. Nonzero counts still run the meter if Link walks farther in. | `19:71CA–7227`, dialog `$179` |
| Exactly 5 or 10 | A bonus shell falls to the floor. Collection adds a shell and writes bit 5 or bit 6 in `$DAE9`. Other counts below 20 and claimed milestones produce dialog `$17A`. | `19:72C9–7306`, `19:7337`, `19:787D–78CB`, dialog `$0EF` |
| 20 or more | The reveal and dialog `$17B` precede a sword that falls and can be collected. The award sets bit 4 in `$DAE9`, writes level 2 to `$DB4E`, queues a full heal, clears the BCD shell count at `$DB0F`, and shows dialog `$09F`. | `19:72A2–72C8`, `19:7307–7327`, `19:7375–73A8`, `19:74D8–794D` |

The sword swing checks the active projectile count, the full-hearts latch
and sword level at `00:1562–157B`. The beam uses entity `$DF`,
the direction offsets and velocity doubling at `19:4524–455F`, and
fixed attack type `$01` with the trail and wall impact at
`19:4562–45AF`. Melee selects sword level minus one at
`03:719D–71BD`, adding one tier if any of Red Mail, Piece of Power,
spin attack or Pegasus running applies. The shared table lookups are
at `03:43EC` and `03:473C`. The ROM entity adapter already supplies
the sword level and modifier bytes.

Both sword levels use the same normal blade OAM lists and graphics
(`20:4A93–4B22`, `0C:4000`, CGB graphics at `2C:4000`). The
equipped and subscreen item displays use the normal sword icon and
show the level digit, selected from `$B0 + wSwordLevel` at
`20:5B73–5B7F`. The Mansion uses separate sprite data for the reward
at `19:78CC` and `19:78DC`.

ROM-backed Java tests exercise the Mansion drops, collection flags
and revisit, the reveal at 20 and 24 shells, the upgrade through SRAM,
and beam eligibility, damage, projectile limit and wall impact. The
damage-tier checks cover an Octorok and Slime Eye, with native melee
and projectile hits checked against a Gibdo. The presentation was checked
against disassembly and ROM tables. Remaining presentation gaps are the
doorway's per-half Link sprite priority (`19:71FD–7213`) and DMG
background palette flashes (`19:7526–7532`, `19:76CB–76D7`).
Emulator frame and audio comparisons were outside this check.
