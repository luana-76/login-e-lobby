package com.survivorauth.inv;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Nameable;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Abre o inventário de sobrevivência no servidor, já com o baú/container que o jogador está mirando (se houver). */
public final class InventoryOpener {
    private static final double REACH = 5.0D;

    public static void open(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) return;

        Container target = null;
        BlockPos pos = null;
        String title = "";

        HitResult hit = player.pick(REACH, 1.0F, false);
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            Level level = player.level();
            BlockPos bp = bhr.getBlockPos();
            BlockEntity be = level.getBlockEntity(bp);
            if (be instanceof Container) {
                Container c = HopperBlockEntity.getContainerAt(level, bp); // junta as duas metades de um baú duplo
                boolean ok = c != null && c.getContainerSize() > 0;
                // baú bloqueado por um bloco em cima, chave/cadeado e proteções de outros mods (claims) valem como no jogo normal
                if (ok && level.getBlockState(bp).getBlock() instanceof ChestBlock && ChestBlock.isChestBlockedAt(level, bp)) ok = false;
                if (ok && be instanceof BaseContainerBlockEntity b && !b.canOpen(player)) ok = false;
                if (ok) {
                    PlayerInteractEvent.RightClickBlock ev =
                            new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, bp, bhr);
                    NeoForge.EVENT_BUS.post(ev);
                    if (ev.isCanceled()) ok = false;
                }
                if (ok) {
                    target = c;
                    pos = bp;
                    title = be instanceof Nameable n ? n.getDisplayName().getString()
                            : level.getBlockState(bp).getBlock().getName().getString();
                }
            }
        }

        final Container fTarget = target;
        final BlockPos fPos = pos;
        final String fTitle = title;
        final int size = target == null ? 0 : Math.min(target.getContainerSize(), ChestView.MAX);

        player.openMenu(
                new SimpleMenuProvider(
                        (id, inv, p) -> new SurvivorMenu(id, inv, size, fTitle, fTarget, fPos),
                        Component.translatable("gui.survivorauth.inventory")),
                buf -> {
                    buf.writeVarInt(size);
                    buf.writeUtf(fTitle, 64);
                });
    }

    private InventoryOpener() {}
}
