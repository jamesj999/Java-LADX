package linksawakening.entity;

import java.util.ArrayList;
import java.util.List;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;

/** Bank 05 draws the head rectangle first, then each visible body pair. */
public final class SlimeEelSprites {
    public record Segment(int x, int y, int variant) {}

    private final EntitySpriteDefinition heads;
    private final EntitySpriteDefinition pairs;

    public SlimeEelSprites(Rom rom, int entityType) {
        var decoder = new EntitySpriteHandlerCatalog(rom);
        var head = RomSymbols.Data_005_7782;
        var tail = RomSymbols.SlimeEelSpriteVariants;
        heads = decoder.decodeRectangle(entityType, head.bank(), head.address(), 16, 8, 0);
        pairs = decoder.decodePair(entityType, tail.bank(), tail.address(), 5, 0);
    }

    public EntitySpriteDefinition compose(int x, int y, int headX, int headY, int variant, List<Segment> segments) {
        var sprites = new ArrayList<EntitySpriteDefinition.DynamicSprite>();
        if (variant >= 0) {
            for (var sprite : heads.rectangleVariant(variant)) {
                sprites.add(new EntitySpriteDefinition.DynamicSprite(
                        (byte) (headY - y + sprite.yOffset()),
                        (byte) (headX - x + sprite.xOffset()),
                        sprite.oam(),
                        EntitySpriteDefinition.DynamicSprite.TileSource.ENTITY_SHEETS,
                        true));
            }
        }
        for (Segment s : segments)
            EntitySpriteGeometry.appendDynamicPairAtOffset(sprites, pairs.variant(s.variant()), s.y() - y, s.x() - x);
        if (sprites.isEmpty()) return EntitySpriteDefinition.unsupported(heads.entityType());
        return EntitySpriteDefinition.dynamic(heads.entityType(), heads.bank(), heads.address(), 0, List.of(sprites));
    }
}
