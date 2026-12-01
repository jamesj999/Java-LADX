package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class EggMazeClueTest {
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void firstReadUsesLowRandomBitsAndRepeatConsumesNoRandomByte(int variant) {
        var world = new RoomWorldState(null, new LoadedRoomHandle());
        int clue = world.readEggMazeClue(() -> 0xA0 | variant);
        assertEquals(0x217 + variant, clue);
        assertEquals(8 * variant, world.eggMazeSequenceOffset());
        assertEquals(clue, world.readEggMazeClue(() -> fail("Already earned the clue")));
    }
}
