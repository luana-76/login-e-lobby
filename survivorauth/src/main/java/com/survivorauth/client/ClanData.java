package com.survivorauth.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.survivorauth.net.ClanActionPayload;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Estado dos clãs no cliente: é só um espelho do que o servidor manda (ClanService). Nada aqui decide regra:
 * os botões mandam pedidos e o servidor responde com o estado novo + uma mensagem de sucesso/erro.
 * Favoritos (estrela) são locais: config/survivorauth_clan_favs.json.
 */
final class ClanData {
    record Clan(String id, String tag, String name, String leader, String motto, String type, String lang, String region,
                int minLevel, int focus, int emblem, int members, int online, int xp, int level, int rank, long created) {
        boolean open() {
            return "open".equals(type);
        }
    }

    record Member(String uuid, String name, String role, boolean online, int score, long lastSeen) {}

    record Pending(String name, String by, long time) {}

    record Invite(String clan, String tag, String name, int emblem, String by, long time) {}

    static final String[] LANGS = {"Português", "English", "Español"};
    static final String[] REGIONS = {"América do Sul", "América do Norte", "Europa", "Ásia", "África", "Oceania"};
    static final String[] FOCUS = {"PVP", "TERRITÓRIO", "MISSÕES"};

    static List<Clan> clans = List.of();
    static List<Member> members = List.of();
    static List<Pending> pending = List.of();
    static List<Invite> invites = List.of();
    static String myUuid = "", myClan = "", myRole = "";
    static int myLevel = 1, maxMembers = 25;
    static boolean loaded = false;
    static String msg = "";
    static boolean msgOk = true;
    static long msgAt = 0L;
    static long serverNow = 0L;

    private static final Set<String> FAVS = new HashSet<>();
    private static boolean favsLoaded = false;

    static boolean inClan() {
        return !myClan.isEmpty();
    }

    static boolean canManage() {
        return "leader".equals(myRole) || "officer".equals(myRole);
    }

    static boolean isLeader() {
        return "leader".equals(myRole);
    }

    static Clan byId(String id) {
        for (Clan c : clans) if (c.id().equals(id)) return c;
        return null;
    }

    static Clan mine() {
        return inClan() ? byId(myClan) : null;
    }

    static Invite inviteFrom(String clanId) {
        for (Invite i : invites) if (i.clan().equals(clanId)) return i;
        return null;
    }

    // ------------------------------------------------------------------ rede

    static void apply(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            String m = str(o, "msg");
            if (!m.isEmpty()) {
                msg = m;
                msgOk = o.has("ok") && o.get("ok").getAsBoolean();
                msgAt = System.currentTimeMillis();
            }
            serverNow = lng(o, "now");
            maxMembers = Math.max(1, num(o, "maxMembers"));
            JsonObject me = o.getAsJsonObject("me");
            myUuid = str(me, "uuid");
            myLevel = Math.max(1, num(me, "level"));
            myClan = str(me, "clan");
            myRole = str(me, "role");

            List<Clan> cl = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("clans")) {
                JsonObject j = e.getAsJsonObject();
                cl.add(new Clan(str(j, "id"), str(j, "tag"), str(j, "name"), str(j, "leader"), str(j, "motto"), str(j, "type"),
                        str(j, "lang"), str(j, "region"), num(j, "minLevel"), num(j, "focus"), num(j, "emblem"),
                        num(j, "members"), num(j, "online"), num(j, "xp"), num(j, "level"), num(j, "rank"), lng(j, "created")));
            }
            clans = cl;

            List<Member> ml = new ArrayList<>();
            List<Pending> pl = new ArrayList<>();
            if (o.has("mine")) {
                JsonObject mine = o.getAsJsonObject("mine");
                for (JsonElement e : mine.getAsJsonArray("members")) {
                    JsonObject j = e.getAsJsonObject();
                    ml.add(new Member(str(j, "uuid"), str(j, "name"), str(j, "role"), j.get("online").getAsBoolean(), num(j, "score"), lng(j, "lastSeen")));
                }
                for (JsonElement e : mine.getAsJsonArray("pending")) {
                    JsonObject j = e.getAsJsonObject();
                    pl.add(new Pending(str(j, "name"), str(j, "by"), lng(j, "time")));
                }
            }
            members = ml;
            pending = pl;

            List<Invite> il = new ArrayList<>();
            JsonArray ia = o.getAsJsonArray("invites");
            for (JsonElement e : ia) {
                JsonObject j = e.getAsJsonObject();
                il.add(new Invite(str(j, "clan"), str(j, "tag"), str(j, "name"), num(j, "emblem"), str(j, "by"), lng(j, "time")));
            }
            invites = il;
            loaded = true;
        } catch (RuntimeException ignored) {
            // resposta ilegível: mantém o que já estava na tela
        }
    }

    private static String str(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    private static int num(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsInt() : 0;
    }

    private static long lng(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsLong() : 0L;
    }

    static void send(JsonObject o) {
        try {
            PacketDistributor.sendToServer(new ClanActionPayload(new Gson().toJson(o)));
        } catch (Exception e) {
            msg = "Sem conexão com o servidor.";
            msgOk = false;
            msgAt = System.currentTimeMillis();
        }
    }

    static void act(String action, String... kv) {
        JsonObject o = new JsonObject();
        o.addProperty("a", action);
        for (int i = 0; i + 1 < kv.length; i += 2) o.addProperty(kv[i], kv[i + 1]);
        send(o);
    }

    static void sync() {
        act("sync");
    }

    // ------------------------------------------------------------------ favoritos (locais)

    private static Path favFile() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("survivorauth_clan_favs.json");
    }

    private static void loadFavs() {
        if (favsLoaded) return;
        favsLoaded = true;
        try (Reader r = Files.newBufferedReader(favFile(), StandardCharsets.UTF_8)) {
            String[] arr = new Gson().fromJson(r, String[].class);
            if (arr != null) FAVS.addAll(List.of(arr));
        } catch (IOException | RuntimeException ignored) {
            // sem favoritos salvos
        }
    }

    static boolean isFav(String id) {
        loadFavs();
        return FAVS.contains(id);
    }

    static void toggleFav(String id) {
        loadFavs();
        if (!FAVS.remove(id)) FAVS.add(id);
        try {
            Files.createDirectories(favFile().getParent());
            try (Writer w = Files.newBufferedWriter(favFile(), StandardCharsets.UTF_8)) {
                new Gson().toJson(FAVS.toArray(new String[0]), w);
            }
        } catch (IOException ignored) {
            // vale só nesta sessão
        }
    }

    private ClanData() {}
}
