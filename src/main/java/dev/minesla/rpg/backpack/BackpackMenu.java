package dev.minesla.rpg.backpack;

import dev.minesla.rpg.registry.ModMenus;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Tela da mochila. Cada mudança é gravada no item na hora, e a mochila aberta não sai do lugar: assim o conteúdo nunca
 * existe em dois lugares nem se perde se o jogo cair.
 */
public final class BackpackMenu extends AbstractContainerMenu {
    private final Inventory inventory;
    private final int backpackSlot;
    private final int rows;
    private final ItemStack backpack;
    private final SimpleContainer items;

    public BackpackMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, buffer.readVarInt(), buffer.readVarInt());
    }

    BackpackMenu(int id, Inventory inventory, int backpackSlot, int rows) {
        super(ModMenus.BACKPACK.get(), id);
        this.inventory = inventory;
        this.backpackSlot = backpackSlot;
        this.rows = rows;
        backpack = inventory.getItem(backpackSlot);
        items = new SimpleContainer(rows * 9);
        BackpackItem.contents(backpack).copyInto(items.getItems());
        // Só depois de encher, para a leitura não disparar a gravação.
        items.addListener(container -> save());
        for (int i = 0; i < rows * 9; i++) {
            addSlot(new Slot(items, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.canFitInsideContainerItems();
                }
            });
        }
        int top = 31 + rows * 18;
        for (int i = 0; i < 27; i++) {
            addSlot(inventorySlot(9 + i, 8 + i % 9 * 18, top + i / 9 * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(inventorySlot(i, 8 + i * 18, top + 58));
        }
    }

    private Slot inventorySlot(int slot, int x, int y) {
        boolean free = slot != backpackSlot;
        return new Slot(inventory, slot, x, y) {
            @Override
            public boolean mayPickup(Player player) {
                return free;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return free;
            }
        };
    }

    public int rows() {
        return rows;
    }

    private void save() {
        if (!inventory.player.level().isClientSide && inventory.getItem(backpackSlot) == backpack) {
            backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items.getItems()));
        }
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // As teclas 1 a 9 e F trocariam a mochila aberta de lugar.
        if (type == ClickType.SWAP && button == backpackSlot || !stillValid(player)) {
            return;
        }
        super.clicked(slot, button, type, player);
        // Alguns cliques mudam a pilha sem avisar o recipiente.
        save();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int size = rows * 9;
        boolean moved = index < size ? moveItemStackTo(stack, size, slots.size(), true) : moveItemStackTo(stack, 0, size, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    /** Fecha se a mochila sumiu ou foi trocada por outra. */
    @Override
    public boolean stillValid(Player player) {
        return player.level().isClientSide || player.isAlive() && !backpack.isEmpty() && inventory.getItem(backpackSlot) == backpack;
    }

}
