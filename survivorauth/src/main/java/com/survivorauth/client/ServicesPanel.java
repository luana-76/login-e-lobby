package com.survivorauth.client;

import com.survivorauth.config.ClientConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

/**
 * Aba SERVIÇOS: trocar de conta, Discord, suporte, tela original do Minecraft e sair do jogo.
 * Os links do Discord e do suporte ficam em config/survivorauth-client.toml (menu.discordUrl / menu.supportUrl).
 */
final class ServicesPanel {
    private static final int WHITE = 0xFFF2EEE4, DANGER = 0xFFE05050;
    private static final String[] KEYS = {"account", "discord", "support", "original", "quit"};
    private static final String[][] ICONS = {
            {"..####..", ".#....#.", ".#....#.", "..####..", "........", ".######.", "#......#", "#......#"},
            {"########", "#......#", "#.#..#.#", "#......#", "#......#", "####..##", "...#....", "..#....."},
            {"..####..", ".#....#.", "#..##..#", "#......#", "#..##..#", "#..##..#", ".#....#.", "..####.."},
            {"#.......", "###.....", "#####...", "#######.", "#####...", "###.....", "#.......", "........"},
            {"####....", "#.......", "#...#...", "#..####.", "#...#...", "#.......", "####....", "........"}};

    private final int accent, textColor, dim;
    private final Screen parent;
    private int x, w, top;
    private static final int ROW_H = 42;

    ServicesPanel(int accent, int textColor, int dim, Screen parent) {
        this.accent = accent;
        this.textColor = textColor;
        this.dim = dim;
        this.parent = parent;
    }

    void layout(int screenW, int left, int top) {
        this.x = left;
        this.w = Math.min(390, (int) (screenW * 0.48f));
        this.top = top;
    }

    private int rowAt(double mx, double my) {
        if (mx < x || mx >= x + w || my < top + 1) return -1;
        int i = (int) ((my - top - 1) / ROW_H);
        return i >= 0 && i < KEYS.length ? i : -1;
    }

    // ------------------------------------------------------------------ ações

    boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        int i = rowAt(mx, my);
        if (i < 0) return false;
        Minecraft mc = Minecraft.getInstance();
        switch (KEYS[i]) {
            case "account" -> leave(mc, false);
            case "discord" -> openLink(mc, ClientConfig.DISCORD_URL.get());
            case "support" -> openLink(mc, ClientConfig.SUPPORT_URL.get());
            case "original" -> leave(mc, true);
            default -> mc.stop();
        }
        return true;
    }

    private void openLink(Minecraft mc, String url) {
        String u = url == null ? "" : url.trim();
        if (u.startsWith("http://") || u.startsWith("https://")) ConfirmLinkScreen.confirmLinkNow(parent, u);
    }

    /** Sai do servidor/mundo. original = true volta à tela inicial; false (trocar de conta) abre a lista de servidores. */
    private static void leave(Minecraft mc, boolean original) {
        if (mc.level == null) {
            mc.setScreen(new TitleScreen());
            return;
        }
        boolean local = mc.isLocalServer();
        mc.level.disconnect();
        if (local) mc.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
        else mc.disconnect();
        TitleScreen title = new TitleScreen();
        mc.setScreen(local || original ? title : new JoinMultiplayerScreen(title));
    }

    // ------------------------------------------------------------------ desenho

    void render(GuiGraphics g, Font font, int mx, int my) {
        g.fill(x, top, x + w, top + 1, accent);
        int hover = rowAt(mx, my);
        for (int i = 0; i < KEYS.length; i++) {
            int y = top + 1 + i * ROW_H;
            boolean quit = i == KEYS.length - 1;
            boolean noLink = (i == 1 && !hasLink(ClientConfig.DISCORD_URL.get())) || (i == 2 && !hasLink(ClientConfig.SUPPORT_URL.get()));
            if (i == hover) {
                g.fill(x, y, x + w, y + ROW_H - 2, Scenery.withAlpha(accent, 0x40));
                g.fill(x, y, x + w, y + 1, Scenery.withAlpha(accent, 0x90));
                g.fill(x, y + ROW_H - 3, x + w, y + ROW_H - 2, Scenery.withAlpha(accent, 0x90));
            }
            int tint = quit ? DANGER : i == hover ? WHITE : Scenery.withAlpha(textColor, noLink ? 0x60 : 0xC0);
            bitmap(g, ICONS[i], x + 12, y + 10, 2, tint);

            Component title = Component.translatable("survivorauth.services." + KEYS[i]);
            Component sub = noLink ? Component.translatable("survivorauth.services.nolink")
                    : Component.translatable("survivorauth.services." + KEYS[i] + ".sub", Component.translatable("survivorauth.title"));
            text(g, font, title, x + 44, y + 9, 1.0f, quit ? DANGER : noLink ? dim : WHITE);
            text(g, font, sub, x + 44, y + 22, 0.8f, dim);
        }
    }

    private static boolean hasLink(String url) {
        return url != null && (url.trim().startsWith("http://") || url.trim().startsWith("https://"));
    }

    private void text(GuiGraphics g, Font font, Component c, float tx, float ty, float s, int color) {
        g.pose().pushPose();
        g.pose().translate(tx, ty, 0f);
        g.pose().scale(s, s, 1f);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }

    private static void bitmap(GuiGraphics g, String[] rows, int bx, int by, int s, int color) {
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == '#') g.fill(bx + c * s, by + r * s, bx + (c + 1) * s, by + (r + 1) * s, color);
            }
        }
    }
}
