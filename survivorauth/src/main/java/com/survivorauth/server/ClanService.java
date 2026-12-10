package com.survivorauth.server;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import com.survivorauth.net.ClanStatePayload;
import com.survivorauth.net.Rank;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Clãs (servidor). Salvos em <mundo>/survivorauth/clans.json. O cliente só manda pedidos (ClanActionPayload);
 * TODA regra é conferida aqui: nome/tag únicos, 1 clã por jogador, limite de membros, patente mínima,
 * quem pode convidar/expulsar/promover. O XP do clã é a soma dos pontos de patente dos membros.
 */
public final class ClanService {
    public static final int MAX_MEMBERS = 25;
    private static final int MAX_INVITES = 30;
    private static final long INVITE_TTL_MS = 7L * 24 * 3600 * 1000;
    private static final int LIST_CAP = 300;
    static final String[] LANGS = {"Português", "English", "Español"};
    static final String[] REGIONS = {"América do Sul", "América do Norte", "Europa", "Ásia", "África", "Oceania"};
    private static final Pattern NAME = Pattern.compile("^[\\p{L}\\p{N} _'-]{3,16}$");
    private static final Pattern TAG = Pattern.compile("^[A-Za-z0-9]{2,5}$");

    static final class Member {
        String name, role = "member"; // leader | officer | member
        int score;
        long lastSeen, joined;
    }

    static final class Invite {
        String by, targetName;
        long time;
    }

    static final class Clan {
        String id, name, tag, motto = "", type = "open", language = LANGS[0], region = REGIONS[0], leader;
        int minLevel = 1, emblem = 0, focus = 0;
        long created;
        Map<String, Member> members = new LinkedHashMap<>();
        Map<String, Invite> invites = new LinkedHashMap<>(); // chave = uuid do convidado
    }

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Clan>>() {}.getType();

    private static final Map<String, Clan> clans = new LinkedHashMap<>();
    private static Path file;
    private static MinecraftServer server;

    // ------------------------------------------------------------------ ciclo de vida

    public static synchronized void onServerStarting(MinecraftServer s) {
        server = s;
        file = s.getWorldPath(LevelResource.ROOT).resolve("survivorauth").resolve("clans.json");
        clans.clear();
        if (!Files.exists(file)) return;
        try (Reader r = Files.newBufferedReader(file)) {
            Map<String, Clan> loaded = GSON.fromJson(r, MAP_TYPE);
            if (loaded != null) loaded.forEach((k, c) -> {
                if (c != null && c.members != null && c.id != null) {
                    if (c.invites == null) c.invites = new LinkedHashMap<>();
                    clans.put(k, c);
                }
            });
        } catch (Exception e) {
            LOGGER.error("[SurvivorAuth] Falha ao ler {}", file, e);
        }
    }

    public static synchronized void onServerStopped() {
        save();
        clans.clear();
        server = null;
    }

    private static synchronized void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer w = Files.newBufferedWriter(tmp)) {
                GSON.toJson(clans, MAP_TYPE, w);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            LOGGER.error("[SurvivorAuth] Falha ao salvar {}", file, e);
        }
    }

    // ------------------------------------------------------------------ utilidades

    private static String clean(JsonObject o, String key, int max) {
        JsonElement e = o.get(key);
        if (e == null || !e.isJsonPrimitive()) return "";
        String s = e.getAsString().replaceAll("[\\p{Cntrl}§]", "").trim().replaceAll("\\s+", " ");
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static int num(JsonObject o, String key, int min, int max, int def) {
        JsonElement e = o.get(key);
        if (e == null || !e.isJsonPrimitive()) return def;
        try {
            return Math.max(min, Math.min(max, e.getAsInt()));
        } catch (Exception ex) {
            return def;
        }
    }

    private static String choice(String v, String[] options) {
        for (String o : options) if (o.equals(v)) return o;
        return options[0];
    }

    private static int levelOf(ServerPlayer p) {
        return Rank.level(scoreOf(p)) + 1;
    }

    private static int scoreOf(ServerPlayer p) {
        var st = p.getStats();
        return Rank.score(Rank.custom(st, "player_kills"), Rank.zombies(st), Rank.custom(st, "mob_kills"));
    }

    private static Clan clanOf(UUID id) {
        String u = id.toString();
        for (Clan c : clans.values()) if (c.members.containsKey(u)) return c;
        return null;
    }

    private static ServerPlayer online(String uuid) {
        try {
            return server.getPlayerList().getPlayer(UUID.fromString(uuid));
        } catch (Exception e) {
            return null;
        }
    }

    private static int clanXp(Clan c) {
        long sum = 0;
        for (Member m : c.members.values()) sum += m.score;
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }

    private static int clanLevel(int xp) {
        return Math.min(20, 1 + (int) Math.sqrt(xp / 1000.0));
    }

    private static void tell(String uuid, String msg) {
        ServerPlayer p = online(uuid);
        if (p != null) p.sendSystemMessage(Component.literal("[Clã] " + msg));
    }

    private static void tellClan(Clan c, String msg, String except) {
        for (String u : c.members.keySet()) if (!u.equals(except)) tell(u, msg);
    }

    private static Member findByName(Clan c, String uuid) {
        return c.members.get(uuid);
    }

    private static void refreshLive() {
        long now = System.currentTimeMillis();
        for (Clan c : clans.values()) {
            c.invites.values().removeIf(i -> now - i.time > INVITE_TTL_MS);
            for (Map.Entry<String, Member> e : c.members.entrySet()) {
                ServerPlayer p = online(e.getKey());
                if (p != null) {
                    e.getValue().name = p.getGameProfile().getName();
                    e.getValue().score = scoreOf(p);
                    e.getValue().lastSeen = now;
                }
            }
        }
    }

    /** Chamado quando o jogador sai: guarda o último placar e a data. */
    public static synchronized void onLeave(ServerPlayer p) {
        Clan c = clanOf(p.getUUID());
        if (c == null) return;
        Member m = c.members.get(p.getUUID().toString());
        m.score = scoreOf(p);
        m.lastSeen = System.currentTimeMillis();
        save();
    }

    // ------------------------------------------------------------------ ações

    public static synchronized void handle(ServerPlayer p, String json) {
        String msg = "";
        boolean ok = true;
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            String a = clean(o, "a", 16);
            String[] r = switch (a) {
                case "create" -> create(p, o);
                case "join" -> join(p, clean(o, "id", 40));
                case "leave" -> leave(p);
                case "invite" -> invite(p, clean(o, "name", 16));
                case "accept" -> accept(p, clean(o, "id", 40));
                case "decline" -> decline(p, clean(o, "id", 40));
                case "kick", "promote", "demote", "transfer" -> manage(p, a, clean(o, "target", 40));
                case "edit" -> edit(p, o);
                case "disband" -> disband(p);
                default -> new String[] {"1", ""}; // "sync": só atualiza
            };
            ok = "1".equals(r[0]);
            msg = r[1];
        } catch (Exception e) {
            ok = false;
            msg = "Pedido inválido.";
        }
        send(p, msg, ok);
    }

    private static String[] ok(String m) {
        return new String[] {"1", m};
    }

    private static String[] no(String m) {
        return new String[] {"0", m};
    }

    private static String[] create(ServerPlayer p, JsonObject o) {
        if (clanOf(p.getUUID()) != null) return no("Você já está em um clã.");
        String name = clean(o, "name", 16), tag = clean(o, "tag", 5).toUpperCase(Locale.ROOT);
        if (!NAME.matcher(name).matches()) return no("Nome inválido: 3 a 16 letras, números ou espaços.");
        if (!TAG.matcher(tag).matches()) return no("Tag inválida: 2 a 5 letras ou números.");
        for (Clan c : clans.values()) {
            if (c.name.equalsIgnoreCase(name)) return no("Já existe um clã com esse nome.");
            if (c.tag.equalsIgnoreCase(tag)) return no("Essa tag já está em uso.");
        }
        Clan c = new Clan();
        c.id = UUID.randomUUID().toString().substring(0, 8);
        c.name = name;
        c.tag = tag;
        applySettings(c, o);
        c.created = System.currentTimeMillis();
        c.leader = p.getUUID().toString();
        Member m = new Member();
        m.name = p.getGameProfile().getName();
        m.role = "leader";
        m.score = scoreOf(p);
        m.lastSeen = m.joined = c.created;
        c.members.put(c.leader, m);
        clans.put(c.id, c);
        save();
        return ok("Clã [" + tag + "] " + name + " criado!");
    }

    private static void applySettings(Clan c, JsonObject o) {
        c.motto = clean(o, "motto", 60);
        c.type = "invite".equals(clean(o, "type", 8)) ? "invite" : "open";
        c.language = choice(clean(o, "lang", 16), LANGS);
        c.region = choice(clean(o, "region", 24), REGIONS);
        c.minLevel = num(o, "minLevel", 1, 10, 1);
        c.focus = num(o, "focus", 0, 7, 0);
        c.emblem = num(o, "emblem", 0, 5, 0);
    }

    private static String[] join(ServerPlayer p, String id) {
        if (clanOf(p.getUUID()) != null) return no("Você já está em um clã.");
        Clan c = clans.get(id);
        if (c == null) return no("Esse clã não existe mais.");
        if (!"open".equals(c.type)) return no("Esse clã só aceita membros por convite.");
        if (c.members.size() >= MAX_MEMBERS) return no("O clã está cheio.");
        if (levelOf(p) < c.minLevel) return no("Você precisa ser nível " + c.minLevel + " ou superior.");
        addMember(c, p);
        return ok("Você entrou em [" + c.tag + "] " + c.name + ".");
    }

    private static void addMember(Clan c, ServerPlayer p) {
        Member m = new Member();
        m.name = p.getGameProfile().getName();
        m.score = scoreOf(p);
        m.lastSeen = m.joined = System.currentTimeMillis();
        c.members.put(p.getUUID().toString(), m);
        for (Clan other : clans.values()) other.invites.remove(p.getUUID().toString()); // convites antigos perdem o sentido
        tellClan(c, m.name + " entrou no clã.", p.getUUID().toString());
        save();
    }

    private static String[] leave(ServerPlayer p) {
        Clan c = clanOf(p.getUUID());
        if (c == null) return no("Você não está em um clã.");
        String u = p.getUUID().toString();
        if (c.members.size() == 1) {
            clans.remove(c.id);
            save();
            return ok("Você saiu e o clã foi desfeito (não havia mais membros).");
        }
        if (u.equals(c.leader)) return no("Transfira a liderança (ou dissolva o clã) antes de sair.");
        Member m = c.members.remove(u);
        tellClan(c, m.name + " saiu do clã.", u);
        save();
        return ok("Você saiu de [" + c.tag + "] " + c.name + ".");
    }

    private static String[] invite(ServerPlayer p, String name) {
        Clan c = clanOf(p.getUUID());
        if (c == null) return no("Você não está em um clã.");
        Member me = c.members.get(p.getUUID().toString());
        if (me.role.equals("member")) return no("Só líder e oficiais podem convidar.");
        if (name.isEmpty()) return no("Digite o nome do jogador.");
        if (c.members.size() >= MAX_MEMBERS) return no("O clã está cheio.");
        if (c.invites.size() >= MAX_INVITES) return no("Há convites demais pendentes.");

        String uuid = null, real = null;
        ServerPlayer target = server.getPlayerList().getPlayerByName(name);
        if (target != null) {
            uuid = target.getUUID().toString();
            real = target.getGameProfile().getName();
        } else {
            var cache = server.getProfileCache();
            var prof = cache == null ? java.util.Optional.<com.mojang.authlib.GameProfile>empty() : cache.get(name);
            if (prof.isPresent()) {
                uuid = prof.get().getId().toString();
                real = prof.get().getName();
            }
        }
        if (uuid == null) return no("Jogador \"" + name + "\" não encontrado no servidor.");
        if (clanOf(UUID.fromString(uuid)) != null) return no(real + " já está em um clã.");
        if (c.invites.containsKey(uuid)) return no(real + " já tem um convite pendente.");
        Invite i = new Invite();
        i.by = p.getGameProfile().getName();
        i.targetName = real;
        i.time = System.currentTimeMillis();
        c.invites.put(uuid, i);
        save();
        tell(uuid, i.by + " convidou você para [" + c.tag + "] " + c.name + ". Abra o menu > CLANS > CONVITES.");
        return ok("Convite enviado para " + real + ".");
    }

    private static String[] accept(ServerPlayer p, String id) {
        if (clanOf(p.getUUID()) != null) return no("Você já está em um clã.");
        Clan c = clans.get(id);
        String u = p.getUUID().toString();
        if (c == null || !c.invites.containsKey(u)) return no("Esse convite não existe mais.");
        if (c.members.size() >= MAX_MEMBERS) return no("O clã está cheio.");
        c.invites.remove(u);
        addMember(c, p);
        return ok("Você entrou em [" + c.tag + "] " + c.name + ".");
    }

    private static String[] decline(ServerPlayer p, String id) {
        Clan c = clans.get(id);
        if (c == null || c.invites.remove(p.getUUID().toString()) == null) return no("Esse convite não existe mais.");
        save();
        return ok("Convite recusado.");
    }

    private static String[] manage(ServerPlayer p, String action, String target) {
        Clan c = clanOf(p.getUUID());
        if (c == null) return no("Você não está em um clã.");
        String u = p.getUUID().toString();
        Member me = c.members.get(u), t = c.members.get(target);
        if (t == null) return no("Esse jogador não está no clã.");
        if (target.equals(u)) return no("Você não pode fazer isso consigo mesmo.");
        boolean leader = me.role.equals("leader"), officer = me.role.equals("officer");
        switch (action) {
            case "kick" -> {
                if (!(leader || (officer && t.role.equals("member")))) return no("Sem permissão para expulsar " + t.name + ".");
                c.members.remove(target);
                tell(target, "Você foi expulso de [" + c.tag + "] " + c.name + ".");
                tellClan(c, t.name + " foi expulso do clã.", u);
                save();
                return ok(t.name + " foi expulso.");
            }
            case "promote" -> {
                if (!leader) return no("Só o líder pode promover.");
                if (!t.role.equals("member")) return no(t.name + " já é oficial.");
                t.role = "officer";
                tell(target, "Você foi promovido a oficial.");
                save();
                return ok(t.name + " agora é oficial.");
            }
            case "demote" -> {
                if (!leader) return no("Só o líder pode rebaixar.");
                if (!t.role.equals("officer")) return no(t.name + " não é oficial.");
                t.role = "member";
                tell(target, "Você foi rebaixado a membro.");
                save();
                return ok(t.name + " voltou a ser membro.");
            }
            default -> { // transfer
                if (!leader) return no("Só o líder pode transferir a liderança.");
                t.role = "leader";
                me.role = "officer";
                c.leader = target;
                tellClan(c, t.name + " é o novo líder do clã.", "");
                save();
                return ok("Liderança transferida para " + t.name + ".");
            }
        }
    }

    private static String[] edit(ServerPlayer p, JsonObject o) {
        Clan c = clanOf(p.getUUID());
        if (c == null) return no("Você não está em um clã.");
        if (!c.leader.equals(p.getUUID().toString())) return no("Só o líder pode editar o clã.");
        applySettings(c, o);
        save();
        return ok("Clã atualizado.");
    }

    private static String[] disband(ServerPlayer p) {
        Clan c = clanOf(p.getUUID());
        if (c == null) return no("Você não está em um clã.");
        if (!c.leader.equals(p.getUUID().toString())) return no("Só o líder pode dissolver o clã.");
        clans.remove(c.id);
        for (String u : c.members.keySet()) if (!u.equals(c.leader)) tell(u, "O clã [" + c.tag + "] " + c.name + " foi dissolvido.");
        save();
        return ok("Clã dissolvido.");
    }

    // ------------------------------------------------------------------ estado enviado ao cliente

    private static void send(ServerPlayer p, String msg, boolean ok) {
        refreshLive();
        long now = System.currentTimeMillis();
        String me = p.getUUID().toString();
        Clan mine = clanOf(p.getUUID());

        List<Clan> sorted = new ArrayList<>(clans.values());
        sorted.sort(Comparator.comparingInt(ClanService::clanXp).reversed().thenComparing(c -> c.name.toLowerCase(Locale.ROOT)));

        JsonObject root = new JsonObject();
        root.addProperty("msg", msg);
        root.addProperty("ok", ok);
        root.addProperty("now", now);
        root.addProperty("maxMembers", MAX_MEMBERS);
        JsonObject meObj = new JsonObject();
        meObj.addProperty("uuid", me);
        meObj.addProperty("level", levelOf(p));
        meObj.addProperty("clan", mine == null ? "" : mine.id);
        meObj.addProperty("role", mine == null ? "" : mine.members.get(me).role);
        root.add("me", meObj);

        JsonArray list = new JsonArray();
        for (int i = 0; i < sorted.size() && list.size() < LIST_CAP; i++) {
            Clan c = sorted.get(i);
            JsonObject j = new JsonObject();
            j.addProperty("id", c.id);
            j.addProperty("tag", c.tag);
            j.addProperty("name", c.name);
            j.addProperty("leader", c.members.get(c.leader) == null ? "?" : c.members.get(c.leader).name);
            j.addProperty("motto", c.motto);
            j.addProperty("type", c.type);
            j.addProperty("lang", c.language);
            j.addProperty("region", c.region);
            j.addProperty("minLevel", c.minLevel);
            j.addProperty("focus", c.focus);
            j.addProperty("emblem", c.emblem);
            j.addProperty("members", c.members.size());
            int on = 0;
            for (String u : c.members.keySet()) if (online(u) != null) on++;
            j.addProperty("online", on);
            int xp = clanXp(c);
            j.addProperty("xp", xp);
            j.addProperty("level", clanLevel(xp));
            j.addProperty("rank", i + 1);
            j.addProperty("created", c.created);
            list.add(j);
        }
        root.add("clans", list);

        if (mine != null) {
            JsonObject m = new JsonObject();
            JsonArray members = new JsonArray();
            List<Map.Entry<String, Member>> es = new ArrayList<>(mine.members.entrySet());
            es.sort(Comparator.comparingInt((Map.Entry<String, Member> e) -> rolePos(e.getValue().role))
                    .thenComparing(e -> -e.getValue().score));
            for (var e : es) {
                JsonObject j = new JsonObject();
                j.addProperty("uuid", e.getKey());
                j.addProperty("name", e.getValue().name);
                j.addProperty("role", e.getValue().role);
                j.addProperty("score", e.getValue().score);
                j.addProperty("online", online(e.getKey()) != null);
                j.addProperty("lastSeen", e.getValue().lastSeen);
                members.add(j);
            }
            m.add("members", members);
            JsonArray pend = new JsonArray();
            for (var e : mine.invites.entrySet()) {
                JsonObject j = new JsonObject();
                j.addProperty("name", e.getValue().targetName);
                j.addProperty("by", e.getValue().by);
                j.addProperty("time", e.getValue().time);
                pend.add(j);
            }
            m.add("pending", pend);
            root.add("mine", m);
        }

        JsonArray inv = new JsonArray();
        for (Clan c : sorted) {
            Invite i = c.invites.get(me);
            if (i == null) continue;
            JsonObject j = new JsonObject();
            j.addProperty("clan", c.id);
            j.addProperty("tag", c.tag);
            j.addProperty("name", c.name);
            j.addProperty("emblem", c.emblem);
            j.addProperty("by", i.by);
            j.addProperty("time", i.time);
            inv.add(j);
        }
        root.add("invites", inv);

        PacketDistributor.sendToPlayer(p, new ClanStatePayload(GSON_COMPACT.toJson(root)));
    }

    private static final Gson GSON_COMPACT = new Gson();

    private static int rolePos(String role) {
        return role.equals("leader") ? 0 : role.equals("officer") ? 1 : 2;
    }

    private ClanService() {}
}
