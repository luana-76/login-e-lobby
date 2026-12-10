package com.survivorauth.client;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;
import com.survivorauth.SurvivorAuth;

import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/** Registra a tecla "Abrir lobby" (padrão: ENTER; dá para trocar em Opções > Controles). Só cliente. */
@EventBusSubscriber(modid = SurvivorAuth.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LobbyKey {
    public static final KeyMapping OPEN_LOBBY = new KeyMapping(
            "key.survivorauth.lobby", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_ENTER, "key.categories.survivorauth");

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_LOBBY);
    }

    private LobbyKey() {}
}
