package linksawakening.entity;

import linksawakening.gpu.Tile;
import linksawakening.rom.GbcBanks;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;

/**
 * Link's OAM sprite sheet, sourced from {@code LinkCharacter2Tiles} (base bank
 * $0C adjusted to CGB bank $2C, addr $5800 - the {@code oam_link_2} tileset)
 * and the animation-state lookup tables from bank $20 (addresses $5319 /
 * $5407).
 *
 * <p>Each animation state resolves to four 8x8 tiles forming a 16x16 sprite,
 * using Game Boy 8x16 OAM mode: two stacked-tile sprites side by side. Per-half
 * flip attributes come from the attrs table.
 *
 * <p>See LADX-Disassembly/src/code/bank20.asm:1768 (LinkAnimationStateTable)
 * and :1889 (data_020_5407).
 */
public final class LinkSpriteSheet {

    private static final int LINK_CHARACTER_2_TILES_BANK = GbcBanks.adjust(RomSymbols.LinkCharacter2Tiles.bank());
    private static final int LINK_CHARACTER_2_TILES_ADDR = RomSymbols.LinkCharacter2Tiles.address();
    private static final int LINK_CHARACTER_2_TILES_COUNT = 0x100;
    private static final int TILE_BYTES = 0x10;

    private static final int STATE_TABLE_BANK = RomSymbols.LinkAnimationStateTable.bank();
    private static final int STATE_TABLE_ADDR = RomSymbols.LinkAnimationStateTable.address();
    private static final int ATTRS_TABLE_ADDR = RomSymbols.data_020_5407.address();
    // LinkAnimationStateTable contains entries through $77, including the
    // $75/$76 Ocarina poses written by LinkPlayingOcarinaHandler.
    private static final int STATE_TABLE_LENGTH = 120; // entries, 2 bytes each

    private final Tile[] dazeStars;
    private final int[] walkingStates;
    private final Tile[] tiles;
    private final int[] stateTable; // 2 bytes per entry: topPair, bottomPair
    private final int[] attrsTable; // 2 bytes per entry: leftHalfAttrs, rightHalfAttrs

    private LinkSpriteSheet(Tile[] tiles, int[] stateTable, int[] attrsTable, int[] walkingStates, Tile[] dazeStars) {
        this.dazeStars = dazeStars;
        this.walkingStates = walkingStates;
        this.tiles = tiles;
        this.stateTable = stateTable;
        this.attrsTable = attrsTable;
    }

    /** Invisible sprite sheet with the legacy ROM-free walking and pushing poses. */
    public static LinkSpriteSheet invisible() {
        Tile[] tiles = new Tile[LINK_CHARACTER_2_TILES_COUNT];
        for (int i = 0; i < tiles.length; i++) tiles[i] = new Tile();
        int[] walking = new int[6 * 8];
        for (linksawakening.state.Direction direction : linksawakening.state.Direction.values()) {
            int javaIndex = direction.javaIndex();
            if (javaIndex < 0) continue;
            for (int frame = 0; frame < 2; frame++) {
                int index = direction.romIndex() * 2 + frame;
                walking[index] = LinkPoseTables.ANIMATION_STATE[javaIndex][frame];
                walking[8 + index] = walking[index];
                walking[16 + index] = LinkPoseTables.SHIELD_USE_ANIMATION_STATE[javaIndex][frame];
                walking[24 + index] = walking[index];
                walking[32 + index] = LinkPoseTables.MIRROR_SHIELD_USE_ANIMATION_STATE[javaIndex][frame];
                walking[40 + index] = LinkPoseTables.UNSHIELDED_WALK_BASE[javaIndex] + frame;
            }
        }
        return new LinkSpriteSheet(
                tiles, new int[STATE_TABLE_LENGTH * 2], new int[STATE_TABLE_LENGTH * 2], walking, new Tile[] {
                    new Tile(), new Tile()
                });
    }

    public static LinkSpriteSheet loadFromRom(Rom romData) {
        Tile[] tiles = new Tile[LINK_CHARACTER_2_TILES_COUNT];
        int tilesOffset = romOffset(LINK_CHARACTER_2_TILES_BANK, LINK_CHARACTER_2_TILES_ADDR);
        for (int t = 0; t < LINK_CHARACTER_2_TILES_COUNT; t++) {
            tiles[t] = decodeTile(romData, tilesOffset + t * TILE_BYTES);
        }

        int[] stateTable = new int[STATE_TABLE_LENGTH * 2];
        int stateOffset = romOffset(STATE_TABLE_BANK, STATE_TABLE_ADDR);
        for (int i = 0; i < stateTable.length; i++) {
            stateTable[i] = romData.u8(RomAddress.fromOffset(stateOffset + i));
        }

        int[] attrsTable = new int[STATE_TABLE_LENGTH * 2];
        int attrsOffset = romOffset(STATE_TABLE_BANK, ATTRS_TABLE_ADDR);
        for (int i = 0; i < attrsTable.length; i++) {
            attrsTable[i] = romData.u8(RomAddress.fromOffset(attrsOffset + i));
        }

        int[] walkingStates = new int[6 * 8];
        int walkingOffset = RomSymbols.LinkAnimationsLists.offset();
        for (int i = 0; i < walkingStates.length; i++)
            walkingStates[i] = romData.u8(RomAddress.fromOffset(walkingOffset + i));
        // $00:2D6C uploads CharacterVfxTiles to OBJ tiles $20–$2F.
        int starOffset = RomSymbols.CharacterVfxTiles.withGbcBank().offset() + 4 * TILE_BYTES;
        Tile[] dazeStars = {decodeTile(romData, starOffset), decodeTile(romData, starOffset + TILE_BYTES)};
        return new LinkSpriteSheet(tiles, stateTable, attrsTable, walkingStates, dazeStars);
    }

    /** Five source lists: no shield, carrying/using default, carrying/using mirror. */
    public int walkingAnimationState(int romDirection, int frame, int shieldLevel, boolean usingShield) {
        int list = shieldLevel <= 0 ? 0 : (shieldLevel >= 2 ? 3 : 1) + (usingShield ? 1 : 0);
        return walkingStates[list * 8 + romDirection * 2 + (frame & 1)];
    }

    /** UpdateLinkWalkingAnimation $00:1ABF reads the sixth ROM animation list. */
    public int pushingAnimationState(int romDirection, int frame) {
        return walkingStates[5 * 8 + romDirection * 2 + (frame & 1)];
    }

    /**
     * Fills {@code out} with the 4 composed tiles for a given animation state.
     * Indices are column-major (GB 8x16 sprite mode): [0]=upper-left,
     * [1]=lower-left, [2]=upper-right, [3]=lower-right.
     *
     * <p>Each entry in {@code LinkAnimationStateTable} is a pair of tile
     * offsets: the first identifies the left 8x16 column (top tile + next tile
     * below it in VRAM), the second identifies the right column. Per-half flip
     * attributes come from {@link #leftHalfFlipX(int)} /
     * {@link #rightHalfFlipX(int)} etc.
     */
    public void resolveTiles(int animationState, Tile[] out) {
        int leftCol = stateTable[(animationState * 2)];
        int rightCol = stateTable[(animationState * 2) + 1];
        out[0] = tiles[leftCol];
        out[1] = tiles[leftCol + 1];
        out[2] = tiles[rightCol];
        out[3] = tiles[rightCol + 1];
    }

    public boolean leftHalfFlipX(int animationState) {
        return (attrsTable[animationState * 2] & 0x20) != 0;
    }

    public boolean leftHalfFlipY(int animationState) {
        return (attrsTable[animationState * 2] & 0x40) != 0;
    }

    public boolean rightHalfFlipX(int animationState) {
        return (attrsTable[animationState * 2 + 1] & 0x20) != 0;
    }

    public boolean rightHalfFlipY(int animationState) {
        return (attrsTable[animationState * 2 + 1] & 0x40) != 0;
    }

    /** Returns a ROM-backed Link character tile used by auxiliary item OAM. */
    public Tile tile(int tileIndex) {
        if (tileIndex < 0 || tileIndex >= tiles.length) {
            throw new IllegalArgumentException("Link tile index out of range: " + tileIndex);
        }
        return tiles[tileIndex];
    }

    Tile dazeStar(int half) {
        return dazeStars[half];
    }

    private static Tile decodeTile(Rom romData, int offset) {
        Tile tile = new Tile();
        for (int y = 0; y < 8; y++) {
            int lowByte = romData.u8(RomAddress.fromOffset(offset + y * 2));
            int highByte = romData.u8(RomAddress.fromOffset(offset + y * 2 + 1));
            for (int x = 0; x < 8; x++) {
                int bitIndex = 7 - x;
                int low = (lowByte >> bitIndex) & 1;
                int high = (highByte >> bitIndex) & 1;
                tile.setPixel(x, y, (high << 1) | low);
            }
        }
        return tile;
    }

    private static int romOffset(int bank, int address) {
        return new RomAddress(bank, address).offset();
    }
}
