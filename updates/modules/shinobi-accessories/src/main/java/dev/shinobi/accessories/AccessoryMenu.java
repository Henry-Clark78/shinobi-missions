package dev.shinobi.accessories;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.ticks.ContainerSingleItem;

public final class AccessoryMenu extends AbstractContainerMenu {
    private static final int EYE = 0, MAIN = 1, HOTBAR = 28, END = 37;
    private final Player owner;

    public AccessoryMenu(int id, Inventory inventory) {
        super(Accessories.MENU.get(), id);
        owner = inventory.player;
        // Vanilla synchronizes the client menu. Predictions cannot mutate the
        // attachment, and closing the menu never writes an old snapshot back.
        Container equipment = owner.level().isClientSide ? new SimpleContainer(1) : new EyeStorage(owner);
        addSlot(new Slot(equipment, EYE, 84, 49) {
            @Override public boolean mayPlace(ItemStack stack) { return Accessories.accepts(stack); }
            @Override public int getMaxStackSize() { return 1; }
            @Override public boolean mayPickup(Player player) {
                return player.isCreative() || !hasItem()
                        || !EnchantmentHelper.has(getItem(), EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + 9 * row + col, 12 + 18 * col, 102 + 18 * row));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 12 + 18 * col, 163));
    }

    public ItemStack eye() { return getSlot(EYE).getItem(); }

    @Override public boolean stillValid(Player player) {
        return player == owner && player.isAlive() && !player.isSpectator();
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= END) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack source = slot.getItem();
        ItemStack original = source.copy();
        boolean moved;
        if (index == EYE) {
            moved = moveItemStackTo(source, MAIN, END, false);
        } else if (getSlot(EYE).mayPlace(source)) {
            moved = eye().isEmpty() && moveItemStackTo(source, EYE, MAIN, false);
        } else if (index < HOTBAR) {
            moved = moveItemStackTo(source, HOTBAR, END, false);
        } else {
            moved = moveItemStackTo(source, MAIN, HOTBAR, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.setByPlayer(ItemStack.EMPTY, original);
        else slot.setChanged();
        slot.onTake(player, source);
        return original;
    }

    private record EyeStorage(Player owner) implements ContainerSingleItem {
        @Override public int getMaxStackSize() { return 1; }
        @Override public ItemStack getTheItem() { return Accessories.stored(owner); }
        @Override public void setTheItem(ItemStack stack) {
            if (stack.isEmpty()) owner.removeData(Accessories.EYE.get());
            else owner.setData(Accessories.EYE.get(), stack);
        }
        @Override public ItemStack splitTheItem(int amount) {
            if (amount <= 0 || isEmpty()) return ItemStack.EMPTY;
            ItemStack taken = getTheItem().split(amount);
            if (isEmpty()) setTheItem(ItemStack.EMPTY);
            else owner.syncData(Accessories.EYE.get());
            return taken;
        }
        @Override public boolean stillValid(Player player) { return owner == player && player.isAlive(); }
        @Override public void setChanged() { /* setTheItem and splitTheItem synchronize immediately. */ }
    }
}
