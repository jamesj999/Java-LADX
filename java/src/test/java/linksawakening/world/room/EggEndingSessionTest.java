package linksawakening.world.room;

import static linksawakening.audio.sfx.SoundEffectNamespace.JINGLE;
import static linksawakening.audio.sfx.SoundEffectNamespace.NOISE;
import static linksawakening.audio.sfx.SoundEffectNamespace.WAVE;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import linksawakening.app.GameSession;
import linksawakening.app.SessionTestAccess;
import linksawakening.app.screen.EndingScreen;
import linksawakening.audio.sfx.SoundEffectNamespace;
import linksawakening.gameplay.GameplaySoundEvent;
import linksawakening.gameplay.GameplaySoundSink;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EntityRuntimeTestAccess;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@RequiresRom
final class EggEndingSessionTest {
    // Normal GameSession RGBA frames. Original-ROM comparison scope is in docs/evidence/egg-ending.md.
    private record Checkpoint(int age, int frameHash) {}

    private static final Map<Integer, Checkpoint> CHECKPOINTS = Map.of(
            3,
            new Checkpoint(85, -732900818),
            5,
            new Checkpoint(410, -774205785),
            9,
            new Checkpoint(155, 1807581167),
            10,
            new Checkpoint(35, 49673586),
            18,
            new Checkpoint(145, -1349324432),
            19,
            new Checkpoint(160, -1580805462),
            21,
            new Checkpoint(84, -287349044),
            23,
            new Checkpoint(64, 724621795));

    @ParameterizedTest
    @ValueSource(ints = {0, 100})
    void stairsOwnTheEndingThroughTheFinalDisplay(int deaths) {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.diagnostics().playerState().progression().setDeathCount(deaths);
            game.debugTeleport(new Warp(1, 8, 0x74, 80, 48, -1));
            SessionTestAccess.step(game);
            var room = game.diagnostics().roomSession();
            EntityRuntimeTestAccess.stageFinalStairs(
                    RoomSessionInspection.loadedRoom(room).entities());
            for (int i = 0; i < 2500 && !(game.state().screens().currentScreen() instanceof EndingScreen); i++) {
                game.headlessButton("a", i % 12 == 0);
                SessionTestAccess.step(game);
            }
            var screen =
                    assertInstanceOf(EndingScreen.class, game.state().screens().currentScreen());
            assertTrue(room.entities().endingReached());
            assertEquals(0, screen.subtype());
            var sounds = recordSoundRequests(game);
            var dialogs = new ArrayList<Integer>();
            var frames = new HashSet<Integer>();
            int age = 0, previousScene = -1;
            for (int i = 0; i < 10000 && screen.subtype() < 3; i++) {
                int scene = screen.subscene();
                if (scene != previousScene) {
                    age = 0;
                    previousScene = scene;
                }
                int id = screen.dialogId();
                if (id >= 0 && (dialogs.isEmpty() || dialogs.getLast() != id)) dialogs.add(id);
                // Leave the first Owl page waiting before allowing ordinary A edges.
                if (scene == 5 && age == 650) assertEquals(0xcf, id);
                game.headlessButton("a", id >= 0 && i % 12 == 0 && (id != 0xcf || age > 650));
                var checkpoint = CHECKPOINTS.get(scene);
                if (screen.subtype() == 2 && checkpoint != null && age == checkpoint.age()) {
                    assertEquals(checkpoint.frameHash(), Arrays.hashCode(game.headlessFrame()), "subscene " + scene);
                    frames.add(scene);
                } else SessionTestAccess.step(game);
                if (age == 0 && (scene == 3 || scene == 18)) {
                    assertEquals(
                            scene == 3 ? 0x59 : 0x3f,
                            game.services().audio().gameplayMusicController().currentTrackId());
                }
                age++;
            }
            assertEquals(CHECKPOINTS.keySet(), frames);
            assertEquals(List.of(0xcf, 0xd0, 0xd2), dialogs);
            assertTrue(sounds.get(WAVE).containsAll(List.of(0x19, 0x1f, 0x17)));
            assertTrue(sounds.get(JINGLE).containsAll(List.of(0x26, 0x34)));
            assertTrue(sounds.get(NOISE).containsAll(List.of(0x35, 0x34)));
            assertEquals(3, screen.subtype());
            assertEquals(0, screen.subscene());
            byte[] white = new byte[160 * 144 * 4];
            Arrays.fill(white, (byte) 255);
            assertArrayEquals(white, game.headlessFrame());
            checkScene(game, screen, 3, 3, 220, 1221430986);
            checkScene(game, screen, 4, 3, 220, -632765539);
            checkScene(game, screen, 5, 2, 100, 1359181010);
            checkScene(game, screen, 6, 3, 220, -677722463);
            checkScene(game, screen, 7, 4, 220, 1224907054);
            checkScene(game, screen, 8, 3, 1800, 1127838400);
            checkScene(game, screen, 8, 5, 220, 1688150564);
            if (deaths == 0) {
                checkScene(game, screen, 9, 2, 650, 1194625901);
                checkScene(game, screen, 9, 6, 220, -901291104);
            } else {
                checkScene(game, screen, 9, 1, 220, 1921524723);
            }
            byte[] terminal = game.headlessFrame();
            game.headlessButton("a", true);
            SessionTestAccess.step(game);
            game.headlessButton("a", false);
            for (int i = 0; i < 360; i++) SessionTestAccess.step(game);
            assertArrayEquals(terminal, game.headlessFrame());
            assertEquals(deaths, game.diagnostics().playerState().progression().deathCount());
        }
    }

    private static void checkScene(
            GameSession game, EndingScreen screen, int subtype, int subscene, int age, int frameHash) {
        String label = "credits " + subtype + "/" + subscene;
        for (int i = 0; i < 6500 && (screen.subtype() != subtype || screen.subscene() != subscene); i++) {
            SessionTestAccess.step(game);
        }
        assertEquals(subtype, screen.subtype(), label);
        assertEquals(subscene, screen.subscene(), label);
        for (int i = 0; i < age; i++) SessionTestAccess.step(game);
        assertEquals(frameHash, Arrays.hashCode(game.headlessFrame()), label);
    }

    private static Map<SoundEffectNamespace, Set<Integer>> recordSoundRequests(GameSession game) {
        var sounds = new EnumMap<SoundEffectNamespace, Set<Integer>>(SoundEffectNamespace.class);
        var output = game.gameplaySounds().sink();
        game.gameplaySounds().replace(new GameplaySoundSink() {
            @Override
            public void play(GameplaySoundEvent event) {
                output.play(event);
            }

            @Override
            public void playRomSound(SoundEffectNamespace channel, int id) {
                sounds.computeIfAbsent(channel, ignored -> new HashSet<>()).add(id);
                output.playRomSound(channel, id);
            }
        });
        return sounds;
    }
}
