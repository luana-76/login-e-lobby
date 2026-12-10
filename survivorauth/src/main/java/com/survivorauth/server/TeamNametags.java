package com.survivorauth.server;

import com.survivorauth.net.Team;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Só jogadores do mesmo time veem o nome um do outro em cima da cabeça.
 *
 * Usa os times do scoreboard do Minecraft (um por time do mod, "sauth_leste"...), com a regra
 * "nome oculto para outros times". Quem ainda não tem time (ou não se identificou) fica num time
 * "sauth_semtime" com nome oculto para todos. Funciona no cliente normal, sem nada extra.
 */
public final class TeamNametags {
    private static final String PREFIX = "sauth_";
    private static final String NO_TEAM = PREFIX + "semtime";

    /** Coloca o jogador no time visual do seu time do mod. team == null: sem time, nome oculto para todos. */
    public static void apply(ServerPlayer player, Team team) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        Scoreboard board = server.getScoreboard();

        PlayerTeam target = team == null
                ? getOrCreate(board, NO_TEAM, net.minecraft.world.scores.Team.Visibility.NEVER)
                : getOrCreate(board, PREFIX + team.id, net.minecraft.world.scores.Team.Visibility.HIDE_FOR_OTHER_TEAMS);

        String entry = player.getScoreboardName();
        if (board.getPlayersTeam(entry) != target) board.addPlayerToTeam(entry, target);
    }

    /** Tira o jogador do time visual ao sair (só os times criados por este mod). */
    public static void remove(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        Scoreboard board = server.getScoreboard();
        String entry = player.getScoreboardName();
        PlayerTeam current = board.getPlayersTeam(entry);
        if (current != null && current.getName().startsWith(PREFIX)) board.removePlayerFromTeam(entry, current);
    }

    private static PlayerTeam getOrCreate(Scoreboard board, String id, net.minecraft.world.scores.Team.Visibility visibility) {
        PlayerTeam team = board.getPlayerTeam(id);
        if (team == null) team = board.addPlayerTeam(id);
        if (team.getNameTagVisibility() != visibility) team.setNameTagVisibility(visibility);
        return team;
    }

    private TeamNametags() {}
}
