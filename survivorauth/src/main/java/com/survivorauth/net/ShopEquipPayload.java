package com.survivorauth.net;

import com.survivorauth.SurvivorAuth;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Cliente -> servidor: veste ou tira uma roupa/acessório (aba INVENTÁRIO).
 * id = id da loja da peça (ex.: "capacete_operador"); equip = true veste, false tira.
 */
public record ShopEquipPayload(String id, boolean equip) implements CustomPacketPayload {
    public static final Type<ShopEquipPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SurvivorAuth.MODID, "shop_equip"));

    public static final StreamCodec<ByteBuf, ShopEquipPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(48), ShopEquipPayload::id,
            ByteBufCodecs.BOOL, ShopEquipPayload::equip,
            ShopEquipPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
