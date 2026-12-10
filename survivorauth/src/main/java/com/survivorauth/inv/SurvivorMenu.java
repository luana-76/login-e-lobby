package com.survivorauth.inv;

import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Menu do inventário de sobrevivência. Todos os slots existem sempre (índices fixos, iguais no cliente e no servidor);
 * a tela decide quais mostrar e os slots "inativos" (sem peça/capacidade) recusam itens.
 *
 * Índices: 0-8 hotbar | 9-35 bolsos | 36-39 capacete/jaqueta/calça/botas | 40 mochila | 41 colete | 42 mão secundária |
 * 43 mãos (slot selecionado da hotbar) | armazenamentos das peças | chão (50) | baú mirado (54) |
 * bancada 3x3 (CRAFT) | resultado (RESULT).
 */
public class SurvivorMenu extends AbstractContainerMenu {
    public static final int HOTBAR = 0, HOTBAR_END = 9;
    public static final int POCKETS = 9, POCKETS_END = 36;
    public static final int ARMOR = 36; // 36 cabeça, 37 peito, 38 pernas, 39 pés
    public static final int EQ_BACKPACK = 40, EQ_VEST = 41;
    public static final int OFFHAND = 42, HANDS = 43;
    public static final int ST_BACK = 44;
    public static final int ST_VEST = ST_BACK + Storage.MAX_BACKPACK;
    public static final int ST_JACKET = ST_VEST + Storage.MAX_VEST;
    public static final int ST_PANTS = ST_JACKET + Storage.MAX_JACKET;
    public static final int GROUND = ST_PANTS + Storage.MAX_PANTS;
    public static final int CHEST = GROUND + GroundContainer.SIZE;
    public static final int CRAFT = CHEST + ChestView.MAX;
    public static final int RESULT = CRAFT + 9;
    public static final int TOTAL = RESULT + 1;
    /** Id do botão "Criar" (clickMenuButton). */
    public static final int BUTTON_CRAFT = 0;

    private final Player player;
    private final StorageContainer[] storage = new StorageContainer[Group.values().length];
    private final GroundContainer ground;
    private final ChestView chest;
    private final CraftingContainer craft;
    private final ResultContainer result = new ResultContainer();
    private final String chestTitle;
    @Nullable
    private final BlockPos chestPos;

    /** Cliente: lê o tamanho/título do container mirado que o servidor mandou ao abrir. */
    public SurvivorMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readVarInt(), buf.readUtf(64), new SimpleContainer(ChestView.MAX), null);
    }

    /** Servidor. {@code chestSize} 0 = nenhum container mirado. */
    public SurvivorMenu(int id, Inventory inv, int chestSize, String chestTitle, @Nullable Container chest, @Nullable BlockPos chestPos) {
        super(InvRegistry.MENU.get(), id);
        this.player = inv.player;
        this.chestTitle = chestTitle;
        this.chestPos = chestPos;
        this.chest = new ChestView(chest == null ? new SimpleContainer(ChestView.MAX) : chest, chest == null && chestSize == 0 ? 0 : chestSize);
        this.ground = new GroundContainer(player);
        for (Group g : Group.values()) storage[g.ordinal()] = new StorageContainer(g, player);

        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 0, 0));
        for (int i = 9; i < 36; i++) addSlot(new Slot(inv, i, 0, 0));

        EquipmentSlot[] order = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int[] invIndex = {39, 38, 37, 36};
        for (int k = 0; k < 4; k++) addSlot(new ArmorSlot(inv, invIndex[k], order[k]));

        ExtraContainer extra = new ExtraContainer(player.getData(InvRegistry.EXTRA));
        addSlot(new ExtraSlot(extra, ExtraEquip.BACKPACK));
        addSlot(new ExtraSlot(extra, ExtraEquip.VEST));

        addSlot(new Slot(inv, 40, 0, 0));
        addSlot(new Slot(new HandsContainer(inv), 0, 0, 0));

        for (Group g : Group.values()) {
            for (int i = 0; i < g.max; i++) addSlot(new StorageSlot(storage[g.ordinal()], i));
        }
        for (int i = 0; i < GroundContainer.SIZE; i++) addSlot(new Slot(ground, i, 0, 0));
        for (int i = 0; i < ChestView.MAX; i++) addSlot(new ChestSlot(this.chest, i));

        this.craft = new TransientCraftingContainer(this, 3, 3);
        for (int i = 0; i < 9; i++) addSlot(new Slot(craft, i, 0, 0));
        addSlot(new ResultSlot(player, craft, result, 0, 0, 0));

        if (!player.level().isClientSide) {
            this.chest.startOpen(player);
            refreshAll();
        }
    }

    // ------------------------------------------------------------------ dados para a tela

    public StorageContainer storage(Group g) {
        return storage[g.ordinal()];
    }

    public GroundContainer ground() {
        return ground;
    }

    public int chestSize() {
        return chest.size();
    }

    public String chestTitle() {
        return chestTitle;
    }

    public Player player() {
        return player;
    }

    // ------------------------------------------------------------------ ciclo de vida

    private void refreshAll() {
        for (StorageContainer s : storage) s.refresh();
        ground.refresh();
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player p) {
        if (!p.level().isClientSide) refreshAll();
        super.clicked(slotId, button, clickType, p);
    }

    @Override
    public void broadcastChanges() {
        if (!player.level().isClientSide) refreshAll();
        super.broadcastChanges();
    }

    @Override
    public void broadcastFullState() {
        if (!player.level().isClientSide) refreshAll();
        super.broadcastFullState();
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide) {
            chest.stopOpen(p);
            clearContainer(p, craft); // o que sobrou na bancada volta para o jogador
        }
    }

    // ------------------------------------------------------------------ bancada

    @Override
    public void slotsChanged(Container c) {
        if (c == craft) updateCraft();
        super.slotsChanged(c);
    }

    private void updateCraft() {
        if (!(player instanceof ServerPlayer sp)) return;
        Level level = player.level();
        CraftingInput in = craft.asCraftInput();
        ItemStack out = ItemStack.EMPTY;
        Optional<RecipeHolder<CraftingRecipe>> r = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, level);
        if (r.isPresent() && result.setRecipeUsed(level, sp, r.get())) {
            ItemStack made = r.get().value().assemble(in, level.registryAccess());
            if (made.isItemEnabled(level.enabledFeatures())) out = made;
        }
        result.setItem(0, out);
    }

    /** Botão "Criar": faz uma unidade da receita e guarda na hotbar/bolsos/peças (ou larga no chão se não couber). */
    @Override
    public boolean clickMenuButton(Player p, int id) {
        if (id != BUTTON_CRAFT) return false;
        Slot rs = slots.get(RESULT);
        if (!rs.hasItem()) return false;
        ItemStack taken = rs.remove(rs.getItem().getCount());
        rs.onTake(p, taken);
        if (!toBag(taken)) toStorage(taken);
        if (!taken.isEmpty() && !p.getInventory().add(taken)) p.drop(taken, false);
        broadcastChanges();
        return true;
    }

    @Override
    public boolean stillValid(Player p) {
        if (chestPos != null && chest.size() > 0) {
            if (p.distanceToSqr(chestPos.getX() + 0.5D, chestPos.getY() + 0.5D, chestPos.getZ() + 0.5D) > 64.0D) return false;
            return chest.stillValid(p);
        }
        return true;
    }

    // ------------------------------------------------------------------ shift-click

    private boolean toStorage(ItemStack stack) {
        if (Storage.capacity(stack) > 0) return false; // peças com bolsos não entram em outras peças
        return moveItemStackTo(stack, ST_BACK, ST_BACK + Storage.MAX_BACKPACK, false)
                || moveItemStackTo(stack, ST_VEST, ST_VEST + Storage.MAX_VEST, false)
                || moveItemStackTo(stack, ST_JACKET, ST_JACKET + Storage.MAX_JACKET, false)
                || moveItemStackTo(stack, ST_PANTS, ST_PANTS + Storage.MAX_PANTS, false);
    }

    private boolean toChest(ItemStack stack) {
        return chest.size() > 0 && moveItemStackTo(stack, CHEST, CHEST + chest.size(), false);
    }

    private boolean tryEquip(ItemStack stack) {
        if (Storage.isBackpack(stack) && !slots.get(EQ_BACKPACK).hasItem()) {
            return moveItemStackTo(stack, EQ_BACKPACK, EQ_BACKPACK + 1, false);
        }
        if (Storage.isVest(stack) && !slots.get(EQ_VEST).hasItem()) {
            if (moveItemStackTo(stack, EQ_VEST, EQ_VEST + 1, false)) return true;
        }
        EquipmentSlot es = player.getEquipmentSlotForItem(stack);
        if (es.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            int idx = ARMOR + (es == EquipmentSlot.HEAD ? 0 : es == EquipmentSlot.CHEST ? 1 : es == EquipmentSlot.LEGS ? 2 : 3);
            if (!slots.get(idx).hasItem()) return moveItemStackTo(stack, idx, idx + 1, false);
        }
        return false;
    }

    private boolean toBag(ItemStack stack) {
        return moveItemStackTo(stack, HOTBAR, HOTBAR_END, false) || moveItemStackTo(stack, POCKETS, POCKETS_END, false);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index == RESULT) {
            // shift-clique no resultado: cria o máximo possível direto na hotbar/bolsos
            stack.getItem().onCraftedBy(stack, p.level(), p);
            if (!toBag(stack)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, copy);
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
            slot.onTake(p, stack);
            return copy;
        }
        if (index >= CRAFT) {
            if (!toBag(stack)) toStorage(stack);
        } else if (index >= GROUND) {
            // chão ou baú -> peças vestidas, depois hotbar/bolsos
            if (!toStorage(stack)) toBag(stack);
        } else if (index < POCKETS_END || index == HANDS || index == OFFHAND) {
            // hotbar/bolsos/mãos -> equipar, baú aberto, peças vestidas
            if (!tryEquip(stack) && !toChest(stack) && !toStorage(stack)) {
                if (index < HOTBAR_END || index == HANDS) moveItemStackTo(stack, POCKETS, POCKETS_END, false);
                else if (index < POCKETS_END) moveItemStackTo(stack, HOTBAR, HOTBAR_END, false);
            }
        } else {
            // equipamento ou armazenamento de peça -> hotbar/bolsos (itens guardados também podem ir ao baú aberto)
            if (index >= ST_BACK && toChest(stack)) {
                // ok
            } else {
                toBag(stack);
            }
        }

        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(p, stack);
        return copy;
    }

    // ------------------------------------------------------------------ slots

    private final class ArmorSlot extends Slot {
        private final EquipmentSlot type;

        ArmorSlot(Inventory inv, int index, EquipmentSlot type) {
            super(inv, index, 0, 0);
            this.type = type;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return player.getEquipmentSlotForItem(stack) == type;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private static final class ExtraSlot extends Slot {
        private final int which;

        ExtraSlot(ExtraContainer c, int which) {
            super(c, which, 0, 0);
            this.which = which;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return which == ExtraEquip.BACKPACK ? Storage.isBackpack(stack) : Storage.isVest(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private static final class StorageSlot extends Slot {
        private final StorageContainer c;
        private final int i;

        StorageSlot(StorageContainer c, int i) {
            super(c, i, 0, 0);
            this.c = c;
            this.i = i;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return c.active(i) && Storage.capacity(stack) == 0;
        }

        @Override
        public boolean mayPickup(Player p) {
            return c.active(i);
        }

        @Override
        public boolean isActive() {
            return c.active(i);
        }
    }

    private static final class ChestSlot extends Slot {
        private final ChestView v;
        private final int i;

        ChestSlot(ChestView v, int i) {
            super(v, i, 0, 0);
            this.v = v;
            this.i = i;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return i < v.size() && v.canPlaceItem(i, stack);
        }

        @Override
        public boolean mayPickup(Player p) {
            return i < v.size();
        }

        @Override
        public boolean isActive() {
            return i < v.size();
        }
    }
}
