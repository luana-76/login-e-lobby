package com.survivorauth.inv;

import com.survivorauth.SurvivorAuth;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;

@EventBusSubscriber(modid = SurvivorAuth.MODID)
public final class InvEvents {

    /** Sem keepInventory, mochila e colete (slots extras) caem junto com o resto ao morrer. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        ExtraEquip extra = player.getData(InvRegistry.EXTRA);
        for (int i = 0; i < extra.getSlots(); i++) {
            ItemStack s = extra.getStackInSlot(i);
            if (s.isEmpty()) continue;
            ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), s.copy());
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
            extra.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    /** Se uma peça com bolsos quebrar (durabilidade), o conteúdo cai no chão em vez de sumir. */
    @SubscribeEvent
    public static void onBreak(PlayerDestroyItemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemContainerContents contents = event.getOriginal().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        for (ItemStack s : contents.nonEmptyItems()) {
            player.drop(s.copy(), false);
        }
    }

    private InvEvents() {}
}
