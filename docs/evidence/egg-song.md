# Closed Egg performance

Base `cff18561`, English DX v1.0. Both runs stage the Ocarina on B with the learned Ballad selected, Link at (88, 88) in closed overworld room $06, and either the first three or all eight instruments. After setup, normal button input drives the performance and doorway warp. Frame zero is the first update with B pressed.

| Observation | PyBoy | Java headless gameplay |
| --- | --- | --- |
| Three instruments | Three children appear. Track $42 at frame 587. A at 650 clears the children and releases Link at 651. | All three visible variants observed. Track $42 at 588. Separate A and B cancellation runs restore movement and leave object $AA and the closed flag intact. |
| Eight instruments | Eight children appear at frames 267 through 491, 32 frames apart. Track $47 at 587. | All eight visible variants observed. Track $47 at 588. Holding Right and pressing A leaves Link in place through the shell opening. |
| Shake and shell | Final instrument enters its opening sequence at 2843. Door changes from $AA to $CB at 3003. | Both horizontal shake directions observed, starting at 2845. Objects $C1/$CB in place at 3004. |
| Persistence | Overworld status $80 becomes $90 at 3054 as fragments expire. | Bit $10 set at 3053. Saved to a temporary file, reopened in a fresh session, and revisited room $06 with the door open. |
| Walk through live doorway | Up pressed after frame 3100. Map $08 room $70 at 3158. | Up held from the flag write. Warp cell $35 leads to map $08 room $70 at 3125, without reloading the exterior. |

The 32 instrument OBJ tiles ($50–$6F) match across the PyBoy VRAM and Java room sprite snapshot. SHA-256 over decoded color indices in tile, row, column order is `adf9abd76767a8d6a5244a429c55d66579fead7c1c34fb708e23e1d2d0f6e19a`. The comparison covers the graphics source and track selection. Full-frame and waveform parity were outside this run.

From the repository root, run the emulator probe with `python tools/final-nightmare/egg-song.py /path/to/azle.gbc`. From `java/`, with `LA_ROM` set, run `./gradlew test --tests '*EggSongGameplayTest' --tests '*OcarinaTest' --tests '*EggMazeGameplayTest'`. All nine cases passed. The Java dialogue-shield opening replay completed its 20 checkpoints with the shield obtained at checkpoint 17. Route SHA-256 was `fb05213fe399773e64a89acb69eb876459514981f787f815da0d56a16de68a2c`.
