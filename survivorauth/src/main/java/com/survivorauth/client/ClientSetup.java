package com.survivorauth.client;

import com.survivorauth.SurvivorAuth;
import com.survivorauth.inv.InvRegistry;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Registro (lado do cliente, bus do mod) da tela do inventário de sobrevivência. */
@EventBusSubscriber(modid = SurvivorAuth.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(InvRegistry.MENU.get(), SurvivorInventoryScreen::new);
    }

    private ClientSetup() {}
}
