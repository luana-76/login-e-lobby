package com.survivorauth.net;

import com.survivorauth.SurvivorAuth;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: tudo que a aba CLÃS mostra (lista de clãs, meu clã, convites e a mensagem da última ação), em JSON. */
public record ClanStatePayload(String json) implements CustomPacketPayload {
    public static final Type<ClanStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "clan_state"));
    public static final StreamCodec<ByteBuf, ClanStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(500_000), ClanStatePayload::json,
            ClanStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
