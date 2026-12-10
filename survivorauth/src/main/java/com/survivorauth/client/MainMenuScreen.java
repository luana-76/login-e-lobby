package com.survivorauth.client;

import java.util.List;
import java.util.Locale;

import org.lwjgl.glfw.GLFW;

import com.survivorauth.SurvivorAuth;
import com.survivorauth.config.ClientConfig;
import com.survivorauth.net.Team;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Menu inicial mostrado logo depois do login (lobby estilo servidor de sobrevivência).
 *
 * O layout da aba INÍCIO segue a arte de referência (1484 x 1060): todas as posições abaixo estão nessas
 * medidas e são multiplicadas por "s" para caber em qualquer janela.
 *
 * Personalização:
 *  - Imagens: textures/gui/lobby/ (background, card_events|missions|shop|season, ícones e button_play).
 *  - Fontes: font/lobby_heading.* (títulos, Barlow Condensed) e font/lobby_body.* (textos, Barlow).
 *  - Textos: chaves survivorauth.menu.* em lang/pt_br.json.
 */
public class MainMenuScreen extends Screen {
    private static final String[] TAB_KEYS = {
            "home", "shop", "battlepass", "inventory", "stats", "career", "clans", "services"
    };

    private static final String[] CARD_IMAGES = {"card_events", "card_missions", "card_shop", "card_season"};

    private static final int SHOP_TAB = 1;
    private static final int BATTLEPASS_TAB = 2;
    private static final int INVENTORY_TAB = 3;
    private static final int CLANS_TAB = 6;
    private static final int STATS_TAB = 4;
    private static final int CAREER_TAB = 5;
    private static final int SERVICES_TAB = 7;

    // tamanho da arte de referência e fontes do lobby
    private static final float REF_W = 1484f, REF_H = 1060f;
    private static final ResourceLocation HEAD_FONT = ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "lobby_heading");
    private static final ResourceLocation BODY_FONT = ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "lobby_body");
    // medidas das fontes (avanço do "H" e altura das maiúsculas, em fração do em) para o texto sair no tamanho certo
    private static final float HEAD_H_ADV = 0.477f, HEAD_CAP = 0.700f;
    private static final float BODY_H_ADV = 0.654f, BODY_CAP = 0.700f;
    private static final float HEAD_SQUEEZE = 0.85f; // deixa os títulos um pouco mais estreitos, como na arte
    private static final float BASELINE = 7f;        // linha de base do texto, contada do topo (igual à fonte padrão)

    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFFB2B1B1;
    private static final int GOLD = 0xFFD9B467;
    private static final int GOLD_SOFT = 0xFFB08D55;
    private static final int DESC = 0xFFC7C9C8;
    private static final int OK_GREEN = 0xFF6C7C50;
    private static final int WARN_BROWN = 0xFF8F7048;
    private static final int WARN_YELLOW = 0xFFE8BA3D;
    private static final int BAD_RED = 0xFFC0453A;

    private int tab = 0;
    // 0 = nenhum popup, 1 = mundo de eventos, 2 = missões
    private int activePopup = 0;
    private final ShopPanel shop;
    private final InventoryPanel inventory;
    private final StatsPanel stats;
    private final CareerPanel career;
    private final BattlePassPanel battlePass;
    private final ClanPanel clans;
    private final ServicesPanel services;
    private int statsTicks = 0;

    // tema
    private int accent, textColor, dim;
    private float darkness;
    private boolean vignette;
    private boolean lobbyBg;
    private Scenery.Tex bgTex;
    private final Scenery.Tex[] cardTex = new Scenery.Tex[4];
    private Scenery.Tex icGear, icCalendar, icTarget, icCart, icChevron;
    private Scenery.Tex icHealth, icFood, icWater, icTemp, icInfection, icSignal, icChat, btnTex;
    private final float[] hoverAnim = new float[4];
    private final long openMs = System.currentTimeMillis();

    // layout
    private static final int MARGIN = 28; // margem das outras abas
    private int gw, contentTop, contentBottom, topH, barH;

    // adaptação à tela: o conteúdo é desenhado num espaço "virtual" (vw x vh) e ampliado por um número
    // inteiro de pixels reais por unidade, então fica nítido e do mesmo tamanho em qualquer janela / escala de GUI
    private static final float DESIGN_W = 800f, DESIGN_H = 450f;
    // menor espaço virtual em que os painéis (loja, inventário...) ainda cabem sem cortar; janelas de 1280x720
    // ou 1366x768 arredondavam a escala para cima e caíam abaixo disso (ex.: 360 de altura)
    private static final float MIN_W = 720f, MIN_H = 400f;
    private float ui = 1f;
    private float s = 0.42f; // unidades virtuais por pixel da arte de referência
    private float headCap = 4.6f, bodyCap = 4.6f;
    private int vw, vh;
    private final int[][] tabRect = new int[TAB_KEYS.length][4];   // x, y, w, h
    private final int[][] cardRect = new int[4][4];
    private final int[] playRect = new int[4];
    private float underX = -1f, underW = 0f;

    // janela de eventos (cartão "Mundo de Eventos"): desenhada num quadro de 1332 x 862 e reduzida por "em"
    private static final float EV_W = 1332f, EV_H = 862f;
    private int evPage = 0;
    private float evSlide = 0f;          // deslocamento horizontal do conteúdo (arrastar / animação de troca)
    private boolean evDragging = false;
    private double evDragX = 0;
    private final boolean[] evJoined = new boolean[EventData.ALL.length];
    private int evX, evY, evW, evH;
    private float em = 0.4f;
    private final int[] evClose = new int[4], evLeft = new int[4], evRight = new int[4], evJoin = new int[4];
    private final int[][] evDot = new int[EventData.ALL.length][4];
    private Scenery.Tex serverTex;

    // janela de missões (cartão "Central de Missões"): usa o mesmo quadro, posição e animação da de eventos
    private int msTab = 0;
    private final boolean[] msClaimed = new boolean[MissionData.ALL.length];
    private final boolean[] msTracked = new boolean[MissionData.ALL.length];
    private final int[][] msTabR = new int[MissionData.ALL.length][4];
    private final int[] msFeat = new int[4], msClaim = new int[4];

    public MainMenuScreen() {
        super(Component.translatable("survivorauth.title"));
        accent = Scenery.parseColor(ClientConfig.ACCENT_COLOR.get(), 0xFFA3321F);
        textColor = Scenery.parseColor(ClientConfig.TEXT_COLOR.get(), 0xFFC9C5B8);
        dim = Scenery.parseColor(ClientConfig.DIM_COLOR.get(), 0xFF7A7D70);
        shop = new ShopPanel(accent, textColor, dim);
        inventory = new InventoryPanel(accent, textColor, dim, shop);
        stats = new StatsPanel(accent, textColor, dim);
        career = new CareerPanel(accent, textColor, dim);
        battlePass = new BattlePassPanel(accent, textColor, dim);
        BattlePassData.begin();
        clans = new ClanPanel(accent, textColor, dim);
        ClanData.sync();
        services = new ServicesPanel(accent, textColor, dim, this);
        StatsPanel.requestStats(); // patente no canto superior usa as estatísticas reais
        darkness = ClientConfig.BACKGROUND_DARKNESS.get().floatValue();
        vignette = ClientConfig.VIGNETTE.get();
        bgTex = lobbyTex("background");
        lobbyBg = bgTex != null;
        if (bgTex == null) {
            bgTex = Scenery.probe(ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "textures/gui/background.png"));
        }
        for (int i = 0; i < cardTex.length; i++) {
            cardTex[i] = lobbyTex(CARD_IMAGES[i]);
        }
        icGear = lobbyTex("i_gear");
        icCalendar = lobbyTex("i_calendar");
        icTarget = lobbyTex("i_target");
        icCart = lobbyTex("i_cart");
        icChevron = lobbyTex("i_chevron");
        icHealth = lobbyTex("i_health");
        icFood = lobbyTex("i_food");
        icWater = lobbyTex("i_water");
        icTemp = lobbyTex("i_temp");
        icInfection = lobbyTex("i_infection");
        icSignal = lobbyTex("i_signal");
        icChat = lobbyTex("i_chat");
        btnTex = lobbyTex("button_play");
        serverTex = Scenery.probe(ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "textures/gui/card_server.png"));
    }

    private static Scenery.Tex lobbyTex(String name) {
        return Scenery.probe(ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "textures/gui/lobby/" + name + ".png"));
    }

    // ------------------------------------------------------------------ texto e ícones

    private static Component head(String text) {
        return Component.literal(text).withStyle(st -> st.withFont(HEAD_FONT));
    }

    private static Component head(Component c) {
        return c.copy().withStyle(st -> st.withFont(HEAD_FONT));
    }

    private static Component body(Component c) {
        return c.copy().withStyle(st -> st.withFont(BODY_FONT));
    }

    /** Altura (em unidades da GUI) das maiúsculas da fonte, medida pela largura de um "H" para não depender do tamanho do arquivo. */
    private static float capPx(Font font, ResourceLocation face, float hAdv, float cap, float fallback) {
        float w = font.width(Component.literal("HHHHHHHHHHHHHHHHHHHH").withStyle(st -> st.withFont(face))) / 20f;
        return w > 0.5f ? w / hAdv * cap : fallback;
    }

    private float textW(Font font, Component c, float capVp, boolean heading) {
        float sc = capVp / (heading ? headCap : bodyCap);
        return font.width(c) * sc * (heading ? HEAD_SQUEEZE : 1f);
    }

    /** Desenha um texto com a linha de base em "baseline" e as maiúsculas com "capVp" de altura. align: 0 esq, 1 dir, 2 centro. */
    private void drawText(GuiGraphics g, Font font, Component c, float x, float baseline, float capVp, boolean heading, int color, int align) {
        float sc = capVp / (heading ? headCap : bodyCap);
        float sx = sc * (heading ? HEAD_SQUEEZE : 1f);
        float w = font.width(c) * sx;
        float px = align == 1 ? x - w : align == 2 ? x - w / 2f : x;
        g.pose().pushPose();
        g.pose().translate(px, baseline - BASELINE * sc, 0f);
        g.pose().scale(sx, sc, 1f);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Parágrafo com quebra de linha automática (fonte de texto). */
    private void drawWrapped(GuiGraphics g, Font font, Component c, float x, float baseline, float capVp, float pitchVp, float wrapVp, int color) {
        float sc = capVp / bodyCap;
        List<FormattedCharSequence> lines = font.split(c, Math.max(10, Math.round(wrapVp / sc)));
        for (int i = 0; i < lines.size(); i++) {
            g.pose().pushPose();
            g.pose().translate(x, baseline + i * pitchVp - BASELINE * sc, 0f);
            g.pose().scale(sc, sc, 1f);
            g.drawString(font, lines.get(i), 0, 0, color, false);
            g.pose().popPose();
        }
    }

    /** Desenha um ícone no tamanho da arte de referência (já multiplicado por s), centrado em (cx, cy). */
    private void drawIcon(GuiGraphics g, Scenery.Tex t, float cx, float cy) {
        if (t == null) return;
        int w = Math.max(1, Math.round(t.w() * s)), h = Math.max(1, Math.round(t.h() * s));
        g.blit(t.loc(), Math.round(cx - w / 2f), Math.round(cy - h / 2f), w, h, 0f, 0f, t.w(), t.h(), t.w(), t.h());
    }

    private float iconW(Scenery.Tex t) {
        return t == null ? 0f : t.w() * s;
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected void init() {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        // quantos pixels reais vale cada unidade do menu (inteiro => linhas de 1 unidade nunca somem)
        double guiScale = mc.getWindow().getGuiScale();
        int realW = mc.getWindow().getWidth(), realH = mc.getWindow().getHeight();
        // inteiro (nítido) sempre que der; só vira fracionário quando o inteiro deixaria o espaço menor que o mínimo
        double fit = Math.min(realW / (double) DESIGN_W, realH / (double) DESIGN_H);
        double kMax = Math.min(realW / (double) MIN_W, realH / (double) MIN_H);
        double k = Math.max(1.0, Math.min(Math.max(1, Math.round(fit)), kMax));
        ui = (float) (k / guiScale);
        vw = Math.max(1, (int) Math.round(realW / k));
        vh = Math.max(1, (int) Math.round(realH / k));

        s = Math.min(vh / REF_H, vw / REF_W);
        topH = Math.round(85f * s);
        barH = Math.round(110f * s);
        headCap = capPx(font, HEAD_FONT, HEAD_H_ADV, HEAD_CAP, 8f * 0.583f);
        bodyCap = capPx(font, BODY_FONT, BODY_H_ADV, BODY_CAP, 8f * 0.583f);

        // abas (a loja fica no cartão do lobby, então não ocupa espaço na barra)
        float gap = 53f * s;
        float x = 42f * s;
        for (int i = 0; i < TAB_KEYS.length; i++) {
            if (i == SHOP_TAB) {
                setRect(tabRect[i], 0, 0, 0, 0);
                continue;
            }
            int w = Math.round(textW(font, tabLabel(TAB_KEYS[i]), 22f * s, true));
            setRect(tabRect[i], Math.round(x), Math.round(28f * s), w, Math.round(44f * s));
            x += w + gap;
        }

        // grade de cartões: mesmas proporções da arte de referência
        setRefRect(cardRect[0], 28, 125, 493, 683);
        setRefRect(cardRect[1], 512, 125, 895, 373);
        setRefRect(cardRect[2], 512, 391, 895, 683);
        setRefRect(cardRect[3], 28, 703, 895, 927);

        int bx1 = vw - Math.round(16f * s);
        int bx0 = bx1 - Math.round(302f * s);
        int by0 = vh - barH + Math.round(3f * s);
        setRect(playRect, bx0, by0, bx1 - bx0, Math.round(90f * s));

        // medidas usadas pelas outras abas (loja, inventário, estatísticas...)
        gw = Math.max(200, Math.min((int) (vw * 0.46f), Math.min(460, (int) (vh * 0.95f))));
        contentTop = Math.max(40, topH + 4);
        contentBottom = vh - barH - 10;

        shop.layout(font, vw, MARGIN, contentTop, contentBottom);
        inventory.layout(font, vw, MARGIN, contentTop, contentBottom);
        stats.layout(font, vw, MARGIN, contentTop, contentBottom);
        career.layout(vw, MARGIN, contentTop, contentBottom);
        battlePass.layout(vw, MARGIN, contentTop, contentBottom);
        clans.layout(vw, MARGIN, contentTop, contentBottom);
        services.layout(vw, MARGIN, contentTop);
        layoutEvents();
    }

    private static void setRect(int[] r, int x, int y, int w, int h) {
        r[0] = x; r[1] = y; r[2] = w; r[3] = h;
    }

    /** Retângulo dado em pixels da arte de referência (x0, y0, x1, y1). */
    private void setRefRect(int[] r, float x0, float y0, float x1, float y1) {
        r[0] = Math.round(x0 * s);
        r[1] = Math.round(y0 * s);
        r[2] = Math.round(x1 * s) - r[0];
        r[3] = Math.round(y1 * s) - r[1];
    }

    private static boolean inside(int[] r, double mx, double my) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    private static Component tabLabel(String key) {
        return head(Component.translatable("survivorauth.menu.tab." + key));
    }

    // ------------------------------------------------------------------ comportamento

    @Override
    public void tick() {
        super.tick();
        BattlePassData.tick();
        clans.tick(tab == CLANS_TAB);
        if (tab == STATS_TAB || tab == CAREER_TAB) {
            stats.tick();
        } else if (++statsTicks >= (tab == BATTLEPASS_TAB ? 100 : 200)) { // mantém a patente do topo atualizada
            statsTicks = 0;
            StatsPanel.requestStats();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        mx /= ui;
        my /= ui;
        if (button == 0) {
            for (int i = 0; i < tabRect.length; i++) {
                int[] r = tabRect[i];
                if (i == SHOP_TAB) continue; // a loja agora é acessada pelo cartão do lobby
                if (mx >= r[0] - 4 && mx < r[0] + r[2] + 4 && my >= r[1] && my < r[1] + r[3]) {
                    tab = i;
                    activePopup = 0;
                    if (i == STATS_TAB || i == CAREER_TAB) stats.onOpen();
                    if (i == CLANS_TAB) clans.onOpen();
                    if (i == BATTLEPASS_TAB) {
                        battlePass.onOpen();
                        StatsPanel.requestStats();
                    }
                    return true;
                }
            }
            if (activePopup == 1) return eventClick(mx, my);
            if (activePopup == 2) return missionClick(mx, my);
            if (tab == SHOP_TAB && shop.mouseClicked(mx, my, button)) return true;
            if (tab == INVENTORY_TAB && inventory.mouseClicked(mx, my, button)) return true;
            if (tab == STATS_TAB && stats.mouseClicked(mx, my, button)) return true;
            if (tab == CAREER_TAB && career.mouseClicked(mx, my, button)) return true;
            if (tab == BATTLEPASS_TAB && battlePass.mouseClicked(mx, my, button)) return true;
            if (tab == CLANS_TAB && clans.mouseClicked(mx, my, button)) return true;
            if (tab == SERVICES_TAB && services.mouseClicked(mx, my, button)) return true;
            if (tab == 0 && inside(cardRect[0], mx, my)) {
                activePopup = 1;
                evSlide = 0f;
                return true;
            }
            if (tab == 0 && inside(cardRect[1], mx, my)) {
                activePopup = 2;
                return true;
            }
            if (tab == 0 && inside(cardRect[2], mx, my)) {
                tab = SHOP_TAB;
                return true;
            }
            if (inside(playRect, mx, my)) {
                if (tab == SHOP_TAB) shop.buyCash();
                else onClose();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        mx /= ui;
        my /= ui;
        if (activePopup == 1 || activePopup == 2) {
            if (scrollY != 0) {
                if (activePopup == 1) goEvent(scrollY > 0 ? -1 : 1);
                else goMission(scrollY > 0 ? -1 : 1);
            }
            return true;
        }
        if (tab == SHOP_TAB && shop.mouseScrolled(mx, my, scrollY)) return true;
        if (tab == INVENTORY_TAB && inventory.mouseScrolled(mx, my, scrollY)) return true;
        if (tab == BATTLEPASS_TAB && battlePass.mouseScrolled(mx, my, scrollY)) return true;
        if (tab == CLANS_TAB && clans.mouseScrolled(mx, scrollY)) return true;
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (tab == CLANS_TAB && clans.charTyped(c)) return true;
        return super.charTyped(c, modifiers);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (tab == CLANS_TAB && clans.keyPressed(key, modifiers)) return true;
        if (key == GLFW.GLFW_KEY_ESCAPE && activePopup != 0) {
            activePopup = 0;
            return true;
        }
        if (activePopup == 1) {
            if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A) { goEvent(-1); return true; }
            if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D) { goEvent(1); return true; }
        }
        if (activePopup == 2) {
            if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A) { goMission(-1); return true; }
            if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D) { goMission(1); return true; }
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    // ------------------------------------------------------------------ desenho

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // o fundo é desenhado em render()
    }

    @Override
    public void render(GuiGraphics g, int rawMouseX, int rawMouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int mouseX = Math.round(rawMouseX / ui), mouseY = Math.round(rawMouseY / ui);

        drawBackground(g); // tela cheia, sem escala
        g.pose().pushPose();
        g.pose().scale(ui, ui, 1f);
        drawTopBar(g, font, mouseX, mouseY);

        if (tab == 0) {
            drawCards(g, font, mouseX, mouseY);
        } else if (tab == SHOP_TAB) {
            shop.render(g, font, mouseX, mouseY);
        } else if (tab == INVENTORY_TAB) {
            inventory.render(g, font, mouseX, mouseY);
        } else if (tab == STATS_TAB) {
            stats.render(g, font, mouseX, mouseY);
        } else if (tab == CAREER_TAB) {
            career.render(g, font, mouseX, mouseY);
        } else if (tab == BATTLEPASS_TAB) {
            battlePass.render(g, font, mouseX, mouseY);
        } else if (tab == CLANS_TAB) {
            clans.render(g, font, mouseX, mouseY);
        } else if (tab == SERVICES_TAB) {
            services.render(g, font, mouseX, mouseY);
        } else {
            drawComingSoon(g, font);
        }

        // a grade de patentes e os serviços ocupam a tela toda; na INÍCIO o boneco pode ser desligado na config
        // com um popup aberto o boneco some: ele é desenhado com profundidade maior e ficaria por cima da janela
        if (activePopup == 0 && tab != CAREER_TAB && tab != SERVICES_TAB && (tab != 0 || ClientConfig.SHOW_PLAYER.get())) {
            drawPlayer(g, mc, mouseX, mouseY);
        }
        if (activePopup == 1) drawEventPopup(g, font, mouseX, mouseY);
        else if (activePopup == 2) drawMissionPopup(g, font, mouseX, mouseY);
        drawBottomBar(g, font, mc, mouseX, mouseY);
        g.pose().popPose();
    }

    private void drawBackground(GuiGraphics g) {
        g.fill(0, 0, width, height, 0xFF080907);
        if (bgTex != null) {
            // a cena fica ancorada à direita (onde está a placa), como na arte de referência
            Scenery.drawCoverAnchored(g, bgTex, 0, 0, width, height, 1f, 0.28f);
            float d = lobbyBg ? darkness * 0.4f : darkness; // a imagem do lobby já vem escurecida
            g.fill(0, 0, width, height, ((int) (Math.min(1f, Math.max(0f, d)) * 255f)) << 24);
        } else {
            Scenery.drawWilderness(g, width, height);
            g.fill(0, 0, width, height, 0x55000000);
        }
        if (ClientConfig.APOCALYPSE.get()) Apocalypse.draw(g, width, height);
        if (vignette) {
            int steps = 24;
            int sx = Math.max(1, width / 90);
            int sy = Math.max(1, height / 60);
            for (int i = 0; i < steps; i++) {
                int a = (int) (110 * Math.pow(1.0 - i / (double) steps, 2));
                int c = a << 24;
                g.fill(i * sx, 0, (i + 1) * sx, height, c);
                g.fill(width - (i + 1) * sx, 0, width - i * sx, height, c);
                g.fill(0, i * sy, width, (i + 1) * sy, c);
                g.fill(0, height - (i + 1) * sy, width, height - i * sy, c);
            }
        }
    }

    private void drawTopBar(GuiGraphics g, Font font, int mx, int my) {
        g.fillGradient(0, 0, vw, topH, 0xF2050504, 0x99090A08);
        g.fill(0, topH - 1, vw, topH, 0x22FFFFFF);

        for (int i = 0; i < TAB_KEYS.length; i++) {
            if (i == SHOP_TAB) continue; // loja fica no cartão do lobby
            int[] r = tabRect[i];
            boolean active = i == tab;
            boolean hover = mx >= r[0] - 4 && mx < r[0] + r[2] + 4 && my >= r[1] && my < r[1] + r[3];
            int color = active ? WHITE : hover ? 0xFFE6E5E3 : GRAY;
            drawText(g, font, tabLabel(TAB_KEYS[i]), r[0], 56f * s, 22f * s, true, color, 0);
        }
        if (tab >= 0 && tab < TAB_KEYS.length && tab != SHOP_TAB) {
            int[] ar = tabRect[tab];
            if (underX < 0f) { underX = ar[0]; underW = ar[2]; }
            underX += (ar[0] - underX) * 0.25f;
            underW += (ar[2] - underW) * 0.25f;
            int uy = Math.round(65f * s), uh = Math.max(1, Math.round(2.5f * s));
            g.fill(Math.round(underX), uy, Math.round(underX + underW), uy + uh, WHITE);
        }

        // conta (direita): barra vertical + "TIME – PATENTE" + nome do jogador + engrenagem
        int right = vw - Math.round(92f * s);
        Team team = ClientTeam.get();
        int tint = team != null ? team.color : GOLD;
        String name = Minecraft.getInstance().getUser().getName();
        String rank = StatsPanel.rankName().getString().toUpperCase(Locale.ROOT);
        String line = team != null
                ? Component.translatable("survivorauth.team." + team.id).getString().toUpperCase(Locale.ROOT) + " \u2013 " + rank
                : rank;
        Component lineC = head(line);
        Component nameC = body(Component.literal(name));
        drawText(g, font, lineC, right, 42f * s, 18f * s, true, tint, 1);
        drawText(g, font, nameC, right, 66f * s, 15f * s, false, 0xFFE1E1E0, 1);
        float widest = Math.max(textW(font, lineC, 18f * s, true), textW(font, nameC, 15f * s, false));
        int barX = Math.round(right - widest - 20f * s);
        g.fill(barX, Math.round(22f * s), barX + Math.max(1, Math.round(3f * s)), Math.round(68f * s), tint);
        drawIcon(g, icGear, vw - 44f * s, 45f * s);
    }

    private void drawCards(GuiGraphics g, Font font, int mx, int my) {
        for (int i = 0; i < hoverAnim.length; i++) {
            float target = inside(cardRect[i], mx, my) && activePopup == 0 ? 1f : 0f;
            hoverAnim[i] += (target - hoverAnim[i]) * 0.22f;
        }
        for (int n = 0; n < 4; n++) drawCard(g, font, n);
    }

    private static int lerpColor(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int gr = Math.round(((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return 0xFF000000 | (r << 16) | (gr << 8) | bl;
    }

    /** Degradê horizontal de preto: alpha aLeft na esquerda, aRight na direita. */
    private static void hGradient(GuiGraphics g, int x, int y, int x2, int y2, int aLeft, int aRight) {
        int w = x2 - x;
        if (w <= 0) return;
        int step = Math.max(1, w / 80);
        for (int i = 0; i < w; i += step) {
            float t = (i + step / 2f) / w;
            int a = Math.round(aLeft + (aRight - aLeft) * t);
            g.fill(x + i, y, Math.min(x2, x + i + step), y2, a << 24);
        }
    }

    /** "VER ALGO >" no canto inferior direito do cartão; a seta desliza um pouco no hover. */
    private void drawCta(GuiGraphics g, Font font, Component label, int[] r, float baselineRef, float chevInsetRef, float hv) {
        float chevX = r[0] + r[2] - chevInsetRef * s + 3f * s * hv;
        float baseline = r[1] + baselineRef * s;
        drawIcon(g, icChevron, chevX, baseline - 7f * s);
        float textRight = r[0] + r[2] - chevInsetRef * s - 16f * s;
        drawText(g, font, label, textRight, baseline, 16f * s, true, 0xFFDCDCDD, 1);
    }

    private void drawCard(GuiGraphics g, Font font, int n) {
        int[] r = cardRect[n];
        int x = r[0], y = r[1], w = r[2], h = r[3];
        float hv = hoverAnim[n];

        // entrada: os cartões deslizam para cima em sequência
        float ap = Math.min(1f, Math.max(0f, ((System.currentTimeMillis() - openMs) / 1000f - n * 0.09f) / 0.45f));
        ap = 1f - (1f - ap) * (1f - ap) * (1f - ap);
        g.pose().pushPose();
        g.pose().translate(0f, (1f - ap) * 14f, 0f);

        // arte (com um leve zoom no hover)
        g.fill(x, y, x + w, y + h, 0xFF0B0B0A);
        Scenery.scissor(g, x, y, x + w, y + h);
        if (cardTex[n] != null) {
            int ex = Math.round(w * 0.035f * hv), ey = Math.round(h * 0.035f * hv);
            Scenery.drawCover(g, cardTex[n], x - ex, y - ey, w + 2 * ex, h + 2 * ey);
        }
        // sombras para o texto ficar legível, como na arte de referência
        switch (n) {
            case 0 -> {
                g.fillGradient(x, y, x + w, y + h * 16 / 100, 0x99000000, 0x00000000);
                g.fillGradient(x, y + h * 38 / 100, x + w, y + h, 0x00000000, 0xD8000000);
            }
            case 1 -> hGradient(g, x, y, x + w * 78 / 100, y + h, 0xD0, 0x00);
            case 2 -> hGradient(g, x, y, x + w * 66 / 100, y + h, 0xC4, 0x00);
            default -> hGradient(g, x, y, x + w * 62 / 100, y + h, 0xDC, 0x00);
        }
        if (hv > 0.01f) g.fill(x, y, x + w, y + h, ((int) (0x14 * hv)) << 24 | 0xFFFFFF);
        g.disableScissor();

        // moldura fina
        int edge = lerpColor(0xFF3A3731, 0xFF7B7568, hv);
        g.fill(x, y, x + w, y + 1, edge);
        g.fill(x, y + h - 1, x + w, y + h, edge);
        g.fill(x, y, x + 1, y + h, edge);
        g.fill(x + w - 1, y, x + w, y + h, edge);

        String p = "survivorauth.menu.card" + (n + 1);
        Component sub = body(Component.translatable(p + ".sub"));
        Component cta = head(Component.translatable(p + ".cta"));
        switch (n) {
            case 0 -> {
                drawIcon(g, icCalendar, x + 32f * s, y + 33f * s);
                drawText(g, font, head(Component.translatable(p + ".header")), x + 64f * s, y + 43f * s, 20f * s, true, WHITE, 0);
                drawText(g, font, head(Component.translatable(p + ".title")), x + 27f * s, y + 432f * s, 30f * s, true, 0xFFF5F6F5, 0);
                drawWrapped(g, font, sub, x + 27f * s, y + 467f * s, 15f * s, 28f * s, 340f * s, DESC);
                drawCta(g, font, cta, r, 538f, 22f, hv);
            }
            case 1 -> {
                drawIcon(g, icTarget, x + 41f * s, y + 49f * s);
                drawText(g, font, head(Component.translatable(p + ".title")), x + 79f * s, y + 63f * s, 26f * s, true, WHITE, 0);
                drawWrapped(g, font, sub, x + 26f * s, y + 102f * s, 15f * s, 28f * s, 340f * s, DESC);
                drawCta(g, font, cta, r, 227f, 34f, hv);
            }
            case 2 -> {
                drawIcon(g, icCart, x + 41f * s, y + 49f * s);
                drawText(g, font, head(Component.translatable(p + ".title")), x + 79f * s, y + 61f * s, 26f * s, true, WHITE, 0);
                drawText(g, font, head(Component.translatable(p + ".title2")), x + 79f * s, y + 97f * s, 26f * s, true, 0xFFEAC370, 0);
                drawWrapped(g, font, sub, x + 26f * s, y + 136f * s, 15f * s, 28f * s, 230f * s, DESC);
                drawCta(g, font, cta, r, 272f, 34f, hv);
            }
            default -> {
                drawText(g, font, head(Component.translatable(p + ".cat")), x + 27f * s, y + 43f * s, 17f * s, true, GOLD_SOFT, 0);
                drawText(g, font, head(Component.translatable(p + ".title")), x + 27f * s, y + 98f * s, 36f * s, true, 0xFFFEFEFD, 0);
                drawWrapped(g, font, sub, x + 27f * s, y + 132f * s, 15f * s, 28f * s, 340f * s, DESC);
                drawCta(g, font, cta, r, 202f, 34f, hv);
            }
        }
        g.pose().popPose();
    }

    // ------------------------------------------------------------------ janela de eventos

    private int ex(float d) {
        return evX + Math.round(d * em);
    }

    private int ey(float d) {
        return evY + Math.round(d * em);
    }

    /** Medida em unidades do quadro da janela, nunca menor que 1 unidade virtual (linhas finas não somem). */
    private int el(float d) {
        return Math.max(1, Math.round(d * em));
    }

    /** Calcula o tamanho da janela de eventos e a posição dos botões (setas, bolinhas, fechar, participar). */
    private void layoutEvents() {
        int margin = Math.max(30, Math.round(vw * 0.045f));
        int top = topH + 8, bottom = vh - barH - 8;
        em = Math.max(0.2f, Math.min((vw - 2 * margin) / EV_W, (bottom - top) / EV_H));
        evW = Math.round(EV_W * em);
        evH = Math.round(EV_H * em);
        evX = (vw - evW) / 2;
        evY = top + (bottom - top - evH) / 2;
        evSlide = 0f;

        int c = Math.max(12, el(42));
        setRect(evClose, ex(1308) - c, ey(24), c, c);

        int aw = Math.max(14, el(46)), ah = aw * 2;
        int ay = evY + evH / 2 - ah / 2;
        int gap = el(3) + 4; // moldura + folga
        setRect(evLeft, Math.max(2, evX - aw - gap), ay, aw, ah);
        setRect(evRight, Math.min(vw - aw - 2, evX + evW + gap), ay, aw, ah);

        int n = evDot.length, step = Math.max(8, el(30)), hh = Math.max(6, el(16));
        int last = ex(1236);
        for (int i = 0; i < n; i++) {
            int cxi = last - (n - 1 - i) * step;
            setRect(evDot[i], cxi - step / 2, ey(45) - hh, step, 2 * hh);
        }

        setRect(evJoin, ex(624), ey(766), ex(1308) - ex(624), ey(835) - ey(766));

        float[] tx = {570f, 700f, 835f, 970f}, tw = {130f, 135f, 135f, 135f};
        for (int i = 0; i < msTabR.length && i < tx.length; i++) {
            setRect(msTabR[i], ex(tx[i]), ey(80), ex(tx[i] + tw[i]) - ex(tx[i]), ey(120) - ey(80));
        }
        setRect(msFeat, ex(48), ey(764), ex(512) - ex(48), ey(819) - ey(764));
        setRect(msClaim, ex(582), ey(757), ex(1308) - ex(582), ey(827) - ey(757));
    }

    private void goEvent(int dir) {
        int n = EventData.ALL.length;
        evPage = Math.floorMod(evPage + dir, n);
        evSlide = dir > 0 ? evW * 0.35f : -evW * 0.35f; // a nova página entra pelo lado e assenta
        evDragging = false;
    }

    private boolean eventClick(double mx, double my) {
        if (inside(evClose, mx, my)) {
            activePopup = 0;
            return true;
        }
        if (inside(evLeft, mx, my)) {
            goEvent(-1);
            return true;
        }
        if (inside(evRight, mx, my)) {
            goEvent(1);
            return true;
        }
        for (int i = 0; i < evDot.length; i++) {
            if (inside(evDot[i], mx, my)) {
                if (i != evPage) {
                    int dir = i > evPage ? 1 : -1;
                    evPage = i;
                    evSlide = dir * evW * 0.35f;
                }
                return true;
            }
        }
        if (inside(evJoin, mx, my)) {
            evJoined[evPage] = !evJoined[evPage];
            return true;
        }
        if (mx >= evX && mx < evX + evW && my >= evY && my < evY + evH) {
            evDragging = true; // começa a arrastar para o lado
            evDragX = mx - evSlide;
            return true;
        }
        activePopup = 0; // clicou fora da janela
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if ((activePopup == 1 || activePopup == 2) && evDragging) {
            double lim = evW * 0.5;
            evSlide = (float) Math.max(-lim, Math.min(lim, mx / ui - evDragX));
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (evDragging) {
            evDragging = false;
            if (Math.abs(evSlide) > Math.max(20f, evW * 0.12f)) {
                if (activePopup == 2) goMission(evSlide < 0 ? 1 : -1);
                else goEvent(evSlide < 0 ? 1 : -1);
            }
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    /** Reduz o tamanho do texto só o necessário para ele caber em maxVp. */
    private float fitCap(Font font, Component c, float capVp, float maxVp, boolean heading) {
        float w = textW(font, c, capVp, heading);
        return w > maxVp && w > 0f ? capVp * maxVp / w : capVp;
    }

    /** Texto posicionado no quadro da janela (medidas em unidades do quadro, encolhe se passar de maxD). */
    private void evText(GuiGraphics g, Font font, Component c, float xd, float baseD, float capD, float maxD,
                        boolean heading, int color, int align) {
        float cap = fitCap(font, c, capD * em, maxD * em, heading);
        drawText(g, font, c, ex(xd), ey(baseD), cap, heading, color, align);
    }

    private void evBox(GuiGraphics g, float x0, float y0, float x1, float y1, int bg) {
        int a = ex(x0), b = ey(y0), c = ex(x1), d = ey(y1);
        g.fill(a, b, c, d, bg);
        g.fill(a, b, c, b + 1, 0xFF2B2D2D);
        g.fill(a, d - 1, c, d, 0xFF2B2D2D);
        g.fill(a, b, a + 1, d, 0xFF2B2D2D);
        g.fill(c - 1, b, c, d, 0xFF2B2D2D);
    }

    private static void boxRect(GuiGraphics g, int[] r, int bg, int edge) {
        g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], bg);
        g.fill(r[0], r[1], r[0] + r[2], r[1] + 1, edge);
        g.fill(r[0], r[1] + r[3] - 1, r[0] + r[2], r[1] + r[3], edge);
        g.fill(r[0], r[1], r[0] + 1, r[1] + r[3], edge);
        g.fill(r[0] + r[2] - 1, r[1], r[0] + r[2], r[1] + r[3], edge);
    }

    private static void drawItem(GuiGraphics g, Item item, float cx, float cy, float k) {
        g.pose().pushPose();
        g.pose().translate(cx - 8f * k, cy - 8f * k, 0f);
        g.pose().scale(k, k, 1f);
        g.renderItem(new ItemStack(item), 0, 0);
        g.pose().popPose();
    }

    private void evInfo(GuiGraphics g, Font font, String label, String value, float x, float yLabel, float yValue, float maxD) {
        evText(g, font, body(Component.literal(label)), x, yLabel, 14, maxD, false, 0xFF9A9C9A, 0);
        evText(g, font, body(Component.literal(value)), x, yValue, 19, maxD, false, 0xFFEDEDEB, 0);
    }

    private void drawEventPopup(GuiGraphics g, Font font, int mx, int my) {
        EventData.Event ev = EventData.ALL[evPage];
        if (!evDragging) {
            evSlide *= 0.80f;
            if (Math.abs(evSlide) < 0.5f) evSlide = 0f;
        }
        g.fill(0, topH, vw, vh - barH, 0xB8000000); // escurece só entre as barras

        int b = el(3);
        g.fill(evX - b, evY - b, evX + evW + b, evY + evH + b, 0xFF5A5A54);
        g.fill(evX, evY, evX + evW, evY + evH, 0xFF0B0C0C);

        Scenery.scissor(g, evX, evY, evX + evW, evY + evH);
        g.pose().pushPose();
        g.pose().translate(evSlide, 0f, 0f);
        drawEventContent(g, font, ev, mx - Math.round(evSlide), my);
        g.pose().popPose();
        g.disableScissor();

        drawCloseButton(g, mx, my);

        // bolinhas: página atual
        int dh = Math.max(3, el(10));
        for (int i = 0; i < evDot.length; i++) {
            int[] r = evDot[i];
            boolean act = i == evPage;
            int hw = act ? Math.max(5, el(18)) : Math.max(2, dh / 2 + 1);
            int cx = r[0] + r[2] / 2, cy = r[1] + r[3] / 2;
            int col = act ? 0xFFEDEDEB : inside(r, mx, my) ? 0xFF9A9C9A : 0xFF4A4C4C;
            g.fill(cx - hw, cy - dh / 2, cx + hw, cy - dh / 2 + dh, col);
        }

        // setas para passar para o lado
        drawArrow(g, evLeft, false, inside(evLeft, mx, my));
        drawArrow(g, evRight, true, inside(evRight, mx, my));
    }

    private static void drawArrow(GuiGraphics g, int[] r, boolean right, boolean hover) {
        boxRect(g, r, hover ? 0xEE1B1D1E : 0xDD101112, hover ? 0xFFEDEDEB : 0xFF5A5A54);
        int c = Math.max(3, r[2] / 4), th = Math.max(1, c / 3);
        int cx = r[0] + r[2] / 2, cy = r[1] + r[3] / 2;
        int col = hover ? 0xFFFFFFFF : 0xFFC9C9C6;
        for (int k = -c; k <= c; k++) {
            int d = c - Math.abs(k);
            int x = right ? cx - c / 2 + d : cx + c / 2 - d - th;
            g.fill(x, cy + k, x + th, cy + k + 1, col);
        }
    }

    private void drawEventContent(GuiGraphics g, Font font, EventData.Event ev, int mx, int my) {
        final int panel = 0xFF101112, tile = 0xFF17191A, red = 0xFFC0392E;
        evBox(g, 20, 100, 610, 843, panel);
        evBox(g, 625, 100, 1308, 510, panel);
        evBox(g, 625, 520, 1308, 752, panel);

        // cabeçalho
        drawIcon(g, icCalendar, ex(55), ey(52));
        evText(g, font, head(ev.title()), 98, 57, 32, 900, true, 0xFFF4F4F2, 0);
        evText(g, font, head(ev.status()), 98, 84, 18, 600, true, ev.statusColor(), 0);

        // imagem + descrição + informações (coluna da esquerda)
        Scenery.Tex img = ev.image() == 4 ? serverTex : cardTex[ev.image()];
        int ix0 = ex(21), iy0 = ey(101), ix1 = ex(609), iy1 = ey(470);
        if (img != null) Scenery.drawCover(g, img, ix0, iy0, ix1 - ix0, iy1 - iy0);
        g.fillGradient(ix0, ey(340), ix1, iy1, 0x00101112, 0xFF101112);
        drawWrapped(g, font, body(Component.literal(ev.desc())), ex(60), ey(498), 16 * em, 25 * em, 515 * em, 0xFFC3C5C3);

        g.fill(ex(60), ey(589), ex(570), ey(589) + 1, 0x44FFFFFF);
        drawIcon(g, icTarget, ex(71), ey(620));
        evText(g, font, head("INFORMAÇÕES"), 93, 628, 20, 400, true, 0xFFEDEDEB, 0);
        evInfo(g, font, "INÍCIO DO EVENTO", ev.start(), 60, 671, 699, 225);
        evInfo(g, font, "TÉRMINO DO EVENTO", ev.end(), 60, 740, 768, 225);
        evInfo(g, font, "TIPO", ev.type(), 347, 671, 699, 235);
        evInfo(g, font, "PARTICIPANTES", ev.participants(), 347, 740, 768, 235);
        g.fill(ex(291), ey(655), ex(291) + 1, ey(775), 0x33FFFFFF);

        // objetivos (coluna da direita) + recompensas laterais
        drawIcon(g, icTarget, ex(662), ey(128));
        evText(g, font, head("OBJETIVOS"), 684, 136, 20, 300, true, 0xFFEDEDEB, 0);
        evText(g, font, head("REINICIA EM: " + ev.reset()), 1288, 136, 17, 380, true, 0xFFD0453A, 1);
        for (int i = 0; i < ev.objectives().length; i++) {
            EventData.Objective ob = ev.objectives()[i];
            float ry = 150f + i * 91.7f;
            evBox(g, 637, ry, 1057, ry + 88, tile);
            evText(g, font, head(ob.title()), 655, ry + 30, 17, 340, true, 0xFFF4F4F2, 0);
            evText(g, font, body(Component.literal(ob.desc())), 655, ry + 54, 14, 340, false, 0xFFC7C9C8, 0);
            int bx0 = ex(655), bx1 = ex(998), by0 = ey(ry + 67), by1 = Math.max(by0 + 1, ey(ry + 73));
            float frac = Math.min(1f, ob.cur() / (float) Math.max(1, ob.max()));
            g.fill(bx0, by0, bx1, by1, 0xFF2B2D2D);
            g.fill(bx0, by0, bx0 + Math.round((bx1 - bx0) * frac), by1, red);
            evText(g, font, body(Component.literal(ob.cur() + "/" + ob.max())), 1041, ry + 77, 14, 60, false, 0xFFC7C9C8, 1);

            EventData.Side sd = ev.side()[i];
            evBox(g, 1065, ry, 1293, ry + 88, tile);
            drawItem(g, sd.icon(), ex(1112), ey(ry + 44), 3f * em);
            if (sd.sub().isEmpty()) {
                evText(g, font, head(sd.title()), 1154, ry + 52, 15, 128, true, 0xFFEDEDEB, 0);
            } else {
                evText(g, font, head(sd.title()), 1154, ry + 42, 14, 128, true, 0xFFEDEDEB, 0);
                evText(g, font, head(sd.sub()), 1154, ry + 63, 13, 128, true, sd.subColor(), 0);
            }
        }

        // recompensas do evento
        drawIcon(g, icCart, ex(661), ey(545));
        evText(g, font, head("RECOMPENSAS DO EVENTO"), 684, 553, 20, 500, true, 0xFFEDEDEB, 0);
        for (int k = 0; k < ev.rewards().length; k++) {
            EventData.Reward rw = ev.rewards()[k];
            float x = 654f + k * 124.7f;
            evBox(g, x, 570, x + 118, 738, tile);
            drawItem(g, rw.icon(), ex(x + 59), ey(627), 4f * em);
            g.fill(ex(x), ey(692), ex(x + 118), ey(692) + 1, 0x22FFFFFF);
            evText(g, font, head(rw.line1()), x + 59, 712, 14, 108, true, 0xFFD6D6D4, 2);
            evText(g, font, head(rw.line2()), x + 59, 731, 14, 108, true, 0xFFD6D6D4, 2);
        }

        // botão participar
        boolean joined = evJoined[evPage];
        boolean hov = inside(evJoin, mx, my);
        int bx0 = evJoin[0], by0 = evJoin[1], bx1 = bx0 + evJoin[2], by1 = by0 + evJoin[3];
        int c0 = joined ? 0xFF3A4430 : hov ? 0xFFC8302F : 0xFFB3262A;
        int c1 = joined ? 0xFF2A3322 : hov ? 0xFF9E2024 : 0xFF8E1B1E;
        g.fillGradient(bx0, by0, bx1, by1, c0, c1);
        int edge = joined ? 0xFF6C7C50 : 0xFFD0453A;
        g.fill(bx0, by0, bx1, by0 + 1, edge);
        g.fill(bx0, by1 - 1, bx1, by1, edge);
        g.fill(bx0, by0, bx0 + 1, by1, edge);
        g.fill(bx1 - 1, by0, bx1, by1, edge);
        evText(g, font, head(joined ? "PARTICIPANDO" : "PARTICIPAR DO EVENTO"), 966, 813, 36, 640, true, 0xFFF2EEEA, 2);
    }

    // ------------------------------------------------------------------ janela de missões

    private void goMission(int dir) {
        int n = MissionData.ALL.length;
        msTab = Math.floorMod(msTab + dir, n);
        evSlide = dir > 0 ? evW * 0.35f : -evW * 0.35f;
        evDragging = false;
    }

    private boolean missionClaimable(MissionData.Page pg) {
        if (msClaimed[msTab]) return false;
        for (MissionData.Mission mi : pg.missions()) {
            if (mi.cur() >= mi.max()) return true;
        }
        return false;
    }

    private boolean missionClick(double mx, double my) {
        if (inside(evClose, mx, my)) {
            activePopup = 0;
            return true;
        }
        for (int i = 0; i < msTabR.length; i++) {
            if (inside(msTabR[i], mx, my)) {
                if (i != msTab) {
                    int dir = i > msTab ? 1 : -1;
                    msTab = i;
                    evSlide = dir * evW * 0.35f;
                }
                return true;
            }
        }
        if (inside(msFeat, mx, my)) {
            msTracked[msTab] = !msTracked[msTab];
            return true;
        }
        if (inside(msClaim, mx, my)) {
            if (missionClaimable(MissionData.ALL[msTab])) msClaimed[msTab] = true;
            return true;
        }
        if (mx >= evX && mx < evX + evW && my >= evY && my < evY + evH) {
            evDragging = true;
            evDragX = mx - evSlide;
            return true;
        }
        activePopup = 0;
        return true;
    }

    /** Botão vermelho da janela (ou verde-oliva quando já ativado / desativado). */
    private void drawWinButton(GuiGraphics g, int[] r, boolean hover, boolean off, int offTop, int offBottom, int offEdge) {
        int x0 = r[0], y0 = r[1], x1 = x0 + r[2], y1 = y0 + r[3];
        int c0 = off ? offTop : hover ? 0xFFC8302F : 0xFFB3262A;
        int c1 = off ? offBottom : hover ? 0xFF9E2024 : 0xFF8E1B1E;
        g.fillGradient(x0, y0, x1, y1, c0, c1);
        int edge = off ? offEdge : 0xFFD0453A;
        g.fill(x0, y0, x1, y0 + 1, edge);
        g.fill(x0, y1 - 1, x1, y1, edge);
        g.fill(x0, y0, x0 + 1, y1, edge);
        g.fill(x1 - 1, y0, x1, y1, edge);
    }

    private void drawCloseButton(GuiGraphics g, int mx, int my) {
        boolean hc = inside(evClose, mx, my);
        boxRect(g, evClose, 0xCC0B0C0C, hc ? 0xFFEDEDEB : 0xFF8A8A84);
        int ccx = evClose[0] + evClose[2] / 2, ccy = evClose[1] + evClose[3] / 2, half = Math.max(2, evClose[2] / 4);
        int th = Math.max(1, evClose[2] / 12);
        for (int i = -half; i <= half; i++) {
            g.fill(ccx + i, ccy + i, ccx + i + th, ccy + i + th, 0xFFEDEDEB);
            g.fill(ccx + i, ccy - i, ccx + i + th, ccy - i + th, 0xFFEDEDEB);
        }
    }

    private void drawMissionPopup(GuiGraphics g, Font font, int mx, int my) {
        MissionData.Page pg = MissionData.ALL[msTab];
        if (!evDragging) {
            evSlide *= 0.80f;
            if (Math.abs(evSlide) < 0.5f) evSlide = 0f;
        }
        g.fill(0, topH, vw, vh - barH, 0xB8000000);

        int b = el(3);
        g.fill(evX - b, evY - b, evX + evW + b, evY + evH + b, 0xFF5A5A54);
        g.fill(evX, evY, evX + evW, evY + evH, 0xFF0B0C0C);

        // cabeçalho (fixo)
        drawIcon(g, icTarget, ex(55), ey(52));
        evText(g, font, head("MISSÕES"), 98, 61, 30, 500, true, 0xFFF4F4F2, 0);
        evText(g, font, body(Component.literal("Complete desafios e sobreviva para desbloquear recompensas.")),
                98, 89, 16, 455, false, 0xFFC9C9C6, 0);

        // abas (fixas)
        for (int i = 0; i < msTabR.length; i++) {
            int[] r = msTabR[i];
            boolean act = i == msTab;
            boolean hov = inside(r, mx, my);
            if (act) {
                g.fillGradient(r[0], r[1], r[0] + r[2], r[1] + r[3], 0xFF6A1E18, 0xFF2A100E);
                g.fill(r[0], r[1] + r[3] - el(3), r[0] + r[2], r[1] + r[3], 0xFFD0453A);
            } else {
                g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], hov ? 0xFF1A1C1C : 0xFF121414);
            }
            Component c = head(MissionData.ALL[i].tab());
            float cap = fitCap(font, c, 17 * em, r[2] - 8f, true);
            drawText(g, font, c, r[0] + r[2] / 2f, r[1] + r[3] / 2f + cap / 2f, cap, true,
                    act ? 0xFFF4F4F2 : hov ? 0xFFE6E5E3 : 0xFFB2B1B1, 2);
        }

        // conteúdo da aba (desliza ao trocar)
        Scenery.scissor(g, evX, ey(118), evX + evW, evY + evH);
        g.pose().pushPose();
        g.pose().translate(evSlide, 0f, 0f);
        drawMissionContent(g, font, pg, mx - Math.round(evSlide), my);
        g.pose().popPose();
        g.disableScissor();

        drawCloseButton(g, mx, my);
    }

    private void drawMissionContent(GuiGraphics g, Font font, MissionData.Page pg, int mx, int my) {
        final int panel = 0xFF101112, tile = 0xFF17191A, red = 0xFFC0392E, green = 0xFF5AA85F, gold = 0xFFE8BA3D;

        // destaque (coluna da esquerda)
        evBox(g, 20, 113, 552, 843, panel);
        Scenery.Tex img = pg.image() == 4 ? serverTex : cardTex[pg.image()];
        int ix0 = ex(21), iy0 = ey(114), ix1 = ex(551), iy1 = ey(420);
        if (img != null) Scenery.drawCover(g, img, ix0, iy0, ix1 - ix0, iy1 - iy0);
        g.fillGradient(ix0, ey(290), ix1, iy1, 0x00101112, 0xFF101112);
        evText(g, font, head("MISSÃO EM DESTAQUE"), 50, 449, 13, 400, true, 0xFFD0453A, 0);
        evText(g, font, head(pg.featTitle()), 50, 488, 28, 480, true, 0xFFF4F4F2, 0);
        drawWrapped(g, font, body(Component.literal(pg.featDesc())), ex(50), ey(524), 15 * em, 24 * em, 440 * em, 0xFFC3C5C3);
        evText(g, font, head("RECOMPENSA PRINCIPAL"), 50, 587, 13, 400, true, 0xFFD0453A, 0);
        for (int k = 0; k < pg.main().length; k++) {
            EventData.Reward rw = pg.main()[k];
            float x = 48f + k * 159f;
            evBox(g, x, 600, x + 143, 745, tile);
            drawItem(g, rw.icon(), ex(x + 71.5f), ey(655), 4f * em);
            if (rw.line2().isEmpty()) {
                evText(g, font, head(rw.line1()), x + 71.5f, 727, 13, 130, true, 0xFFD6D6D4, 2);
            } else {
                evText(g, font, head(rw.line1()), x + 71.5f, 714, 13, 130, true, 0xFFD6D6D4, 2);
                evText(g, font, head(rw.line2()), x + 71.5f, 731, 13, 130, true, 0xFFD6D6D4, 2);
            }
        }
        boolean tracked = msTracked[msTab];
        drawWinButton(g, msFeat, inside(msFeat, mx, my), tracked, 0xFF3A4430, 0xFF2A3322, 0xFF6C7C50);
        evText(g, font, head(tracked ? "ACOMPANHANDO MISSÃO" : "VER DETALHES DA MISSÃO"), 280, 801, 28, 420, true, 0xFFF2EEEA, 2);

        // lista de missões (coluna da direita)
        boolean anyDone = false;
        for (int i = 0; i < pg.missions().length; i++) {
            MissionData.Mission mi = pg.missions()[i];
            float ry = 128f + i * 96.2f;
            boolean done = mi.cur() >= mi.max();
            anyDone |= done;
            evBox(g, 582, ry, 1130, ry + 93, tile);
            drawItem(g, mi.icon(), ex(627), ey(ry + 46), 2.2f * em);
            evText(g, font, head(mi.title()), 674, ry + 32, 17, 340, true, 0xFFF4F4F2, 0);
            evText(g, font, body(Component.literal(mi.desc())), 674, ry + 57, 14, 340, false, 0xFFC7C9C8, 0);
            int bx0 = ex(674), bx1 = ex(1020), by0 = ey(ry + 70), by1 = Math.max(by0 + 1, ey(ry + 76));
            float frac = Math.min(1f, mi.cur() / (float) Math.max(1, mi.max()));
            g.fill(bx0, by0, bx1, by1, 0xFF2B2D2D);
            g.fill(bx0, by0, bx0 + Math.round((bx1 - bx0) * frac), by1, done ? green : red);
            evText(g, font, body(Component.literal(mi.cur() + "/" + mi.max())), 1068, ry + 78, 14, 60, false,
                    done ? green : 0xFFC7C9C8, 1);

            evBox(g, 1136, ry, 1308, ry + 93, tile);
            drawItem(g, mi.rewardIcon(), ex(1136 + 38), ey(ry + 46), 2.4f * em);
            evText(g, font, mi.box() ? head(mi.rewardText()) : body(Component.literal(mi.rewardText())),
                    1136 + 78, ry + 52, 15, 88, mi.box(), mi.box() ? gold : 0xFFEDEDEB, 0);
        }

        // resumo
        evBox(g, 582, 623, 1308, 745, 0xFF141617);
        evText(g, font, head("MISSÕES CONCLUÍDAS"), 598, 657, 14, 150, true, 0xFF9A9C9A, 0);
        evText(g, font, head(pg.done()), 598, 699, 30, 150, true, 0xFFF4F4F2, 0);
        g.fill(ex(758), ey(640), ex(758) + 1, ey(730), 0x33FFFFFF);
        evText(g, font, head("PROGRESSO GERAL"), 782, 657, 14, 180, true, 0xFF9A9C9A, 0);
        evText(g, font, head(pg.percent() + "%"), 782, 699, 34, 180, true, 0xFFD0453A, 0);
        int pb0 = ex(782), pb1 = ex(960), pby0 = ey(716), pby1 = Math.max(pby0 + 1, ey(721));
        g.fill(pb0, pby0, pb1, pby1, 0xFF2B2D2D);
        g.fill(pb0, pby0, pb0 + Math.round((pb1 - pb0) * pg.percent() / 100f), pby1, red);
        g.fill(ex(985), ey(640), ex(985) + 1, ey(730), 0x33FFFFFF);
        evText(g, font, head("PRÓXIMA RECOMPENSA"), 1010, 657, 14, 200, true, 0xFF9A9C9A, 0);
        evText(g, font, head(pg.nextName()), 1010, 699, 24, 190, true, gold, 0);
        int nb0 = ex(1010), nb1 = ex(1062), nby0 = ey(716), nby1 = Math.max(nby0 + 1, ey(721));
        g.fill(nb0, nby0, nb1, nby1, 0xFF2B2D2D);
        g.fill(nb0, nby0, nb0 + Math.round((nb1 - nb0) * Math.min(1f, pg.nextCur() / (float) Math.max(1, pg.nextMax()))), nby1, gold);
        evText(g, font, body(Component.literal(pg.nextCur() + " / " + pg.nextMax() + " XP")), 1072, 724, 13, 130, false, 0xFFC7C9C8, 0);
        drawItem(g, Items.ENDER_CHEST, ex(1262), ey(684), 4.2f * em);

        // resgatar
        boolean can = missionClaimable(pg);
        drawWinButton(g, msClaim, can && inside(msClaim, mx, my), !can, 0xFF2D3320, 0xFF262B1B, 0xFF4B5237);
        evText(g, font, head(msClaimed[msTab] ? "RECOMPENSAS RESGATADAS" : "RESGATAR RECOMPENSAS"), 945, 804, 32, 640, true,
                can ? 0xFFF2EEEA : 0xFF8A8D7C, 2);
    }

    private void drawComingSoon(GuiGraphics g, Font font) {
        int x = MARGIN, y = contentTop, w = gw, h = contentBottom - contentTop;
        g.fill(x, y, x + w, y + h, 0x99000000);
        g.fill(x, y, x + 2, y + h, accent);

        Component name = tabLabel(TAB_KEYS[tab]);
        g.pose().pushPose();
        g.pose().translate((float) (x + 16), (float) (y + 16), 0f);
        g.pose().scale(2f, 2f, 1f);
        g.drawString(font, name, 0, 0, 0xFFF2EEE4, false);
        g.pose().popPose();

        g.drawString(font, Component.translatable("survivorauth.menu.soon"), x + 16, y + 44, accent, false);
        int ly = y + 58;
        for (var l : font.split(Component.translatable("survivorauth.menu.soon.sub"), w - 32)) {
            g.drawString(font, l, x + 16, ly, dim, false);
            ly += 10;
        }
    }

    private void drawPlayer(GuiGraphics g, Minecraft mc, int mx, int my) {
        LocalPlayer player = mc.player;
        if (player == null) return;

        // faixa livre onde o boneco fica (centralizado nela): tudo em unidades virtuais, então acompanha a janela
        int free0, free1, fw;
        if (tab == 0) {
            // na INÍCIO os cartões ocupam a esquerda (até 895 da arte de referência): o boneco fica à direita deles
            free0 = cardRect[1][0] + cardRect[1][2] + Math.round(24f * s);
            free1 = vw - MARGIN;
            fw = Math.max(60, Math.min(free1 - free0, Math.round(650f * s)));
        } else {
            // nas outras abas o painel tem a largura calculada no layout (a "em breve" usa gw)
            int panelW = tab == BATTLEPASS_TAB ? battlePass.width() : tab == CLANS_TAB ? clans.width() : Math.min(420, (int) (vw * 0.50f));
            free0 = MARGIN + panelW + 24;
            free1 = vw - MARGIN;
            fw = Math.max(60, Math.min(free1 - free0, (int) (vw * 0.34f)));
        }
        int cx = (free0 + free1) / 2;
        int ex1 = cx - 4000;
        int ex2 = cx + 4000;

        // o chão fica logo acima da barra de baixo; o boneco mede ~1,8 bloco e é desenhado com os pés em cima dele
        int floorY = contentBottom - 8;
        int headRoom = contentTop + 4;
        int scale = Math.max(20, Math.min((int) ((floorY - headRoom) * 0.88f / 1.8f), (int) (fw / 1.8f)));
        // a caixa de recorte é centrada no modelo: centro = pés - (metade da altura + deslocamento) * escala
        int midY = Math.round(floorY - 0.9625f * scale);
        // o renderEntityInInventory recorta com enableScissor (que ignora a escala do menu); uma caixa enorme e
        // centrada no boneco deixa o recorte sem efeito, mantendo o centro (usado para posição e para olhar o mouse)
        int half = 4000;
        int ey1 = midY - half;
        int ey2 = midY + half;

        // refletor atrás do boneco + base (larguras proporcionais ao tamanho do boneco)
        float u = Math.max(0.5f, Math.min(1.6f, scale / 160f));
        int glow = Math.round(46f * u);
        g.fillGradient(cx - glow, floorY - Math.round(1.9f * scale), cx + glow, floorY, 0x00000000, Scenery.withAlpha(accent, 0x26));
        g.fillGradient(cx - glow / 2, floorY - Math.round(1.9f * scale), cx + glow / 2, floorY, 0x00000000, 0x14FFFFFF);
        g.fill(cx - Math.round(50f * u), floorY, cx + Math.round(50f * u), floorY + 2, 0x66000000);
        // sombra no chão
        g.fill(cx - Math.round(38f * u), floorY + 2, cx + Math.round(38f * u), floorY + 5, 0x55000000);
        g.fill(cx - Math.round(28f * u), floorY + 5, cx + Math.round(28f * u), floorY + 7, 0x33000000);
        Team team = ClientTeam.get();
        if (team != null) { // brilho da cor do time no chão, sob o personagem
            g.fill(cx - Math.round(44f * u), floorY + 6, cx + Math.round(44f * u), floorY + 7, Scenery.withAlpha(team.color, 0xB0));
            g.fill(cx - Math.round(30f * u), floorY + 7, cx + Math.round(30f * u), floorY + 8, Scenery.withAlpha(team.color, 0x50));
        }

        // o modelo é desenhado em z=50 e, ao inclinar (mouse no alto da tela), cabeça e tronco recuam: com o boneco
        // grande eles passavam para trás do fundo já desenhado e o teste de profundidade os apagava. Empurrar o boneco
        // para a frente (proporcional ao tamanho) mantém tudo visível.
        g.pose().pushPose();
        g.pose().translate(0f, 0f, scale * 3f);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, ex1, ey1, ex2, ey2, scale, 0.0625F, mx, my, player);
        g.pose().popPose();
    }

    private static int levelColor(int pct) {
        return pct >= 95 ? OK_GREEN : pct >= 80 ? WARN_BROWN : pct >= 40 ? WARN_YELLOW : BAD_RED;
    }

    private static int infectionColor(int pct) {
        return pct <= 0 ? OK_GREEN : pct < 25 ? WARN_YELLOW : BAD_RED;
    }

    private static int temperatureColor(float c) {
        float d = Math.abs(c - 36.6f);
        return d <= 0.8f ? OK_GREEN : d <= 1.8f ? WARN_YELLOW : BAD_RED;
    }

    /** Ícone + rótulo + valor colorido. Devolve o x onde o próximo bloco começa. */
    private float vital(GuiGraphics g, Font font, Scenery.Tex icon, String labelKey, String value, int color, float x, float barTop) {
        drawIcon(g, icon, x + iconW(icon) / 2f, barTop + 50f * s);
        float tx = x + iconW(icon) + 13f * s;
        Component label = head(Component.translatable(labelKey));
        Component val = head(value);
        drawText(g, font, label, tx, barTop + 47f * s, 15f * s, true, 0xFFB8B8B9, 0);
        drawText(g, font, val, tx, barTop + 74f * s, 17f * s, true, color, 0);
        float end = tx + Math.max(textW(font, label, 15f * s, true), textW(font, val, 17f * s, true));
        return end + 38f * s;
    }

    private void drawBottomBar(GuiGraphics g, Font font, Minecraft mc, int mx, int my) {
        int y = vh - barH;
        g.fill(0, y, vw, vh, 0xF5020302);
        g.fill(0, y, vw, y + 1, 0x33FFFFFF);

        LocalPlayer p = mc.player;
        int hp = p == null ? 100 : Math.round(p.getHealth() / Math.max(1f, p.getMaxHealth()) * 100f);
        int food = p == null ? 100 : p.getFoodData().getFoodLevel() * 5;

        boolean shopTab = tab == SHOP_TAB;
        float tx = 40f * s;
        if (shopTab) {
            int sy = y + (barH - 28) / 2; // a barra da loja foi feita para 28 de altura
            tx = shop.drawBoosts(g, font, Math.round(tx), sy);
            shop.drawWallet(g, font, playRect[0] - 12, sy);
        } else {
            tx = vital(g, font, icHealth, "survivorauth.menu.vital.health", hp + "%", levelColor(hp), tx, y);
            tx = vital(g, font, icFood, "survivorauth.menu.vital.food", food + "%", levelColor(food), tx, y);
            tx = vital(g, font, icWater, "survivorauth.menu.vital.water", SurvivalVitals.water() + "%", levelColor(SurvivalVitals.water()), tx, y);
            tx = vital(g, font, icTemp, "survivorauth.menu.vital.temp",
                    String.format(Locale.ROOT, "%.1f\u00B0C", SurvivalVitals.temperature()), temperatureColor(SurvivalVitals.temperature()), tx, y);
            tx = vital(g, font, icInfection, "survivorauth.menu.vital.infection", SurvivalVitals.infection() + "%", infectionColor(SurvivalVitals.infection()), tx, y);

            // divisória + jogadores online + dica do chat
            float dx = tx - 38f * s + 59f * s;
            g.fill(Math.round(dx), Math.round(y + 25f * s), Math.round(dx) + 1, Math.round(y + 80f * s), 0x33FFFFFF);
            int online = mc.getConnection() != null ? mc.getConnection().getOnlinePlayers().size() : 1;
            Component onC = head(Component.translatable("survivorauth.menu.online", online));
            float baseline = y + 58f * s;
            drawIcon(g, icSignal, dx + 36f * s, y + 50f * s);
            float onX = dx + 57f * s;
            drawText(g, font, onC, onX, baseline, 16f * s, true, 0xFFAEAEAE, 0);
            Component chatC = head(Component.translatable("survivorauth.menu.chat.hint"));
            float chatIcon = onX + textW(font, onC, 16f * s, true) + 53f * s;
            float chatX = chatIcon + 24f * s;
            if (chatX + textW(font, chatC, 16f * s, true) < playRect[0] - 10f * s) {
                drawIcon(g, icChat, chatIcon, y + 50f * s);
                drawText(g, font, chatC, chatX, baseline, 16f * s, true, 0xFFB2B2B3, 0);
            }
        }

        // botão principal
        int bx = playRect[0], by = playRect[1], bw = playRect[2], bh = playRect[3];
        boolean hover = inside(playRect, mx, my);
        if (btnTex != null) {
            Scenery.drawCover(g, btnTex, bx, by, bw, bh);
        } else {
            g.fill(bx, by, bx + bw, by + bh, 0xFF2D3320);
        }
        if (hover) g.fill(bx, by, bx + bw, by + bh, 0x1CFFFFFF);
        if (shopTab) {
            drawText(g, font, head(Component.translatable("survivorauth.shop.buycash")), bx + bw / 2f, by + 52f * s, 24f * s, true, 0xFFDEDFD8, 2);
        } else {
            drawText(g, font, head(Component.translatable("survivorauth.menu.play")), bx + 145f * s, by + 67f * s, 42f * s, true, 0xFFDEDFD8, 2);
            drawIcon(g, icChevron, bx + (hover ? 264f : 261f) * s, by + 46f * s);
        }
    }
}
