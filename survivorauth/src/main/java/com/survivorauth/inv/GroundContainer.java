package com.survivorauth.inv;

import java.util.List;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Itens no chão perto do jogador (painel "Chão"). Cada slot aponta para um ItemEntity real:
 * pegar tira do mundo, colocar num slot vazio dropa o item aos pés do jogador.
 */
public final class GroundContainer implements Container {
    public static final int SIZE = 50;
    private static final double RADIUS = 2.5D;

    private final Player player;
    private final boolean server;
    private final ItemEntity[] ents = new ItemEntity[SIZE];
    private final NonNullList<ItemStack> local = NonNullList.withSize(SIZE, ItemStack.EMPTY); // espelho no cliente

    public GroundContainer(Player player) {
        this.player = player;
        this.server = !player.level().isClientSide;
    }

    /** Servidor: descarta entidades que sumiram/ficaram longe e adiciona as novas, mantendo a ordem dos slots estável. */
    public void refresh() {
        if (!server) return;
        for (int i = 0; i < SIZE; i++) {
            ItemEntity e = ents[i];
            if (e != null && (e.isRemoved() || e.getItem().isEmpty() || e.distanceToSqr(player) > (RADIUS + 1) * (RADIUS + 1))) {
                ents[i] = null;
            }
        }
        List<ItemEntity> near = player.level().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(RADIUS), e -> e.isAlive() && !e.getItem().isEmpty());
        outer:
        for (ItemEntity e : near) {
            for (int j = 0; j < SIZE; j++) if (ents[j] == e) continue outer;
            for (int j = 0; j < SIZE; j++) {
                if (ents[j] == null) { ents[j] = e; continue outer; }
            }
        }
    }

    @Override public int getContainerSize() { return SIZE; }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < SIZE; i++) if (!getItem(i).isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int i) {
        if (!server) return local.get(i);
        ItemEntity e = ents[i];
        return e == null ? ItemStack.EMPTY : e.getItem();
    }

    @Override
    public ItemStack removeItem(int i, int amount) {
        if (!server) return ContainerHelper.removeItem(local, i, amount);
        ItemEntity e = ents[i];
        if (e == null) return ItemStack.EMPTY;
        ItemStack s = e.getItem();
        ItemStack out = s.split(amount);
        if (s.isEmpty()) {
            e.discard();
            ents[i] = null;
        } else {
            e.setItem(s.copy()); // nova instância para o dado sincronizado ser reenviado
        }
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int i) {
        if (!server) return ContainerHelper.takeItem(local, i);
        ItemEntity e = ents[i];
        if (e == null) return ItemStack.EMPTY;
        ItemStack s = e.getItem().copy();
        e.discard();
        ents[i] = null;
        return s;
    }

    @Override
    public void setItem(int i, ItemStack stack) {
        if (!server) {
            local.set(i, stack);
            return;
        }
        ItemEntity e = ents[i];
        if (stack.isEmpty()) {
            if (e != null) e.discard();
            ents[i] = null;
        } else if (e != null && !e.isRemoved()) {
            e.setItem(stack);
        } else {
            ItemEntity ne = new ItemEntity(player.level(), player.getX(), player.getY() + 0.3D, player.getZ(), stack);
            ne.setDeltaMovement(Vec3.ZERO);
            ne.setPickUpDelay(60);
            player.level().addFreshEntity(ne);
            ents[i] = ne;
        }
    }

    @Override public void setChanged() {}
    @Override public boolean stillValid(Player p) { return true; }

    @Override
    public void clearContent() {
        for (int i = 0; i < SIZE; i++) setItem(i, ItemStack.EMPTY);
    }
}
