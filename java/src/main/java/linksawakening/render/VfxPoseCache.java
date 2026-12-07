package linksawakening.render;

import java.util.List;
import linksawakening.vfx.CutLeavesEffectRenderer;
import linksawakening.vfx.CutLeavesEffectRenderer.SpritePlacement;
import linksawakening.vfx.TransientVfxSystem;
import linksawakening.vfx.TransientVfxType;

/** Bounded, origin-relative poses for transient effects. */
final class VfxPoseCache {
    // RenderTranscientLavaSplash emits the same four 8x16 OBJs, right to left, throughout its lifetime.
    private static final EntityTilePose LAVA_SPLASH = new EntityTilePose(List.of(
            new EntityTileSprite(8, -16, 0x6C, true),
            new EntityTileSprite(0, -16, 0x6E, true),
            new EntityTileSprite(-8, -16, 0x6E, false),
            new EntityTileSprite(-16, -16, 0x6C, false)));

    private final Pose[][] poses;

    // Indexes private tables built from the same enum; ordinals are never persisted or used as ROM bytes.
    @SuppressWarnings("EnumOrdinal")
    VfxPoseCache(CutLeavesEffectRenderer renderer) {
        poses = new Pose[TransientVfxType.values().length][];
        for (var type : TransientVfxType.values()) {
            int size =
                    switch (type) {
                        case LAVA_SPLASH -> 1;
                        case BUSH_LEAVES -> 8;
                        case WATER_SPLASH, SWORD_POKE, SMOKE, LASER_BEAM -> 2;
                        case MOVING_SPARKLE -> 140;
                        case SWORD_BEAM -> 16;
                        default -> 4;
                    };
            poses[type.ordinal()] = new Pose[size];
            for (int i = 0; i < size; i++)
                poses[type.ordinal()][i] = switch (type) {
                    case LAVA_SPLASH -> LAVA_SPLASH;
                    case BUSH_LEAVES -> new EffectPose(renderer.renderBushLeaves(0, 0, i * 4));
                    case WATER_SPLASH -> new EffectPose(renderer.renderWaterSplash(0, 0, i * 8));
                    case SWORD_POKE -> new EffectPose(renderer.renderSwordPoke(0, 0, i * 8));
                    case SMOKE -> new EffectPose(renderer.renderSmoke(0, 0, i * 8));
                    case LASER_BEAM -> new EffectPose(renderer.renderLaserBeam(0, 0, 0, i, 0));
                    case MOVING_SPARKLE -> new EffectPose(renderer.renderMovingSparkle(0, 0, i / 4, i & 3));
                    case SWORD_BEAM -> new EffectPose(renderer.renderSwordBeam(0, 0, 0, i / 4, 0, i & 3));
                    default -> new EffectPose(renderer.renderPoof(0, 0, i * 4));
                };
        }
    }

    // Indexes private tables built from the same enum; ordinals are never persisted or used as ROM bytes.
    @SuppressWarnings("EnumOrdinal")
    Pose pose(TransientVfxSystem.SlotView slot, int frame) {
        int countdown = slot.countdown();
        int index =
                switch (slot.type()) {
                    case LAVA_SPLASH -> 0;
                    case BUSH_LEAVES -> (countdown & 0x1c) >>> 2;
                    case WATER_SPLASH, SWORD_POKE, SMOKE -> (countdown & 8) >>> 3;
                    case LASER_BEAM -> (frame ^ slot.slotIndex()) & 1;
                    case MOVING_SPARKLE -> Math.max(0, Math.min(34, countdown)) * 4 + (slot.variant() & 3);
                    case SWORD_BEAM -> (((frame ^ slot.slotIndex()) & 1) | (frame & 2)) * 4 + (slot.variant() & 3);
                    default -> Math.max(0, Math.min(15, countdown)) >>> 2;
                };
        return poses[slot.type().ordinal()][index];
    }

    sealed interface Pose permits EffectPose, EntityTilePose {}

    record EffectPose(List<SpritePlacement> sprites) implements Pose {}

    record EntityTilePose(List<EntityTileSprite> sprites) implements Pose {}

    record EntityTileSprite(int x, int y, int tileId, boolean flipX) {}
}
