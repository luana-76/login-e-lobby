package com.survivorauth.server;

import com.survivorauth.inv.InventoryOpener;
import com.survivorauth.net.AuthSubmitPayload;
import com.survivorauth.net.OpenInventoryPayload;
import com.survivorauth.net.ClanActionPayload;
import com.survivorauth.net.RankingPayload;
import com.survivorauth.net.RankingRequestPayload;
import com.survivorauth.net.ShopClaimPayload;
import com.survivorauth.net.ShopEquipPayload;
import com.survivorauth.net.TeamChoosePayload;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ServerPayloadHandler {
    public static void handleSubmit(AuthSubmitPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                if (payload.register()) {
                    AuthService.register(player, payload.username(), payload.password(), payload.confirm());
                } else {
                    AuthService.login(player, payload.username(), payload.password());
                }
            }
        });
    }

    public static void handleTeam(TeamChoosePayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                AuthService.chooseTeam(player, payload.team());
            }
        });
    }

    public static void handleShopClaim(ShopClaimPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && !AuthService.isPending(player)) {
                ShopRewards.grant(player, payload.id());
            }
        });
    }

    public static void handleShopEquip(ShopEquipPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && !AuthService.isPending(player)) {
                ShopRewards.equip(player, payload.id(), payload.equip());
            }
        });
    }

    public static void handleRankingRequest(RankingRequestPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && !AuthService.isPending(player)) {
                PacketDistributor.sendToPlayer(player, new RankingPayload(RankingService.top(player.server)));
            }
        });
    }

    public static void handleClanAction(ClanActionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && !AuthService.isPending(player)) {
                ClanService.handle(player, payload.json());
            }
        });
    }

    public static void handleOpenInventory(OpenInventoryPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && !AuthService.isPending(player)) {
                InventoryOpener.open(player);
            }
        });
    }

    private ServerPayloadHandler() {}
}
