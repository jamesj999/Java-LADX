package linksawakening.entity;

import static linksawakening.entity.EntitySpriteGeometry.appendDynamicPairAtOffset;
import static linksawakening.entity.EntitySpriteGeometry.appendMoldormTailPair;
import static linksawakening.entity.EntitySpriteGeometry.appendRectangleSprites;
import static linksawakening.entity.EntitySpriteGeometry.signedByte;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MINI_MOLDORM;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MOLDORM;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ROLLING_BONES_BAR;

import java.util.ArrayList;
import java.util.List;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.MoldormSegmentPosition;

/** Boss body, segment, weapon and shadow composition from decoded source display lists. */
final class BossSpriteComposer {
    private final EntitySpriteDecoder decoder;

    BossSpriteComposer(EntitySpriteDecoder decoder) {
        this.decoder = decoder;
    }

    /**
     * Builds Mini Moldorm's handler-generated head and delayed-history tail.
     * The ROM renders all three two-sprite pairs in one pass, with the latter
     * two pairs sourced from history rather than from the active entity
     * position.
     */
    public EntitySpriteDefinition forMiniMoldormState(
            int headVariant, int entityX, int entityY, int segment1X, int segment1Y, int segment2X, int segment2Y) {
        if (headVariant < 0 || headVariant > 7) {
            throw new IllegalArgumentException("Mini Moldorm head variant must be 0..7: " + headVariant);
        }
        EntitySpriteDefinition pairs = decoder.decodePair(ENTITY_MINI_MOLDORM, 0x04, 0x5A49, 10, 0);
        List<EntitySpriteDefinition.DynamicSprite> sprites = new ArrayList<>(6);
        appendDynamicPairAtOffset(sprites, pairs.variant(headVariant), 0, 0);
        appendDynamicPairAtOffset(
                sprites, pairs.variant(8), signedByte(segment1Y - entityY), signedByte(segment1X - entityX));
        appendDynamicPairAtOffset(
                sprites, pairs.variant(9), signedByte(segment2Y - entityY), signedByte(segment2X - entityX));
        return EntitySpriteDefinition.dynamic(ENTITY_MINI_MOLDORM, 0x04, 0x5A49, 0, List.of(List.copyOf(sprites)));
    }

    /** Builds Moldorm's eight-sprite head and delayed four-pair tail. */
    public EntitySpriteDefinition forMoldormState(
            int headVariant,
            int entityX,
            int entityY,
            List<MoldormSegmentPosition> segments,
            int privateState3,
            int frameCounter) {
        return forMoldormPresentation(
                headVariant, entityX, entityY, entityX, entityY, segments, privateState3, frameCounter);
    }

    /** Builds pre-update Moldorm OAM relative to the post-update entity position. */
    public EntitySpriteDefinition forMoldormPresentation(
            int headVariant,
            int headX,
            int headY,
            int renderBaseX,
            int renderBaseY,
            List<MoldormSegmentPosition> segments,
            int privateState3,
            int frameCounter) {
        if (headVariant < 0 || headVariant > 7) {
            throw new IllegalArgumentException("Moldorm head variant must be 0..7: " + headVariant);
        }
        if (segments == null || segments.size() != 4) {
            throw new IllegalArgumentException("Moldorm requires four tail history positions");
        }
        if (privateState3 < 0 || privateState3 > 5) {
            throw new IllegalArgumentException("Moldorm private state 3 must be 0..5: " + privateState3);
        }

        if (privateState3 == 5) {
            return EntitySpriteDefinition.unsupported(ENTITY_MOLDORM);
        }

        EntitySpriteDefinition head = decoder.decodeRectangle(ENTITY_MOLDORM, 0x04, 0x57F2, 8, 8, headVariant);
        EntitySpriteDefinition tail = decoder.decodePair(ENTITY_MOLDORM, 0x04, 0x58F2, 4, 0);
        List<EntitySpriteDefinition.DynamicSprite> sprites = new ArrayList<>(16);
        int headYOffset = signedByte(headY - renderBaseY);
        int headXOffset = signedByte(headX - renderBaseX);
        for (EntitySpriteDefinition.RectangleSprite sprite : head.rectangleVariant(headVariant)) {
            sprites.add(new EntitySpriteDefinition.DynamicSprite(
                    signedByte(sprite.yOffset() + headYOffset),
                    signedByte(sprite.xOffset() + headXOffset),
                    sprite.oam(),
                    EntitySpriteDefinition.DynamicSprite.TileSource.ENTITY_SHEETS,
                    true));
        }

        int visibleTailPairs = 4 - privateState3;
        int[] tailVariants = {0, 0, 1, 2 + ((frameCounter >> 3) & 0x01)};
        for (int index = 0; index < visibleTailPairs; index++) {
            MoldormSegmentPosition position = segments.get(index);
            EntitySpriteDefinition.Variant pair = tail.variant(tailVariants[index]);
            int paletteXor = index == 3 && (frameCounter & 0x04) != 0 ? 0x10 : 0;
            appendMoldormTailPair(
                    sprites,
                    pair,
                    signedByte(position.y() - renderBaseY),
                    signedByte(position.x() - renderBaseX),
                    paletteXor);
        }
        return EntitySpriteDefinition.dynamic(ENTITY_MOLDORM, 0x04, 0x57F2, 0, List.of(List.copyOf(sprites)));
    }

    EntitySpriteDefinition forGeniePhase(int phase, int animation, int height) {
        if (phase == 3 || phase == 4) {
            var shots = RomSymbols.Unknown012SpriteVariants;
            return decoder.decodePair(0x5C, shots.bank(), shots.address(), 2, 0);
        }
        if (phase == 2) {
            var sequence = (animation & 16) == 0 ? RomSymbols.Data_004_482D : RomSymbols.Data_004_4836;
            int pose = decoder.readByte(sequence.bank(), sequence.address() + (animation & 15));
            var table = RomSymbols.Data_004_474D.plus(pose * 32);
            return decoder.decodeRectangle(0x5C, table.bank(), table.address(), 1, 8, 0);
        }
        boolean jar = phase == 0;
        var table = RomSymbols.Data_004_4655;
        if (jar) {
            var sequence = RomSymbols.Data_004_409F;
            int pose = decoder.readByte(sequence.bank(), sequence.address() + animation);
            table = RomSymbols.Data_004_4281.plus(pose * 16);
        }
        int count = jar ? 1 : 4;
        var rect = decoder.decodeRectangle(0x5C, table.bank(), table.address(), count, jar ? 4 : 10, 0);
        if (jar && height == 0) return rect;
        var extra = jar ? RomSymbols.Data_004_42B1 : RomSymbols.Data_004_46F5;
        var single = decoder.decodeSingle(0x5C, extra.bank(), extra.address(), jar ? 1 : 2, 0);
        var variants = new ArrayList<List<EntitySpriteDefinition.DynamicSprite>>(count);
        for (int index = 0; index < count; index++) {
            var sprites = new ArrayList<EntitySpriteDefinition.DynamicSprite>();
            appendRectangleSprites(sprites, rect.rectangleVariant(index));
            sprites.add(new EntitySpriteDefinition.DynamicSprite(
                    jar ? signedByte(height + 10) : 16,
                    4,
                    single.variant(jar ? 0 : animation).first(),
                    jar
                            ? EntitySpriteDefinition.DynamicSprite.TileSource.GPU
                            : EntitySpriteDefinition.DynamicSprite.TileSource.ENTITY_SHEETS,
                    true));
            variants.add(sprites);
        }
        return EntitySpriteDefinition.dynamic(0x5C, table.bank(), table.address(), 0, variants);
    }

    /** Slime Eye bank-04 display lists followed by the ground shadow. */
    public EntitySpriteDefinition forSlimeEyeState(boolean half, int variant, int z) {
        var bodyAddress =
                half ? linksawakening.rom.RomSymbols.Data_004_4FAE : linksawakening.rom.RomSymbols.Data_004_4BDD;
        var shadowAddress =
                half ? linksawakening.rom.RomSymbols.Data_004_4FEE : linksawakening.rom.RomSymbols.Data_004_4D9D;
        int variants = half ? 2 : 7;
        if (variant < 0 || variant >= variants) return EntitySpriteDefinition.unsupported(0x5B);
        var body = decoder.decodeRectangle(
                0x5B, bodyAddress.bank(), bodyAddress.address(), variants, half ? 8 : 16, variant);
        List<EntitySpriteDefinition.DynamicSprite> sprites = new ArrayList<>();
        for (var sprite : body.rectangleVariant(variant)) {
            if (sprite.oam().tile() == 0xFF) continue;
            sprites.add(new EntitySpriteDefinition.DynamicSprite(
                    sprite.yOffset(),
                    sprite.xOffset(),
                    sprite.oam(),
                    EntitySpriteDefinition.DynamicSprite.TileSource.ENTITY_SHEETS,
                    true));
        }
        if (z != 0) {
            var shadow =
                    decoder.decodeRectangle(0x5B, shadowAddress.bank(), shadowAddress.address(), 1, half ? 4 : 6, 0);
            for (var sprite : shadow.rectangleVariant(0))
                sprites.add(new EntitySpriteDefinition.DynamicSprite(
                        signedByte(sprite.yOffset() + z - (half ? 2 : 8)),
                        sprite.xOffset(),
                        sprite.oam(),
                        EntitySpriteDefinition.DynamicSprite.TileSource.GPU,
                        true));
        }
        return EntitySpriteDefinition.dynamic(
                0x5B, bodyAddress.bank(), bodyAddress.address(), 0, List.of(List.copyOf(sprites)));
    }

    /** func_007_6FB1 allocates sword, slash, shield, upper body, legs, then ground shadow. */
    EntitySpriteDefinition masterStalfos(MasterStalfosPose pose) {
        if (pose.z() >= 0x70) return EntitySpriteDefinition.unsupported(0x5F);
        var sprites = new ArrayList<EntitySpriteDefinition.DynamicSprite>(21);
        if (pose.sword() >= 0)
            appendStalfosPart(sprites, RomSymbols.Data_007_6F59, pose.sword(), 2, pose.swordX(), pose.swordY(), false);
        if (pose.slash())
            appendStalfosPart(
                    sprites,
                    pose.direction() == 0 ? RomSymbols.Data_007_6F79 : RomSymbols.Data_007_6F8D,
                    0,
                    5,
                    0,
                    0,
                    false);
        var shield = RomSymbols.Unknown041SpriteVariants;
        appendDynamicPairAtOffset(
                sprites,
                decoder.decodePair(0x5F, shield.bank(), shield.address(), 1, 0).variant(0),
                pose.shieldY(),
                pose.shieldX());
        appendStalfosPart(sprites, RomSymbols.Data_007_6F19, pose.upper(), 4, 0, pose.upperY(), false);
        if (pose.upperY() != 0) appendStalfosPart(sprites, RomSymbols.Data_007_6F39, pose.lower(), 4, 0, 0, false);
        if (pose.z() != 0) appendStalfosPart(sprites, RomSymbols.Data_007_6FA1, 0, 4, 0, pose.z() - 2, true);
        return EntitySpriteDefinition.dynamic(0x5F, shield.bank(), shield.address(), 0, List.of(sprites));
    }

    private void appendStalfosPart(
            List<EntitySpriteDefinition.DynamicSprite> sprites,
            RomAddress base,
            int variant,
            int count,
            int x,
            int y,
            boolean shadow) {
        var table = base.plus(variant * count * 4);
        var part = decoder.decodeRectangle(0x5F, table.bank(), table.address(), 1, count, 0);
        for (var sprite : part.rectangleVariant(0)) {
            sprites.add(new EntitySpriteDefinition.DynamicSprite(
                    signedByte(y + sprite.yOffset()),
                    signedByte(x + sprite.xOffset()),
                    sprite.oam(),
                    shadow
                            ? EntitySpriteDefinition.DynamicSprite.TileSource.GPU
                            : EntitySpriteDefinition.DynamicSprite.TileSource.ENTITY_SHEETS,
                    true));
        }
    }

    /** Builds the repeated vertical bar pairs emitted by {@code func_006_6FEA}. */
    public EntitySpriteDefinition forRollingBonesBar(int privateState1, int entityY) {
        return forRollingBonesBar(privateState1, entityY, 0);
    }

    /** Builds the bar using the current animated pair selected by the handler. */
    public EntitySpriteDefinition forRollingBonesBar(int privateState1, int entityY, int spriteVariant) {
        if (privateState1 < 0 || privateState1 > 5) {
            throw new IllegalArgumentException("Rolling Bones bar private state must be 0..5: " + privateState1);
        }
        EntitySpriteDefinition pair = decoder.decodePair(ENTITY_ROLLING_BONES_BAR, 0x06, 0x6ED5, 2, 0);
        int selectedVariant = spriteVariant & 0x01;
        int pairCount = 6 - privateState1;
        List<EntitySpriteDefinition.DynamicSprite> sprites = new ArrayList<>(pairCount * 2);
        for (int index = 0; index < pairCount; index++) {
            int visualY = 0x20 + index * 0x10;
            appendDynamicPairAtOffset(sprites, pair.variant(selectedVariant), signedByte(visualY - entityY), 0);
        }
        return EntitySpriteDefinition.dynamic(ENTITY_ROLLING_BONES_BAR, 0x06, 0x6ED5, 0, List.of(List.copyOf(sprites)));
    }

    /** Builds func_015_4AC9's body, optional weapon, and airborne shadow layers. */
    public EntitySpriteDefinition forMoblinKingState(int bodyVariant, int weaponVariant, boolean airborne) {
        if (bodyVariant < 0 || bodyVariant >= 14) {
            throw new IllegalArgumentException("Moblin King body variant must be 0..13");
        }
        if (weaponVariant < -1 || weaponVariant >= 4) {
            throw new IllegalArgumentException("Moblin King weapon variant must be -1..3");
        }
        EntitySpriteDefinition body = decoder.decodeRectangle(0xE4, 0x15, 0x4A15, 14, 3, 0);
        EntitySpriteDefinition weapon = decoder.decodeRectangle(0xE4, 0x15, 0x49E5, 4, 3, 0);
        EntitySpriteDefinition shadow = decoder.decodeRectangle(0xE4, 0x15, 0x4ABD, 1, 3, 0);
        List<EntitySpriteDefinition.DynamicSprite> sprites = new ArrayList<>(9);
        if (weaponVariant >= 0) {
            appendRectangleSprites(sprites, weapon.rectangleVariant(weaponVariant));
        }
        // func_015_4AC9 allocates weapon OAM first, so it wins overlaps with the body.
        appendRectangleSprites(sprites, body.rectangleVariant(bodyVariant));
        if (airborne) {
            appendRectangleSprites(sprites, shadow.rectangleVariant(0));
        }
        return EntitySpriteDefinition.dynamic(0xE4, 0x15, 0x4A15, 0, List.of(List.copyOf(sprites)));
    }
}
