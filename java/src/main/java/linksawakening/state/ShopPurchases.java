package linksawakening.state;

import java.util.Objects;

/** Player WRAM used by the six reachable sale routines in bank 04. */
public final class ShopPurchases {
    public static final int SHOVEL = 1, HEARTS = 2, SHIELD = 3, BOMBS = 4, BOW = 5, ARROWS = 6;
    private final PlayerState player;

    public ShopPurchases(PlayerState player) {
        this.player = Objects.requireNonNull(player);
    }

    public int stockRow(boolean secondInstrument) {
        int traded = player.progression().boomerangTradedItem();
        if (traded == InventoryItem.BOW.romValue() || owns(InventoryItem.BOW)) return 3;
        if (traded == InventoryItem.SHOVEL.romValue() || owns(InventoryItem.SHOVEL)) return 2;
        return secondInstrument ? 1 : 0;
    }

    private boolean owns(InventoryItem item) {
        var inventory = player.inventory();
        int id = item.romValue();
        if (inventory.itemA() == id || inventory.itemB() == id) return true;
        for (int index = 0; index < PlayerState.SUBSCREEN_SLOT_COUNT; index++) {
            if (inventory.subscreenItem(index) == id) return true;
        }
        return false;
    }

    /** Capacity checks precede the comparison against the displayed BCD balance ($04:79AB). */
    public int completeSale(int item, int price, int debit) {
        var ammo = player.ammunition();
        boolean full =
                switch (item) {
                    case HEARTS -> player.vitals().fullHearts();
                    case SHIELD -> owns(InventoryItem.SHIELD);
                    case BOMBS -> owns(InventoryItem.BOMBS) && ammo.bombCount() >= ammo.maxBombs();
                    case ARROWS -> owns(InventoryItem.BOW) && ammo.arrowCount() >= ammo.maxArrows();
                    default -> false;
                };
        if (full) return 0x29;
        if (player.wallet().rupees() < price) return 0x34;
        var inventory = player.inventory();
        switch (item) {
            case SHOVEL -> inventory.giveInventoryItem(InventoryItem.SHOVEL.romValue());
            case HEARTS -> player.vitals().addHealthBuffer = 3 * PlayerState.HP_PER_HEART;
            case SHIELD -> inventory.giveInventoryItem(InventoryItem.SHIELD.romValue());
            case BOMBS -> {
                ammo.addBombsCappedAt99(10);
                inventory.giveInventoryItem(InventoryItem.BOMBS.romValue());
            }
            case BOW -> {
                inventory.giveInventoryItem(InventoryItem.BOW.romValue());
                ammo.setArrowCountUnclamped(20);
            }
            case ARROWS -> ammo.addArrowsCappedAt99(10);
            default -> throw new IllegalArgumentException("Unknown merchandise " + item);
        }
        player.wallet().queueRupeeDebit(debit);
        return 0x35;
    }
}
