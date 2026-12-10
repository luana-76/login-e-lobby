package com.survivorauth.net;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.StatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;

/**
 * Patentes e leitura das estatísticas do Minecraft (as mesmas que o servidor já guarda em world/stats).
 * Usado pelo cliente (aba ESTATÍSTICAS) e pelo servidor (ranking), para as contas baterem.
 *
 * Pontos de patente = abates de jogadores x100 + zumbis x10 + outros mobs x2. Ajuste à vontade:
 * SCORE_* e THRESHOLDS (um nome por nível em lang: survivorauth.rank.0 a .9; a insígnia está em client/RankArt).
 */
public final class Rank {
    public static final int SCORE_PLAYER = 100, SCORE_ZOMBIE = 10, SCORE_MOB = 2;
    /** Pontos mínimos de cada patente (índice = nível). */
    public static final int[] THRESHOLDS = {0, 1000, 3000, 6000, 10000, 16000, 24000, 36000, 52000, 75000};

    public static int score(int playerKills, int zombieKills, int mobKills) {
        long s = (long) playerKills * SCORE_PLAYER + (long) zombieKills * SCORE_ZOMBIE
                + (long) Math.max(0, mobKills - zombieKills) * SCORE_MOB;
        return (int) Math.min(Integer.MAX_VALUE, s);
    }

    public static int level(int score) {
        int lvl = 0;
        for (int i = 0; i < THRESHOLDS.length; i++) if (score >= THRESHOLDS[i]) lvl = i;
        return lvl;
    }

    /** Estatística "custom" do Minecraft pelo nome (ex.: "deaths", "player_kills", "mob_kills"). */
    public static int custom(StatsCounter stats, String path) {
        // o registro compara por identidade: precisa da instância registrada, não de um ResourceLocation novo
        ResourceLocation id = BuiltInRegistries.CUSTOM_STAT.get(ResourceLocation.withDefaultNamespace(path));
        return id == null ? 0 : stats.getValue(Stats.CUSTOM.get(id));
    }

    /** Zumbis abatidos (zumbi, husk, afogado e aldeão zumbi). */
    public static int zombies(StatsCounter stats) {
        return stats.getValue(Stats.ENTITY_KILLED.get(EntityType.ZOMBIE))
                + stats.getValue(Stats.ENTITY_KILLED.get(EntityType.HUSK))
                + stats.getValue(Stats.ENTITY_KILLED.get(EntityType.DROWNED))
                + stats.getValue(Stats.ENTITY_KILLED.get(EntityType.ZOMBIE_VILLAGER));
    }

    private Rank() {}
}
