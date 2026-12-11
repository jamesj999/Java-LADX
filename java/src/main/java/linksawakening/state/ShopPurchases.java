package linksawakening.state;

import java.util.Objects;

/** Player inventory and wallet operations for shopkeepers and prize exchanges. */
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

    public boolean hasMedicine() {
        return player.progression().hasMedicine();
    }

    public int medicinePriceIndex(int killCount) {
        return (killCount & 1) | (player.progression().purchasedMedicineCount() == 7 ? 2 : 0);
    }

    public boolean canAffordMedicine(int price) {
        return player.wallet().rupees() >= price;
    }

    public boolean recordMedicinePurchase() {
        var progression = player.progression();
        progression.purchasedMedicineCount = (progression.purchasedMedicineCount + 1) & 7;
        return progression.purchasedMedicineCount == 0;
    }

    public void giveMedicine(int price) {
        player.progression().setHasMedicine(true);
        player.wallet().queueRupeeDebit(price);
    }

    public boolean healAfterMedicinePurchase() {
        if (player.vitals().fullHearts()) return false;
        player.vitals().requestFullHeal();
        return true;
    }

    public int boomerangTradedItem() {
        return player.progression().boomerangTradedItem();
    }

    public int offeredBItem() {
        return player.inventory().itemB();
    }

    /** Bank 19:46BE/4707. The saved item follows the boomerang back into its current slot. */
    public boolean exchangeBoomerang(boolean returning) {
        int boomerang = InventoryItem.BOOMERANG.romValue();
        var inventory = player.inventory();
        if (returning) {
            if (!inventory.replaceFirst(boomerang, boomerangTradedItem())) return false;
            player.progression().boomerangTradedItem = boomerang;
        } else {
            player.progression().boomerangTradedItem = inventory.itemB();
            inventory.setItemB(boomerang);
        }
        return true;
    }

    public boolean payTrendyGameFee() {
        if (player.wallet().rupees() < 10) return false;
        player.wallet().queueRupeeDebit(10);
        return true;
    }

    public boolean hasToadstool() {
        return player.ammunition().hasToadstool();
    }

    public void collectTrendyPrize(int variant) {
        switch (variant) {
            case 2 -> player.wallet().addRupeeBuffer += 30;
            case 3 -> {
                var ammo = player.ammunition();
                ammo.setMagicPowderCount(Math.min(ammo.maxMagicPowder(), ammo.magicPowderCount() + 10));
                player.inventory().giveInventoryItem(InventoryItem.MAGIC_POWDER.romValue());
            }
            case 4 -> player.inventory().giveInventoryItem(InventoryItem.SHIELD.romValue());
            case 5 -> player.vitals().requestFullHeal();
            default -> throw new IllegalArgumentException("Unknown Trendy prize " + variant);
        }
    }

    private boolean owns(InventoryItem item) {
        return player.inventory().owns(item.romValue());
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
        award(item);
        player.wallet().queueRupeeDebit(debit);
        return 0x35;
    }

    /** Bank 00 calls the award table directly during the outgoing warp. */
    public void steal(int item) {
        award(item);
        var progress = player.progression();
        progress.shopTheftPending = (progress.shopTheftPending + 1) & 255;
        progress.thiefCount = (progress.thiefCount + 1) & 255;
        if ((progress.photos1 & 0x40) == 0) progress.photoCount++;
        progress.photos1 |= 0x40;
    }

    public boolean punishmentPending() {
        return player.progression().shopTheftPending != 0;
    }

    public void strike() {
        player.progression().setMedicineCount(0);
        player.vitals().subtractHealthBuffer = 0xFF;
    }

    public boolean finishPunishment() {
        if (player.vitals().health() != 0) return false;
        player.progression().shopTheftPending = 0;
        return true;
    }

    private void award(int item) {
        var ammo = player.ammunition();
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
    }
}
