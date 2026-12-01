package linksawakening.world.entity.event;

import java.util.Arrays;

/**
 * One {@code wDrawCommand} stream queued by an entity handler for the next VBlank.
 *
 * <p>The bytes are the original structure: destination high and low byte, a length/mode byte
 * (bits 0-5 hold the length minus one; bits 6-7 select DC_COPY_ROW, DC_FILL_ROW, DC_COPY_COLUMN or
 * DC_FILL_COLUMN), then the data. Commands repeat until a zero destination byte, as executed by
 * {@code ExecuteDrawCommands} ($00:2927).</p>
 */
public record BackgroundDrawCommand(int sourceSlot, int[] bytes) implements EntityRequestBridge {
    public BackgroundDrawCommand {
        bytes = bytes.clone();
        for (int value : bytes) {
            if ((value & ~0xFF) != 0) throw new IllegalArgumentException("Draw command bytes must be unsigned");
        }
    }

    @Override
    public int[] bytes() {
        return bytes.clone();
    }

    /** Reads a byte without copying the owned stream. */
    public int byteAt(int index) {
        return bytes[index];
    }

    public int length() {
        return bytes.length;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BackgroundDrawCommand command
                && command.sourceSlot == sourceSlot
                && Arrays.equals(command.bytes, bytes);
    }

    @Override
    public int hashCode() {
        return 31 * sourceSlot + Arrays.hashCode(bytes);
    }

    @Override
    public String toString() {
        return "BackgroundDrawCommand[sourceSlot=" + sourceSlot + ", bytes=" + Arrays.toString(bytes) + "]";
    }
}
