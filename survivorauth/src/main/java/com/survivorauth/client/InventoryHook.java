package com.survivorauth.client;

import com.survivorauth.SurvivorAuth;
import com.survivorauth.config.ClientConfig;
import com.survivorauth.net.OpenInventoryPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Troca o inventário padrão: quando o jogo vai abrir a tela do inventário de sobrevivência (tecla E),
 * cancela e pede ao servidor para abrir o inventário do mod. Sem o mod no servidor, o inventário normal continua.
 */
@EventBusSubscriber(modid = SurvivorAuth.MODID, value = Dist.CLIENT)
public final class InventoryHook {
    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof InventoryScreen)) return;
        if (!ClientConfig.CUSTOM_INVENTORY.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isCreative() || mc.player.isSpectator()) return;
        if (mc.getConnection() == null || !mc.getConnection().hasChannel(OpenInventoryPayload.TYPE)) return;
        event.setCanceled(true);
        PacketDistributor.sendToServer(new OpenInventoryPayload());
    }

    private InventoryHook() {}
}
