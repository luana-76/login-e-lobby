package com.survivorauth.client;

import java.text.NumberFormat;
import java.util.Locale;

import com.survivorauth.net.Rank;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * Aba CARREIRA: patente atual com a barra de progresso e a grade com todas as patentes
 * (conquistadas acesas, atual destacada, bloqueadas apagadas). Os pontos vêm das estatísticas reais
 * do jogador (ver StatsPanel / net.Rank). Passe o mouse (ou clique) numa patente para ver os detalhes.
 */
final class CareerPanel {
    private static final int GREEN = 0xFF4FD05F, WHITE = 0xFFF2EEE4, GOLD = 0xFFD9A81E;
    private static final NumberFormat NUM = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"));
    private static final int COLS = 10;

    private final int accent, textColor, dim;
    private int left, right, top, bottom, headerH, cell, gridX, gridY, rows;
    private int selected = -1;

    CareerPanel(int accent, int textColor, int dim) {
        this.accent = accent;
        this.textColor = textColor;
        this.dim = dim;
    }

    void layout(int screenW, int left, int top, int bottom) {
        this.left = left;
        this.right = screenW - left;
        this.top = top;
        this.bottom = bottom;
        headerH = 46;
        rows = (Rank.THRESHOLDS.length + COLS - 1) / COLS;
        cell = Math.max(18, Math.min(50, (right - left) / COLS));
        gridX = left + ((right - left) - cell * COLS) / 2;
        gridY = top + headerH + 12;
    }

    private int cellAt(double mx, double my) {
        if (mx < gridX || my < gridY) return -1;
        int c = (int) ((mx - gridX) / cell), r = (int) ((my - gridY) / cell);
        if (c >= COLS || r >= rows) return -1;
        int i = r * COLS + c;
        return i < Rank.THRESHOLDS.length ? i : -1;
    }

    boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        int i = cellAt(mx, my);
        if (i < 0) return false;
        selected = i;
        return true;
    }

    private static int score() {
        return StatsPanel.score();
    }

    void render(GuiGraphics g, Font font, int mx, int my) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        int score = score();
        int lvl = Rank.level(score);
        boolean max = lvl >= Rank.THRESHOLDS.length - 1;

        // cabeçalho
        g.fill(left, top, right, top + headerH, 0xCC060706);
        g.fill(left, top, right, top + 1, accent);
        RankArt.draw(g, lvl, left + 28, top + headerH / 2 + 1, 38, 0xFF);
        text(g, font, Component.translatable("survivorauth.career.title", lvl + 1), left + 56, top + 9, 0.7f, accent);
        text(g, font, Component.translatable("survivorauth.rank." + lvl), left + 56, top + 19, 1.4f, WHITE);

        int cur = Rank.THRESHOLDS[lvl];
        int next = max ? cur : Rank.THRESHOLDS[lvl + 1];
        float frac = max ? 1f : (score - cur) / (float) Math.max(1, next - cur);
        int bx = left + Math.max(150, (right - left) / 4);
        int bw = Math.max(40, (int) ((right - left) * 0.30f));
        g.fill(bx, top + 31, bx + bw, top + 33, Scenery.withAlpha(textColor, 0x30));
        g.fill(bx, top + 31, bx + Math.round(bw * Math.min(1f, frac)), top + 33, accent);
        text(g, font, Component.translatable("survivorauth.career.points", NUM.format(score), NUM.format(next)),
                bx + bw + 10, top + 28, 0.7f, dim);
        Component nextName = max ? Component.translatable("survivorauth.stats.maxrank")
                : Component.translatable("survivorauth.career.next", Component.translatable("survivorauth.rank." + (lvl + 1)));
        text(g, font, nextName, right - 8 - font.width(nextName) * 0.7f, top + 10, 0.7f, dim);

        // grade de patentes
        int hover = cellAt(mx, my);
        for (int i = 0; i < Rank.THRESHOLDS.length; i++) {
            int x = gridX + (i % COLS) * cell, y = gridY + (i / COLS) * cell;
            boolean done = i < lvl, cur2 = i == lvl;
            g.fill(x + 1, y + 1, x + cell - 1, y + cell - 1, cur2 ? 0x66202824 : 0x44101312);
            RankArt.draw(g, i, x + cell / 2, y + cell / 2, cell - 8, cur2 || done ? 0xFF : 0x50);
            if (cur2) border(g, x + 1, y + 1, cell - 2, cell - 2, accent);
            else if (i == hover || i == selected) border(g, x + 1, y + 1, cell - 2, cell - 2, Scenery.withAlpha(textColor, 0x80));
        }

        // detalhes da patente (mouse em cima, ou a clicada; por padrão a atual)
        int shown = hover >= 0 ? hover : selected >= 0 ? selected : lvl;
        // colada no rodapé (fim do painel); se a tela for baixa demais, fica logo abaixo da grade
        int minY = gridY + rows * cell + 10;
        int iy = Math.max(minY, bottom - 40);
        if (iy + 36 > bottom) return;
        g.fill(left, iy, right, iy + 1, Scenery.withAlpha(dim, 0x50));
        RankArt.draw(g, shown, left + 20, iy + 22, 30, 0xFF);
        text(g, font, Component.translatable("survivorauth.career.title", shown + 1), left + 44, iy + 7, 0.7f, accent);
        text(g, font, Component.translatable("survivorauth.rank." + shown), left + 44, iy + 17, 1.2f, WHITE);
        Component req = Component.translatable("survivorauth.career.req", NUM.format(Rank.THRESHOLDS[shown]));
        text(g, font, req, left + 44, iy + 31, 0.7f, dim);

        Component status;
        int color;
        if (shown == lvl) {
            status = Component.translatable(max ? "survivorauth.career.status.maxdone" : "survivorauth.career.status.current");
            color = accent;
        } else if (shown < lvl) {
            status = Component.translatable("survivorauth.career.status.done");
            color = GREEN;
        } else {
            status = Component.translatable("survivorauth.career.status.locked", NUM.format(Rank.THRESHOLDS[shown] - score));
            color = dim;
        }
        g.drawString(font, status, right - 8 - font.width(status), iy + 10, color, false);
        Component tip = Component.translatable("survivorauth.career.tip");
        text(g, font, tip, right - 8 - font.width(tip) * 0.7f, iy + 24, 0.7f, Scenery.withAlpha(textColor, 0x90));
    }

    private void text(GuiGraphics g, Font font, Component c, float x, float y, float s, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0f);
        g.pose().scale(s, s, 1f);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }
}
