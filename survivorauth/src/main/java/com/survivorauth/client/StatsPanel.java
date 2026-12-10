package com.survivorauth.client;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import com.survivorauth.net.Rank;
import com.survivorauth.net.RankingPayload;
import com.survivorauth.net.RankingRequestPayload;
import com.survivorauth.net.Team;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Painel da aba ESTATÍSTICAS. Tudo vem das estatísticas reais do Minecraft (as que o servidor guarda em
 * world/stats e manda ao cliente): abates, mortes, zumbis, tempo de jogo, dano, distância...
 * O RANKING é montado no servidor (RankingService) com as estatísticas de todos os jogadores.
 *
 * Não há sistema de vitórias, extrações, headshots nem classe no mod, então esses números não aparecem
 * (em vez de inventar valores). Patente: ver net/Rank.java.
 */
final class StatsPanel {
    private static final String[] TABS = {"profile", "ranking"};
    private static final int GREEN = 0xFF4FD05F, BLUE = 0xFF4FA3D8, WHITE = 0xFFF2EEE4, GOLD = 0xFFD9A81E;
    private static final NumberFormat NUM = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"));

    private static final String[] SKULL = {"..####..", ".######.", "#.####.#", "########", "########", ".##..##.", "..####..", "..#..#.."};
    private static final String[] GRAVE = {"..####..", ".######.", ".##..##.", ".######.", ".######.", ".######.", ".######.", "########"};
    private static final String[] CHART = {"........", "......##", ".....###", ".##.####", ".##.####", ".#######", ".#######", "########"};
    private static final String[] ZOMBIE = {"########", "########", "#..##..#", "########", "#.####.#", "#......#", "########", "########"};
    private static final String[] SWORD = {"......##", ".....###", "....###.", "#..###..", ".####...", "..##....", ".#.#....", "#......."};
    private static final String[] HEART = {".##..##.", "########", "########", "########", ".######.", "..####..", "...##...", "........"};
    private static final String[] FLAG = {"#####...", "######..", "#####...", "#.......", "#.......", "#.......", "#.......", "#......."};
    private static final String[] VEST = {"##....##", "###..###", "########", "########", "########", "########", ".######.", ".######."};

    private static List<RankingPayload.Entry> ranking = null;

    private final int accent, textColor, dim;
    private int tab = 0, ticks = 0;
    private int px, pw, top, bottom;
    private final int[][] tabRect = new int[TABS.length][4];

    StatsPanel(int accent, int textColor, int dim) {
        this.accent = accent;
        this.textColor = textColor;
        this.dim = dim;
    }

    // ------------------------------------------------------------------ dados do servidor

    static void setRanking(List<RankingPayload.Entry> entries) {
        ranking = entries;
    }

    /** Pede ao servidor as estatísticas do jogador (o Minecraft responde com o StatsCounter). */
    static void requestStats() {
        var conn = Minecraft.getInstance().getConnection();
        if (conn != null) conn.send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
    }

    private static void requestRanking() {
        try {
            PacketDistributor.sendToServer(RankingRequestPayload.INSTANCE);
        } catch (Exception ignored) {
            // servidor sem o mod / sem conexão
        }
    }

    /** Chamado quando a aba é aberta. */
    void onOpen() {
        ticks = 0;
        requestStats();
        requestRanking();
    }

    /** Chamado a cada tick enquanto a aba está aberta: atualiza os números a cada ~5 s. */
    void tick() {
        if (++ticks >= 100) {
            ticks = 0;
            requestStats();
            requestRanking();
        }
    }

    /** Nome da patente atual do jogador (para o canto superior da tela). */
    static Component rankName() {
        return Component.translatable("survivorauth.rank." + Rank.level(score()));
    }

    static int score() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return 0;
        StatsCounter st = p.getStats();
        return Rank.score(Rank.custom(st, "player_kills"), Rank.zombies(st), Rank.custom(st, "mob_kills"));
    }

    // ------------------------------------------------------------------ layout e entrada

    void layout(Font font, int screenW, int left, int top, int bottom) {
        px = left;
        pw = Math.min(420, (int) (screenW * 0.50f));
        this.top = top;
        this.bottom = bottom;
        int x = px;
        for (int i = 0; i < TABS.length; i++) {
            int w = font.width(tabLabel(TABS[i]));
            tabRect[i][0] = x; tabRect[i][1] = top; tabRect[i][2] = w; tabRect[i][3] = 14;
            x += w + 18;
        }
    }

    boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        for (int i = 0; i < tabRect.length; i++) {
            int[] r = tabRect[i];
            if (mx >= r[0] - 3 && mx < r[0] + r[2] + 3 && my >= r[1] && my < r[1] + r[3]) {
                tab = i;
                return true;
            }
        }
        return false;
    }

    private static Component tabLabel(String key) {
        return Component.translatable("survivorauth.stats.tab." + key);
    }

    // ------------------------------------------------------------------ desenho

    void render(GuiGraphics g, Font font, int mx, int my) {
        g.fill(px, top + 16, px + pw, top + 17, Scenery.withAlpha(dim, 0x50));
        for (int i = 0; i < TABS.length; i++) {
            int[] r = tabRect[i];
            boolean on = i == tab;
            boolean hov = mx >= r[0] - 3 && mx < r[0] + r[2] + 3 && my >= r[1] && my < r[1] + r[3];
            g.drawString(font, tabLabel(TABS[i]), r[0], r[1] + 3, on ? accent : hov ? textColor : Scenery.withAlpha(textColor, 0xB0), false);
            if (on) g.fill(r[0], top + 16, r[0] + r[2], top + 17, accent);
        }
        if (tab == 0) drawProfile(g, font); else drawRanking(g, font);
    }

    private void text(GuiGraphics g, Font font, Component c, float x, float y, float s, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0f);
        g.pose().scale(s, s, 1f);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }

    private void drawProfile(GuiGraphics g, Font font) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        StatsCounter st = p.getStats();

        int kills = Rank.custom(st, "player_kills");
        int deaths = Rank.custom(st, "deaths");
        int zombies = Rank.zombies(st);
        int mobs = Rank.custom(st, "mob_kills");
        long dealt = Rank.custom(st, "damage_dealt") / 10L;
        long taken = Rank.custom(st, "damage_taken") / 10L;
        long playTicks = Rank.custom(st, "play_time");
        if (playTicks == 0) playTicks = Rank.custom(st, "play_one_minute"); // nome antigo da estatística
        double km = (Rank.custom(st, "walk_one_cm") + Rank.custom(st, "sprint_one_cm")) / 100000.0;
        long alive = Rank.custom(st, "time_since_death");

        int score = Rank.score(kills, zombies, mobs);
        int lvl = Rank.level(score);
        boolean max = lvl >= Rank.THRESHOLDS.length - 1;

        int y = top + 24;

        // patente
        RankArt.draw(g, lvl, px + 18, y + 16, 32, 0xFF);
        text(g, font, Component.translatable("survivorauth.stats.rank", lvl + 1), px + 40, y, 0.7f, accent);
        text(g, font, Component.translatable("survivorauth.rank." + lvl), px + 40, y + 9, 1.4f, WHITE);
        Component played = Component.translatable("survivorauth.stats.playtime", duration(playTicks));
        text(g, font, played, px + pw - font.width(played) * 0.7f, y + 2, 0.7f, dim);

        int by = y + 27;
        int cur = Rank.THRESHOLDS[lvl];
        int next = max ? cur : Rank.THRESHOLDS[lvl + 1];
        float frac = max ? 1f : (score - cur) / (float) Math.max(1, next - cur);
        g.fill(px, by, px + pw, by + 2, Scenery.withAlpha(textColor, 0x30));
        g.fill(px, by, px + Math.round(pw * Math.min(1f, frac)), by + 2, accent);
        text(g, font, Component.translatable("survivorauth.stats.points", fmt(score), fmt(next)), px, by + 5, 0.65f, dim);
        Component nextName = max ? Component.translatable("survivorauth.stats.maxrank")
                : Component.translatable("survivorauth.stats.next", Component.translatable("survivorauth.rank." + (lvl + 1)));
        text(g, font, nextName, px + pw - font.width(nextName) * 0.65f, by + 5, 0.65f, dim);

        // quadros de números
        int ty = by + 17;
        int gap = 4, tw = (pw - 2 * gap) / 3;
        int th = Math.max(30, Math.min(42, (bottom - ty - 70) / 2));
        tile(g, font, px, ty, tw, th, "kills", fmt(kills), SKULL);
        tile(g, font, px + tw + gap, ty, tw, th, "deaths", fmt(deaths), GRAVE);
        tile(g, font, px + 2 * (tw + gap), ty, tw, th, "kd",
                deaths == 0 ? fmt(kills) : String.format(Locale.ROOT, "%.2f", kills / (double) deaths), CHART);
        int ty2 = ty + th + gap;
        tile(g, font, px, ty2, tw, th, "zombies", fmt(zombies), ZOMBIE);
        tile(g, font, px + tw + gap, ty2, tw, th, "mobs", fmt(mobs), SWORD);
        tile(g, font, px + 2 * (tw + gap), ty2, tw, th, "dealt", fmt(dealt), HEART);

        // progresso
        int ly = ty2 + th + 10;
        if (ly + 12 > bottom) return;
        g.drawString(font, Component.translatable("survivorauth.stats.progress"), px, ly, accent, false);
        ly += 12;
        String[][] rows = {
                {"taken", fmt(taken)},
                {"distance", String.format(Locale.ROOT, "%.1f km", km)},
                {"alive", duration(alive)},
                {"playtime", duration(playTicks)}};
        for (String[] r : rows) {
            if (ly + 10 > bottom - 52) break; // deixa espaço para o loadout
            g.fill(px, ly - 2, px + pw, ly + 9, 0x30000000);
            g.drawString(font, Component.translatable("survivorauth.stats.row." + r[0]), px + 6, ly, textColor, false);
            g.drawString(font, r[1], px + pw - 6 - font.width(r[1]), ly, WHITE, false);
            ly += 12;
        }

        // loadout atual
        int ky = Math.max(ly + 6, bottom - 44);
        if (ky + 34 > bottom + 4) return;
        g.drawString(font, Component.translatable("survivorauth.stats.loadout"), px, ky, accent, false);
        ky += 11;
        int lh = Math.min(30, bottom - ky);
        if (lh < 24) return;

        Team team = ClientTeam.get();
        Component teamName = team == null ? Component.literal("-") : Component.translatable("survivorauth.team." + team.id);
        loadout(g, font, px, ky, tw, lh, "team", teamName, null, team == null ? WHITE : team.color, FLAG);

        ItemStack hand = p.getMainHandItem();
        Component handName = hand.isEmpty() ? Component.translatable("survivorauth.stats.hand.empty") : hand.getHoverName();
        loadout(g, font, px + tw + gap, ky, tw, lh, "hand", handName, null, WHITE, SWORD);

        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        Component chestName = chest.isEmpty() ? Component.literal("-") : chest.getHoverName();
        Component armor = Component.translatable("survivorauth.inv.armor", p.getArmorValue());
        loadout(g, font, px + 2 * (tw + gap), ky, tw, lh, "protection", chestName, armor, WHITE, VEST);
    }

    private void tile(GuiGraphics g, Font font, int x, int y, int w, int h, String key, String value, String[] icon) {
        g.fillGradient(x, y, x + w, y + h, 0xE0171B1C, 0xE00B0D0E);
        border(g, x, y, w, h, Scenery.withAlpha(dim, 0x40));
        text(g, font, Component.translatable("survivorauth.stats." + key), x + 6, y + 5, 0.65f, textColor);
        text(g, font, Component.literal(value), x + 6, y + h / 2f - 1, 1.6f, WHITE);
        bitmap(g, icon, x + w - 22, y + h - 22, 2, Scenery.withAlpha(textColor, 0x70));
    }

    private void loadout(GuiGraphics g, Font font, int x, int y, int w, int h, String key, Component value,
                         Component sub, int color, String[] icon) {
        g.fillGradient(x, y, x + w, y + h, 0xE0171B1C, 0xE00B0D0E);
        border(g, x, y, w, h, Scenery.withAlpha(dim, 0x40));
        text(g, font, Component.translatable("survivorauth.stats.l." + key), x + 6, y + 4, 0.6f, dim);
        String v = font.plainSubstrByWidth(value.getString(), Math.round((w - 28) / 0.85f));
        text(g, font, Component.literal(v), x + 6, y + 13, 0.85f, color);
        if (sub != null) text(g, font, sub, x + 6, y + 22, 0.6f, BLUE);
        bitmap(g, icon, x + w - 15, y + h / 2 - 4, 1, Scenery.withAlpha(textColor, 0x60));
    }

    private void drawRanking(GuiGraphics g, Font font) {
        int y = top + 26;
        Component head = Component.translatable("survivorauth.stats.col.player");
        int cK = px + (int) (pw * 0.56f), cD = px + (int) (pw * 0.68f), cR = px + (int) (pw * 0.80f), cZ = px + pw - 6;
        g.drawString(font, "#", px + 6, y, dim, false);
        g.drawString(font, head, px + 22, y, dim, false);
        right(g, font, Component.translatable("survivorauth.stats.kills").getString(), cK, y, dim);
        right(g, font, Component.translatable("survivorauth.stats.deaths").getString(), cD, y, dim);
        right(g, font, Component.translatable("survivorauth.stats.kd").getString(), cR, y, dim);
        right(g, font, Component.translatable("survivorauth.stats.zombies").getString(), cZ, y, dim);
        y += 12;

        if (ranking == null) {
            g.drawString(font, Component.translatable("survivorauth.stats.ranking.loading"), px + 6, y + 4, dim, false);
            return;
        }
        if (ranking.isEmpty()) {
            g.drawString(font, Component.translatable("survivorauth.stats.ranking.empty"), px + 6, y + 4, dim, false);
            return;
        }
        String me = Minecraft.getInstance().getUser().getName();
        int i = 1;
        for (var e : ranking) {
            if (y + 15 > bottom) break;
            boolean mine = e.name().equalsIgnoreCase(me);
            g.fill(px, y - 2, px + pw, y + 13, mine ? Scenery.withAlpha(accent, 0x40) : (i % 2 == 0 ? 0x30000000 : 0x18000000));
            g.drawString(font, String.valueOf(i), px + 6, y + 1, i <= 3 ? GOLD : textColor, false);
            g.drawString(font, font.plainSubstrByWidth(e.name(), cK - px - 70), px + 22, y + 1, mine ? WHITE : textColor, false);
            right(g, font, fmt(e.kills()), cK, y + 1, WHITE);
            right(g, font, fmt(e.deaths()), cD, y + 1, WHITE);
            right(g, font, e.deaths() == 0 ? fmt(e.kills()) : String.format(Locale.ROOT, "%.2f", e.kills() / (double) e.deaths()), cR, y + 1, WHITE);
            right(g, font, fmt(e.zombies()), cZ, y + 1, WHITE);
            y += 15;
            i++;
        }
    }

    private static void right(GuiGraphics g, Font font, String s, int x, int y, int color) {
        g.drawString(font, s, x - font.width(s), y, color, false);
    }

    // ------------------------------------------------------------------ helpers

    private static void bitmap(GuiGraphics g, String[] rows, int x, int y, int s, int color) {
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == '#') g.fill(x + c * s, y + r * s, x + (c + 1) * s, y + (r + 1) * s, color);
            }
        }
    }

    /** "4 h 12 min" ou "35 min" a partir de ticks do jogo (20 por segundo). */
    private static String duration(long ticks) {
        long minutes = ticks / 20L / 60L;
        if (minutes < 60) return minutes + " min";
        return (minutes / 60) + " h " + String.format(Locale.ROOT, "%02d", minutes % 60) + " min";
    }

    private static String fmt(long v) {
        return NUM.format(v);
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }
}
