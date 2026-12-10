package com.survivorauth.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.survivorauth.SurvivorAuth;
import com.survivorauth.item.ModItems;
import com.survivorauth.net.ShopEquipPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Painel da aba INVENTÁRIO (desenhado por cima do MainMenuScreen, como o ShopPanel).
 *
 * Layout: classes + predefinições (1, 2, 3) no topo, abas ARMAS / PROTEÇÃO / REFORÇOS / PERSONALIZAÇÃO,
 * e três colunas: espaços (capacete, colete, calça, botas), peças que a conta tem para o espaço e detalhes.
 *
 * PROTEÇÃO usa o equipamento de verdade do jogador: o que aparece vestido é o que o personagem veste, e
 * EQUIPAR / REMOVER mandam um pacote ao servidor (ShopEquipPayload). As outras abas listam o que a conta
 * comprou na loja (armas, variados e skins ainda não existem como itens no jogo, então não têm equipar).
 *
 * As predefinições ficam na memória do cliente (valem até fechar o jogo).
 */
final class InventoryPanel {
    private static final String[] CLASSES = {"rifleman", "medic", "engineer", "sniper"};
    private static final String[] TABS = {"weapons", "armor", "reinforce", "custom"};
    /** Categoria da loja correspondente a cada aba (1 armas, 2 proteção, 3 variados, 4 personalização). */
    private static final int[] TAB_CATEGORY = {1, 2, 3, 4};
    private static final int ARMOR_TAB = 1;
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] SLOT_KEYS = {"head", "chest", "legs", "feet"};
    private static final int GAP = 4, CARD_H = 44;
    private static final int GREEN = 0xFF4FD05F, BLUE = 0xFF4FA3D8, WHITE = 0xFFF2EEE4;

    /** Predefinições: id da peça por espaço. null = não mexe naquele espaço; "" = deixa o espaço vazio. */
    private static final String[][] PRESETS = new String[3][4];
    private static int preset = 0;

    private final int accent, textColor, dim;
    private final ShopPanel art;

    private int cls = 0, tab = ARMOR_TAB, slot = 0, scroll = 0;
    private ShopData.Item selected;
    private List<ShopData.Item> options = List.of();

    private int px, pw, bottom, bodyTop, bodyBottom;
    private int x1, x2, x3, c1, c2, c3;
    private float tabScale = 1f;
    private final int[][] classRect = new int[CLASSES.length][4];
    private final int[][] tabRect = new int[TABS.length][4];
    private final int[][] presetRect = new int[3][4];
    private final int[][] slotRect = new int[4][4];
    private final int[] btnRect = new int[4];

    InventoryPanel(int accent, int textColor, int dim, ShopPanel art) {
        this.accent = accent;
        this.textColor = textColor;
        this.dim = dim;
        this.art = art;
    }

    // ------------------------------------------------------------------ layout

    void layout(Font font, int screenW, int left, int top, int bottom) {
        px = left;
        pw = Math.min(420, (int) (screenW * 0.50f));
        this.bottom = bottom;

        for (int i = 0; i < CLASSES.length; i++) set(classRect[i], px + i * 46, top, 44, 24);
        for (int i = 0; i < 3; i++) set(presetRect[i], px + pw - (3 - i) * 16 + 2, top + 2, 14, 14);

        int tabY = top + 30;
        int total = 0;
        for (String t : TABS) total += font.width(tabLabel(t));
        tabScale = Math.min(1f, (pw - (TABS.length - 1) * 4) / (float) Math.max(1, total));
        int gap = Math.max(4, Math.min(16, (int) ((pw - total * tabScale) / (TABS.length - 1))));
        int x = px;
        for (int i = 0; i < TABS.length; i++) {
            int w = Math.round(font.width(tabLabel(TABS[i])) * tabScale);
            set(tabRect[i], x, tabY, w, 14);
            x += w + gap;
        }

        bodyTop = tabY + 22;
        bodyBottom = bottom - 30;
        c1 = (int) (pw * 0.30f);
        c2 = (int) (pw * 0.28f);
        c3 = pw - c1 - c2 - 2 * GAP;
        x1 = px;
        x2 = x1 + c1 + GAP;
        x3 = x2 + c2 + GAP;

        int sh = Math.max(34, (bodyBottom - bodyTop - 3 * GAP) / 4);
        for (int i = 0; i < 4; i++) set(slotRect[i], x1, bodyTop + i * (sh + GAP), c1, sh);
        set(btnRect, x3, bodyBottom - 18, c3, 18);
        refresh();
    }

    private void refresh() {
        List<ShopData.Item> list = new ArrayList<>();
        for (var it : ShopData.ITEMS) {
            if (tab == ARMOR_TAB) {
                if (!it.wearable() || slotOf(it) != SLOTS[slot]) continue;
                if (!ShopData.owns(it) && !equipped(it)) continue;
            } else {
                if (it.category() != TAB_CATEGORY[tab]) continue;
                if (it.cls() != -1 && it.cls() != cls) continue;
                if (!ShopData.owns(it)) continue;
            }
            list.add(it);
        }
        if (tab == ARMOR_TAB) list.sort(Comparator.comparing((ShopData.Item i) -> !equipped(i))); // vestida primeiro
        options = list;
        if (selected == null || !options.contains(selected)) selected = options.isEmpty() ? null : options.get(0);
        scroll = 0;
    }

    private int visibleRows() {
        return Math.max(1, (bodyBottom - bodyTop + GAP) / (CARD_H + GAP));
    }

    private int rows() {
        return tab == ARMOR_TAB ? options.size() : (options.size() + 1) / 2;
    }

    private int[] cardAt(int i) {
        if (tab == ARMOR_TAB) return new int[] {x2, bodyTop + (i - scroll) * (CARD_H + GAP), c2, CARD_H};
        int cw = (c1 + GAP + c2 - GAP) / 2;
        return new int[] {x1 + (i % 2) * (cw + GAP), bodyTop + (i / 2 - scroll) * (CARD_H + GAP), cw, CARD_H};
    }

    private static void set(int[] r, int x, int y, int w, int h) {
        r[0] = x; r[1] = y; r[2] = w; r[3] = h;
    }

    private static boolean in(int[] r, double mx, double my) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    private static Component tabLabel(String key) {
        return Component.translatable("survivorauth.inv.tab." + key);
    }

    // ------------------------------------------------------------------ estado do jogador

    private static EquipmentSlot slotOf(ShopData.Item it) {
        ArmorItem a = ModItems.byShopId(it.id());
        return a == null ? null : a.getEquipmentSlot();
    }

    private static ItemStack worn(int slotIndex) {
        LocalPlayer p = Minecraft.getInstance().player;
        return p == null ? ItemStack.EMPTY : p.getItemBySlot(SLOTS[slotIndex]);
    }

    /** Item da loja que está vestido no espaço, ou null (vazio ou peça de fora do mod). */
    private static ShopData.Item wornShopItem(int slotIndex) {
        ItemStack s = worn(slotIndex);
        if (s.isEmpty()) return null;
        ResourceLocation k = BuiltInRegistries.ITEM.getKey(s.getItem());
        return k.getNamespace().equals(SurvivorAuth.MODID) ? ShopData.byId(k.getPath()) : null;
    }

    private static boolean equipped(ShopData.Item it) {
        EquipmentSlot es = slotOf(it);
        if (es == null) return false;
        for (int i = 0; i < SLOTS.length; i++) {
            if (SLOTS[i] == es) {
                ShopData.Item w = wornShopItem(i);
                return w != null && w.id().equals(it.id());
            }
        }
        return false;
    }

    private static void sendEquip(String id, boolean equip) {
        try {
            PacketDistributor.sendToServer(new ShopEquipPayload(id, equip));
        } catch (Exception ignored) {
            // servidor sem o mod / sem conexão
        }
    }

    // ------------------------------------------------------------------ entrada

    boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;

        for (int i = 0; i < presetRect.length; i++) {
            if (in(presetRect[i], mx, my)) {
                loadPreset(i);
                return true;
            }
        }
        for (int i = 0; i < classRect.length; i++) {
            if (in(classRect[i], mx, my)) {
                cls = i;
                refresh();
                return true;
            }
        }
        for (int i = 0; i < tabRect.length; i++) {
            int[] r = tabRect[i];
            if (mx >= r[0] - 3 && mx < r[0] + r[2] + 3 && my >= r[1] && my < r[1] + r[3]) {
                tab = i;
                selected = null;
                refresh();
                return true;
            }
        }
        if (tab == ARMOR_TAB) {
            for (int i = 0; i < slotRect.length; i++) {
                if (in(slotRect[i], mx, my)) {
                    slot = i;
                    selected = null;
                    refresh();
                    return true;
                }
            }
        }
        if (my >= bodyTop && my < bodyBottom) {
            for (int i = 0; i < options.size(); i++) {
                if (in(cardAt(i), mx, my)) {
                    selected = options.get(i);
                    return true;
                }
            }
        }
        if (tab == ARMOR_TAB && selected != null && in(btnRect, mx, my)) {
            boolean wearing = equipped(selected);
            sendEquip(selected.id(), !wearing);
            PRESETS[preset][slot] = wearing ? "" : selected.id();
            return true;
        }
        return false;
    }

    boolean mouseScrolled(double mx, double my, double dy) {
        int left = tab == ARMOR_TAB ? x2 : x1;
        int right = x2 + c2;
        if (mx < left || mx >= right || my < bodyTop || my >= bodyBottom) return false;
        int max = Math.max(0, rows() - visibleRows());
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
        return true;
    }

    private void loadPreset(int i) {
        preset = i;
        for (int s = 0; s < SLOTS.length; s++) {
            String id = PRESETS[i][s];
            if (id == null) continue;
            if (id.isEmpty()) {
                ShopData.Item w = wornShopItem(s);
                if (w != null) sendEquip(w.id(), false);
            } else {
                ShopData.Item it = ShopData.byId(id);
                if (it != null && !equipped(it)) sendEquip(id, true);
            }
        }
        refresh();
    }

    // ------------------------------------------------------------------ desenho

    void render(GuiGraphics g, Font font, int mx, int my) {
        drawTop(g, font, mx, my);
        drawTabs(g, font, mx, my);
        if (tab == ARMOR_TAB) drawSlots(g, font, mx, my);
        drawOptions(g, font, mx, my);
        drawDetail(g, font, mx, my);
        if (tab == ARMOR_TAB) drawFooter(g, font);
    }

    private void text(GuiGraphics g, Font font, Component c, float x, float y, float s, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0f);
        g.pose().scale(s, s, 1f);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }

    private void drawTop(GuiGraphics g, Font font, int mx, int my) {
        for (int i = 0; i < CLASSES.length; i++) {
            int[] r = classRect[i];
            int c = i == cls ? accent : in(r, mx, my) ? textColor : dim;
            int cx = r[0] + r[2] / 2;
            ShopPanel.classIcon(g, i, cx, r[1], c);
            Component l = Component.translatable("survivorauth.shop.class." + CLASSES[i]);
            text(g, font, l, cx - font.width(l) * 0.7f / 2f, r[1] + 15, 0.7f, c);
        }

        Component label = Component.translatable("survivorauth.inv.presets");
        text(g, font, label, presetRect[0][0] - 4 - font.width(label) * 0.7f, presetRect[0][1] + 4, 0.7f, dim);
        for (int i = 0; i < presetRect.length; i++) {
            int[] r = presetRect[i];
            boolean on = i == preset;
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], on ? accent : 0xCC101312);
            border(g, r[0], r[1], r[2], r[3], on ? accent : in(r, mx, my) ? textColor : Scenery.withAlpha(dim, 0x80));
            g.drawCenteredString(font, String.valueOf(i + 1), r[0] + r[2] / 2, r[1] + 3, WHITE);
        }
    }

    private void drawTabs(GuiGraphics g, Font font, int mx, int my) {
        int y = tabRect[0][1];
        g.fill(px, y + 16, px + pw, y + 17, Scenery.withAlpha(dim, 0x50));
        for (int i = 0; i < TABS.length; i++) {
            int[] r = tabRect[i];
            boolean on = i == tab;
            boolean hov = mx >= r[0] - 3 && mx < r[0] + r[2] + 3 && my >= r[1] && my < r[1] + r[3];
            int c = on ? accent : hov ? textColor : Scenery.withAlpha(textColor, 0xB0);
            text(g, font, tabLabel(TABS[i]), r[0], r[1] + 3 + (1f - tabScale) * 3f, tabScale, c);
            if (on) g.fill(r[0], y + 16, r[0] + r[2], y + 17, accent);
        }
    }

    private void drawSlots(GuiGraphics g, Font font, int mx, int my) {
        for (int i = 0; i < SLOTS.length; i++) {
            int[] r = slotRect[i];
            int x = r[0], y = r[1], w = r[2], h = r[3];
            g.fillGradient(x, y, x + w, y + h, 0xE0171B1C, 0xE00B0D0E);

            Component label = Component.translatable("survivorauth.inv.slot." + SLOT_KEYS[i]);
            text(g, font, label, x + 5, y + 4, 0.7f, dim);

            ItemStack stack = worn(i);
            ShopData.Item it = wornShopItem(i);
            if (it != null) {
                art.drawItemImage(g, it, x + 6, y + 12, w - 12, h - 24);
                Component rar = Component.translatable(it.rarity().key());
                text(g, font, rar, x + w - 5 - font.width(rar) * 0.7f, y + 4, 0.7f, it.rarity().color);
                if (stack.getItem() instanceof ArmorItem a) {
                    text(g, font, Component.translatable("survivorauth.inv.armor", a.getDefense()),
                            x + 5, y + h - 9, 0.7f, BLUE);
                }
            } else if (!stack.isEmpty()) { // peça que não é do mod (ex.: armadura comum do Minecraft)
                g.renderItem(stack, x + w / 2 - 8, y + h / 2 - 6);
                if (stack.getItem() instanceof ArmorItem a) {
                    text(g, font, Component.translatable("survivorauth.inv.armor", a.getDefense()),
                            x + 5, y + h - 9, 0.7f, BLUE);
                }
            } else {
                Component empty = Component.translatable("survivorauth.inv.empty");
                g.drawString(font, empty, x + (w - font.width(empty)) / 2, y + h / 2 - 2, Scenery.withAlpha(dim, 0xA0), false);
            }

            boolean sel = i == slot;
            border(g, x, y, w, h, sel ? accent : in(r, mx, my) ? Scenery.withAlpha(textColor, 0x70)
                    : Scenery.withAlpha(dim, 0x40));
            if (sel) border(g, x + 1, y + 1, w - 2, h - 2, Scenery.withAlpha(accent, 0x50));
        }
    }

    private void drawOptions(GuiGraphics g, Font font, int mx, int my) {
        int left = tab == ARMOR_TAB ? x2 : x1;
        int width = x2 + c2 - left;
        if (options.isEmpty()) {
            int ly = bodyTop + 4;
            for (var l : font.split(Component.translatable("survivorauth.inv.none"), Math.max(40, width))) {
                g.drawString(font, l, left, ly, dim, false);
                ly += 10;
            }
            return;
        }

        Scenery.scissor(g, left, bodyTop, left + width + 1, bodyBottom);
        for (int i = 0; i < options.size(); i++) {
            int[] r = cardAt(i);
            if (r[1] + r[3] <= bodyTop || r[1] >= bodyBottom) continue;
            var it = options.get(i);
            drawCard(g, font, it, r, it == selected, in(r, mx, my) && my < bodyBottom);
        }
        g.disableScissor();

        if (rows() > visibleRows()) { // marcador de rolagem
            int trackH = bodyBottom - bodyTop;
            int barH = Math.max(10, trackH * visibleRows() / rows());
            int barY = bodyTop + (trackH - barH) * scroll / Math.max(1, rows() - visibleRows());
            g.fill(left + width + 2, barY, left + width + 3, barY + barH, Scenery.withAlpha(textColor, 0x80));
        }
    }

    private void drawCard(GuiGraphics g, Font font, ShopData.Item it, int[] r, boolean sel, boolean hov) {
        int x = r[0], y = r[1], w = r[2], h = r[3];
        g.fillGradient(x, y, x + w, y + h, 0xE0171B1C, 0xE00B0D0E);
        art.drawItemImage(g, it, x + 6, y + 12, w - 12, h - 24);

        Component name = Component.literal(it.name());
        float s = 0.75f;
        text(g, font, name, Math.max(x + 4, x + w - 4 - font.width(name) * s), y + 4, s, WHITE);

        boolean wearing = tab == ARMOR_TAB && equipped(it);
        if (wearing) text(g, font, Component.translatable("survivorauth.inv.equipped"), x + 5, y + h - 9, s, GREEN);
        else text(g, font, Component.translatable(it.rarity().key()), x + 5, y + h - 9, s, it.rarity().color);

        int bc = sel ? accent : wearing ? Scenery.withAlpha(GREEN, 0x90) : hov ? Scenery.withAlpha(textColor, 0x70)
                : Scenery.withAlpha(dim, 0x40);
        border(g, x, y, w, h, bc);
        if (sel) border(g, x + 1, y + 1, w - 2, h - 2, Scenery.withAlpha(accent, 0x50));
    }

    private void drawDetail(GuiGraphics g, Font font, int mx, int my) {
        g.fill(x3 - 3, bodyTop, x3 - 2, bodyBottom, Scenery.withAlpha(dim, 0x40));
        var it = selected;
        if (it == null) return;

        int y = bodyTop;
        for (var l : font.split(Component.literal(it.name()), c3)) {
            g.drawString(font, l, x3, y, WHITE, false);
            y += 10;
        }
        g.drawString(font, Component.translatable(it.rarity().key()), x3, y + 1, it.rarity().color, false);
        y += 12;

        ArmorItem armor = ModItems.byShopId(it.id());
        String setKey = armor == null ? "" : materialKey(armor);
        Component kind = Component.translatable(it.kind().key());
        if (armor != null && !setKey.isEmpty() && !isSingle(it)) {
            g.drawString(font, Component.translatable("survivorauth.inv.set.label", setName(setKey)), x3, y, BLUE, false);
        } else {
            g.drawString(font, Component.empty().append(kind).append(Component.literal(" • " + it.base())),
                    x3, y, textColor, false);
        }
        y += 11;

        for (var l : font.split(Component.translatable(it.kind().descKey()), c3)) {
            if (y > bodyBottom - 60) break;
            g.drawString(font, l, x3, y, dim, false);
            y += 10;
        }
        y += 4;

        if (armor != null) {
            int limit = btnRect[1] - 4;
            if (y + 16 <= limit) {
                stat(g, font, y, "armor", "+" + armor.getDefense(), armor.getDefense() / 8f);
                y += 17;
            }
            if (y + 16 <= limit) {
                stat(g, font, y, "toughness", String.format(Locale.ROOT, "%.1f", armor.getToughness()),
                        armor.getToughness() / 3f);
                y += 17;
            }
            if (y + 16 <= limit) {
                float kb = armor.getMaterial().value().knockbackResistance();
                stat(g, font, y, "knockback", Math.round(kb * 100f) + "%", kb / 0.1f);
                y += 17;
            }
            if (y + 16 <= limit) {
                int dur = new ItemStack(armor).getMaxDamage();
                stat(g, font, y, "durability", String.valueOf(dur), dur / 600f);
            }
        }

        // botão
        boolean hov = in(btnRect, mx, my);
        int bg;
        String key;
        int fg = WHITE;
        if (tab == ARMOR_TAB) {
            boolean wearing = equipped(it);
            bg = wearing ? (hov ? 0xFF3A4450 : 0xFF2A323A) : (hov ? Scenery.lighten(accent) : accent);
            key = wearing ? "unequip" : "equip";
        } else {
            bg = 0xFF2A323A;
            key = "account";
            fg = dim;
        }
        g.fill(btnRect[0], btnRect[1], btnRect[0] + btnRect[2], btnRect[1] + btnRect[3], bg);
        g.drawCenteredString(font, Component.translatable("survivorauth.inv." + key),
                btnRect[0] + btnRect[2] / 2, btnRect[1] + 5, fg);
    }

    /** Linha de atributo: nome à esquerda, valor à direita e uma barra fina embaixo. */
    private void stat(GuiGraphics g, Font font, int y, String key, String value, float fraction) {
        Component label = Component.translatable("survivorauth.inv.stat." + key);
        text(g, font, label, x3, y, 0.8f, textColor);
        text(g, font, Component.literal(value), x3 + c3 - font.width(value) * 0.8f, y, 0.8f, WHITE);
        g.fill(x3, y + 10, x3 + c3, y + 12, Scenery.withAlpha(textColor, 0x30));
        int fill = Math.round(c3 * Math.max(0.04f, Math.min(1f, fraction)));
        g.fill(x3, y + 10, x3 + fill, y + 12, accent);
    }

    /** Rodapé da aba PROTEÇÃO: armadura total do jogador e situação do conjunto. */
    private void drawFooter(GuiGraphics g, Font font) {
        LocalPlayer p = Minecraft.getInstance().player;
        int total = p == null ? 0 : p.getArmorValue();
        int y = bottom - 24;
        Component label = Component.translatable("survivorauth.inv.total");
        text(g, font, label, px, y, 0.8f, dim);
        g.drawString(font, String.valueOf(total), px + Math.round(font.width(label) * 0.8f) + 6, y - 1, BLUE, false);

        // conjunto: material mais repetido entre as peças vestidas
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < SLOTS.length; i++) {
            if (worn(i).getItem() instanceof ArmorItem a) {
                String k = materialKey(a);
                if (!k.isEmpty()) counts.merge(k, 1, Integer::sum);
            }
        }
        String best = null;
        int n = 0;
        for (var e : counts.entrySet()) {
            if (e.getValue() > n) {
                best = e.getKey();
                n = e.getValue();
            }
        }
        Component line;
        int color;
        if (best != null && n >= 4) {
            line = Component.translatable("survivorauth.inv.set.complete", setName(best));
            color = GREEN;
        } else if (best != null && n >= 2) {
            line = Component.translatable("survivorauth.inv.set.partial", setName(best), n);
            color = BLUE;
        } else {
            line = Component.translatable("survivorauth.inv.set.hint");
            color = dim;
        }
        text(g, font, line, px, y + 12, 0.8f, color);
    }

    // ------------------------------------------------------------------ conjuntos

    private static String materialKey(ArmorItem a) {
        return a.getMaterial().unwrapKey().map(k -> k.location().getPath()).orElse("");
    }

    /** Acessórios e algumas peças VIP têm material próprio (= id): não formam conjunto. */
    private static boolean isSingle(ShopData.Item it) {
        ArmorItem a = ModItems.byShopId(it.id());
        return a == null || materialKey(a).equals(it.id());
    }

    private static String setName(String key) {
        String lang = "survivorauth.set." + key;
        if (I18n.exists(lang)) return I18n.get(lang);
        return key.isEmpty() ? key : Character.toUpperCase(key.charAt(0)) + key.substring(1);
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }
}
