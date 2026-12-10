package com.survivorauth.inv;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Janela de tamanho fixo (54) sobre o container que o jogador está mirando; índices fora do tamanho real ficam vazios. */
final class ChestView implements Container {
    static final int MAX = 54;
    private final Container real;
    private final int size;

    ChestView(Container real, int size) {
        this.real = real;
        this.size = Math.min(size, MAX);
    }

    int size() {
        return size;
    }

    @Override public int getContainerSize() { return MAX; }
    @Override public boolean isEmpty() { return real.isEmpty(); }

    @Override
    public ItemStack getItem(int i) {
        return i < size ? real.getItem(i) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int i, int amount) {
        return i < size ? real.removeItem(i, amount) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int i) {
        return i < size ? real.removeItemNoUpdate(i) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int i, ItemStack stack) {
        if (i < size) real.setItem(i, stack);
    }

    @Override public void setChanged() { real.setChanged(); }
    @Override public boolean stillValid(Player p) { return real.stillValid(p); }
    @Override public boolean canPlaceItem(int i, ItemStack stack) { return i < size && real.canPlaceItem(i, stack); }
    @Override public boolean canTakeItem(Container target, int i, ItemStack stack) { return i < size && real.canTakeItem(target, i, stack); }
    @Override public void startOpen(Player p) { real.startOpen(p); }
    @Override public void stopOpen(Player p) { real.stopOpen(p); }
    @Override public void clearContent() {}
}
