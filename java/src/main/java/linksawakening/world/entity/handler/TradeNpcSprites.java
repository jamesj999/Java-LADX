package linksawakening.world.entity.handler;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.DynamicSprite;

/**
 * Composes handlers that issue several RenderActiveEntitySpritesPair/Rect calls in one frame into one
 * display list per presentation. Offsets are relative to the entity's hActiveEntityPosX and
 * hActiveEntityVisualPosY, the origin shared by pair, rectangle and dynamic sprites.
 */
final class TradeNpcSprites {
    private final List<DynamicSprite> sprites = new ArrayList<>();
    private boolean supported = true;

    /** RenderActiveEntitySpritesPair: two OAM entries eight pixels apart. */
    TradeNpcSprites pair(EntitySpriteDefinition pairs, int variant, int yOffset, int xOffset) {
        return pair(pairs, variant, yOffset, xOffset, pairs.pairTileSource());
    }

    TradeNpcSprites pair(
            EntitySpriteDefinition pairs, int variant, int yOffset, int xOffset, DynamicSprite.TileSource source) {
        if (!pairs.supported()) {
            supported = false;
            return this;
        }
        var pair = pairs.variant(variant);
        sprites.add(new DynamicSprite(yOffset, xOffset, pair.first(), source, true));
        if (pair.hasSecond()) sprites.add(new DynamicSprite(yOffset, xOffset + 0x08, pair.second(), source, true));
        return this;
    }

    /** RenderActiveEntitySprite: one OAM entry, centered as the painter centers SINGLE lists. */
    TradeNpcSprites single(EntitySpriteDefinition singles, int variant, int yOffset, int xOffset) {
        if (!singles.supported()) {
            supported = false;
            return this;
        }
        sprites.add(new DynamicSprite(
                signed(yOffset),
                signed(xOffset + 4),
                singles.variant(variant).first(),
                DynamicSprite.TileSource.ENTITY_SHEETS,
                true));
        return this;
    }

    /** RenderActiveEntitySpritesRect: each entry's own offsets; a raw $FF tile is a hidden entry. */
    TradeNpcSprites rectangle(EntitySpriteDefinition rectangle, int variant, int yOffset, int xOffset) {
        if (!rectangle.supported()) {
            supported = false;
            return this;
        }
        for (var sprite : rectangle.rectangleVariant(variant)) {
            if (sprite.oam().tile() == 0xFF) continue;
            sprites.add(new DynamicSprite(
                    signed(yOffset + sprite.yOffset()),
                    signed(xOffset + sprite.xOffset()),
                    sprite.oam(),
                    DynamicSprite.TileSource.ENTITY_SHEETS,
                    false));
        }
        return this;
    }

    List<DynamicSprite> build() {
        return List.copyOf(sprites);
    }

    boolean supported() {
        return supported;
    }

    /** One dynamic definition from per-presentation lists, or the first unsupported part. */
    static EntitySpriteDefinition definition(
            int entityType, int bank, int address, List<TradeNpcSprites> presentations) {
        List<List<DynamicSprite>> variants = new ArrayList<>(presentations.size());
        for (var presentation : presentations) {
            if (!presentation.supported()) return EntitySpriteDefinition.unsupported(entityType);
            variants.add(presentation.build());
        }
        return EntitySpriteDefinition.dynamic(entityType, bank, address, 0, variants);
    }

    private static int signed(int value) {
        return (byte) value;
    }
}
