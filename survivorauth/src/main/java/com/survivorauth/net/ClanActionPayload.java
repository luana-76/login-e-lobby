package com.survivorauth.net;

import com.survivorauth.SurvivorAuth;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente -> servidor: uma ação da aba CLÃS em JSON ({"a":"create","name":...}). O servidor valida tudo. */
public record ClanActionPayload(String json) implements CustomPacketPayload {
    public static final Type<ClanActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "clan_action"));
    public static final StreamCodec<ByteBuf, ClanActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(2048), ClanActionPayload::json,
            ClanActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
