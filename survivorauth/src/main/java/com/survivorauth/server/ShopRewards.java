package com.survivorauth.server;

import com.survivorauth.config.ServerConfig;
import com.survivorauth.item.ModItems;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * Entrega no servidor as roupas compradas na loja.
 *
 * ATENÇÃO: o saldo da loja ainda é local (ShopData, só cliente), então o servidor não consegue
 * conferir se o jogador pagou. Enquanto não existir uma carteira no servidor, deixe
 * "shopGrantsEnabled" desligado em servidores públicos e dê as peças por comando/crate.
 */
public final class ShopRewards {

    public static void grant(ServerPlayer player, String shopId) {
        if (!ServerConfig.SHOP_GRANTS_ENABLED.get()) return;

        ArmorItem item = ModItems.byShopId(shopId);
        if (item == null) return;                 // só roupas do mod; qualquer outro id é ignorado
        if (carrying(player, item)) return;       // já tem: não duplica

        ItemStack stack = new ItemStack(item);
        EquipmentSlot slot = item.getEquipmentSlot();
        if (player.getItemBySlot(slot).isEmpty()) {
            player.setItemSlot(slot, stack);      // já aparece no boneco
        } else if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        player.displayClientMessage(Component.translatable("survivorauth.shop.granted", item.getDescription()), true);
    }

    /**
     * Veste ou tira uma peça (aba INVENTÁRIO). Ao vestir, usa a peça que o jogador já carrega; se não tiver,
     * entrega uma nova (mesma regra de grant: precisa de "shopGrantsEnabled"). A peça que estava no espaço
     * volta para a mochila (ou cai no chão se estiver cheia).
     */
    public static void equip(ServerPlayer player, String shopId, boolean equip) {
        ArmorItem item = ModItems.byShopId(shopId);
        if (item == null) return;                 // só roupas do mod
        EquipmentSlot slot = item.getEquipmentSlot();
        ItemStack worn = player.getItemBySlot(slot);

        if (!equip) {
            if (!worn.is(item)) return;
            player.setItemSlot(slot, ItemStack.EMPTY);
            giveBack(player, worn);
            return;
        }
        if (worn.is(item)) return;                // já está vestida

        ItemStack toWear = takeFromInventory(player, item);
        if (toWear.isEmpty()) {
            if (!ServerConfig.SHOP_GRANTS_ENABLED.get()) return;
            toWear = new ItemStack(item);
        }
        player.setItemSlot(slot, toWear);
        if (!worn.isEmpty()) giveBack(player, worn);
    }

    private static ItemStack takeFromInventory(ServerPlayer player, ArmorItem item) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack s = inv.items.get(i);
            if (s.is(item)) {
                inv.items.set(i, ItemStack.EMPTY);
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void giveBack(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static boolean carrying(ServerPlayer player, ArmorItem item) {
        var inv = player.getInventory();
        for (ItemStack s : inv.items) if (s.is(item)) return true;
        for (ItemStack s : inv.armor) if (s.is(item)) return true;
        for (ItemStack s : inv.offhand) if (s.is(item)) return true;
        return false;
    }

    private ShopRewards() {}
}
