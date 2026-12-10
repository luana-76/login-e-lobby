package com.survivorauth.inv;

import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Um único slot que sempre aponta para o slot da hotbar selecionado (a "mão" principal). */
final class HandsContainer implements Container {
    private final Inventory inv;

    HandsContainer(Inventory inv) {
        this.inv = inv;
    }

    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return inv.items.get(inv.selected).isEmpty(); }
    @Override public ItemStack getItem(int i) { return inv.items.get(inv.selected); }

    @Override
    public ItemStack removeItem(int i, int amount) {
        return ContainerHelper.removeItem(inv.items, inv.selected, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int i) {
        return ContainerHelper.takeItem(inv.items, inv.selected);
    }

    @Override
    public void setItem(int i, ItemStack stack) {
        inv.items.set(inv.selected, stack);
    }

    @Override public void setChanged() { inv.setChanged(); }
    @Override public boolean stillValid(Player p) { return true; }
    @Override public void clearContent() { inv.items.set(inv.selected, ItemStack.EMPTY); }
}
