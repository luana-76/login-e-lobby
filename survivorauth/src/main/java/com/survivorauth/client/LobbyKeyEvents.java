package com.survivorauth.client;

import com.survivorauth.SurvivorAuth;
import com.survivorauth.config.ClientConfig;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Abre o lobby quando a tecla é apertada durante o jogo (sem nenhuma tela aberta). Só cliente. */
@EventBusSubscriber(modid = SurvivorAuth.MODID, value = Dist.CLIENT)
public final class LobbyKeyEvents {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        // consome todos os cliques acumulados, mesmo quando não vai abrir
        boolean pressed = false;
        while (LobbyKey.OPEN_LOBBY.consumeClick()) pressed = true;

        if (!pressed) return;
        if (mc.player == null || mc.level == null || mc.screen != null) return; // só em jogo, sem chat/inventário abertos
        if (ClientTeam.get() == null) return; // ainda não terminou o login
        if (!ClientConfig.SHOW_MENU.get()) return;

        mc.setScreen(new MainMenuScreen());
    }

    private LobbyKeyEvents() {}
}
