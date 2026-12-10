package com.survivorauth.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import com.survivorauth.SurvivorAuth;

/**
 * Insígnias das patentes: 10 emblemas (textures/gui/rank/rank_0.png ... rank_9.png), um por patente.
 * Para trocar a arte, basta substituir os PNGs (128x128, com transparência).
 */
final class RankArt {
    private static final int COUNT = 10;
    private static final ResourceLocation[] TEX = new ResourceLocation[COUNT];

    static {
        for (int i = 0; i < COUNT; i++) {
            TEX[i] = ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "textures/gui/rank/rank_" + i + ".png");
        }
    }

    /** Desenha a insígnia do nível centrada em (cx, cy), cabendo num quadrado de "size" px. alpha 0..255. */
    static void draw(GuiGraphics g, int level, int cx, int cy, int size, int alpha) {
        int i = Math.max(0, Math.min(COUNT - 1, level));
        float a = Math.max(0, Math.min(255, alpha)) / 255f;
        g.setColor(1f, 1f, 1f, a);
        g.blit(TEX[i], cx - size / 2, cy - size / 2, size, size, 0f, 0f, 128, 128, 128, 128);
        g.setColor(1f, 1f, 1f, 1f);
    }

    private RankArt() {}
}
