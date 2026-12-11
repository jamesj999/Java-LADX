# Intro audio validation

## Milestone 4.2 — Shared channel handoff and CGB envelope writes

The shared-channel comparison used English DX v1.0 and PyBoy 2.8.1 in CGB
mode. The probe boots with zeroed save RAM, pauses gameplay, and invokes the
ROM's request copy at `1F:7FCC` and audio step at `00:08A4` once per captured
tick. Tick zero loads the score on both sides. The probe verifies 125
annotated `LDH` write sites against the supplied ROM before hooking them.

| Music / channel | Requests by tick and resulting ROM continuation ID | Release | First resumed note | Matched writes / compared ticks |
| --- | --- | ---: | ---: | ---: |
| Overworld `05` / Ch1 | 7 Puzzle Solved `02→02`, 8 Enemy Hit `03→02`, 13 Treasure Found `01→01` | 123 | 128 | 34 / 122 |
| Overworld `05` / Ch3 | 7 Link Hurt `03→03`, 8 Seashell `01→01`, 13 Low Hearts `04→01` | 44 | 48 | 44 / 42 |
| Mysterious Forest `09` / Ch4 | 7 Cut Grass `05→05`, 8 Explosion `0C→0C`, 9 Cut Grass `05→0C` | 86 | 90 | 19 / 84 |

All 97 compared writes match in register, value, order, and driver tick.
The comparison includes every hooked write to the selected channel between
the first request and the resumed note. At the resumed note it includes
only the envelope or output level, frequency, and trigger writes. ROM
initialization, sweep, DAC, and length write sequences can differ from
Java's. The score-only Java runs confirm that the resumed notes occur on
the original timeline. Ch3 releases with NR30 off on tick 44, writes
NR32=`40` on tick 46 as its paused modulation resumes, and reloads all 16
wave bytes on tick 48. The ROM-backed Java test also checks all 16 bytes
against its initial music waveform. These checkpoints cover driver
handoff for the selected effects. The earlier intro clock, waveform, and
broader register-traffic differences remain open.
[Driver addresses and priority rules](audio-engine-guide.md#shared-music-and-sfx-channels)

Gradle verification passed 1,400 ROM-free tests and 239 filtered
audio/APU/opening tests. The filtered run skipped one opt-in live OpenAL
test and excluded the `known-gap` tag. The existing audio golden hashes
passed unchanged.

Reproduce the write comparison with PyBoy 2.8.1 and a local ROM.

```sh
java/gradlew -p java -I ../tools/audio/capture.gradle captureChannelStealing \
  -Pla.rom="$ROM" -PstealingTrace="$OUTPUT/shared-registers.txt"
python tools/audio/compare_channel_stealing.py \
  --rom "$ROM" --java-trace "$OUTPUT/shared-registers.txt"
```

For the CGB envelope probe, gameplay was paused with `DI; JR -2` in WRAM.
Each isolated channel used NR50=`77`, its own NR51 route, and zero envelope
pace. A pulse used frequency `700`; noise used NR43=`03`. Each phase was
sampled after two PyBoy ticks. All three channels returned the same digital
peaks. Java's ROM-free test checks those volume steps from its pre-filter
DAC swing, which has a different scale from the PyBoy PCM buffer.

| Trigger value in NRx2 | Live NRx2 writes | Initial, live, then retriggered peak |
| --- | --- | --- |
| `38` | `78`, then `70` | 3 → 4 → 12 → 7 |
| `F8` | `78` | 15 → 0 → 7 |
| `30` | `78` | 3 → 12 → 7 |

Before the fix, Java's live peak stayed at the triggered volume. Matching
the zero-pace branches of PyBoy 2.8.1's `nrx2_glitch` covers the increment,
wrap, and both direction flips. The earlier initial-volume-only write
behavior and DAC-off behavior are preserved. Nonzero-pace glitches and
hardware frame-sequencer phase remain outside this measured change.

## Milestone 4.1 — DAC, filter, and frame origin

The production Java APU runs the CGB analog response by default. Enabled DACs
map digital 0–15 to analog +1 to −1. NR51 routes each DAC independently to
left and right, and NR50 applies gains 1–8 normalized by 8. An inactive
generator with an enabled DAC contributes +1. A DAC-off write disables its
generator and contributes zero immediately. The two high-pass capacitors
hold their charge while all DACs are off and emit silence during that time.
The CGB and DMG charge factors at 48 kHz are approximately 0.911730 and
0.996337 per sample, derived from `0.998943` and `0.999958` per APU clock
respectively. [Hardware reference](https://raw.githubusercontent.com/gbdev/pandocs/master/src/Audio_details.md)

The no-input run used English DX v1.0, PyBoy 2.8.1 in CGB mode with its
built-in boot ROM and zeroed save RAM, and 48 kHz stereo on both sides.
The ROM SHA-256 is
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
The route definition `no-input;after-first-sea-stage;4000-frames` hashes to
`7ca709b426a0e2f7ba870f3ab9323a9e4e7911fecaf97ae0904eae69eb9ba70c`.

Java frame 0 advances the initialized sea state. PyBoy first reaches that
state (`wGameplaySubtype == $03`) after tick 88, so the comparison pairs
Java frame 0 with PyBoy tick 89. All 17 noise requests matched by frame and
ID, from thunder at frame 127 through the last sea wave at 2593. Both
captures first show the title reveal at 3395 (PyBoy subtype `$08`) and DX
title at 3428 (subtype `$0B`). Java reaches stable title at 3588.

The probe installed 110 verified APU write hooks in the disassembled audio
and intro routines. Of 3,235 observed Java writes and 8,340 hooked PyBoy
writes, 797 shared the same register, value, and aligned frame, with repeats
counted up to their observed multiplicity.

| Register | Java writes | PyBoy writes | Same value and frame |
| --- | ---: | ---: | ---: |
| NR42 | 37 | 38 | 34 |
| NR43 | 65 | 76 | 63 |
| NR44 | 67 | 78 | 63 |
| NR50 | 1 | 3,993 | 0 |
| NR51 | 1 | 2 | 0 |

The write comparison covers annotated direct writes and `LDH [C], A` in
those sources. It excludes boot, initialization before the origins, wave RAM,
and indirect writes through other instructions. The counts describe write
traffic at the two frame origins. The narrower per-effect comparison below
measures noise driver calls independently of the video ticks in which they run.

Java emitted 3,200,000 stereo sample frames (800 per update). PyBoy emitted
3,212,423, a difference of 12,423 samples or 0.2588125 seconds. The rational
70,224-cycle clock gives 3,214,599 whole samples over 4,000 full frames.
PyBoy emitted 2,595 × 804, 1,395 × 803, 5 × 757, and one tick each of 115,
437, 482, 484, and 555 samples. The live transports use the engine's 60 Hz
clock. The probe compares the first `min(Java, PyBoy)` samples of each paired
frame, for 3,197,858 sample pairs without resampling or phase fitting.

| PCM16 on paired spans | Stereo RMS | Mean DC per side | Sample correlation vs. PyBoy per side | Frame RMS correlation vs. PyBoy |
| --- | ---: | ---: | ---: | ---: |
| Java before HPF | 11,672.218890 | 11,295.496113 | −0.145550 | −0.173447 |
| Java after HPF | 1,292.407730 | 0.052959 | −0.002503 | 0.542452 |
| PyBoy | 2,021.021241 | 1,359.140014 | — | — |

The paired left and right PCM are identical within each source for this
route. The Java tap captures the actual mixer output before filtering.
PyBoy supplies unipolar digital sums promoted from PCM8 to PCM16, so this
measurement describes its buffer. It leaves cycle-level write timing,
oscillator phase, and hardware analog amplitude unverified.

Run with JDK 21, a user-supplied `$ROM`, an absolute local capture directory
`$OUTPUT`, and Python with PyBoy 2.8.1 and NumPy.

```sh
java/gradlew -p java -I ../tools/audio/capture.gradle captureIntroAudio \
  -Pla.rom="$ROM" -PaudioOutput="$OUTPUT" -PaudioFrames=4000
python tools/audio/intro-audio-align-probe.py --rom "$ROM" --output "$OUTPUT"
```

The [probe](../tools/audio/intro-audio-align-probe.py) writes
`intro-audio-alignment.json` beside the Java trace and local WAVs. Keep
the ROM-derived WAVs outside Git.

Verification passed 1,391 ROM-free cases and 225 filtered audio/opening
cases. The regular filtered run skipped the opt-in OpenAL live test. Both
of its cases passed separately with OpenAL Soft's null backend. All six
existing register and PCM goldens passed without updates. The Java
[opening house route](../tools/opening/house-route.tsv) completed all 22
checkpoints through the front-door exit, with route SHA-256
`e6065107a5ef0ed993855dc4e7acfabe8f4bfb5756106b5032bfede2e12b5142`.

## Intro audio capture milestone — 2026-11-07

The production `GameSession` now supports an injected headless PCM output and
reset-intro initialization. `IntroAudioCapture` captures its actual shared
`FrameAudioPlayer` output, decorates the already installed intro noise sink,
and traces APU register writes. It does not substitute a separate sequencer.
Diagnostic reflection is confined to the local capture harness.

The bounded no-input capture covers 3000 intro updates, including lightning
thunder and beach sea-wave onset. ROM SHA256:
`c95dd3d9cb798e86c28e3269554e458d434bf3277b96cadf5bc81cfacfb5ee60`.
The route definition `no-input;first-sea-stage;3000-frames` hashes to
`a92825b2e1cd8fec1f7afab7fcd294c94b8d6f106b56e95e6da360473ae9f199`.
Reference: PyBoy 2.8.1, CGB, built-in boot ROM, zeroed save RAM, sound enabled,
48 kHz stereo. Numerical evidence is in
[evidence/intro-audio-2026-11-07.json](evidence/intro-audio-2026-11-07.json).

## Frame origin and event results

Engine frame 0 is its first session update after `initializeHeadlessIntro`.
Emulator origin is tick 88, the first **post-tick** `wGameplaySubtype == 3`
(initial sea state). Thus engine frame 0 advances the initial state, whereas
emulator relative frame 0 observes that state. All 17 paired noise requests
are one frame earlier in engine labels, consistent with this origin convention.
There is no accumulating event offset in this bounded interval.

Both captures request eight thunder effects (noise 0C) followed by nine sea
waves (noise 0F). First thunder: engine 127 / emulator relative 128; first
wave: 1313 / 1314. Subsequent waves repeat every 160 updates through
2593 / 2594. Emulator hooks execute the actual ROM instructions at 01:70A9
(`RenderLightning.playSfx`) and 01:71D6 (sea-wave request), rather than infer
requests from audible energy or polling transient request bytes.

After the constant one-frame alignment, held NR42 and NR43 values each match
2871 of 2872 post-frame comparisons. The two mismatches are NR43 at engine
1065 (engine 6E, reference 6D) and NR42 at engine 1393 (67 versus 60).
These remain uncorrected: post-tick emulator snapshots do not establish the
complete CPU write sequence or instruction timing. NR44 readback masks trigger
bits and is not compared as a write trace. Intro scream/music and all other
registers during updates are captured but not individually verified here.
Initial music setup writes occur before the diagnostic observer is installed;
its PCM is included.

## PCM and clock results

Engine: 2,400,000 stereo sample frames (50.000 s). Emulator: 2,408,774
(50.182792 s). Engine uses exactly 800 samples/update. The hardware frame rate
is 4194304 / 70224 = 59.72750057 Hz; 3000 full hardware frames would yield
2,410,949.707 samples. The measured emulator interval includes ten shorter
LCD-transition ticks: sample counts are 1946×804, 1044×803, 5×757, and one
each of 482, 555, 484, 115 and 437. Consequently, the actual 8774-sample
difference is the nominal 10949.707-sample rate difference less 2175.707
samples of shortened-frame time (including fractional sample rounding).

Stereo PCM16 RMS is 2676.991 engine versus 2123.193 emulator. Per-frame RMS
correlation after one-frame alignment is 0.807189. This is envelope evidence,
not waveform parity: mixer amplitude, channel phase, filtering, and timing
within updates remain different or unverified. PyBoy signed PCM8 is promoted
losslessly to PCM16 for WAV storage. No synthesis or timing correction was made;
changing only samples/update would require reconciling the production 60 Hz
simulation and host clock as well as hardware LCD-off timing.

## Reproduction and local artifacts

From the repository root, with JDK 21 and the Python dependencies installed:

```sh
java/gradlew -p java -I ../tools/audio/capture.gradle captureIntroAudio \
  -Pla.rom="$ROM" -PaudioOutput="$OUTPUT" -PaudioFrames=3000
python tools/audio/compare.py --rom "$ROM" --output "$OUTPUT" --frames 3000
```

Use the same user-supplied ROM for both. Local output contains
`engine.wav`, `emulator.wav`, `engine.jsonl`, `emulator.jsonl`,
`comparison.json` and `envelopes.json`. Both WAVs begin at their declared
intro origins; the emulator JSONL also retains boot records. WAVs and traces
stay outside Git. Never publish the ROM-derived audio or image assets.

Focused verification passed 20 tests: `IntroSessionAudioTest` (1),
`IntroSequenceTest` (7), and `GameBoyApuTest` (12). The session test advances the real
session through thunder and first beach wave into the supplied output.
This bounded evidence establishes intro
request ordering and measured PCM differences; it does not establish full
sound, cutscene, or game parity.

## Exact noise write follow-up

`tools/audio/trace_noise_writes.py` resolves the two apparent held-register
mismatches using actual instruction hooks, not another post-frame snapshot.
It derives E0/E2 write sites from annotated audio disassembly and verifies
instruction bytes against the user ROM before installing hooks. Each noise
write records the instruction address, A/C register values, PyBoy CPU-cycle
counter and ordinal of the ROM `PlayActiveNoiseSfx` call (1F:64EC). The bounded
1600-frame run verifies 61 hook sites; it records 102 NR42/43/44 writes after
the first thunder. All 102 values and their order match the production trace.
Within each requested effect, every write also has exactly the same elapsed
number of noise-driver calls as engine updates (minimum/maximum delta both 0).
[Exact-write evidence](evidence/intro-noise-writes-2026-11-07.json).

The previous mismatch at engine 1065 is NR43=6E followed by NR44=00.
Emulator executes these at relative frame 1067, CPU cycles 157258520 and
157258556, via 1F:7A92. Previous NR43=6D occurred at audio call 1074;
6E occurs at 1081: exactly seven driver calls, matching engine 1058→1065.
The emulator frame labels span eight ticks (1059→1067), so aligning every
write by one constant displayed-frame offset was insufficient.

The engine 1393 NR42=67/NR43=03/NR44=80 group executes in the emulator at
relative 1395, cycles 202987116/202987152/202987188, through the same writer.
The preceding NR42=60 group is audio call 1363 and this group is 1411:
48 calls, matching engine 1345→1393. The displayed labels span 49 ticks.
Audio calls group variably into displayed ticks: for example, there are no
noise-driver entry calls at relative frames 1060/1061 and two at 1062. The
mismatch windows have ordinary 803/804-sample frames, so LCD-off shortening
is not established as their cause. The exact write trace establishes a
driver-call versus display-tick scheduling difference behind the two snapshot
mismatches; it does not identify the responsible CPU workload. There is no
demonstrated SFX sequencing or envelope-command bug
to compensate in production. CPU-cycle values describe the diagnostic emulator
clock; the engine does not model instruction-level execution time.

Reproduce after the ordinary engine capture:

```sh
python tools/audio/trace_noise_writes.py --rom "$ROM" --output "$OUTPUT/noise-writes.jsonl" --frames 1600
```

It writes local `noise-writes.jsonl` and `noise-writes.summary.json` alongside
the WAVs. The hooks cover annotated E0/E2 instructions in the audio sources,
not arbitrary writes from every bank or a full memory-bus trace.

The next actionable PCM investigation is channel-isolated synthesis against
matched register commands and trigger times. NR50 is 77 and NR51 is FF in
both bounded captures, so a routing-volume difference is not established.
The measured mixed RMS ratio (engine/reference ≈1.261) cannot justify a
universal gain correction: the 60 Hz versus hardware clock difference,
noise/envelope phase, signed channel DAC behavior, and music-channel mixing
must first be separated. In particular, `NoiseChannel` advances its envelope
at a sample-driven 64 Hz and resets its envelope accumulator on trigger;
this has not been compared against the emulator's shared hardware frame
sequencer phase. No amplitude correction or hardware-phase equivalence is
claimed by the matching register-command trace.

## Isolated noise initial-volume fix

A controlled CH4 experiment found and corrected a separate synthesis error:
`NoiseChannel.writeEnvelope` immediately replaced live volume from NR42's
initial-volume field. Initial volume now reloads on NR44 trigger. DAC-off
writes still disable the channel immediately. The test deliberately keeps
both old and new envelope pace at zero and direction decreasing; model-specific
CGB live-write envelope glitches remain outside this fix.

Hardware reference: [Pan Docs audio registers](https://raw.githubusercontent.com/gbdev/pandocs/master/src/Audio_Registers.md),
NR44 trigger reloads the volume from NR42. Emulator reference: the locally
installed PyBoy 2.8.1 `core/sound.py`, `NoiseChannel.setreg`, `trigger`,
`nrx2_glitch` and `Sound.sample`; its source hash is recorded in
[isolation evidence](evidence/noise-envelope-isolation-2026-11-07.json).
For the unchanged pace/direction used here, PyBoy's live-write glitch handler
does not change volume. Register writes alone must therefore preserve the
current volume until retriggering.

The full PyBoy CPU boots for 100 ticks, then executes caller-injected
`DI; JR -2` in RAM at C000. Interrupts are off and the game cannot issue more
sound commands. Power-cycle NR52, set NR50=77 and NR51=88, leave other DACs
and channels disabled, then issue this synthetic sequence in both engines:

| Update | Write | Reference relative peak-to-peak | Engine before | Engine after |
|---|---|---:|---:|---:|
| 0 | NR42=F0, NR43=03, NR44=80 | 1.0 | 1.0 | 1.0 |
| 8 | NR42=30, no trigger | 1.0 | 0.199951 | 1.0 |
| 16 | NR44=80 | 0.2 | 0.199951 | 0.199951 |
| 20 | NR42=00, DAC off | 0 | 0 | 0 |

Measured levels exclude the first update of each phase. Engine rounding
maps 3/15 amplitude to ±819 versus ±4096 at volume 15, explaining the small
ratio quantization difference. Reference PCM16 levels are 0/3840, then
0/768 after retrigger. Engine levels are ±4096, then ±819. The comparison
uses **within-source** peak-to-peak ratios; no arbitrary gain was fitted.
Reference emits 19287 sample frames versus engine 19200 across 24 updates;
this experiment does not align sample/LFSR/frame-sequencer phase.

PyBoy `Sound.sample` mixes **unipolar digital channel sums** directly into its
sound buffer, without the hardware bipolar DAC conversion or high-pass filter.
Its WAV amplitudes therefore cannot calibrate hardware analog output gain.
[Pan Docs audio details](https://raw.githubusercontent.com/gbdev/pandocs/master/src/Audio_details.md)
describes the separate digital generator, negative-slope DAC and HPF stages.
The engine in that capture used centered channel waveforms without an
analog HPF. The earlier soundtrack RMS
and correlation are descriptive buffer metrics, not proof that an amplitude
ratio should be corrected. Full DAC/mixer/phase fidelity remains open.

Reproduction with JDK 21 and the same Python environment:

```sh
java/gradlew -p java -I ../tools/audio/capture.gradle captureIsolatedNoise \
  -Pla.rom="$ROM" -PnoiseWav="$OUTPUT/noise-engine.wav"
python tools/audio/compare_isolated_noise.py --rom "$ROM" --output "$OUTPUT"
```

The optional `--before-wav "$OUTPUT/noise-engine-before.wav"` includes a local
pre-fix capture; the recorded before WAV was generated at 3dc177b with the
same capture harness before changing `NoiseChannel`. Local artifacts are
`noise-{engine-before,engine,emulator}.wav` and
`noise-isolation.json`. The focused `NoiseEnvelopeWriteTest` and existing
`GameBoyApuTest` passed (13 tests total). A new 3000-update production intro
capture retained the exact prior WAV SHA256
`128718830db7210023c4448173d2465a3d7b061c01d4f11f50a9c79123c86fe9`:
this fixes the isolated write-without-trigger behavior, and does not claim
an audible improvement in the currently captured intro command sequence.
