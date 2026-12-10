package com.survivorauth.server;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.survivorauth.net.Rank;
import com.survivorauth.net.RankingPayload;
import com.survivorauth.net.RankingPayload.Entry;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Monta o ranking com as estatísticas reais do Minecraft: lê world/stats/*.json (jogadores offline) e usa
 * as estatísticas ao vivo de quem está online. O resultado fica em cache por 30 s para não reler os arquivos
 * a cada pedido.
 */
public final class RankingService {
    private static final long TTL_MS = 30_000L;
    private static final String[] ZOMBIES = {"minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager"};

    private static long builtAt = 0L;
    private static List<Entry> cache = List.of();

    public static synchronized List<Entry> top(MinecraftServer server) {
        long now = System.currentTimeMillis();
        if (now - builtAt < TTL_MS) return cache;

        Map<UUID, Entry> byPlayer = new HashMap<>();
        Path dir = server.getWorldPath(LevelResource.PLAYER_STATS_DIR);
        if (Files.isDirectory(dir)) {
            try (Stream<Path> files = Files.list(dir)) {
                files.filter(p -> p.getFileName().toString().endsWith(".json")).forEach(p -> readFile(server, p, byPlayer));
            } catch (IOException ignored) {
                // sem pasta de stats ainda: só os jogadores online entram
            }
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) { // online: números ao vivo
            var st = p.getStats();
            byPlayer.put(p.getUUID(), new Entry(p.getGameProfile().getName(),
                    Rank.custom(st, "player_kills"), Rank.custom(st, "deaths"), Rank.zombies(st), Rank.custom(st, "mob_kills")));
        }

        List<Entry> list = new ArrayList<>();
        for (Entry e : byPlayer.values()) {
            if (e.score() > 0 || e.kills() > 0 || e.deaths() > 0) list.add(e);
        }
        list.sort(Comparator.comparingInt(Entry::score).reversed().thenComparing(Entry::name));
        cache = List.copyOf(list.subList(0, Math.min(RankingPayload.MAX, list.size())));
        builtAt = now;
        return cache;
    }

    private static void readFile(MinecraftServer server, Path file, Map<UUID, Entry> out) {
        String fn = file.getFileName().toString();
        try {
            UUID id = UUID.fromString(fn.substring(0, fn.length() - 5));
            var profiles = server.getProfileCache();
            if (profiles == null) return;
            String name = profiles.get(id).map(GameProfile::getName).orElse(null);
            if (name == null) return;
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonObject stats = JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("stats");
                if (stats == null) return;
                int zombies = 0;
                for (String z : ZOMBIES) zombies += num(stats, "minecraft:killed", z);
                out.put(id, new Entry(name, num(stats, "minecraft:custom", "minecraft:player_kills"),
                        num(stats, "minecraft:custom", "minecraft:deaths"), zombies,
                        num(stats, "minecraft:custom", "minecraft:mob_kills")));
            }
        } catch (Exception ignored) {
            // arquivo estranho ou nome de arquivo que não é UUID: ignora
        }
    }

    private static int num(JsonObject stats, String category, String key) {
        JsonObject cat = stats.has(category) && stats.get(category).isJsonObject() ? stats.getAsJsonObject(category) : null;
        if (cat == null) return 0;
        JsonElement e = cat.get(key);
        return e == null || !e.isJsonPrimitive() ? 0 : e.getAsInt();
    }

    private RankingService() {}
}
