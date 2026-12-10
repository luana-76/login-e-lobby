package com.survivorauth.inv;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Slots de equipamento além dos 4 de armadura do Minecraft: 0 = mochila, 1 = colete. Salvo no jogador (attachment). */
public class ExtraEquip extends ItemStackHandler {
    public static final int BACKPACK = 0;
    public static final int VEST = 1;

    public ExtraEquip() {
        super(2);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == BACKPACK ? Storage.isBackpack(stack) : Storage.isVest(stack);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }
}
