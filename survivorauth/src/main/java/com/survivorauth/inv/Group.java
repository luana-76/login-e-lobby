package com.survivorauth.inv;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Os quatro lugares que têm armazenamento: a peça que o hospeda e quantos slots o menu reserva. */
public enum Group {
    BACKPACK(Storage.MAX_BACKPACK),
    VEST(Storage.MAX_VEST),
    JACKET(Storage.MAX_JACKET),
    PANTS(Storage.MAX_PANTS);

    public final int max;

    Group(int max) {
        this.max = max;
    }

    /** A peça (vestida) que contém esse armazenamento; vazia se não houver. */
    public ItemStack host(Player p) {
        ItemStack s;
        switch (this) {
            case BACKPACK: s = p.getData(InvRegistry.EXTRA).getStackInSlot(ExtraEquip.BACKPACK); break;
            case VEST: s = p.getData(InvRegistry.EXTRA).getStackInSlot(ExtraEquip.VEST); break;
            case JACKET: s = p.getItemBySlot(EquipmentSlot.CHEST); break;
            default: s = p.getItemBySlot(EquipmentSlot.LEGS); break;
        }
        return s.isEmpty() ? ItemStack.EMPTY : s;
    }
}
