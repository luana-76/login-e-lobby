package com.survivorauth.inv;

import com.survivorauth.SurvivorAuth;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * Regras de capacidade das peças que têm "bolsos" (mochila, colete, jaqueta, calça, cinto...).
 * A capacidade é decidida pelo id do item (só itens do próprio mod). Para ajustar, edite {@link #capacity}.
 */
public final class Storage {
    /** Máximo de slots que cada grupo pode ter (o menu reserva esse tanto de slots). */
    public static final int MAX_BACKPACK = 42;
    public static final int MAX_VEST = 12;
    public static final int MAX_JACKET = 24;
    public static final int MAX_PANTS = 24;

    private static String path(ItemStack s) {
        if (s.isEmpty()) return "";
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(s.getItem());
        return SurvivorAuth.MODID.equals(key.getNamespace()) ? key.getPath() : "";
    }

    public static boolean isBackpack(ItemStack s) {
        return path(s).equals("acc_mochila");
    }

    public static boolean isVest(ItemStack s) {
        String p = path(s);
        return p.contains("colete") || p.equals("vip_bandoleira");
    }

    /** Quantos slots de armazenamento a peça oferece (0 = não é um container). */
    public static int capacity(ItemStack s) {
        String p = path(s);
        if (p.isEmpty()) return 0;
        switch (p) {
            case "acc_mochila": return 42;
            case "vip_bandoleira": return 10;
            case "acc_cinto": return 6;
            case "acc_coldre": return 4;
            case "vip_joelheiras": return 0;
            default: break;
        }
        if (p.contains("colete")) return 8;
        if (p.startsWith("acc_")) return 0;
        if (s.getItem() instanceof ArmorItem armor) {
            switch (armor.getType()) {
                case CHESTPLATE: return 20; // jaquetas, casacos, macacões, trajes
                case LEGGINGS: return 16;   // calças
                default: return 0;
            }
        }
        return 0;
    }

    private Storage() {}
}
