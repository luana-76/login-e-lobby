package com.survivorauth.net;

import com.survivorauth.SurvivorAuth;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente -> servidor: pede o ranking (aba ESTATÍSTICAS > RANKING). */
public record RankingRequestPayload() implements CustomPacketPayload {
    public static final RankingRequestPayload INSTANCE = new RankingRequestPayload();
    public static final Type<RankingRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "ranking_request"));
    public static final StreamCodec<ByteBuf, RankingRequestPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
