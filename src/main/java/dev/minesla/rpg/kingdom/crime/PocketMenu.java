package dev.minesla.rpg.kingdom.crime;

import dev.minesla.rpg.kingdom.people.Citizen;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** O bolso de alguém, aberto às escondidas. Cada clique em uma coisa é uma tentativa de tirá-la; nada pode ser posto. */
final class PocketMenu extends ChestMenu {
    private static final int SLOTS = 9;
    private static final double REACH = 3.5;

    private final Citizen victim;
    private final SimpleContainer pocket;
    private final int limit;

    PocketMenu(int id, Inventory inventory, Citizen victim, List<ItemStack> things, int ticks) {
        this(id, inventory, victim, new SimpleContainer(SLOTS), ticks);
        for (int i = 0; i < things.size() && i < SLOTS; i++) {
            pocket.setItem(i, things.get(i));
        }
    }

    private PocketMenu(int id, Inventory inventory, Citizen victim, SimpleContainer pocket, int ticks) {
        super(MenuType.GENERIC_9x1, id, inventory, pocket, 1);
        this.victim = victim;
        this.pocket = pocket;
        limit = victim.tickCount + ticks;
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (slot < 0 || slot >= SLOTS) {
            super.clicked(slot, button, type, player);
            return;
        }
        ItemStack thing = pocket.getItem(slot);
        if (thing.isEmpty() || !(player instanceof ServerPlayer thief) || !stillValid(player) || type == ClickType.QUICK_CRAFT || type == ClickType.PICKUP_ALL) {
            return;
        }
        if (Theft.take(thief, victim, slot, thing)) {
            pocket.setItem(slot, ItemStack.EMPTY);
        } else {
            thief.closeContainer();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != pocket;
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return slot.container != pocket;
    }

    @Override
    public boolean stillValid(Player player) {
        return victim.isAlive() && victim.tickCount < limit && player.distanceToSqr(victim) < REACH * REACH;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        victim.pauseFor(0);
    }
}
