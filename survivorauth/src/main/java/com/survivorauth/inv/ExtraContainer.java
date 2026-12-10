package com.survivorauth.inv;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Adaptador Container para os slots extras (mochila/colete) guardados no attachment do jogador. */
final class ExtraContainer implements Container {
    private final ExtraEquip handler;

    ExtraContainer(ExtraEquip handler) {
        this.handler = handler;
    }

    @Override public int getContainerSize() { return 2; }

    @Override
    public boolean isEmpty() {
        return handler.getStackInSlot(0).isEmpty() && handler.getStackInSlot(1).isEmpty();
    }

    @Override public ItemStack getItem(int i) { return handler.getStackInSlot(i); }

    @Override
    public ItemStack removeItem(int i, int amount) {
        return handler.extractItem(i, amount, false);
    }

    @Override
    public ItemStack removeItemNoUpdate(int i) {
        ItemStack s = handler.getStackInSlot(i);
        handler.setStackInSlot(i, ItemStack.EMPTY);
        return s;
    }

    @Override public void setItem(int i, ItemStack stack) { handler.setStackInSlot(i, stack); }
    @Override public void setChanged() {}
    @Override public boolean stillValid(Player p) { return true; }
    @Override public boolean canPlaceItem(int i, ItemStack stack) { return handler.isItemValid(i, stack); }

    @Override
    public void clearContent() {
        handler.setStackInSlot(0, ItemStack.EMPTY);
        handler.setStackInSlot(1, ItemStack.EMPTY);
    }
}
