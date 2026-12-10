package com.survivorauth.net;

import java.util.List;

import com.survivorauth.SurvivorAuth;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: os melhores jogadores (já ordenados), com as estatísticas reais guardadas no servidor. */
public record RankingPayload(List<Entry> entries) implements CustomPacketPayload {
    public static final int MAX = 10;

    public record Entry(String name, int kills, int deaths, int zombies, int mobs) {
        public static final StreamCodec<ByteBuf, Entry> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(32), Entry::name,
                ByteBufCodecs.VAR_INT, Entry::kills,
                ByteBufCodecs.VAR_INT, Entry::deaths,
                ByteBufCodecs.VAR_INT, Entry::zombies,
                ByteBufCodecs.VAR_INT, Entry::mobs,
                Entry::new);

        public int score() {
            return Rank.score(kills, zombies, mobs);
        }
    }

    public static final Type<RankingPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "ranking"));
    public static final StreamCodec<ByteBuf, RankingPayload> CODEC = StreamCodec.composite(
            Entry.CODEC.apply(ByteBufCodecs.list(MAX)), RankingPayload::entries,
            RankingPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
