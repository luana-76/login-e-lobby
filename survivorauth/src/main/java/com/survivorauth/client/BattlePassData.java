package com.survivorauth.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.survivorauth.net.Rank;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Dados e regras do PASSE DE SOBREVIVÊNCIA (só cliente, como a loja).
 *
 * Como o XP é ganho (tudo medido nas estatísticas reais do Minecraft, nada é inventado):
 *  - 3 desafios DIÁRIOS (fácil 100 / médio 150 / difícil 250 XP) que trocam à meia-noite;
 *  - 3 desafios SEMANAIS (400 / 600 / 1000 XP) que trocam na segunda-feira.
 * O progresso de um desafio = estatística de agora - estatística do começo do dia (ou da semana).
 * Um jogador que completa TUDO todo dia faz ~70 mil XP em 90 dias, o suficiente para chegar perto do nível 50
 * só no fim da temporada; quem joga alguns dias por semana termina no meio da trilha.
 *
 * Observações:
 *  - O "começo do dia" é registrado na primeira vez que o menu abre no dia (logo após o login).
 *  - O progresso fica salvo em config/survivorauth_battlepass.json (por jogador).
 *  - O saldo da loja (ShopData) ainda é local, então as recompensas em dinheiro/cash valem só até fechar o jogo.
 */
final class BattlePassData {
    // ------------------------------------------------------------------ temporada

    static final String SEASON_NAME = "TEMPORADA 01";
    static final LocalDate SEASON_START = LocalDate.of(2026, 12, 1);
    static final int SEASON_DAYS = 90;
    static final int MAX_LEVEL = 50;

    /** XP para sair do nível n e ir para n+1 (cresce 20 por nível). */
    static int cost(int level) {
        return 1000 + 20 * (level - 1);
    }

    static LocalDateTime seasonEnd() {
        return SEASON_START.plusDays(SEASON_DAYS).atStartOfDay();
    }

    static boolean seasonActive() {
        LocalDateTime now = LocalDateTime.now();
        return !now.toLocalDate().isBefore(SEASON_START) && now.isBefore(seasonEnd());
    }

    static Duration untilSeasonEnd() {
        return Duration.between(LocalDateTime.now(), seasonEnd());
    }

    static Duration untilTomorrow() {
        return Duration.between(LocalDateTime.now(), LocalDate.now().plusDays(1).atStartOfDay());
    }

    static Duration untilNextWeek() {
        LocalDate next = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        return Duration.between(LocalDateTime.now(), next.atStartOfDay());
    }

    // ------------------------------------------------------------------ estatísticas medidas

    enum Stat { ZOMBIES, MOBS, PLAYERS, LOOT, WALK_M, PLAY_MIN, DAMAGE }

    record Spec(Stat stat, int target, String text) {}

    record Challenge(Spec spec, int xp, long progress) {
        boolean done() {
            return progress >= spec.target();
        }
    }

    private static Spec sp(Stat s, int target, String text) {
        return new Spec(s, target, text);
    }

    private static final Spec[][] DAILY_POOL = {
            {sp(Stat.ZOMBIES, 10, "Elimine 10 infectados"), sp(Stat.LOOT, 5, "Saqueie 5 baús"),
                    sp(Stat.WALK_M, 2000, "Percorra 2 km a pé"), sp(Stat.PLAY_MIN, 20, "Jogue 20 minutos"),
                    sp(Stat.MOBS, 15, "Elimine 15 criaturas")},
            {sp(Stat.ZOMBIES, 25, "Elimine 25 infectados"), sp(Stat.PLAY_MIN, 45, "Jogue 45 minutos"),
                    sp(Stat.WALK_M, 4000, "Percorra 4 km a pé"), sp(Stat.LOOT, 10, "Saqueie 10 baús"),
                    sp(Stat.DAMAGE, 300, "Cause 300 de dano")},
            {sp(Stat.ZOMBIES, 50, "Elimine 50 infectados"), sp(Stat.PLAY_MIN, 90, "Jogue 90 minutos"),
                    sp(Stat.WALK_M, 8000, "Percorra 8 km a pé"), sp(Stat.MOBS, 60, "Elimine 60 criaturas"),
                    sp(Stat.PLAYERS, 2, "Elimine 2 jogadores")}
    };
    private static final int[] DAILY_XP = {100, 150, 250};

    private static final Spec[][] WEEKLY_POOL = {
            {sp(Stat.ZOMBIES, 150, "Elimine 150 infectados"), sp(Stat.PLAY_MIN, 180, "Jogue 3 horas"),
                    sp(Stat.WALK_M, 15000, "Percorra 15 km a pé")},
            {sp(Stat.ZOMBIES, 300, "Elimine 300 infectados"), sp(Stat.LOOT, 40, "Saqueie 40 baús"),
                    sp(Stat.PLAY_MIN, 360, "Jogue 6 horas")},
            {sp(Stat.PLAYERS, 10, "Elimine 10 jogadores"), sp(Stat.ZOMBIES, 500, "Elimine 500 infectados"),
                    sp(Stat.WALK_M, 40000, "Percorra 40 km a pé"), sp(Stat.MOBS, 400, "Elimine 400 criaturas")}
    };
    private static final int[] WEEKLY_XP = {400, 600, 1000};

    /** Escolhe um desafio por faixa; mesma data = mesmos desafios para todo mundo; sem repetir a estatística. */
    private static Spec[] pick(Spec[][] pool, long seed) {
        Spec[] out = new Spec[3];
        Set<Stat> used = new HashSet<>();
        for (int t = 0; t < 3; t++) {
            Random r = new Random(seed * 7919L + t * 104729L);
            Spec s = pool[t][r.nextInt(pool[t].length)];
            for (int tries = 0; tries < 12 && used.contains(s.stat()); tries++) s = pool[t][r.nextInt(pool[t].length)];
            used.add(s.stat());
            out[t] = s;
        }
        return out;
    }

    static Spec[] dailySpecs() {
        return pick(DAILY_POOL, LocalDate.now().toEpochDay());
    }

    static Spec[] weeklySpecs() {
        return pick(WEEKLY_POOL, LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay() + 99_999L);
    }

    private static long[] snapshot(LocalPlayer p) {
        StatsCounter st = p.getStats();
        long[] s = new long[Stat.values().length];
        s[Stat.ZOMBIES.ordinal()] = Rank.zombies(st);
        s[Stat.MOBS.ordinal()] = Rank.custom(st, "mob_kills");
        s[Stat.PLAYERS.ordinal()] = Rank.custom(st, "player_kills");
        s[Stat.LOOT.ordinal()] = (long) Rank.custom(st, "open_chest") + Rank.custom(st, "open_barrel");
        s[Stat.WALK_M.ordinal()] = ((long) Rank.custom(st, "walk_one_cm") + Rank.custom(st, "sprint_one_cm")) / 100L;
        s[Stat.PLAY_MIN.ordinal()] = Rank.custom(st, "play_time") / 1200L;
        s[Stat.DAMAGE.ordinal()] = Rank.custom(st, "damage_dealt") / 10L;
        return s;
    }

    // ------------------------------------------------------------------ estado salvo

    private static final class State {
        long xp;
        Set<String> claimed = new HashSet<>();
        String dayKey = "", weekKey = "";
        long[] dayBase, weekBase;
        boolean[] dayDone = new boolean[3], weekDone = new boolean[3];
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, State> all = null;
    private static State state;
    private static String uuid = "";
    private static long readyAt = 0L;
    private static boolean dirty = false;

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("survivorauth_battlepass.json");
    }

    private static void load() {
        all = new HashMap<>();
        try (Reader r = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
            Map<String, State> m = GSON.fromJson(r, new TypeToken<Map<String, State>>() {}.getType());
            if (m != null) all = m;
        } catch (IOException | RuntimeException ignored) {
            // primeira vez ou arquivo ilegível: começa do zero
        }
    }

    private static void save() {
        try {
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
                GSON.toJson(all, w);
            }
        } catch (IOException ignored) {
            // sem permissão de escrita: o progresso vale só nesta sessão
        }
    }

    /** Chame ao abrir o menu: dá tempo das estatísticas chegarem do servidor antes de medir o começo do dia. */
    static void begin() {
        readyAt = System.currentTimeMillis() + 3000L;
        StatsPanel.requestStats();
    }

    private static boolean bind() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return false;
        String id = p.getUUID().toString();
        if (all == null) load();
        if (state == null || !id.equals(uuid)) {
            uuid = id;
            state = all.computeIfAbsent(id, k -> new State());
            if (state.claimed == null) state.claimed = new HashSet<>();
            if (state.dayDone == null || state.dayDone.length != 3) state.dayDone = new boolean[3];
            if (state.weekDone == null || state.weekDone.length != 3) state.weekDone = new boolean[3];
        }
        return true;
    }

    private static boolean regressed(long[] now, long[] base) {
        if (base == null || base.length != now.length) return true;
        for (int i = 0; i < now.length; i++) if (now[i] < base[i]) return true; // outro mundo / estatísticas zeradas
        return false;
    }

    /** A cada tick do menu: vira o dia/semana, mede o progresso e credita o XP dos desafios concluídos. */
    static void tick() {
        if (!bind() || System.currentTimeMillis() < readyAt) return;
        LocalPlayer p = Minecraft.getInstance().player;
        long[] now = snapshot(p);
        LocalDate today = LocalDate.now();
        String dk = today.toString();
        String wk = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString();

        if (!dk.equals(state.dayKey) || regressed(now, state.dayBase)) {
            if (!dk.equals(state.dayKey)) state.dayDone = new boolean[3];
            state.dayKey = dk;
            state.dayBase = now;
            dirty = true;
        }
        if (!wk.equals(state.weekKey) || regressed(now, state.weekBase)) {
            if (!wk.equals(state.weekKey)) state.weekDone = new boolean[3];
            state.weekKey = wk;
            state.weekBase = now;
            dirty = true;
        }

        if (seasonActive()) {
            Spec[] d = dailySpecs(), w = weeklySpecs();
            for (int i = 0; i < 3; i++) {
                if (!state.dayDone[i] && now[d[i].stat().ordinal()] - state.dayBase[d[i].stat().ordinal()] >= d[i].target()) {
                    state.dayDone[i] = true;
                    state.xp += DAILY_XP[i];
                    dirty = true;
                }
                if (!state.weekDone[i] && now[w[i].stat().ordinal()] - state.weekBase[w[i].stat().ordinal()] >= w[i].target()) {
                    state.weekDone[i] = true;
                    state.xp += WEEKLY_XP[i];
                    dirty = true;
                }
            }
        }
        if (dirty) {
            dirty = false;
            save();
        }
    }

    static List<Challenge> challenges(boolean weekly) {
        List<Challenge> out = new ArrayList<>();
        LocalPlayer p = Minecraft.getInstance().player;
        Spec[] specs = weekly ? weeklySpecs() : dailySpecs();
        boolean ready = p != null && bind() && (weekly ? state.weekBase : state.dayBase) != null;
        long[] now = ready ? snapshot(p) : null;
        for (int i = 0; i < 3; i++) {
            long prog = 0;
            boolean done = ready && (weekly ? state.weekDone[i] : state.dayDone[i]);
            if (ready) {
                int k = specs[i].stat().ordinal();
                prog = Math.max(0, now[k] - (weekly ? state.weekBase[k] : state.dayBase[k]));
            }
            if (done) prog = Math.max(prog, specs[i].target());
            out.add(new Challenge(specs[i], weekly ? WEEKLY_XP[i] : DAILY_XP[i], Math.min(prog, specs[i].target())));
        }
        return out;
    }

    // ------------------------------------------------------------------ nível

    static long xp() {
        return bind() ? state.xp : 0;
    }

    static int level() {
        long rem = xp();
        int lvl = 1;
        while (lvl < MAX_LEVEL && rem >= cost(lvl)) {
            rem -= cost(lvl);
            lvl++;
        }
        return lvl;
    }

    /** XP dentro do nível atual. */
    static long xpInLevel() {
        long rem = xp();
        for (int l = 1; l < MAX_LEVEL; l++) {
            if (rem < cost(l)) return rem;
            rem -= cost(l);
        }
        return 0;
    }

    // ------------------------------------------------------------------ recompensas

    enum Type { MONEY, CASH, ITEM }

    record Reward(Type type, long amount, String itemId, String name, int color, Item icon) {}

    // Itens da loja que o passe dá, por nível. Dá para montar conjuntos completos subindo de nível:
    // GRÁTIS: Caçador, Mineiro, Bombeiro, Mecânico + armas e colete. PREMIUM: Ninja, Doutor da Peste,
    // Astronauta, Pirata e Ronin + skin lendária e peças VIP. Nos demais níveis: dinheiro (grátis) ou cash (premium).
    private static final Map<Integer, String> FREE_ITEMS = new HashMap<>();
    private static final Map<Integer, String> PREMIUM_ITEMS = new HashMap<>();

    private static void fill(Map<Integer, String> m, Object... pairs) {
        for (int i = 0; i + 1 < pairs.length; i += 2) m.put((Integer) pairs[i], (String) pairs[i + 1]);
    }

    static {
        fill(FREE_ITEMS,
                3, "acc_bandana", 5, "acc_bone_tatico", 8, "acc_galochas", 10, "capuz_cacador",
                12, "jaqueta_cacador", 14, "acc_capa_chuva", 15, "colete3", 16, "calca_cacador",
                18, "botas_cacador", 20, "capacete_mineiro", 22, "acc_cachecol", 24, "camisa_mineiro",
                25, "ak47", 26, "calca_mineiro", 28, "botas_mineiro", 30, "acc_oculos_noturno",
                32, "capacete_bombeiro", 34, "casaco_bombeiro", 35, "m4a1", 36, "calca_bombeiro",
                38, "botas_bombeiro", 40, "acc_katana_costas", 42, "capacete_mecanico", 44, "macacao_mecanico",
                45, "awp", 46, "calca_mecanico", 48, "botas_mecanico", 50, "acc_mochila");
        fill(PREMIUM_ITEMS,
                2, "capuz_ninja", 4, "mascara_peste", 5, "awp_glacial", 7, "traje_ninja", 9, "casaco_peste",
                11, "capacete_astronauta", 13, "calca_ninja", 15, "vip_balaclava", 17, "calca_peste",
                19, "botas_ninja", 21, "traje_astronauta", 23, "botas_peste", 25, "vip_manto_sombrio",
                27, "calca_astronauta", 29, "vip_tricornio_pirata", 31, "botas_astronauta", 33, "vip_casaco_pirata",
                35, "vip_coroa_dourada", 37, "vip_calca_pirata", 39, "vip_kabuto_ronin", 41, "vip_botas_pirata",
                43, "vip_peitoral_ronin", 45, "vip_mascara_caveira", 47, "vip_calca_ronin", 49, "vip_botas_ronin",
                50, "vip_elmo_real");
    }

    /** Recompensa do nível (1..MAX_LEVEL): item da loja quando o nível está nas tabelas acima, senão dinheiro (grátis) ou cash (premium). */
    static Reward reward(int level, boolean premium) {
        String id = (premium ? PREMIUM_ITEMS : FREE_ITEMS).get(level);
        if (id != null) {
            ShopData.Item it = ShopData.byId(id);
            if (it != null) return new Reward(Type.ITEM, 1, id, it.name(), it.rarity().color, iconFor(it));
        }
        if (premium) {
            long cash = 10 + (level / 5) * 5L;
            if (level % 10 == 0) cash *= 2;
            return new Reward(Type.CASH, cash, null, cash + " CASH", 0xFF63D17A, Items.EMERALD);
        }
        long money = 10_000L + level * 1_000L;
        if (level % 10 == 0) money *= 2;
        return new Reward(Type.MONEY, money, null, String.format("$ %,d", money).replace(',', '.'), 0xFFFFC34D, Items.GOLD_NUGGET);
    }

    private static Item iconFor(ShopData.Item it) {
        switch (it.kind()) {
            case WEAPON, SKIN -> { return Items.CROSSBOW; }
            case ARMOR -> { return Items.IRON_CHESTPLATE; }
            case MISC -> { return Items.GOLDEN_APPLE; }
            default -> { }
        }
        String b = it.base().toLowerCase();
        if (containsAny(b, "katana")) return Items.IRON_SWORD;
        if (containsAny(b, "bota", "tênis", "caneleira", "joelheira", "calça", "galocha")) return Items.LEATHER_BOOTS;
        if (containsAny(b, "jaqueta", "casaco", "manto", "colete", "traje", "bandoleira", "cinto", "mochila", "macacão", "camisa", "capa", "armadura")) return Items.LEATHER_CHESTPLATE;
        if (containsAny(b, "máscara", "capuz", "capacete", "elmo", "boné", "chapéu", "coroa", "balaclava", "óculos", "kabuto", "tricórnio")) return Items.LEATHER_HELMET;
        return Items.NAME_TAG;
    }

    private static boolean containsAny(String s, String... parts) {
        for (String p : parts) if (s.contains(p)) return true;
        return false;
    }

    static boolean premiumActive() {
        return ShopData.vip != null && !ShopData.vip.isEmpty();
    }

    private static String key(int level, boolean premium) {
        return (premium ? "p" : "f") + level;
    }

    static boolean claimed(int level, boolean premium) {
        return bind() && state.claimed.contains(key(level, premium));
    }

    static boolean claimable(int level, boolean premium) {
        return level <= level() && !claimed(level, premium) && (!premium || premiumActive());
    }

    static boolean claim(int level, boolean premium) {
        if (!claimable(level, premium)) return false;
        Reward r = reward(level, premium);
        switch (r.type()) {
            case MONEY -> ShopData.money += r.amount();
            case CASH -> ShopData.cash += r.amount();
            case ITEM -> {
                ShopData.Item it = ShopData.byId(r.itemId());
                if (it != null) {
                    ShopData.OWNED.add(it.id());
                    ShopData.claim(it);
                }
            }
        }
        state.claimed.add(key(level, premium));
        save();
        return true;
    }

    /** Primeiro nível (a partir do 1) com recompensa que o jogador já pode resgatar; 0 se não houver. */
    static int firstClaimable() {
        int lvl = level();
        for (int l = 1; l <= lvl; l++) {
            if (claimable(l, false) || claimable(l, true)) return l;
        }
        return 0;
    }

    /** Dias de temporada já passados (para o aviso de ritmo). */
    static long daysElapsed() {
        return Math.max(0, ChronoUnit.DAYS.between(SEASON_START, LocalDate.now()));
    }

    private BattlePassData() {}
}
