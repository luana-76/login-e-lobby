package com.survivorauth.net;

import com.survivorauth.client.ClientPayloadHandler;
import com.survivorauth.server.ServerPayloadHandler;

import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class NetworkSetup {
    public static void register(RegisterPayloadHandlersEvent event) {
        // optional(): jogadores SEM o mod no cliente continuam podendo entrar
        // (eles usam /register e /login no chat).
        PayloadRegistrar registrar = event.registrar("1").optional();

        // Lambda em vez de ClientPayloadHandler::handleState: assim a classe do cliente
        // só é carregada quando realmente roda no cliente, e o servidor dedicado não quebra.
        registrar.playToClient(TeamCountsPayload.TYPE, TeamCountsPayload.CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) {
                ClientPayloadHandler.handleTeamCounts(payload, ctx);
            }
        });
        registrar.playToClient(AuthStatePayload.TYPE, AuthStatePayload.CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) {
                ClientPayloadHandler.handleState(payload, ctx);
            }
        });
        registrar.playToClient(RankingPayload.TYPE, RankingPayload.CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) {
                ClientPayloadHandler.handleRanking(payload, ctx);
            }
        });
        registrar.playToClient(ClanStatePayload.TYPE, ClanStatePayload.CODEC, (payload, ctx) -> {
            if (FMLEnvironment.dist.isClient()) {
                ClientPayloadHandler.handleClan(payload, ctx);
            }
        });
        registrar.playToServer(ClanActionPayload.TYPE, ClanActionPayload.CODEC, ServerPayloadHandler::handleClanAction);
        registrar.playToServer(RankingRequestPayload.TYPE, RankingRequestPayload.CODEC, ServerPayloadHandler::handleRankingRequest);
        registrar.playToServer(AuthSubmitPayload.TYPE, AuthSubmitPayload.CODEC, ServerPayloadHandler::handleSubmit);
        registrar.playToServer(TeamChoosePayload.TYPE, TeamChoosePayload.CODEC, ServerPayloadHandler::handleTeam);
        registrar.playToServer(ShopClaimPayload.TYPE, ShopClaimPayload.CODEC, ServerPayloadHandler::handleShopClaim);
        registrar.playToServer(OpenInventoryPayload.TYPE, OpenInventoryPayload.CODEC, ServerPayloadHandler::handleOpenInventory);
        registrar.playToServer(ShopEquipPayload.TYPE, ShopEquipPayload.CODEC, ServerPayloadHandler::handleShopEquip);
    }

    private NetworkSetup() {}
}