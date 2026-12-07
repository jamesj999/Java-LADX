package linksawakening.render;

import linksawakening.gpu.EntitySpriteTileSnapshot;
import linksawakening.vfx.CutLeavesEffectRenderer;
import linksawakening.vfx.TransientVfxSystem;
import linksawakening.world.transition.ScrollController;

/** TransientVfxRenderLayer supplies frame rendering inputs or composition.  Hardware analogue: transient OBJ effects. */
final class TransientVfxRenderLayer implements HardwareRenderLayer {
    private static final int ATTR_FLIP_X = 0x20;
    private static final int ATTR_FLIP_Y = 0x40;

    private TransientVfxSystem transientVfxSystem;
    private CutLeavesEffectRenderer cutLeavesEffectRenderer;
    private ScrollController scrollController;
    private int[] palette;
    private EntitySpriteTileSnapshot entityTiles;
    private int[] objectPalette0;
    private int frameCounter;

    private VfxPoseCache poses;

    /** Retained frame adapter; configure supplies its borrowed inputs before submission. */
    TransientVfxRenderLayer() {}

    @Override
    public void submit(HardwareFrame frame, linksawakening.gpu.GPU gpu) {
        submitEffects(RenderContext.indexed(gpu, frame));
    }

    void configure(
            TransientVfxSystem system,
            CutLeavesEffectRenderer renderer,
            ScrollController scroll,
            int[] palette,
            EntitySpriteTileSnapshot entityTiles,
            int[] objectPalette0,
            int counter) {
        if (cutLeavesEffectRenderer != renderer) poses = new VfxPoseCache(renderer);
        transientVfxSystem = system;
        cutLeavesEffectRenderer = renderer;
        scrollController = scroll;
        this.palette = palette;
        this.entityTiles = entityTiles;
        this.objectPalette0 = objectPalette0;
        frameCounter = counter & 255;
    }

    private void submitEffects(RenderContext context) {
        if (scrollController.isActive()) {
            return;
        }
        int shakeX = -scrollController.screenShakeHorizontal();
        if (transientVfxSystem.activeCount() == 0) return;
        var slots = transientVfxSystem.liveSlots();
        for (int slotIndex = 0; slotIndex < slots.size(); slotIndex++) {
            var slot = slots.get(slotIndex);

            switch (poses.pose(slot, frameCounter)) {
                case VfxPoseCache.EntityTilePose pose -> {
                    if (entityTiles == null || slot.worldX() >= 0xA8 || slot.worldY() >= 0x88) continue;
                    var sprites = pose.sprites();
                    for (int i = 0; i < sprites.size(); i++) {
                        var sprite = sprites.get(i);
                        OamDrawing.draw8x16(
                                context,
                                entityTiles,
                                sprite.tileId(),
                                slot.worldX() + sprite.x() + shakeX,
                                slot.worldY() + sprite.y(),
                                sprite.flipX(),
                                false,
                                objectPalette0);
                    }
                }
                case VfxPoseCache.EffectPose pose -> {
                    var sprites = pose.sprites();
                    for (int i = 0; i < sprites.size(); i++) {
                        var sprite = sprites.get(i);
                        OamDrawing.draw8(
                                context,
                                sprite.tile(),
                                slot.worldX() + sprite.x() + shakeX,
                                slot.worldY() + sprite.y(),
                                (sprite.attributes() & ATTR_FLIP_X) != 0,
                                (sprite.attributes() & ATTR_FLIP_Y) != 0,
                                palette);
                    }
                }
            }
        }
    }
}
