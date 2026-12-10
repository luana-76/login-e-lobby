package com.survivorauth.client;

import java.text.NumberFormat;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Aba BATTLE PASS (Passe de Sobrevivência): trilha GRÁTIS e PREMIUM por nível, barra de XP, próxima recompensa
 * e desafios do dia/semana. Regras e números em BattlePassData. Roda do mouse ou setas rolam a trilha;
 * clique numa recompensa liberada para resgatar.
 */
final class BattlePassPanel {
    private static final int GREEN = 0xFF63D17A, WHITE = 0xFFF2EEE4, GOLD = 0xFFE2B33D, OLIVE = 0xFF8FA23A;
    private static final NumberFormat NUM = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"));
    private static final int LABEL_W = 54;

    private final int accent, textColor, dim;
    private int left, top, bottom, pw;
    private int cell, tx, ncols, trackY;
    private int scroll = -1;
    private boolean weekly = false;
    private int ticks = 0;

    private final int[] btnAll = new int[4], btnClaim = new int[4], btnToggle = new int[4], btnPrev = new int[4], btnNext = new int[4];
    private int hoverLevel = 0;
    private boolean hoverPremium = false;

    BattlePassPanel(int accent, int textColor, int dim) {
        this.accent = accent;
        this.textColor = textColor;
        this.dim = dim;
    }

    /** Largura usada pelo painel (o boneco do menu fica à direita dela). */
    int width() {
        return pw;
    }

    void onOpen() {
        scroll = -1; // recentra no nível atual
    }

    void layout(int screenW, int left, int top, int bottom) {
        this.left = left;
        this.top = top;
        this.bottom = bottom;
        pw = Math.max(320, Math.min((int) (screenW * 0.64f), screenW - 2 * left - 120));
        int fixed = 36 + 48 + 12 + 2 + 10 + 80; // título + nível + cabeçalho da trilha + espaços + cartões de baixo
        cell = Math.max(28, Math.min(46, (bottom - top - fixed) / 2));
        tx = left + LABEL_W + 2;
        ncols = Math.max(3, (pw - LABEL_W - 2) / cell);
        trackY = top + 36 + 48;
    }

    // ------------------------------------------------------------------ entrada

    private static boolean in(int[] r, double mx, double my) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    private void clampScroll() {
        scroll = Math.max(1, Math.min(BattlePassData.MAX_LEVEL - ncols + 1, scroll));
    }

    boolean mouseScrolled(double mx, double my, double dy) {
        if (my < trackY - 4 || my > trackY + 12 + 2 * cell + 8 || mx < left || mx > left + pw) return false;
        if (scroll < 0) return false;
        scroll += dy > 0 ? -2 : 2;
        clampScroll();
        return true;
    }

    boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        if (in(btnPrev, mx, my)) {
            scroll -= ncols - 1;
            clampScroll();
            return true;
        }
        if (in(btnNext, mx, my)) {
            scroll += ncols - 1;
            clampScroll();
            return true;
        }
        if (in(btnAll, mx, my)) {
            int l = BattlePassData.firstClaimable();
            if (l == 0) l = Math.min(BattlePassData.MAX_LEVEL, BattlePassData.level() + 1);
            scroll = l - ncols / 2;
            clampScroll();
            return true;
        }
        if (in(btnToggle, mx, my)) {
            weekly = !weekly;
            return true;
        }
        if (in(btnClaim, mx, my)) {
            int l = shownLevel();
            if (l > 0) BattlePassData.claim(l, shownPremium());
            return true;
        }
        int[] hit = cellAt(mx, my);
        if (hit != null) {
            BattlePassData.claim(hit[0], hit[1] == 1);
            return true;
        }
        return false;
    }

    /** {nível, 0 grátis | 1 premium} da célula sob o mouse, ou null. */
    private int[] cellAt(double mx, double my) {
        if (scroll < 0 || mx < tx || mx >= tx + ncols * cell) return null;
        int c = (int) ((mx - tx) / cell);
        int level = scroll + c;
        if (level < 1 || level > BattlePassData.MAX_LEVEL) return null;
        int y0 = trackY + 12;
        if (my >= y0 && my < y0 + cell) return new int[] {level, 0};
        if (my >= y0 + cell + 2 && my < y0 + 2 * cell + 2) return new int[] {level, 1};
        return null;
    }

    // ------------------------------------------------------------------ desenho

    private int shownLevel() {
        if (hoverLevel > 0) return hoverLevel;
        int c = BattlePassData.firstClaimable();
        return c > 0 ? c : Math.min(BattlePassData.MAX_LEVEL, BattlePassData.level() + 1);
    }

    private boolean shownPremium() {
        if (hoverLevel > 0) return hoverPremium;
        int c = BattlePassData.firstClaimable();
        return c > 0 && !BattlePassData.claimable(c, false) && BattlePassData.claimable(c, true);
    }

    void render(GuiGraphics g, Font font, int mx, int my) {
        ticks++;
        int lvl = BattlePassData.level();
        if (scroll < 0) {
            scroll = lvl - ncols / 2;
            clampScroll();
        }
        int[] hit = cellAt(mx, my);
        hoverLevel = hit == null ? 0 : hit[0];
        hoverPremium = hit != null && hit[1] == 1;

        // título e contagem regressiva da temporada
        text(g, font, Component.literal("PASSE DE SOBREVIVÊNCIA"), left, top, 1.6f, WHITE);
        float tw = font.width("PASSE DE SOBREVIVÊNCIA") * 1.6f;
        text(g, font, Component.literal("— " + BattlePassData.SEASON_NAME), left + tw + 8, top + 4, 1.1f, dim);
        String ends;
        if (BattlePassData.seasonActive()) {
            Duration d = BattlePassData.untilSeasonEnd();
            ends = String.format("TERMINA EM: %d DIAS %s", d.toDays(), clock(d));
        } else {
            ends = LocalDateIsBefore() ? "A TEMPORADA COMEÇA EM BREVE" : "TEMPORADA ENCERRADA";
        }
        text(g, font, Component.literal(ends), left, top + 20, 0.8f, OLIVE);

        // nível e barra de XP
        int y0 = top + 36;
        hex(g, left + 20, y0 + 22, 18, accent);
        hex(g, left + 20, y0 + 22, 16, 0xFF0C0E0C);
        String ls = String.valueOf(lvl);
        text(g, font, Component.literal(ls), left + 20 - font.width(ls) * 1.4f / 2f, y0 + 17, 1.4f, WHITE);
        text(g, font, Component.literal("NÍVEL " + lvl), left + 46, y0 + 6, 1.2f, WHITE);
        boolean max = lvl >= BattlePassData.MAX_LEVEL;
        long have = BattlePassData.xpInLevel(), need = BattlePassData.cost(lvl);
        text(g, font, Component.literal(max ? "NÍVEL MÁXIMO" : NUM.format(have) + " / " + NUM.format(need) + " XP"),
                left + 46, y0 + 20, 0.8f, dim);
        int bw = Math.min(200, pw / 2 - 30);
        g.fill(left + 46, y0 + 32, left + 46 + bw, y0 + 35, Scenery.withAlpha(textColor, 0x30));
        float frac = max ? 1f : Math.min(1f, have / (float) need);
        g.fill(left + 46, y0 + 32, left + 46 + Math.round(bw * frac), y0 + 35, OLIVE);
        set(btnAll, left + pw - 118, y0 + 8, 118, 20);
        button(g, font, btnAll, "VER RECOMPENSAS", mx, my, BattlePassData.firstClaimable() > 0);

        drawTrack(g, font, lvl, mx, my);
        drawBottom(g, font, lvl, mx, my);
    }

    private boolean LocalDateIsBefore() {
        return java.time.LocalDate.now().isBefore(BattlePassData.SEASON_START);
    }

    private static String clock(Duration d) {
        return String.format("%02d:%02d:%02d", d.toHoursPart(), d.toMinutesPart(), d.toSecondsPart());
    }

    private void drawTrack(GuiGraphics g, Font font, int lvl, int mx, int my) {
        int y0 = trackY + 12;
        int rowFree = y0, rowPrem = y0 + cell + 2;

        // rótulos GRÁTIS / PREMIUM
        g.fill(left, rowFree, left + LABEL_W, rowFree + cell, 0xAA0A0C0A);
        text(g, font, Component.literal("GRÁTIS"), left + LABEL_W / 2f - font.width("GRÁTIS") * 0.9f / 2f, rowFree + cell / 2f - 4, 0.9f, WHITE);
        boolean prem = BattlePassData.premiumActive();
        g.fill(left, rowPrem, left + LABEL_W, rowPrem + cell, 0xAA14100A);
        border(g, left, rowPrem, LABEL_W, cell, prem ? GOLD : Scenery.withAlpha(dim, 0x60));
        text(g, font, Component.literal("PREMIUM"), left + LABEL_W / 2f - font.width("PREMIUM") * 0.8f / 2f, rowPrem + cell / 2f - 8, 0.8f, GOLD);
        String st = prem ? "ATIVADO" : "INATIVO";
        text(g, font, Component.literal(st), left + LABEL_W / 2f - font.width(st) * 0.7f / 2f, rowPrem + cell / 2f + 3, 0.7f, prem ? GREEN : dim);

        // setas de rolagem
        set(btnPrev, left + pw - 34, trackY - 1, 15, 11);
        set(btnNext, left + pw - 17, trackY - 1, 15, 11);
        arrow(g, font, btnPrev, "<", mx, my);
        arrow(g, font, btnNext, ">", mx, my);

        for (int c = 0; c < ncols; c++) {
            int level = scroll + c;
            if (level > BattlePassData.MAX_LEVEL) break;
            int x = tx + c * cell;
            boolean cur = level == lvl;

            // número do nível
            g.fill(x, trackY, x + cell - 1, trackY + 11, cur ? 0x66202824 : 0x55000000);
            if (cur) border(g, x, trackY, cell - 1, 11, accent);
            String n = String.valueOf(level);
            text(g, font, Component.literal(n), x + (cell - 1) / 2f - font.width(n) * 0.9f / 2f, trackY + 2, 0.9f, cur ? WHITE : dim);

            drawCell(g, font, level, false, x, rowFree, lvl, cur);
            drawCell(g, font, level, true, x, rowPrem, lvl, cur);
        }
    }

    private void drawCell(GuiGraphics g, Font font, int level, boolean premium, int x, int y, int lvl, boolean cur) {
        BattlePassData.Reward r = BattlePassData.reward(level, premium);
        int w = cell - 1;
        boolean claimed = BattlePassData.claimed(level, premium);
        boolean can = BattlePassData.claimable(level, premium);
        boolean locked = level > lvl || (premium && !BattlePassData.premiumActive() && !claimed);

        g.fill(x, y, x + w, y + cell, premium ? 0x88181208 : 0x88101312);
        border(g, x, y, w, cell, can ? GOLD : cur ? Scenery.withAlpha(accent, 0xB0) : Scenery.withAlpha(textColor, 0x28));
        if (r.type() == BattlePassData.Type.ITEM) g.fill(x + 1, y + 1, x + w - 1, y + 3, r.color());

        float k = Math.min(1.1f, (cell - 18) / 16f);
        drawItem(g, r.icon(), x + w / 2f, y + cell / 2f - 3, Math.max(0.8f, k));
        String label = shortLabel(r);
        text(g, font, Component.literal(label), x + w / 2f - font.width(label) * 0.7f / 2f, y + cell - 10, 0.7f, locked ? dim : WHITE);

        if (claimed) {
            tick(g, x + w - 9, y + cell - 10, GREEN);
        } else if (locked) {
            g.fill(x, y, x + w, y + cell, 0x66000000);
            lock(g, x + w - 9, y + cell - 11);
        } else if (can && (ticks / 10) % 2 == 0) {
            border(g, x + 1, y + 1, w - 2, cell - 2, 0x88E2B33D);
        }
        if (level == hoverLevel && premium == hoverPremium) border(g, x, y, w, cell, 0xCCFFFFFF);
    }

    private static String shortLabel(BattlePassData.Reward r) {
        return switch (r.type()) {
            case MONEY -> (r.amount() / 1000) + "k";
            case CASH -> String.valueOf(r.amount());
            case ITEM -> "ITEM";
        };
    }

    private void drawBottom(GuiGraphics g, Font font, int lvl, int mx, int my) {
        int rowsBottom = trackY + 12 + 2 * cell + 2;
        int y = rowsBottom + 10;
        int h = Math.max(70, bottom - y);
        int leftW = (int) (pw * 0.46f), gap = 12;
        int rx = left + leftW + gap, rw = pw - leftW - gap;

        // ---- próxima recompensa / recompensa sob o mouse
        g.fill(left, y, left + leftW, y + h, 0x99000000);
        border(g, left, y, leftW, h, Scenery.withAlpha(textColor, 0x28));
        int sl = shownLevel();
        boolean sp = shownPremium();
        BattlePassData.Reward r = BattlePassData.reward(sl, sp);
        boolean hovering = hoverLevel > 0;
        text(g, font, Component.literal(hovering ? "RECOMPENSA" : BattlePassData.firstClaimable() > 0 ? "PRONTA PARA RESGATAR" : "PRÓXIMA RECOMPENSA"),
                left + 10, y + 8, 0.9f, OLIVE);
        text(g, font, Component.literal(r.name().toUpperCase(Locale.ROOT)), left + 10, y + 21, 1.2f, WHITE);
        Component sub = rewardSub(r, sp);
        text(g, font, sub, left + 10, y + 36, 0.8f, r.color());
        boolean claimed = BattlePassData.claimed(sl, sp);
        String when = claimed ? "Já resgatada" : sl <= lvl ? (sp && !BattlePassData.premiumActive() ? "Exige o Passe Premium" : "Liberada no Nível " + sl)
                : "Desbloqueia no Nível " + sl + " (faltam " + NUM.format(xpTo(sl, lvl)) + " XP)";
        text(g, font, Component.literal(when), left + 10, y + 49, 0.8f, dim);

        drawItem(g, r.icon(), left + leftW - 34, y + 30, 2.2f);

        set(btnClaim, left + leftW - 100, y + h - 26, 90, 18);
        boolean can = BattlePassData.claimable(sl, sp);
        button(g, font, btnClaim, claimed ? "RESGATADA" : "RESGATAR", mx, my, can);

        // ---- desafios
        g.fill(rx, y, rx + rw, y + h, 0x99000000);
        border(g, rx, y, rw, h, Scenery.withAlpha(textColor, 0x28));
        text(g, font, Component.literal(weekly ? "DESAFIOS SEMANAIS" : "DESAFIOS DIÁRIOS"), rx + 10, y + 8, 0.9f, OLIVE);
        Duration reset = weekly ? BattlePassData.untilNextWeek() : BattlePassData.untilTomorrow();
        String rs = weekly ? "REINICIA EM: " + reset.toDays() + "D " + clock(reset) : "REINICIA EM: " + clock(reset);
        text(g, font, Component.literal(rs), rx + rw - 10 - font.width(rs) * 0.7f, y + 9, 0.7f, dim);

        List<BattlePassData.Challenge> list = BattlePassData.challenges(weekly);
        int rowH = Math.max(15, (h - 26 - 24) / 3);
        for (int i = 0; i < list.size(); i++) {
            BattlePassData.Challenge c = list.get(i);
            int ry = y + 22 + i * rowH;
            boolean done = c.done();
            text(g, font, Component.literal(c.spec().text()), rx + 10, ry, 0.85f, done ? GREEN : WHITE);
            String pr = NUM.format(c.progress()) + " / " + NUM.format(c.spec().target());
            String xp = "+" + c.xp() + " XP";
            text(g, font, Component.literal(xp), rx + rw - 10 - font.width(xp) * 0.8f, ry, 0.8f, done ? GREEN : GOLD);
            text(g, font, Component.literal(pr), rx + rw - 62 - font.width(pr) * 0.8f, ry, 0.8f, dim);
            int bx = rx + 10, bwid = rw - 20;
            g.fill(bx, ry + 11, bx + bwid, ry + 13, Scenery.withAlpha(textColor, 0x28));
            g.fill(bx, ry + 11, bx + Math.round(bwid * Math.min(1f, c.progress() / (float) c.spec().target())), ry + 13, done ? GREEN : OLIVE);
        }
        set(btnToggle, rx + 10, y + h - 22, rw - 20, 16);
        button(g, font, btnToggle, weekly ? "VER DESAFIOS DIÁRIOS" : "VER DESAFIOS SEMANAIS", mx, my, true);
    }

    private static long xpTo(int target, int lvl) {
        long sum = BattlePassData.cost(lvl) - BattlePassData.xpInLevel();
        for (int l = lvl + 1; l < target; l++) sum += BattlePassData.cost(l);
        return Math.max(0, sum);
    }

    private static Component rewardSub(BattlePassData.Reward r, boolean premium) {
        String track = premium ? "PREMIUM" : "GRÁTIS";
        return switch (r.type()) {
            case ITEM -> {
                ShopData.Item it = ShopData.byId(r.itemId());
                yield it == null ? Component.literal(track)
                        : Component.translatable(it.rarity().key()).append(Component.literal(" • ")).append(Component.translatable(it.kind().key())).append(Component.literal(" • " + track));
            }
            case MONEY -> Component.literal("DINHEIRO • " + track);
            case CASH -> Component.literal("CASH • " + track);
        };
    }

    // ------------------------------------------------------------------ helpers de desenho

    private static void set(int[] r, int x, int y, int w, int h) {
        r[0] = x; r[1] = y; r[2] = w; r[3] = h;
    }

    private void button(GuiGraphics g, Font font, int[] r, String label, int mx, int my, boolean enabled) {
        boolean hov = enabled && in(r, mx, my);
        g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], enabled ? (hov ? 0xAA3B4A1E : 0x88262E14) : 0x66101010);
        border(g, r[0], r[1], r[2], r[3], enabled ? OLIVE : Scenery.withAlpha(dim, 0x60));
        float s = 0.9f;
        text(g, font, Component.literal(label), r[0] + r[2] / 2f - font.width(label) * s / 2f, r[1] + r[3] / 2f - 3.5f, s, enabled ? WHITE : dim);
    }

    private void arrow(GuiGraphics g, Font font, int[] r, String s, int mx, int my) {
        boolean hov = in(r, mx, my);
        g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], hov ? 0xAA3B4A1E : 0x66101010);
        border(g, r[0], r[1], r[2], r[3], Scenery.withAlpha(textColor, 0x50));
        text(g, font, Component.literal(s), r[0] + r[2] / 2f - font.width(s) * 0.9f / 2f, r[1] + 2, 0.9f, WHITE);
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }

    /** Hexágono (ponta para cima) preenchido, centrado em (cx, cy), raio r. */
    private static void hex(GuiGraphics g, int cx, int cy, int r, int color) {
        int hw = Math.round(r * 0.87f);
        for (int dy = -r; dy <= r; dy++) {
            int half = Math.abs(dy) <= r / 2 ? hw : Math.round(hw * (r - Math.abs(dy)) / (r / 2f));
            g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, color);
        }
    }

    private static void tick(GuiGraphics g, int x, int y, int color) {
        int[][] p = {{0, 3}, {1, 4}, {2, 5}, {3, 4}, {4, 3}, {5, 2}, {6, 1}};
        for (int[] q : p) g.fill(x + q[0], y + q[1], x + q[0] + 1, y + q[1] + 2, color);
    }

    private static void lock(GuiGraphics g, int x, int y) {
        int c = 0xFFB4B4B0;
        g.fill(x + 1, y, x + 5, y + 1, c);
        g.fill(x + 1, y, x + 2, y + 3, c);
        g.fill(x + 4, y, x + 5, y + 3, c);
        g.fill(x, y + 3, x + 6, y + 8, c);
    }

    private static void drawItem(GuiGraphics g, Item item, float cx, float cy, float k) {
        g.pose().pushPose();
        g.pose().translate(cx - 8f * k, cy - 8f * k, 0f);
        g.pose().scale(k, k, 1f);
        g.renderItem(new ItemStack(item), 0, 0);
        g.pose().popPose();
    }

    private void text(GuiGraphics g, Font font, Component c, float x, float y, float s, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0f);
        g.pose().scale(s, s, 1f);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }
}
