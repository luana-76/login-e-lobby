package com.survivorauth.server;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;

/** Contas salvas em <mundo>/survivorauth/accounts.json (nunca contém a senha, só o hash). */
public final class AccountStore {
    /**
     * team = id do time ("leste"...). null = ainda não escolheu (contas antigas também ficam null).
     * username = nome de usuário como foi digitado (a chave do arquivo é ele em minúsculas).
     * player = nome do jogador no Minecraft que criou a conta (minúsculo); null em contas antigas,
     * que eram identificadas pelo próprio nome do jogador.
     */
    public record Account(String salt, String hash, int iterations, long created, String team,
                          String username, String player) {
        public Account(String salt, String hash, int iterations, long created, String team) {
            this(salt, hash, iterations, created, team, null, null);
        }

        public Account withTeam(String newTeam) {
            return new Account(salt, hash, iterations, created, newTeam, username, player);
        }

        public Account withIdentity(String newUsername, String newPlayer) {
            return new Account(salt, hash, iterations, created, team, newUsername, newPlayer);
        }
    }

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Account>>() {}.getType();

    private final Path file;
    private final Map<String, Account> accounts = new ConcurrentHashMap<>();

    public AccountStore(Path file) {
        this.file = file;
        load();
    }

    public static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    public boolean has(String name) {
        return accounts.containsKey(key(name));
    }

    public Account get(String name) {
        return accounts.get(key(name));
    }

    public void put(String name, Account account) {
        accounts.put(key(name), account);
        save();
    }

    /** Cria a conta só se o nome de usuário ainda estiver livre. Retorna false se já existe. */
    public synchronized boolean putIfAbsent(String name, Account account) {
        if (accounts.putIfAbsent(key(name), account) != null) return false;
        save();
        return true;
    }

    /** Chave da conta criada por este jogador do Minecraft (ou conta antiga com o nome dele). null = não tem conta. */
    public String findKeyByPlayer(String playerName) {
        String k = key(playerName);
        for (Map.Entry<String, Account> e : accounts.entrySet()) {
            Account a = e.getValue();
            if (a != null && k.equals(a.player())) return e.getKey();
        }
        Account legacy = accounts.get(k);
        return legacy != null && legacy.player() == null ? k : null;
    }

    public boolean remove(String name) {
        boolean removed = accounts.remove(key(name)) != null;
        if (removed) save();
        return removed;
    }

    /** Quantidade real de contas cadastradas em cada time. */
    public Map<String, Integer> teamCounts() {
        Map<String, Integer> counts = new java.util.HashMap<>();
        counts.put("leste", 0);
        counts.put("oeste", 0);
        counts.put("norte", 0);
        counts.put("sul", 0);
        for (Account account : accounts.values()) {
            if (account != null && account.team() != null) {
                String team = account.team().toLowerCase(Locale.ROOT);
                if (counts.containsKey(team)) counts.put(team, counts.get(team) + 1);
            }
        }
        return counts;
    }

    private void load() {
        if (!Files.exists(file)) return;
        try (Reader reader = Files.newBufferedReader(file)) {
            Map<String, Account> loaded = GSON.fromJson(reader, MAP_TYPE);
            if (loaded != null) accounts.putAll(loaded);
        } catch (Exception e) {
            LOGGER.error("[SurvivorAuth] Falha ao ler {}", file, e);
        }
    }

    private synchronized void save() {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(tmp)) {
                GSON.toJson(accounts, MAP_TYPE, writer);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            LOGGER.error("[SurvivorAuth] Falha ao salvar {}", file, e);
        }
    }
}
