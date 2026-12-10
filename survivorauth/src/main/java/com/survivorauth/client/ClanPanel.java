package com.survivorauth.client;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.IntPredicate;

import org.lwjgl.glfw.GLFW;

import com.google.gson.JsonObject;
import com.survivorauth.SurvivorAuth;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Aba CLANS: MEU CLÃ, ENCONTRAR CLÃ, CONVITES e CRIAR CLÃ. Tudo que muda dados vira um pedido ao servidor
 * (ClanService valida e responde com o estado novo); aqui só se desenha e se coleta o que o jogador digita.
 */
final class ClanPanel {
    private static final int GREEN = 0xFF63D17A, RED = 0xFFD0453A, WHITE = 0xFFF2EEE4, GOLD = 0xFFE2B33D, OLIVE = 0xFF8FA23A;
    private static final NumberFormat NUM = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"));
    private static final String[] TABS = {"MEU CLÃ", "ENCONTRAR CLÃ", "CONVITES", "CRIAR CLÃ"};
    private static final String[] TYPE_FILTER = {"TODOS OS TIPOS", "SÓ ABERTOS", "SÓ CONVITE"};
    private static final String[] SORTS = {"MEMBROS", "NÍVEL", "NOME", "XP", "RANKING"};
    private static final ResourceLocation[] EMB = new ResourceLocation[6];

    static {
        for (int i = 0; i < EMB.length; i++) {
            EMB[i] = ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "textures/gui/clan/emblem_" + i + ".png");
        }
    }

    // ------------------------------------------------------------------ campos de texto e formulário

    private static final class Field {
        String text = "";
        final String hint;
        final int max;
        final IntPredicate ok;
        final boolean upper;

        Field(String hint, int max, IntPredicate ok, boolean upper) {
            this.hint = hint;
            this.max = max;
            this.ok = ok;
            this.upper = upper;
        }

        void type(char c) {
            if (text.length() < max && ok.test(c)) text += upper ? Character.toUpperCase(c) : c;
        }
    }

    private static final class Form {
        int type = 0, min = 1, lang = 0, region = 0, focus = 0, emblem = 0;
        final Field motto = new Field("Lema do clã (opcional)", 60, c -> c >= 32 && c != 127 && c != '§', false);

        JsonObject json(String action) {
            JsonObject o = new JsonObject();
            o.addProperty("a", action);
            o.addProperty("motto", motto.text);
            o.addProperty("type", type == 1 ? "invite" : "open");
            o.addProperty("lang", ClanData.LANGS[lang]);
            o.addProperty("region", ClanData.REGIONS[region]);
            o.addProperty("minLevel", min);
            o.addProperty("focus", focus);
            o.addProperty("emblem", emblem);
            return o;
        }
    }

    private record Hit(int x, int y, int w, int h, Runnable run) {}

    private final int accent, textColor, dim;
    private int left, top, bottom, pw, lw, dx, dw;
    private int tab = 1, page = 0, typeFilter = 0, sort = 0, memberScroll = 0, ticks = 0, pollTicks = 0;
    private String selected = "";
    private Field focus;
    private final List<Hit> hits = new ArrayList<>();
    private String confirm = "";
    private long confirmAt = 0L, sentAt = 0L;
    private int navAfter = -1;
    private boolean editInit = false;
    private boolean hub = true; // tela inicial da aba (resumo do clã); GERENCIAR CLÃ abre as 4 abas de baixo

    private final Field search = new Field("Buscar por nome ou tag...", 24, c -> c >= 32 && c != 127, false);
    private final Field cName = new Field("Nome do clã", 16, c -> Character.isLetterOrDigit(c) || c == ' ' || c == '_' || c == '-' || c == '\'', false);
    private final Field cTag = new Field("TAG", 5, c -> c < 128 && Character.isLetterOrDigit(c), true);
    private final Field invite = new Field("Nome do jogador", 16, c -> c < 128 && (Character.isLetterOrDigit(c) || c == '_'), false);
    private final Form create = new Form(), edit = new Form();

    ClanPanel(int accent, int textColor, int dim) {
        this.accent = accent;
        this.textColor = textColor;
        this.dim = dim;
    }

    int width() {
        return pw;
    }

    void layout(int screenW, int left, int top, int bottom) {
        this.left = left;
        this.top = top;
        this.bottom = bottom;
        pw = Math.max(380, Math.min((int) (screenW * 0.68f), screenW - 2 * left - 130));
        lw = (int) (pw * 0.575f);
        dx = left + lw + 10;
        dw = pw - lw - 10;
    }

    void onOpen() {
        focus = null;
        editInit = false;
        hub = true;
        ClanData.sync();
    }

    /** A cada tick do menu: mantém os dados em dia (rápido com a aba aberta, devagar fora dela, para a contagem de convites). */
    void tick(boolean active) {
        if (++pollTicks >= (active ? 60 : 600)) {
            pollTicks = 0;
            ClanData.sync();
        }
    }

    // ------------------------------------------------------------------ entrada

    boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        focus = null;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h) {
                h.run.run();
                return true;
            }
        }
        return my >= top && mx >= left && mx < left + pw;
    }

    boolean mouseScrolled(double mx, double dy) {
        if (hub) return false;
        if (tab == 1) {
            page = Math.max(0, page + (dy > 0 ? -1 : 1));
            return true;
        }
        if (tab == 0 && mx < left + lw) {
            memberScroll = Math.max(0, memberScroll + (dy > 0 ? -1 : 1));
            return true;
        }
        return false;
    }

    boolean charTyped(char c) {
        if (focus == null) return false;
        focus.type(c);
        return true;
    }

    /** true = a tecla foi usada aqui (o menu não deve tratá-la, por exemplo ENTER que fecha o menu). */
    boolean keyPressed(int key, int mods) {
        if (focus == null) return false;
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            focus = null;
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (!focus.text.isEmpty()) focus.text = focus.text.substring(0, focus.text.length() - 1);
        } else if (key == GLFW.GLFW_KEY_V && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
            String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
            if (clip != null) for (char c : clip.toCharArray()) focus.type(c);
        } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (focus == invite) sendInvite();
            focus = null;
        }
        return true;
    }

    private void sendInvite() {
        if (!invite.text.isEmpty()) {
            ClanData.act("invite", "name", invite.text);
            invite.text = "";
        }
    }

    private void after(int targetTab) {
        navAfter = targetTab;
        sentAt = System.currentTimeMillis();
    }

    // ------------------------------------------------------------------ desenho principal

    void render(GuiGraphics g, Font font, int mx, int my) {
        hits.clear();
        ticks++;
        if (navAfter >= 0 && ClanData.msgAt >= sentAt) {
            if (ClanData.msgOk) {
                tab = navAfter;
                hub = true;
                editInit = false;
                memberScroll = 0;
                if (navAfter == 0) {
                    cName.text = "";
                    cTag.text = "";
                    create.motto.text = "";
                }
            }
            navAfter = -1;
        }

        if (hub) {
            drawHub(g, font, mx, my);
            return;
        }
        text(g, font, "CLANS", left, top, 2f, WHITE);
        text(g, font, "ENCONTRE SEU LUGAR. SOBREVIVA JUNTOS.", left, top + 20, 0.85f, dim);
        button(g, font, left + pw - 62, top + 20, 62, 16, "< VOLTAR", true, mx, my, () -> {
            hub = true;
            focus = null;
        });
        if (!ClanData.msg.isEmpty() && System.currentTimeMillis() - ClanData.msgAt < 6000) {
            float w = font.width(ClanData.msg) * 0.9f;
            text(g, font, ClanData.msg, left + pw - w, top + 6, 0.9f, ClanData.msgOk ? GREEN : RED);
        }

        int ty = top + 40;
        int tw = lw / 4;
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            int x = left + i * tw;
            boolean on = tab == i, hov = in(mx, my, x, ty, tw - 2, 22);
            g.fill(x, ty, x + tw - 2, ty + 22, on ? 0xAA2E3A16 : hov ? 0x88181C14 : 0x66101210);
            border(g, x, ty, tw - 2, 22, on ? OLIVE : Scenery.withAlpha(textColor, 0x28));
            String label = TABS[i];
            text(g, font, label, x + (tw - 2) / 2f - font.width(label) * 0.8f / 2f, ty + 7, 0.8f, on ? WHITE : dim);
            if (i == 2 && !ClanData.invites.isEmpty()) {
                int bx = x + tw - 16;
                g.fill(bx, ty + 4, bx + 12, ty + 16, OLIVE);
                String n = String.valueOf(ClanData.invites.size());
                text(g, font, n, bx + 6 - font.width(n) * 0.8f / 2f, ty + 7, 0.8f, 0xFF10140A);
            }
            hits.add(new Hit(x, ty, tw - 2, 22, () -> {
                tab = idx;
                focus = null;
                editInit = false;
                if (idx == 2) selected = "";
                ClanData.sync();
            }));
        }

        int cy = ty + 30;
        switch (tab) {
            case 0 -> drawMine(g, font, mx, my, cy);
            case 1 -> drawFind(g, font, mx, my, cy);
            case 2 -> drawInvites(g, font, mx, my, cy);
            default -> drawCreate(g, font, mx, my, cy);
        }
    }

    // ------------------------------------------------------------------ ENCONTRAR CLÃ

    private List<ClanData.Clan> filtered() {
        String q = search.text.toLowerCase(Locale.ROOT);
        List<ClanData.Clan> out = new ArrayList<>();
        for (ClanData.Clan c : ClanData.clans) {
            if (typeFilter == 1 && !c.open()) continue;
            if (typeFilter == 2 && c.open()) continue;
            if (!q.isEmpty() && !c.name().toLowerCase(Locale.ROOT).contains(q) && !c.tag().toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(c);
        }
        Comparator<ClanData.Clan> cmp = switch (sort) {
            case 1 -> Comparator.comparingInt(ClanData.Clan::level).reversed();
            case 2 -> Comparator.comparing(c -> c.name().toLowerCase(Locale.ROOT));
            case 3 -> Comparator.comparingInt(ClanData.Clan::xp).reversed();
            case 4 -> Comparator.comparingInt(ClanData.Clan::rank);
            default -> Comparator.comparingInt(ClanData.Clan::members).reversed();
        };
        out.sort(cmp);
        return out;
    }

    private void drawFind(GuiGraphics g, Font font, int mx, int my, int y) {
        // barra de busca, filtro, ordenação e recarregar
        int sw = lw - 196;
        field(g, font, search, left, y, sw, 20, mx, my);
        button(g, font, left + sw + 4, y, 84, 20, TYPE_FILTER[typeFilter], true, mx, my, () -> {
            typeFilter = (typeFilter + 1) % 3;
            page = 0;
        });
        button(g, font, left + sw + 92, y, 80, 20, "ORDENAR: " + SORTS[sort], true, mx, my, () -> {
            sort = (sort + 1) % SORTS.length;
            page = 0;
        });
        button(g, font, left + lw - 20, y, 20, 20, "R", true, mx, my, ClanData::sync);

        List<ClanData.Clan> list = filtered();
        int listY = y + 26, rowH = 42;
        int perPage = Math.max(2, (bottom - 26 - listY) / rowH);
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(pages - 1, page));

        if (selected.isEmpty() || ClanData.byId(selected) == null) selected = list.isEmpty() ? "" : list.get(0).id();
        if (!ClanData.loaded) {
            text(g, font, "Carregando clãs...", left + 8, listY + 8, 1f, dim);
        } else if (list.isEmpty()) {
            text(g, font, "Nenhum clã encontrado.", left + 8, listY + 8, 1f, dim);
        }
        for (int i = 0; i < perPage; i++) {
            int idx = page * perPage + i;
            if (idx >= list.size()) break;
            drawRow(g, font, list.get(idx), left, listY + i * rowH, lw, rowH - 3, mx, my);
        }

        // paginação
        int py = bottom - 22, px = left + lw / 2 - 90;
        button(g, font, px, py, 20, 18, "<<", page > 0, mx, my, () -> page = 0);
        button(g, font, px + 22, py, 20, 18, "<", page > 0, mx, my, () -> page--);
        int first = Math.max(0, Math.min(pages - 5, page - 2));
        for (int n = 0; n < Math.min(5, pages); n++) {
            final int target = first + n;
            boolean cur = target == page;
            int bx = px + 46 + n * 18;
            g.fill(bx, py, bx + 16, py + 18, cur ? 0xAA2E3A16 : 0x44101210);
            if (cur) border(g, bx, py, 16, 18, OLIVE);
            String s = String.valueOf(target + 1);
            text(g, font, s, bx + 8 - font.width(s) * 0.85f / 2f, py + 5, 0.85f, cur ? WHITE : dim);
            hits.add(new Hit(bx, py, 16, 18, () -> page = target));
        }
        int after = px + 46 + Math.min(5, pages) * 18 + 2;
        button(g, font, after, py, 20, 18, ">", page < pages - 1, mx, my, () -> page++);
        button(g, font, after + 22, py, 20, 18, ">>", page < pages - 1, mx, my, () -> page = pages - 1);

        drawDetail(g, font, ClanData.byId(selected), false, mx, my, dx, y, dw, bottom - y);
    }

    private void drawRow(GuiGraphics g, Font font, ClanData.Clan c, int x, int y, int w, int h, int mx, int my) {
        boolean sel = c.id().equals(selected), hov = in(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, sel ? 0xAA2A3418 : hov ? 0x88161A12 : 0x77101210);
        border(g, x, y, w, h, sel ? OLIVE : Scenery.withAlpha(textColor, 0x22));
        emblem(g, c.emblem(), x + 22, y + h / 2, 34);
        String tag = "[" + c.tag() + "]" + (ClanData.isFav(c.id()) ? " *" : "");
        text(g, font, tag, x + 44, y + 5, 0.75f, OLIVE);
        text(g, font, c.name().toUpperCase(Locale.ROOT), x + 44, y + 14, 1.2f, WHITE);
        text(g, font, "LÍDER: " + c.leader().toUpperCase(Locale.ROOT), x + 44, y + h - 10, 0.65f, dim);
        // membros
        int mxc = x + (int) (w * 0.57f);
        text(g, font, "MEMBROS", mxc - font.width("MEMBROS") * 0.65f / 2f, y + 6, 0.65f, dim);
        String ms = c.members() + "/" + ClanData.maxMembers;
        text(g, font, ms, mxc - font.width(ms) * 1.05f / 2f, y + 17, 1.05f, c.members() >= ClanData.maxMembers ? RED : WHITE);
        // nível
        int lx = x + (int) (w * 0.77f);
        text(g, font, "NÍVEL", lx - font.width("NÍVEL") * 0.65f / 2f, y + 4, 0.65f, dim);
        hex(g, lx, y + 24, 10, Scenery.withAlpha(OLIVE, 0xB0));
        hex(g, lx, y + 24, 9, 0xFF0C0E0C);
        String ls = String.valueOf(c.level());
        text(g, font, ls, lx - font.width(ls) * 1.0f / 2f, y + 20, 1f, OLIVE);
        // tipo
        String t = c.open() ? "ABERTO" : "CONVITE";
        int tx = x + w - 6 - (int) (font.width(t) * 0.7f);
        text(g, font, t, tx, y + h / 2 - 3, 0.7f, c.open() ? GREEN : GOLD);
        hits.add(new Hit(x, y, w, h, () -> selected = c.id()));
    }

    // ------------------------------------------------------------------ painel de detalhes (também serve de prévia na criação)

    private void drawDetail(GuiGraphics g, Font font, ClanData.Clan c, boolean preview, int mx, int my, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0x99000000);
        border(g, x, y, w, h, Scenery.withAlpha(textColor, 0x28));
        if (c == null) {
            text(g, font, "Selecione um clã para ver os detalhes.", x + 12, y + 14, 0.9f, dim);
            return;
        }
        emblem(g, c.emblem(), x + 44, y + 48, 70);
        text(g, font, "[" + c.tag() + "]", x + 90, y + 14, 0.9f, OLIVE);
        text(g, font, c.name().toUpperCase(Locale.ROOT), x + 90, y + 26, 1.6f, WHITE);
        text(g, font, "LÍDER: " + c.leader().toUpperCase(Locale.ROOT), x + 90, y + 47, 0.85f, dim);
        text(g, font, c.lang().toUpperCase(Locale.ROOT), x + 90, y + 59, 0.85f, dim);

        int by = y + 86;
        g.fill(x + 10, by, x + w - 10, by + 26, 0x55101210);
        border(g, x + 10, by, w - 20, 26, Scenery.withAlpha(textColor, 0x20));
        String quote = c.motto().isEmpty() ? "Sem lema definido." : "\"" + c.motto() + "\"";
        wrap(g, font, quote, x + 16, by + 4, w - 32, 0.8f, dim, 2);

        // números
        int sy = by + 34, colW = (w - 20) / 5;
        String[][] stats = {
                {"NÍVEL", String.valueOf(c.level())},
                {"MEMBROS", c.members() + "/" + ClanData.maxMembers},
                {"ONLINE", String.valueOf(c.online())},
                {"XP DO CLÃ", NUM.format(c.xp())},
                {"RANKING", c.rank() > 0 ? "TOP " + c.rank() : "—"}};
        for (int i = 0; i < 5; i++) {
            int cx = x + 10 + i * colW + colW / 2;
            text(g, font, stats[i][0], cx - font.width(stats[i][0]) * 0.62f / 2f, sy, 0.62f, dim);
            if (i == 0) {
                hex(g, cx, sy + 22, 11, Scenery.withAlpha(OLIVE, 0xB0));
                hex(g, cx, sy + 22, 10, 0xFF0C0E0C);
                text(g, font, stats[i][1], cx - font.width(stats[i][1]) * 1.1f / 2f, sy + 18, 1.1f, OLIVE);
            } else {
                text(g, font, stats[i][1], cx - font.width(stats[i][1]) * 1.05f / 2f, sy + 16, 1.05f, WHITE);
            }
        }
        g.fill(x + 10, sy + 38, x + w - 10, sy + 39, Scenery.withAlpha(dim, 0x40));

        // informações e requisitos
        int iy = sy + 46;
        text(g, font, "SOBRE O CLÃ", x + 12, iy, 0.85f, OLIVE);
        iy += 13;
        info(g, font, "TIPO", c.open() ? "Aberto" : "Somente por convite", x + 12, iy);
        info(g, font, "REGIÃO", c.region(), x + 12, iy + 12);
        info(g, font, "REQUISITO", "Nível " + c.minLevel() + "+", x + 12, iy + 24);
        info(g, font, "IDIOMA", c.lang(), x + 12, iy + 36);
        StringBuilder foco = new StringBuilder();
        for (int i = 0; i < 3; i++) if ((c.focus() & (1 << i)) != 0) foco.append(foco.length() == 0 ? "" : " • ").append(ClanData.FOCUS[i]);
        info(g, font, "FOCO", foco.length() == 0 ? "Livre" : foco.toString(), x + 12, iy + 48);

        int rx = x + w / 2 + 6, rw = w / 2 - 16;
        g.fill(rx, iy, rx + rw, iy + 46, 0x66101210);
        border(g, rx, iy, rw, 46, Scenery.withAlpha(textColor, 0x28));
        text(g, font, "REQUISITOS PARA ENTRAR", rx + 6, iy + 4, 0.65f, OLIVE);
        boolean okLevel = ClanData.myLevel >= c.minLevel();
        reqLine(g, font, "Nível " + c.minLevel() + " ou superior", rx + 6, iy + 16, okLevel ? 1 : -1, rw);
        reqLine(g, font, "Ser ativo diariamente", rx + 6, iy + 26, 0, rw);
        reqLine(g, font, "Respeitar as regras", rx + 6, iy + 36, 0, rw);

        // botões
        int bY = y + h - 30;
        if (preview) {
            text(g, font, "PRÉVIA DO SEU CLÃ", x + 12, bY + 10, 0.85f, dim);
            return;
        }
        String label;
        boolean enabled = false;
        Runnable run = null;
        ClanData.Invite inv = ClanData.inviteFrom(c.id());
        if (c.id().equals(ClanData.myClan)) {
            label = "ESTE É O SEU CLÃ";
        } else if (ClanData.inClan()) {
            label = "VOCÊ JÁ ESTÁ EM UM CLÃ";
        } else if (inv != null && c.members() < ClanData.maxMembers) {
            label = "ACEITAR CONVITE";
            enabled = true;
            run = () -> {
                ClanData.act("accept", "id", c.id());
                after(0);
            };
        } else if (c.members() >= ClanData.maxMembers) {
            label = "CLÃ CHEIO";
        } else if (!c.open()) {
            label = "SOMENTE POR CONVITE";
        } else if (!okLevel) {
            label = "NÍVEL INSUFICIENTE";
        } else {
            label = "ENTRAR NO CLÃ";
            enabled = true;
            run = () -> {
                ClanData.act("join", "id", c.id());
                after(0);
            };
        }
        button(g, font, x + 10, bY, w - 54, 24, label, enabled, mx, my, run == null ? () -> {} : run);
        boolean fav = ClanData.isFav(c.id());
        button(g, font, x + w - 38, bY, 28, 24, fav ? "*" : "+", true, mx, my, () -> ClanData.toggleFav(c.id()));
    }

    private void info(GuiGraphics g, Font font, String k, String v, int x, int y) {
        text(g, font, k, x, y, 0.7f, dim);
        text(g, font, v, x + 52, y, 0.75f, WHITE);
    }

    /** state: 1 ok (verde), -1 não atende (vermelho), 0 só informativo. */
    private void reqLine(GuiGraphics g, Font font, String s, int x, int y, int state, int w) {
        text(g, font, s, x, y, 0.7f, WHITE);
        int ix = x + w - 18;
        if (state == 1) tick(g, ix, y - 1, GREEN);
        else if (state == -1) text(g, font, "x", ix + 2, y, 0.8f, RED);
        else text(g, font, "•", ix + 2, y, 0.8f, dim);
    }

    // ------------------------------------------------------------------ CONVITES

    private void drawInvites(GuiGraphics g, Font font, int mx, int my, int y) {
        if (ClanData.invites.isEmpty()) {
            text(g, font, "Você não tem convites no momento.", left + 8, y + 8, 1f, dim);
            text(g, font, "Quando um líder ou oficial convidar você, o convite aparece aqui.", left + 8, y + 22, 0.8f, dim);
            drawDetail(g, font, null, false, mx, my, dx, y, dw, bottom - y);
            return;
        }
        if (selected.isEmpty() || ClanData.inviteFrom(selected) == null) selected = ClanData.invites.get(0).clan();
        int rowH = 44, i = 0;
        for (ClanData.Invite inv : ClanData.invites) {
            int ry = y + i++ * rowH;
            if (ry + rowH > bottom) break;
            boolean sel = inv.clan().equals(selected);
            g.fill(left, ry, left + lw, ry + rowH - 3, sel ? 0xAA2A3418 : 0x77101210);
            border(g, left, ry, lw, rowH - 3, sel ? OLIVE : Scenery.withAlpha(textColor, 0x22));
            emblem(g, inv.emblem(), left + 24, ry + (rowH - 3) / 2, 34);
            text(g, font, "[" + inv.tag() + "]", left + 46, ry + 6, 0.75f, OLIVE);
            text(g, font, inv.name().toUpperCase(Locale.ROOT), left + 46, ry + 16, 1.2f, WHITE);
            text(g, font, "CONVITE DE " + inv.by().toUpperCase(Locale.ROOT) + " • " + ago(inv.time()), left + 46, ry + 30, 0.65f, dim);
            hits.add(new Hit(left, ry, lw - 130, rowH - 3, () -> selected = inv.clan()));
            button(g, font, left + lw - 126, ry + 10, 58, 20, "ACEITAR", !ClanData.inClan(), mx, my, () -> {
                ClanData.act("accept", "id", inv.clan());
                after(0);
            });
            button(g, font, left + lw - 64, ry + 10, 58, 20, "RECUSAR", true, mx, my, () -> ClanData.act("decline", "id", inv.clan()));
        }
        if (ClanData.inClan()) text(g, font, "Saia do seu clã atual para aceitar um convite.", left + 4, bottom - 12, 0.75f, GOLD);
        drawDetail(g, font, ClanData.byId(selected), false, mx, my, dx, y, dw, bottom - y);
    }

    // ------------------------------------------------------------------ CRIAR CLÃ

    private void drawCreate(GuiGraphics g, Font font, int mx, int my, int y) {
        g.fill(left, y, left + lw, bottom, 0x99000000);
        border(g, left, y, lw, bottom - y, Scenery.withAlpha(textColor, 0x28));
        int x = left + 10, w = lw - 20;
        if (ClanData.inClan()) {
            text(g, font, "Você já está em um clã.", x, y + 12, 1f, GOLD);
            text(g, font, "Saia dele (aba MEU CLÃ) para criar outro.", x, y + 26, 0.85f, dim);
            return;
        }
        text(g, font, "NOVO CLÃ", x, y + 8, 1f, OLIVE);
        int fy = y + 22;
        int half = (w - 6) / 2;
        field(g, font, cName, x, fy, half + 20, 20, mx, my);
        field(g, font, cTag, x + half + 26, fy, w - half - 26, 20, mx, my);
        fy += 26;
        int used = drawSettings(g, font, create, x, fy, w, mx, my);
        int by = fy + used + 6;
        boolean valid = cName.text.trim().length() >= 3 && cTag.text.length() >= 2;
        button(g, font, x, Math.min(by, bottom - 30), w, 24, "CRIAR CLÃ", valid, mx, my, () -> {
            JsonObject o = create.json("create");
            o.addProperty("name", cName.text.trim());
            o.addProperty("tag", cTag.text);
            ClanData.send(o);
            after(0);
        });

        ClanData.Clan prev = new ClanData.Clan("", cTag.text.isEmpty() ? "TAG" : cTag.text, cName.text.isEmpty() ? "Seu Clã" : cName.text,
                Minecraft.getInstance().getUser().getName(), create.motto.text, create.type == 1 ? "invite" : "open",
                ClanData.LANGS[create.lang], ClanData.REGIONS[create.region], create.min, create.focus, create.emblem, 1, 1, 0, 1, 0, 0L);
        drawDetail(g, font, prev, true, mx, my, dx, y, dw, bottom - y);
    }

    /** Controles de configuração do clã (usados ao criar e ao editar). Devolve a altura ocupada. */
    private int drawSettings(GuiGraphics g, Font font, Form f, int x, int y, int w, int mx, int my) {
        int cy = y;
        field(g, font, f.motto, x, cy, w, 20, mx, my);
        cy += 24;
        int half = (w - 6) / 2;
        button(g, font, x, cy, half, 20, f.type == 0 ? "TIPO: ABERTO" : "TIPO: SÓ CONVITE", true, mx, my, () -> f.type = 1 - f.type);
        int sx = x + half + 6;
        button(g, font, sx, cy, 20, 20, "-", f.min > 1, mx, my, () -> f.min--);
        String ml = "NÍVEL MÍN. " + f.min;
        text(g, font, ml, sx + 20 + (half - 40) / 2f - font.width(ml) * 0.8f / 2f, cy + 6, 0.8f, WHITE);
        button(g, font, sx + half - 20, cy, 20, 20, "+", f.min < 10, mx, my, () -> f.min++);
        cy += 24;
        button(g, font, x, cy, half, 20, "IDIOMA: " + ClanData.LANGS[f.lang].toUpperCase(Locale.ROOT), true, mx, my, () -> f.lang = (f.lang + 1) % ClanData.LANGS.length);
        button(g, font, sx, cy, half, 20, ClanData.REGIONS[f.region].toUpperCase(Locale.ROOT), true, mx, my, () -> f.region = (f.region + 1) % ClanData.REGIONS.length);
        cy += 24;
        int cw = (w - 8) / 3;
        for (int i = 0; i < 3; i++) {
            final int bit = 1 << i;
            boolean on = (f.focus & bit) != 0;
            int bx = x + i * (cw + 4);
            g.fill(bx, cy, bx + cw, cy + 18, on ? 0xAA2E3A16 : 0x55101210);
            border(g, bx, cy, cw, 18, on ? OLIVE : Scenery.withAlpha(textColor, 0x28));
            String s = ClanData.FOCUS[i];
            text(g, font, s, bx + cw / 2f - font.width(s) * 0.75f / 2f, cy + 6, 0.75f, on ? WHITE : dim);
            hits.add(new Hit(bx, cy, cw, 18, () -> f.focus ^= bit));
        }
        cy += 22;
        text(g, font, "EMBLEMA", x, cy + 2, 0.7f, dim);
        int ew = Math.min(28, (w - 50) / 6);
        for (int i = 0; i < 6; i++) {
            final int e = i;
            int bx = x + 50 + i * (ew + 2);
            boolean on = f.emblem == i;
            g.fill(bx, cy - 4, bx + ew, cy - 4 + ew, on ? 0xAA2E3A16 : 0x44101210);
            border(g, bx, cy - 4, ew, ew, on ? OLIVE : Scenery.withAlpha(textColor, 0x22));
            emblem(g, i, bx + ew / 2, cy - 4 + ew / 2, ew - 4);
            hits.add(new Hit(bx, cy - 4, ew, ew, () -> f.emblem = e));
        }
        return cy + ew - 4 - y;
    }

    // ------------------------------------------------------------------ MEU CLÃ

    private void drawMine(GuiGraphics g, Font font, int mx, int my, int y) {
        if (!ClanData.loaded) {
            text(g, font, "Carregando...", left + 8, y + 8, 1f, dim);
            return;
        }
        if (!ClanData.inClan()) {
            g.fill(left, y, left + lw, y + 90, 0x99000000);
            border(g, left, y, lw, 90, Scenery.withAlpha(textColor, 0x28));
            text(g, font, "VOCÊ NÃO ESTÁ EM UM CLÃ", left + 14, y + 12, 1.3f, WHITE);
            text(g, font, "Entre em um clã aberto, aceite um convite ou crie o seu.", left + 14, y + 30, 0.85f, dim);
            button(g, font, left + 14, y + 52, 120, 22, "ENCONTRAR CLÃ", true, mx, my, () -> tab = 1);
            button(g, font, left + 142, y + 52, 100, 22, "CRIAR CLÃ", true, mx, my, () -> tab = 3);
            return;
        }
        ClanData.Clan c = ClanData.mine();
        if (c != null && !editInit && ClanData.isLeader()) {
            editInit = true;
            edit.motto.text = c.motto();
            edit.type = c.open() ? 0 : 1;
            edit.min = c.minLevel();
            edit.lang = Math.max(0, java.util.Arrays.asList(ClanData.LANGS).indexOf(c.lang()));
            edit.region = Math.max(0, java.util.Arrays.asList(ClanData.REGIONS).indexOf(c.region()));
            edit.focus = c.focus();
            edit.emblem = c.emblem();
        }

        // cabeçalho do clã
        int hh = 62;
        g.fill(left, y, left + lw, y + hh, 0x99000000);
        border(g, left, y, lw, hh, Scenery.withAlpha(textColor, 0x28));
        if (c != null) {
            emblem(g, c.emblem(), left + 34, y + hh / 2, 52);
            text(g, font, "[" + c.tag() + "]", left + 70, y + 8, 0.85f, OLIVE);
            text(g, font, c.name().toUpperCase(Locale.ROOT), left + 70, y + 19, 1.6f, WHITE);
            text(g, font, "NÍVEL " + c.level() + " • " + NUM.format(c.xp()) + " XP • TOP " + c.rank(), left + 70, y + 40, 0.8f, dim);
            text(g, font, c.motto().isEmpty() ? "Sem lema definido." : "\"" + c.motto() + "\"", left + 70, y + 51, 0.75f, dim);
        }

        // membros
        int ly = y + hh + 6, rowH = 22;
        int rows = Math.max(1, (bottom - ly - 4) / rowH);
        int maxScroll = Math.max(0, ClanData.members.size() - rows);
        memberScroll = Math.min(memberScroll, maxScroll);
        text(g, font, "MEMBROS (" + ClanData.members.size() + "/" + ClanData.maxMembers + ")", left, ly - 1, 0.8f, OLIVE);
        ly += 10;
        rows = Math.max(1, (bottom - ly - 4) / rowH);
        for (int i = 0; i < rows; i++) {
            int idx = memberScroll + i;
            if (idx >= ClanData.members.size()) break;
            ClanData.Member m = ClanData.members.get(idx);
            int ry = ly + i * rowH;
            g.fill(left, ry, left + lw, ry + rowH - 2, 0x77101210);
            border(g, left, ry, lw, rowH - 2, Scenery.withAlpha(textColor, 0x18));
            g.fill(left + 6, ry + 8, left + 11, ry + 13, m.online() ? GREEN : 0xFF55584F);
            text(g, font, m.name(), left + 18, ry + 5, 0.95f, m.uuid().equals(ClanData.myUuid) ? GOLD : WHITE);
            String role = m.role().equals("leader") ? "LÍDER" : m.role().equals("officer") ? "OFICIAL" : "MEMBRO";
            text(g, font, role, left + lw * 0.34f, ry + 6, 0.75f, m.role().equals("member") ? dim : GOLD);
            text(g, font, NUM.format(m.score()) + " pts", left + lw * 0.50f, ry + 6, 0.75f, dim);
            text(g, font, m.online() ? "ONLINE" : ago(m.lastSeen()), left + lw * 0.64f, ry + 6, 0.7f, m.online() ? GREEN : dim);
            // ações (o servidor confere de novo cada permissão)
            boolean self = m.uuid().equals(ClanData.myUuid);
            int ax = left + lw - 6;
            if (!self && ClanData.canManage()) {
                boolean canKick = ClanData.isLeader() || m.role().equals("member");
                if (canKick) {
                    ax -= 30;
                    confirmButton(g, font, ax, ry + 3, 30, 15, "EXP.", "kick:" + m.uuid(), mx, my, () -> ClanData.act("kick", "target", m.uuid()));
                }
                if (ClanData.isLeader()) {
                    ax -= 34;
                    confirmButton(g, font, ax, ry + 3, 32, 15, "LÍDER", "xfer:" + m.uuid(), mx, my, () -> ClanData.act("transfer", "target", m.uuid()));
                    ax -= 34;
                    if (m.role().equals("member")) button(g, font, ax, ry + 3, 32, 15, "PROM.", true, mx, my, () -> ClanData.act("promote", "target", m.uuid()));
                    else button(g, font, ax, ry + 3, 32, 15, "REB.", true, mx, my, () -> ClanData.act("demote", "target", m.uuid()));
                }
            }
        }

        // coluna direita: gerenciar
        g.fill(dx, y, dx + dw, bottom, 0x99000000);
        border(g, dx, y, dw, bottom - y, Scenery.withAlpha(textColor, 0x28));
        int x = dx + 10, w = dw - 20, cy = y + 10;
        if (ClanData.canManage()) {
            text(g, font, "CONVIDAR JOGADOR", x, cy, 0.85f, OLIVE);
            cy += 12;
            field(g, font, invite, x, cy, w - 64, 20, mx, my);
            button(g, font, x + w - 60, cy, 60, 20, "CONVIDAR", !invite.text.isEmpty(), mx, my, this::sendInvite);
            cy += 24;
            text(g, font, ClanData.pending.size() + " convite(s) pendente(s)", x, cy, 0.7f, dim);
            cy += 16;
        }
        if (ClanData.isLeader() && c != null) {
            text(g, font, "CONFIGURAÇÕES DO CLÃ", x, cy, 0.85f, OLIVE);
            cy += 12;
            int used = drawSettings(g, font, edit, x, cy, w, mx, my);
            cy += used + 6;
            button(g, font, x, cy, w, 22, "SALVAR ALTERAÇÕES", true, mx, my, () -> ClanData.send(edit.json("edit")));
            cy += 28;
        }
        int by = bottom - 28;
        if (ClanData.isLeader()) {
            int half = (w - 6) / 2;
            confirmButton(g, font, x, by, half, 22, "SAIR DO CLÃ", "leave", mx, my, () -> {
                ClanData.act("leave");
                after(1);
            });
            confirmButton(g, font, x + half + 6, by, half, 22, "DISSOLVER CLÃ", "disband", mx, my, () -> {
                ClanData.act("disband");
                after(1);
            });
        } else {
            confirmButton(g, font, x, by, w, 22, "SAIR DO CLÃ", "leave", mx, my, () -> {
                ClanData.act("leave");
                after(1);
            });
        }
    }

    // ------------------------------------------------------------------ TELA INICIAL (resumo)

    private static final String[][] FEATURE_ICONS = {
            {"..##.##.", "..##.##.", "........", ".######.", "########", "########", "#.####.#", "........"},
            {"........", "########", "##....##", "#.#..#.#", "#..##..#", "#......#", "########", "........"},
            {"...##...", "..####..", ".######.", "########", "...##...", "...##...", "...##...", "........"},
            {"...##...", "...##...", "########", ".######.", "..####..", ".##..##.", "##....##", "........"},
            {"########", "#.####.#", "#.####.#", ".######.", "..####..", "...##...", "..####..", ".######."}};
    private static final String[][] FEATURES = {
            {"TIME", "Jogue com seus amigos e cresça junto."},
            {"CONVITES", "Líder e oficiais convidam jogadores pelo nome."},
            {"NÍVEL", "O XP dos membros faz o clã subir de nível."},
            {"CARGOS", "Líder, oficiais e membros, cada um com suas permissões."},
            {"RANKING", "Suba no ranking e mostre que seu clã é lendário."}};

    private static int lvlStart(int l) {
        return (l - 1) * (l - 1) * 1000;
    }

    private static int lvlEnd(int l) {
        return l * l * 1000;
    }

    private void drawHub(GuiGraphics g, Font font, int mx, int my) {
        int leftW = (int) (pw * 0.62f), rx = left + leftW + 14, rw = pw - leftW - 14;
        ClanData.Clan c = ClanData.mine();
        boolean in = ClanData.inClan();

        // ---- esquerda: título e cartão do clã
        text(g, font, "CLANS", left, top, 2.6f, WHITE);
        text(g, font, "SEÇÃO DISPONÍVEL!", left, top + 28, 1.1f, OLIVE);
        text(g, font, "Crie ou entre em um clã e domine o apocalipse ao lado da sua equipe.", left, top + 42, 0.85f, WHITE);
        if (!ClanData.msg.isEmpty() && System.currentTimeMillis() - ClanData.msgAt < 6000) {
            text(g, font, ClanData.msg, left, top + 54, 0.85f, ClanData.msgOk ? GREEN : RED);
        }

        int cy = top + 66, ch = bottom - cy;
        g.fill(left, cy, left + leftW, cy + ch, 0x99000000);
        border(g, left, cy, leftW, ch, Scenery.withAlpha(textColor, 0x30));
        int x = left + 14, w = leftW - 28;
        int y = cy + 12;
        if (in && c != null) {
            emblem(g, c.emblem(), x + 32, y + 36, 68);
            text(g, font, "[" + c.tag() + "] " + c.name().toUpperCase(Locale.ROOT), x + 76, y + 2, 1.5f, WHITE);
            if (ClanData.isLeader()) {
                float tw = font.width("[" + c.tag() + "] " + c.name().toUpperCase(Locale.ROOT)) * 1.5f;
                button(g, font, (int) (x + 76 + tw + 6), y + 1, 42, 13, "EDITAR", true, mx, my, () -> {
                    hub = false;
                    tab = 0;
                    editInit = false;
                });
            }
            int lv = c.level();
            boolean maxed = lv >= 20;
            int a = lvlStart(lv), b = lvlEnd(lv);
            text(g, font, "NÍVEL " + lv, x + 76, y + 28, 0.95f, OLIVE);
            String xs = maxed ? NUM.format(c.xp()) + " XP" : NUM.format(c.xp()) + " / " + NUM.format(b) + " XP";
            text(g, font, xs, x + w - font.width(xs) * 0.8f, y + 29, 0.8f, dim);
            int bx = x + 76, bw = w - 76;
            g.fill(bx, y + 44, bx + bw, y + 47, Scenery.withAlpha(textColor, 0x30));
            float fr = maxed ? 1f : Math.max(0f, Math.min(1f, (c.xp() - a) / (float) Math.max(1, b - a)));
            g.fill(bx, y + 44, bx + Math.round(bw * fr), y + 47, OLIVE);

            String[][] st = {{"MEMBROS", c.members() + "/" + ClanData.maxMembers}, {"ONLINE", String.valueOf(c.online())},
                    {"XP DO CLÃ", NUM.format(c.xp())}, {"POSIÇÃO", "TOP " + c.rank()}};
            int sy = y + 62, cw = w / 4;
            for (int i = 0; i < 4; i++) {
                int sx = x + i * cw;
                text(g, font, st[i][0], sx, sy, 0.7f, dim);
                text(g, font, st[i][1], sx, sy + 10, 1.15f, OLIVE);
            }
            y = sy + 32;
        } else {
            text(g, font, in ? "CARREGANDO SEU CLÃ..." : "VOCÊ AINDA NÃO TEM UM CLÃ", x, y + 2, 1.5f, WHITE);
            text(g, font, "Entre em um clã aberto, aceite um convite ou crie o seu.", x, y + 22, 0.85f, dim);
            if (!in) {
                button(g, font, x, y + 38, 110, 22, "ENCONTRAR CLÃ", true, mx, my, () -> {
                    hub = false;
                    tab = 1;
                });
                button(g, font, x + 116, y + 38, 90, 22, "CRIAR CLÃ", true, mx, my, () -> {
                    hub = false;
                    tab = 3;
                });
                if (!ClanData.invites.isEmpty()) {
                    button(g, font, x + 212, y + 38, 100, 22, "CONVITES (" + ClanData.invites.size() + ")", true, mx, my, () -> {
                        hub = false;
                        tab = 2;
                    });
                }
            }
            y += 74;
        }

        g.fill(x, y, x + w, y + 1, Scenery.withAlpha(dim, 0x40));
        y += 8;
        text(g, font, "O QUE SÃO CLÃS?", x, y, 1.3f, WHITE);
        wrap(g, font, "Clãs permitem que você se una a outros sobreviventes, convide amigos, suba de nível junto e dispute o topo do ranking.", x, y + 16, w, 0.82f, dim, 3);
        int fy = y + 46;
        if (fy + 64 <= cy + ch) {
            int fw = w / 5;
            for (int i = 0; i < 5; i++) {
                int fx = x + i * fw;
                if (i > 0) g.fill(fx - 2, fy, fx - 1, fy + 60, Scenery.withAlpha(dim, 0x30));
                String[] ic = FEATURE_ICONS[i];
                int ix = fx + fw / 2 - 12;
                for (int r = 0; r < 8; r++) for (int q = 0; q < 8; q++) {
                    if (ic[r].charAt(q) == '#') g.fill(ix + q * 3, fy + r * 3, ix + q * 3 + 3, fy + r * 3 + 3, Scenery.withAlpha(OLIVE, 0xDD));
                }
                text(g, font, FEATURES[i][0], fx + fw / 2f - font.width(FEATURES[i][0]) * 0.8f / 2f, fy + 28, 0.8f, OLIVE);
                wrap(g, font, FEATURES[i][1], fx + 4, fy + 40, fw - 8, 0.58f, dim, 3);
            }
        }

        // ---- direita: MEU CLÃ
        text(g, font, "MEU CLÃ", rx, top + 8, 1.5f, OLIVE);
        int ry = top + 32, rh = bottom - ry - 36;
        g.fill(rx, ry, rx + rw, ry + rh, 0x99000000);
        border(g, rx, ry, rw, rh, Scenery.withAlpha(textColor, 0x30));
        int ix = rx + 10, iw = rw - 20, yy = ry + 10;
        if (c != null) {
            emblem(g, c.emblem(), ix + 26, yy + 28, 52);
            text(g, font, "[" + c.tag() + "] " + c.name().toUpperCase(Locale.ROOT), ix + 60, yy + 4, 1.1f, WHITE);
            text(g, font, "LÍDER: " + c.leader().toUpperCase(Locale.ROOT), ix + 60, yy + 20, 0.8f, dim);
            String since = c.created() > 0 ? java.time.LocalDate.ofInstant(java.time.Instant.ofEpochMilli(c.created()), java.time.ZoneId.systemDefault())
                    .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "—";
            text(g, font, "DESDE: " + since, ix + 60, yy + 32, 0.8f, dim);
            yy += 62;
            g.fill(ix, yy - 4, ix + iw, yy - 3, Scenery.withAlpha(dim, 0x40));
            info(g, font, "TAG", c.tag(), ix, yy);
            info(g, font, "TIPO", c.open() ? "Aberto" : "Somente por convite", ix, yy + 13);
            info(g, font, "REGIÃO", c.region(), ix, yy + 26);
            info(g, font, "IDIOMA", c.lang(), ix, yy + 39);
            yy += 56;
            g.fill(ix, yy - 4, ix + iw, yy - 3, Scenery.withAlpha(dim, 0x40));
            text(g, font, "NÍVEL DO CLÃ", ix, yy, 0.85f, OLIVE);
            hex(g, ix + 14, yy + 28, 13, Scenery.withAlpha(OLIVE, 0xB0));
            hex(g, ix + 14, yy + 28, 12, 0xFF0C0E0C);
            String lvs = String.valueOf(c.level());
            text(g, font, lvs, ix + 14 - font.width(lvs) * 1.3f / 2f, yy + 23, 1.3f, OLIVE);
            boolean maxed = c.level() >= 20;
            int a = lvlStart(c.level()), b = lvlEnd(c.level());
            String xs = maxed ? "NÍVEL MÁXIMO" : NUM.format(c.xp() - a) + " / " + NUM.format(b - a) + " XP";
            text(g, font, xs, ix + iw - font.width(xs) * 0.75f, yy + 16, 0.75f, dim);
            int bx = ix + 34, bw = iw - 34;
            g.fill(bx, yy + 30, bx + bw, yy + 33, Scenery.withAlpha(textColor, 0x30));
            float fr = maxed ? 1f : Math.max(0f, Math.min(1f, (c.xp() - a) / (float) Math.max(1, b - a)));
            g.fill(bx, yy + 30, bx + Math.round(bw * fr), yy + 33, OLIVE);
            yy += 52;
            if (yy + 40 < ry + rh) {
                g.fill(ix, yy - 4, ix + iw, yy - 3, Scenery.withAlpha(dim, 0x40));
                text(g, font, "PRÓXIMO NÍVEL", ix, yy, 0.85f, OLIVE);
                if (maxed) {
                    text(g, font, "Seu clã está no nível máximo.", ix, yy + 14, 0.8f, WHITE);
                } else {
                    text(g, font, "Nível " + (c.level() + 1), ix, yy + 14, 1f, WHITE);
                    text(g, font, "Faltam " + NUM.format(b - c.xp()) + " XP do clã", ix, yy + 27, 0.8f, dim);
                }
            }
        } else {
            text(g, font, in ? "Carregando..." : "Você não está em nenhum clã.", ix, yy + 4, 0.9f, dim);
            if (!in) {
                text(g, font, ClanData.clans.size() + " clã(s) no servidor", ix, yy + 18, 0.8f, dim);
                text(g, font, ClanData.invites.size() + " convite(s) pendente(s)", ix, yy + 30, 0.8f, dim);
            }
        }
        if (in) {
            button(g, font, rx, bottom - 30, rw, 28, "GERENCIAR CLÃ", true, mx, my, () -> {
                hub = false;
                tab = 0;
                editInit = false;
            });
        } else {
            button(g, font, rx, bottom - 30, rw, 28, "ENCONTRAR CLÃ", true, mx, my, () -> {
                hub = false;
                tab = 1;
            });
        }
    }

    // ------------------------------------------------------------------ componentes

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void button(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean enabled, int mx, int my, Runnable run) {
        boolean hov = enabled && in(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, enabled ? (hov ? 0xAA3B4A1E : 0x88262E14) : 0x55101010);
        border(g, x, y, w, h, enabled ? OLIVE : Scenery.withAlpha(dim, 0x50));
        float s = h >= 20 ? 0.85f : 0.7f;
        float tw = font.width(label) * s;
        if (tw > w - 4) s *= (w - 4) / tw;
        text(g, font, label, x + w / 2f - font.width(label) * s / 2f, y + h / 2f - 3.5f * (s / 0.85f > 1 ? 1 : s / 0.85f), s, enabled ? WHITE : dim);
        if (enabled) hits.add(new Hit(x, y, w, h, run));
    }

    /** Botão que pede um segundo clique (4 s) para ações destrutivas. */
    private void confirmButton(GuiGraphics g, Font font, int x, int y, int w, int h, String label, String key, int mx, int my, Runnable run) {
        boolean armed = confirm.equals(key) && System.currentTimeMillis() - confirmAt < 4000;
        boolean hov = in(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, armed ? 0xAA5A1E18 : hov ? 0xAA3B1E1A : 0x88261A16);
        border(g, x, y, w, h, armed ? RED : Scenery.withAlpha(RED, 0x90));
        String s = armed ? "CONFIRMAR?" : label;
        float sc = h >= 20 ? 0.85f : 0.65f;
        float tw = font.width(s) * sc;
        if (tw > w - 4) sc *= (w - 4) / tw;
        text(g, font, s, x + w / 2f - font.width(s) * sc / 2f, y + h / 2f - 3f, sc, armed ? WHITE : 0xFFE8B0A8);
        hits.add(new Hit(x, y, w, h, () -> {
            if (armed) {
                confirm = "";
                run.run();
            } else {
                confirm = key;
                confirmAt = System.currentTimeMillis();
            }
        }));
    }

    private void field(GuiGraphics g, Font font, Field f, int x, int y, int w, int h, int mx, int my) {
        boolean on = focus == f;
        g.fill(x, y, x + w, y + h, 0xAA0A0C0A);
        border(g, x, y, w, h, on ? OLIVE : Scenery.withAlpha(textColor, 0x40));
        String t = f.text;
        boolean empty = t.isEmpty() && !on;
        String shown = empty ? f.hint : t + (on && (ticks / 10) % 2 == 0 ? "_" : "");
        while (font.width(shown) * 0.85f > w - 10 && shown.length() > 1) shown = shown.substring(1);
        text(g, font, shown, x + 5, y + h / 2f - 3.5f, 0.85f, empty ? dim : WHITE);
        hits.add(new Hit(x, y, w, h, () -> focus = f));
    }

    private void emblem(GuiGraphics g, int idx, int cx, int cy, int size) {
        int i = Math.max(0, Math.min(EMB.length - 1, idx));
        g.blit(EMB[i], cx - size / 2, cy - size / 2, size, size, 0f, 0f, 128, 128, 128, 128);
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }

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

    private String ago(long t) {
        long now = ClanData.serverNow > 0 ? ClanData.serverNow : System.currentTimeMillis();
        long m = Math.max(0, (now - t) / 60000L);
        if (m < 1) return "AGORA";
        if (m < 60) return "HÁ " + m + " MIN";
        if (m < 1440) return "HÁ " + (m / 60) + " H";
        return "HÁ " + (m / 1440) + " D";
    }

    private void wrap(GuiGraphics g, Font font, String s, int x, int y, int w, float scale, int color, int maxLines) {
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(s), (int) (w / scale));
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            g.pose().pushPose();
            g.pose().translate(x, y + i * 10 * scale, 0f);
            g.pose().scale(scale, scale, 1f);
            g.drawString(font, lines.get(i), 0, 0, color, false);
            g.pose().popPose();
        }
    }

    private void text(GuiGraphics g, Font font, String s, float x, float y, float sc, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0f);
        g.pose().scale(sc, sc, 1f);
        g.drawString(font, s, 0, 0, color, false);
        g.pose().popPose();
    }
}
