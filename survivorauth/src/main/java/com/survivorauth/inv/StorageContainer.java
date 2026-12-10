package com.survivorauth.inv;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Armazenamento de uma peça vestida. O conteúdo fica gravado NA PRÓPRIA PEÇA (componente CONTAINER do item),
 * então tirar a jaqueta/mochila leva os itens junto, e dropar/trocar a peça preserva tudo.
 *
 * No servidor o cache é ligado à peça atual ({@link #refresh()}) e cada alteração é gravada de volta na peça.
 * No cliente é só um espelho dos pacotes de slot.
 */
public final class StorageContainer implements Container {
    private final Group group;
    private final Player player;
    private final boolean server;
    private final NonNullList<ItemStack> items;
    private ItemStack bound = ItemStack.EMPTY;

    public StorageContainer(Group group, Player player) {
        this.group = group;
        this.player = player;
        this.server = !player.level().isClientSide;
        this.items = NonNullList.withSize(group.max, ItemStack.EMPTY);
    }

    public Group group() {
        return group;
    }

    public ItemStack host() {
        return group.host(player);
    }

    /** Servidor: religa o cache se a peça mudou (equipou, tirou, trocou). Chamar antes de cada clique e a cada tick. */
    public void refresh() {
        if (!server) return;
        ItemStack h = host();
        if (h == bound) return;
        bound = h;
        for (int i = 0; i < items.size(); i++) items.set(i, ItemStack.EMPTY);
        if (!bound.isEmpty()) {
            bound.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        }
    }

    public int capacity() {
        return Math.min(group.max, Storage.capacity(server ? bound : host()));
    }

    public boolean active(int i) {
        return i >= 0 && i < capacity();
    }

    public int used() {
        int n = 0;
        int cap = capacity();
        for (int i = 0; i < cap; i++) if (!items.get(i).isEmpty()) n++;
        return n;
    }

    @Override
    public int getContainerSize() {
        return group.max;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : items) if (!s.isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int i) {
        return active(i) ? items.get(i) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int i, int amount) {
        if (!active(i)) return ItemStack.EMPTY;
        ItemStack r = ContainerHelper.removeItem(items, i, amount);
        if (!r.isEmpty()) setChanged();
        return r;
    }

    @Override
    public ItemStack removeItemNoUpdate(int i) {
        if (!active(i)) return ItemStack.EMPTY;
        ItemStack r = ContainerHelper.takeItem(items, i);
        setChanged();
        return r;
    }

    @Override
    public void setItem(int i, ItemStack stack) {
        if (!active(i)) return;
        items.set(i, stack);
        setChanged();
    }

    @Override
    public void setChanged() {
        if (!server || bound.isEmpty()) return;
        boolean any = false;
        for (ItemStack s : items) {
            if (!s.isEmpty()) { any = true; break; }
        }
        if (any) bound.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        else bound.remove(DataComponents.CONTAINER);
    }

    @Override
    public boolean stillValid(Player p) {
        return true;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < items.size(); i++) items.set(i, ItemStack.EMPTY);
        setChanged();
    }
}
