package com.survivorauth.inv;

import java.util.function.Supplier;

import com.survivorauth.SurvivorAuth;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Registros do inventário de sobrevivência: tipo de menu e o attachment dos slots extras (mochila/colete). */
public final class InvRegistry {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, SurvivorAuth.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, SurvivorAuth.MODID);

    public static final Supplier<MenuType<SurvivorMenu>> MENU =
            MENUS.register("survivor_inventory", () -> IMenuTypeExtension.create(SurvivorMenu::new));

    /** copyOnDeath: com keepInventory os extras sobrevivem; sem keepInventory são derrubados em InvEvents. */
    public static final Supplier<AttachmentType<ExtraEquip>> EXTRA = ATTACHMENTS.register("extra_equip",
            () -> AttachmentType.serializable(ExtraEquip::new).copyOnDeath().build());

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
        ATTACHMENTS.register(modBus);
    }

    private InvRegistry() {}
}
