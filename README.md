# Java-LADX

Java-LADX is an open-source Java 21 / LWJGL engine reimplementation of *The
Legend of Zelda: Link's Awakening DX*, for preservation and research. It
reconstructs selected game systems and routes; it is not a general Game Boy
emulator, and passing tests or bounded comparisons do not establish game-wide
parity.

Users supply their own ROM. The repository includes no ROMs or extracted
original game assets; runtime graphics and world data are read from the ROM.

## Quickstart

Prerequisites: JDK 21 and Gradle wrapper (included). To run the game, provide a
compatible ROM at `java/src/main/resources/rom/azle.gbc` or set `LA_ROM` to its
path. ROM-free tests do not require a ROM.

From the repository root:

```sh
cd java
./gradlew run
./gradlew test
./gradlew routeReplayTest
./gradlew fullTest
./gradlew romFreeTest
./gradlew runAudioBrowser
```

`runAudioBrowser` also requires the user ROM. See the build guide for platform
details, ROM setup, and other tasks.

## Documentation

| Guide | Contents |
| --- | --- |
| [AGENTS.md](AGENTS.md) | Project rules and working guidance |
| [Documentation index](docs/README.md) | Guides, references, and evidence |
| [Building](docs/BUILDING.md) | JDK, ROM setup, builds, and distributions |
| [Architecture](docs/ARCHITECTURE.md) | Package ownership and frame lifecycle |
| [Testing](docs/TESTING.md) | Test types and evidence boundaries |
| [Rendering](docs/RENDERING.md) | Layers, palettes, and frame composition |
| [Audio engine](docs/audio-engine-guide.md) | Music, SFX, synthesis, and output |
| [Reconstruction roadmap](docs/reconstruction-roadmap.md) | Verified scope and open work |
| [Research tools](tools/README.md) | Local capture and comparison tooling |
