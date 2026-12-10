package com.survivorauth.client;

import java.util.ArrayList;
import java.util.List;

import com.survivorauth.inv.GroundContainer;
import com.survivorauth.inv.Group;
import com.survivorauth.inv.SurvivorMenu;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

/**
 * Inventário de sobrevivência no layout do protótipo "inventario.html": uma janela central com as abas
 * Craft / Personagem e, quando existe um contêiner próximo, Arredores. A Mochila fica à esquerda e, à direita,
 * aparecem a Bancada, os espaços individuais de Equipamento ou os itens próximos. Visual no estilo DayZ: painéis
 * cinza-carvão, contornos finos, slots chapados e quase nenhuma cor (só o tom de condição dos itens).
 * A janela é compacta e responsiva: o tamanho dos slots se adapta à largura da tela (GUI scale).
 *
 * Arrastar e soltar: segure o clique num item, leve até outro slot e solte. Clique simples também pega/larga,
 * Shift+clique move rápido. Toda a lógica continua no {@link SurvivorMenu}; a tela só manda cliques de menu.
 */
public class SurvivorInventoryScreen extends Screen implements MenuAccess<SurvivorMenu> {
    private static final int COLS = 9;
    private static final int FRAME_PAD = 5;
    private static final int GAP = 5;
    private static final int IN = 5;
    private static final int TAB_H = 18;
    private static final int H2 = 14;
    private static final int MARGIN = 6;
    private static final int MAX_H = 270;
    private static final int CELL_MIN = 16;
    private static final int CELL_MAX = 22;

    // paleta DayZ: cinza-carvão, contornos finos e quase nenhuma cor
    private static final int C_FRAME = 0xE6121212;
    private static final int C_FRAME_EDGE = 0xFF4A4A4A;
    private static final int C_PANEL = 0xCC1B1B1B;
    private static final int C_PANEL_EDGE = 0xFF3A3A3A;
    private static final int C_CELL = 0xB0262626;
    private static final int C_LINE = 0xFF444444;
    private static final int C_HOVER = 0x40FFFFFF;
    private static final int C_ACCENT = 0xFF8C8C8C;
    private static final int C_ACCENT_EDGE = 0xFFD0D0D0;
    private static final int C_TEXT = 0xFFDADADA;
    private static final int C_TITLE = 0xFFEDEDED;
    private static final int C_DIM = 0xFF8E8E8E;
    private static final int C_OK = 0xFF8EAA54;
    private static final int C_BAD = 0xFFC04A3A;

    private enum Tab { CRAFT, CHAR, AROUND }

    /** Aba aberta por último (lembra entre aberturas). */
    private static Tab lastTab = Tab.CHAR;

    private record Rect(int x, int y, int w, int h) {
        boolean has(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record SlotHit(int slot, Rect rect, Rect clip) {}

    private final SurvivorMenu menu;
    private final List<SlotHit> hits = new ArrayList<>();
    private final Rect[] tabRects = new Rect[Tab.values().length];
    private Tab tab;
    private Rect frame = new Rect(0, 0, 0, 0);
    private Rect leftView = new Rect(0, 0, 0, 0);
    private Rect rightView = new Rect(0, 0, 0, 0);
    private Rect makeButton = new Rect(0, 0, 0, 0);
    private int scrollL, scrollR, contentL, contentR;
    /** Tamanho do slot em pixels de GUI; recalculado a cada frame conforme a largura da tela. */
    private int cell = 20;
    private int leftW, rightW;
    private int hovered = -1;

    // arrastar e soltar
    private int pressSlot = -1;
    private int pressButton;
    private boolean pressPicked;
    private long lastClickTime;
    private int lastClickSlot = -1;

    private String msg = "";
    private long msgUntil;

    public SurvivorInventoryScreen(SurvivorMenu menu, Inventory inv, Component title) {
        super(title);
        this.menu = menu;
        this.tab = menu.chestSize() > 0 ? Tab.AROUND : lastTab;
    }

    @Override
    public SurvivorMenu getMenu() {
        return menu;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (minecraft != null && minecraft.player != null) minecraft.player.closeContainer();
        super.onClose();
    }

    @Override
    public void removed() {
        if (minecraft != null && minecraft.player != null) menu.removed(minecraft.player);
    }

    // ------------------------------------------------------------------ layout

    private void layout() {
        int availW = width - MARGIN * 2 - FRAME_PAD * 2 - GAP - IN * 4 - 6;
        cell = Mth.clamp(availW / (COLS * 2), CELL_MIN, CELL_MAX);
        leftW = COLS * cell + IN * 2;
        rightW = COLS * cell + IN * 2 + 6;

        int fw = FRAME_PAD * 2 + leftW + GAP + rightW;
        int fh = Math.min(height - MARGIN * 2, MAX_H);
        int fx = Math.max(0, (width - fw) / 2);
        int fy = Math.max(0, (height - fh) / 2);
        frame = new Rect(fx, fy, fw, fh);

        // Sem baú/contêiner: mostrar apenas Craft e Personagem.
        // A aba Arredores aparece como terceira opção somente quando houver algo próximo.
        int visibleTabs = menu.chestSize() > 0 ? 3 : 2;
        int tw = (fw - FRAME_PAD * 2 - (visibleTabs - 1) * 4) / visibleTabs;
        for (int i = 0; i < tabRects.length; i++) {
            tabRects[i] = i < visibleTabs
                    ? new Rect(fx + FRAME_PAD + i * (tw + 4), fy + FRAME_PAD, tw, TAB_H)
                    : null;
        }

        int bodyY = fy + FRAME_PAD + TAB_H + GAP;
        int footH = cell + 16;
        int bodyH = fy + fh - FRAME_PAD - footH - GAP - bodyY;
        leftView = new Rect(fx + FRAME_PAD, bodyY, leftW, bodyH);
        rightView = new Rect(fx + FRAME_PAD + leftW + GAP, bodyY, rightW, bodyH);
    }

    // ------------------------------------------------------------------ desenho

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        Player player = mc.player;
        if (player == null) return;

        layout();
        hits.clear();
        hovered = -1;
        makeButton = new Rect(0, 0, 0, 0);

        g.fill(0, 0, width, height, 0x90000000);

        int fx = frame.x(), fy = frame.y(), fw = frame.w(), fh = frame.h();
        g.fill(fx - 1, fy - 1, fx + fw + 1, fy + fh + 1, 0xFF000000);
        g.fill(fx, fy, fx + fw, fy + fh, C_FRAME);
        g.renderOutline(fx, fy, fw, fh, C_FRAME_EDGE);

        drawTabs(g, font, mx, my);
        drawLeft(g, font, mx, my);
        switch (tab) {
            case CRAFT -> drawCraft(g, font, mx, my);
            case CHAR -> drawChar(g, font, mx, my);
            case AROUND -> drawAround(g, font, mx, my);
        }
        drawFooter(g, font, mx, my);

        ItemStack carried = menu.getCarried();
        if (carried.isEmpty() && hovered >= 0) {
            ItemStack hs = menu.getSlot(hovered).getItem();
            if (!hs.isEmpty()) g.renderTooltip(font, hs, mx, my);
        }
        if (!carried.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            g.renderItem(carried, mx - 8, my - 8);
            g.renderItemDecorations(font, carried, mx - 8, my - 8);
            g.pose().popPose();
        }
    }

    private void drawTabs(GuiGraphics g, Font font, int mx, int my) {
        String[] names = {tr("tab_craft"), tr("tab_char"), tr("tab_around")};
        for (Tab t : Tab.values()) {
            Rect r = tabRects[t.ordinal()];
            if (r == null) continue;
            boolean on = t == tab;
            boolean hov = r.has(mx, my);
            int x2 = r.x() + r.w(), y2 = r.y() + r.h();
            if (on) {
                g.fill(r.x(), r.y(), x2, y2, 0xFF2E2E2E);
                g.renderOutline(r.x(), r.y(), r.w(), r.h(), C_FRAME_EDGE);
                g.fill(r.x(), y2 - 2, x2, y2, C_ACCENT_EDGE);
            } else {
                g.fill(r.x(), r.y(), x2, y2, hov ? 0xB02A2A2A : 0xB0181818);
                g.renderOutline(r.x(), r.y(), r.w(), r.h(), C_PANEL_EDGE);
            }
            String label = names[t.ordinal()].toUpperCase();
            if (t == Tab.AROUND && menu.chestSize() > 0) label += " •";
            g.drawCenteredString(font, label, r.x() + r.w() / 2, r.y() + (r.h() - 8) / 2, on ? 0xFFFFFFFF : hov ? C_TEXT : C_DIM);
        }
    }

    private void panel(GuiGraphics g, Rect r) {
        g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), C_PANEL);
        g.renderOutline(r.x(), r.y(), r.w(), r.h(), C_PANEL_EDGE);
    }

    /** Cabeçalho do painel no estilo DayZ: título em caixa alta e uma linha fina embaixo. */
    private int h2(GuiGraphics g, Font font, String title, String info, int x, int y, int w) {
        g.drawString(font, title.toUpperCase(), x + IN, y + (H2 - 7) / 2 + 1, C_TITLE, false);
        if (info != null && !info.isEmpty()) g.drawString(font, info, x + w - IN - font.width(info), y + (H2 - 7) / 2 + 1, C_DIM, false);
        g.fill(x + IN, y + H2, x + w - IN, y + H2 + 1, C_LINE);
        return y + H2 + 4;
    }

    /** Rótulo de seção com linha pontilhada até a contagem (ex.: "Mochila ······ 3/12"). */
    private int label(GuiGraphics g, Font font, String text, String info, int x, int y, int w) {
        String t = clip(font, text, w - IN * 2 - 30);
        g.drawString(font, t, x + IN, y + 1, C_TEXT, false);
        int lx = x + IN + font.width(t) + 4;
        int rx = x + w - IN - (info != null ? font.width(info) + 4 : 0);
        for (int i = lx; i < rx; i += 3) g.fill(i, y + 6, i + 1, y + 7, 0x40808080);
        if (info != null) g.drawString(font, info, x + w - IN - font.width(info), y + 1, C_DIM, false);
        return y + 10;
    }

    /** Cor de condição no estilo DayZ (gasto / danificado / muito danificado / arruinado). */
    private static int condition(ItemStack st) {
        if (st.isEmpty() || !st.isDamageableItem() || st.getMaxDamage() <= 0) return 0;
        float left = 1f - st.getDamageValue() / (float) st.getMaxDamage();
        if (left > 0.7f) return 0;
        if (left > 0.5f) return 0x40C9B23A;
        if (left > 0.3f) return 0x48D0782A;
        if (left > 0.1f) return 0x55B8382C;
        return 0x66701010;
    }

    private void cell(GuiGraphics g, Font font, int slot, int x, int y, int size, Rect clip, int mx, int my, String hint) {
        Rect r = new Rect(x, y, size, size);
        g.fill(x, y, x + size, y + size, C_CELL);
        g.renderOutline(x, y, size, size, C_LINE);
        ItemStack st = menu.getSlot(slot).getItem();
        int cond = condition(st);
        if (cond != 0) g.fill(x + 1, y + 1, x + size - 1, y + size - 1, cond);
        if (clip.has(mx, my) && r.has(mx, my)) {
            hovered = slot;
            g.fill(x + 1, y + 1, x + size - 1, y + size - 1, C_HOVER);
            g.renderOutline(x, y, size, size, menu.getCarried().isEmpty() ? C_ACCENT_EDGE : C_OK);
        }
        if (st.isEmpty() && hint != null) {
            String[] lines = hint.split(" ");
            g.pose().pushPose();
            g.pose().translate(x + size / 2f, y + size / 2f - lines.length * 2.5f, 0);
            g.pose().scale(0.5f, 0.5f, 1f);
            for (int i = 0; i < lines.length; i++) g.drawCenteredString(font, lines[i], 0, i * 10, 0x55FFFFFF);
            g.pose().popPose();
        }
        if (!st.isEmpty()) {
            float scale = size >= 34 ? 2f : 1f;
            int off = (int) ((size - 16 * scale) / 2f);
            g.pose().pushPose();
            g.pose().translate(x + off, y + off, 0);
            g.pose().scale(scale, scale, 1f);
            g.renderItem(st, 0, 0);
            g.pose().popPose();
            if (scale > 1f) g.renderItemDecorations(font, st, x + size - 17, y + size - 17);
            else g.renderItemDecorations(font, st, x + off, y + off);
        }
        hits.add(new SlotHit(slot, r, clip));
    }

    private int grid(GuiGraphics g, Font font, int first, int count, int x, int y, Rect clip, int mx, int my) {
        for (int i = 0; i < count; i++) {
            cell(g, font, first + i, x + IN + (i % COLS) * cell, y + (i / COLS) * cell, cell, clip, mx, my, null);
        }
        return y + ((count + COLS - 1) / COLS) * cell + 3;
    }

    private void drawLeft(GuiGraphics g, Font font, int mx, int my) {
        Rect v = leftView;
        panel(g, v);
        int x = v.x();
        int top = h2(g, font, tr("backpack_title"), null, x, v.y(), v.w());
        Rect clip = new Rect(x, top, v.w(), v.y() + v.h() - top - 3);
        scrollL = Mth.clamp(scrollL, 0, Math.max(0, contentL - clip.h()));
        g.enableScissor(clip.x(), clip.y(), clip.x() + clip.w(), clip.y() + clip.h());
        int y = top - scrollL;

        y = label(g, font, tr("pockets"), null, x, y, v.w());
        y = grid(g, font, SurvivorMenu.POCKETS, 27, x, y, clip, mx, my);

        y = storage(g, font, Group.BACKPACK, SurvivorMenu.ST_BACK, x, y, v.w(), clip, mx, my);
        y = storage(g, font, Group.VEST, SurvivorMenu.ST_VEST, x, y, v.w(), clip, mx, my);
        y = storage(g, font, Group.JACKET, SurvivorMenu.ST_JACKET, x, y, v.w(), clip, mx, my);
        y = storage(g, font, Group.PANTS, SurvivorMenu.ST_PANTS, x, y, v.w(), clip, mx, my);

        g.disableScissor();
        contentL = y + scrollL - top;
        scrollbar(g, clip, scrollL, contentL);
    }

    private int storage(GuiGraphics g, Font font, Group grp, int first, int x, int y, int w, Rect clip, int mx, int my) {
        var st = menu.storage(grp);
        int cap = st.capacity();
        if (cap <= 0) return y;
        ItemStack host = st.host();
        String name = host.isEmpty() ? grp.name() : host.getHoverName().getString();
        y = label(g, font, name, st.used() + "/" + cap, x, y, w);
        return grid(g, font, first, cap, x, y, clip, mx, my);
    }

    private void drawCraft(GuiGraphics g, Font font, int mx, int my) {
        Rect v = rightView;
        panel(g, v);
        int x = v.x();
        int y = h2(g, font, tr("bench"), null, x, v.y(), v.w());
        Rect full = new Rect(0, 0, width, height);

        int cs = cell + 6;
        int gx = x + IN + 2;
        for (int i = 0; i < 9; i++) {
            cell(g, font, SurvivorMenu.CRAFT + i, gx + (i % 3) * cs, y + (i / 3) * cs, cs, full, mx, my, null);
        }
        int rs = cs + 14;
        int ax = gx + 3 * cs + 8;
        int ry = y + (3 * cs - rs) / 2;
        arrow(g, ax, ry + rs / 2, menu.getSlot(SurvivorMenu.RESULT).getItem().isEmpty() ? C_DIM : C_ACCENT_EDGE);
        int rx = ax + 22;
        cell(g, font, SurvivorMenu.RESULT, rx, ry, rs, full, mx, my, tr("result"));
        y += 3 * cs + 6;

        ItemStack out = menu.getSlot(SurvivorMenu.RESULT).getItem();
        boolean can = !out.isEmpty();
        makeButton = new Rect(x + IN, y, v.w() - IN * 2, 18);
        boolean hov = can && makeButton.has(mx, my);
        int bx2 = makeButton.x() + makeButton.w(), by2 = makeButton.y() + makeButton.h();
        g.fill(makeButton.x(), makeButton.y(), bx2, by2, can ? (hov ? 0xFF4A4A4A : 0xFF353535) : C_CELL);
        g.renderOutline(makeButton.x(), makeButton.y(), makeButton.w(), makeButton.h(), can ? C_ACCENT_EDGE : C_PANEL_EDGE);
        g.drawCenteredString(font, tr("make").toUpperCase(), makeButton.x() + makeButton.w() / 2, y + (makeButton.h() - 8) / 2, can ? 0xFFFFFFFF : C_DIM);
        y += makeButton.h() + 6;

        if (!msg.isEmpty() && Util.getMillis() < msgUntil) {
            g.drawString(font, clip(font, msg, v.w() - IN * 2), x + IN, y, C_OK, false);
        } else {
            boolean anyIn = false;
            for (int i = 0; i < 9; i++) if (!menu.getSlot(SurvivorMenu.CRAFT + i).getItem().isEmpty()) anyIn = true;
            if (can) g.drawString(font, clip(font, out.getHoverName().getString(), v.w() - IN * 2), x + IN, y, C_TEXT, false);
            else if (anyIn) g.drawString(font, tr("no_recipe"), x + IN, y, C_BAD, false);
        }
        y += 14;
        for (var line : font.split(Component.translatable("gui.survivorauth.inv.craft_hint"), v.w() - IN * 2)) {
            if (y + 9 > v.y() + v.h()) break;
            g.drawString(font, line, x + IN, y, C_DIM, false);
            y += 10;
        }
    }

    private void drawChar(GuiGraphics g, Font font, int mx, int my) {
        Rect v = rightView;
        panel(g, v);
        int x = v.x();
        int top = h2(g, font, tr("equipment"), null, x, v.y(), v.w());
        Rect full = new Rect(0, 0, width, height);

        int gap = 5;
        int avail = v.y() + v.h() - top - 4;
        int s = Mth.clamp((avail - 3 * gap) / 4, 18, 36);
        int dw = 3 * s + 2 * gap;
        int dh = 4 * s + 3 * gap;
        int dx = x + (v.w() - dw) / 2;
        int dy = top + Math.max(0, (avail - dh) / 2);
        int[][] doll = {
                {SurvivorMenu.ARMOR, 1, 0}, // cabeça
                {SurvivorMenu.HANDS, 0, 1}, // mão direita
                {SurvivorMenu.ARMOR + 1, 1, 1}, // corpo
                {SurvivorMenu.OFFHAND, 2, 1}, // mão esquerda
                {SurvivorMenu.EQ_VEST, 0, 2},
                {SurvivorMenu.ARMOR + 2, 1, 2}, // pernas
                {SurvivorMenu.EQ_BACKPACK, 2, 2},
                {SurvivorMenu.ARMOR + 3, 1, 3}, // pés
        };
        String[] hint = {tr("s_head"), tr("s_handr"), tr("s_body"), tr("s_handl"), tr("s_vest"), tr("s_legs"), tr("s_backpack"), tr("s_feet")};
        for (int i = 0; i < doll.length; i++) {
            cell(g, font, doll[i][0], dx + doll[i][1] * (s + gap), dy + doll[i][2] * (s + gap), s, full, mx, my, hint[i]);
        }
    }

    /** Seta → desenhada em pixels (não depende da fonte). */
    private static void arrow(GuiGraphics g, int x, int cy, int c) {
        g.fill(x, cy - 2, x + 11, cy + 2, c);
        for (int i = 0; i < 6; i++) g.fill(x + 11 + i, cy - 6 + i, x + 12 + i, cy + 6 - i, c);
    }

    private void drawAround(GuiGraphics g, Font font, int mx, int my) {
        Rect v = rightView;
        panel(g, v);
        int x = v.x();
        int top = h2(g, font, tr("vicinity"), null, x, v.y(), v.w());
        Rect clip = new Rect(x, top, v.w(), v.y() + v.h() - top - 3);
        scrollR = Mth.clamp(scrollR, 0, Math.max(0, contentR - clip.h()));
        g.enableScissor(clip.x(), clip.y(), clip.x() + clip.w(), clip.y() + clip.h());
        int y = top - scrollR;

        int cs = menu.chestSize();
        if (cs > 0) {
            int used = 0;
            for (int i = 0; i < cs; i++) if (!menu.getSlot(SurvivorMenu.CHEST + i).getItem().isEmpty()) used++;
            y = label(g, font, menu.chestTitle(), used + "/" + cs, x, y, v.w());
            y = grid(g, font, SurvivorMenu.CHEST, cs, x, y, clip, mx, my);
        }

        // chão: só as linhas necessárias (até o último ocupado + uma linha livre)
        GroundContainer gr = menu.ground();
        int last = -1, used = 0;
        for (int i = 0; i < GroundContainer.SIZE; i++) {
            if (!gr.getItem(i).isEmpty()) { last = i; used++; }
        }
        int rows = Mth.clamp((last + 2 + COLS - 1) / COLS, 1, (GroundContainer.SIZE + COLS - 1) / COLS);
        y = label(g, font, tr("ground"), used + "/" + GroundContainer.SIZE, x, y, v.w());
        y = grid(g, font, SurvivorMenu.GROUND, Math.min(GroundContainer.SIZE, rows * COLS), x, y, clip, mx, my);

        g.disableScissor();
        contentR = y + scrollR - top;
        scrollbar(g, clip, scrollR, contentR);
    }

    private void drawFooter(GuiGraphics g, Font font, int mx, int my) {
        Rect full = new Rect(0, 0, width, height);
        int hy = leftView.y() + leftView.h() + 5;
        int hx = leftView.x() + IN;
        int selected = Minecraft.getInstance().player.getInventory().selected;
        for (int i = 0; i < 9; i++) {
            int sx = hx + i * cell;
            cell(g, font, SurvivorMenu.HOTBAR + i, sx, hy, cell, full, mx, my, null);
            g.drawString(font, String.valueOf(i + 1), sx + 2, hy + 2, 0x66FFFFFF, false);
            if (i == selected) {
                g.renderOutline(sx - 1, hy - 1, cell + 2, cell + 2, C_ACCENT_EDGE);
                g.fill(sx + 3, hy + cell + 1, sx + cell - 3, hy + cell + 2, C_ACCENT_EDGE);
            }
        }
        g.drawString(font, tr("hotbar"), hx + 9 * cell + 8, hy + (cell - 8) / 2, C_DIM, false);
        g.drawCenteredString(font, tr("foot"), frame.x() + frame.w() / 2, frame.y() + frame.h() - FRAME_PAD - 8, C_DIM);
    }

    private void scrollbar(GuiGraphics g, Rect v, int scroll, int content) {
        if (content <= v.h()) return;
        int bx = v.x() + v.w() - 3;
        int bh = Math.max(12, v.h() * v.h() / content);
        int by = v.y() + (int) ((long) (v.h() - bh) * scroll / Math.max(1, content - v.h()));
        g.fill(bx, v.y(), bx + 2, v.y() + v.h(), 0x18FFFFFF);
        g.fill(bx, by, bx + 2, by + bh, C_ACCENT);
    }

    private static String clip(Font font, String s, int px) {
        return font.width(s) <= px ? s : font.plainSubstrByWidth(s, px - font.width("..")) + "..";
    }

    private static String tr(String key) {
        return Component.translatable("gui.survivorauth.inv." + key).getString();
    }

    // ------------------------------------------------------------------ entrada

    private SlotHit hit(double mx, double my) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            SlotHit h = hits.get(i);
            if (h.clip().has(mx, my) && h.rect().has(mx, my)) return h;
        }
        return null;
    }

    private void click(int slot, int button, ClickType type) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode != null && mc.player != null) {
            mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, button, type, mc.player);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        pressSlot = -1;
        for (Tab t : Tab.values()) {
            if (tabRects[t.ordinal()] != null && tabRects[t.ordinal()].has(mx, my)) {
                tab = t;
                lastTab = t == Tab.AROUND ? lastTab : t;
                scrollR = 0;
                return true;
            }
        }
        if (tab == Tab.CRAFT && button == 0 && makeButton.has(mx, my)) {
            ItemStack out = menu.getSlot(SurvivorMenu.RESULT).getItem();
            Minecraft mc = Minecraft.getInstance();
            if (!out.isEmpty() && mc.gameMode != null) {
                msg = Component.translatable("gui.survivorauth.inv.made", out.getHoverName()).getString();
                msgUntil = Util.getMillis() + 1800;
                mc.gameMode.handleInventoryButtonClick(menu.containerId, SurvivorMenu.BUTTON_CRAFT);
            }
            return true;
        }
        SlotHit h = hit(mx, my);
        if (h != null) {
            long now = System.currentTimeMillis();
            ClickType type = ClickType.PICKUP;
            if (hasShiftDown()) {
                type = ClickType.QUICK_MOVE;
            } else if (button == 0 && h.slot() == lastClickSlot && now - lastClickTime < 250 && !menu.getCarried().isEmpty()) {
                type = ClickType.PICKUP_ALL;
            }
            pressPicked = type == ClickType.PICKUP && menu.getCarried().isEmpty() && menu.getSlot(h.slot()).hasItem();
            click(h.slot(), button, type);
            pressSlot = h.slot();
            pressButton = button;
            lastClickTime = now;
            lastClickSlot = h.slot();
            return true;
        }
        if (!frame.has(mx, my) && !menu.getCarried().isEmpty()) {
            click(-999, button, ClickType.PICKUP); // clicar fora da janela larga o item no chão
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        // arrastar e soltar: pegou num slot e soltou em outro
        if (pressPicked && button == pressButton && !menu.getCarried().isEmpty()) {
            SlotHit h = hit(mx, my);
            if (h != null && h.slot() != pressSlot) {
                click(h.slot(), button, ClickType.PICKUP);
            } else if (h == null && frame.has(mx, my)) {
                click(pressSlot, button, ClickType.PICKUP); // soltou fora de um slot: volta para onde estava
            }
        }
        pressPicked = false;
        pressSlot = -1;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int step = (int) (-sy * 18);
        if (leftView.has(mx, my)) {
            scrollL = Mth.clamp(scrollL + step, 0, Math.max(0, contentL));
            return true;
        }
        if (rightView.has(mx, my) && tab == Tab.AROUND) {
            scrollR = Mth.clamp(scrollR + step, 0, Math.max(0, contentR));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        if (hovered >= 0) {
            for (int i = 0; i < 9; i++) {
                if (mc.options.keyHotbarSlots[i].matches(key, scan)) {
                    click(hovered, i, ClickType.SWAP);
                    return true;
                }
            }
            if (mc.options.keySwapOffhand.matches(key, scan)) {
                click(hovered, 40, ClickType.SWAP);
                return true;
            }
            if (mc.options.keyDrop.matches(key, scan)) {
                click(hovered, hasControlDown() ? 1 : 0, ClickType.THROW);
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }
}
