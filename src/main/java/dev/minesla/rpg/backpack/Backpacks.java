package dev.minesla.rpg.backpack;

import dev.minesla.rpg.registry.ModComponents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * O conteúdo de todas as mochilas do mundo. O item só leva um número, porque com todos os chips uma mochila passa de dois mil
 * espaços, e o jogo mandaria tudo isso ao cliente a cada mudança.
 */
public final class Backpacks extends SavedData {
    private static final Factory<Backpacks> FACTORY = new Factory<>(Backpacks::new, Backpacks::load);

    /** Uma mochila no inventário de alguém. */
    record Carried(int slot, ItemStack stack, Backpack data) {}

    private final Map<UUID, Backpack> all = new HashMap<>();

    public static Backpacks of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "minesla_backpacks");
    }

    /** O que há nesta mochila. As feitas antes da 0.17.0 guardavam tudo no próprio item, e são passadas para cá aqui. */
    public static Backpack get(MinecraftServer server, ItemStack stack) {
        Backpacks saved = of(server);
        UUID id = stack.get(ModComponents.BACKPACK);
        if (id == null) {
            id = UUID.randomUUID();
            stack.set(ModComponents.BACKPACK, id);
        }
        Backpack backpack = saved.all.computeIfAbsent(id, key -> new Backpack());
        ItemContainerContents old = stack.get(DataComponents.CONTAINER);
        backpack.fit((BackpackItem) stack.getItem());
        if (old != null) {
            for (int i = 0; i < old.getSlots(); i++) {
                ItemStack item = old.getStackInSlot(i).copy();
                if (i < backpack.items.size() && backpack.items.get(i).isEmpty()) {
                    backpack.items.set(i, item);
                } else if (!item.isEmpty()) {
                    backpack.insert(item);
                    if (!item.isEmpty()) {
                        backpack.items.add(item);
                    }
                }
            }
            stack.remove(DataComponents.CONTAINER);
            saved.setDirty();
        }
        return backpack;
    }

    static List<Carried> carriedBy(ServerPlayer player) {
        List<Carried> carried = new ArrayList<>();
        Inventory inventory = player.getInventory();
        for (int slot : BackpackItem.slots(inventory)) {
            ItemStack stack = inventory.getItem(slot);
            carried.add(new Carried(slot, stack, get(player.server, stack)));
        }
        return carried;
    }

    /** Quantos destes o jogador tem para entregar: no inventário, guardados nas mochilas e prontos nas fornalhas delas. */
    public static int held(ServerPlayer player, Predicate<ItemStack> wanted) {
        int total = 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            total += wanted.test(inventory.getItem(i)) ? inventory.getItem(i).getCount() : 0;
        }
        for (Carried each : carriedBy(player)) {
            for (ItemStack stack : each.data.ready()) {
                total += wanted.test(stack) ? stack.getCount() : 0;
            }
        }
        return total;
    }

    /** Tira o que {@link #held} conta. As mochilas só são usadas quando o inventário não basta. */
    public static void take(ServerPlayer player, Predicate<ItemStack> wanted, int count) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && count > 0; i++) {
            count -= shrink(inventory.getItem(i), wanted, count);
        }
        for (Carried each : carriedBy(player)) {
            int before = count;
            for (ItemStack stack : each.data.ready()) {
                count -= shrink(stack, wanted, count);
            }
            if (count < before) {
                each.data.tidy();
                summarize(each.stack, each.data);
                of(player.server).setDirty();
            }
        }
        inventory.setChanged();
    }

    private static int shrink(ItemStack stack, Predicate<ItemStack> wanted, int count) {
        int amount = wanted.test(stack) ? Math.min(count, stack.getCount()) : 0;
        stack.shrink(amount);
        return amount;
    }

    /** Atualiza o resumo que o cliente mostra ao passar o mouse. */
    static void summarize(ItemStack stack, Backpack backpack) {
        BackpackSummary summary = BackpackSummary.of(backpack);
        if (!summary.equals(stack.get(ModComponents.BACKPACK_SUMMARY))) {
            stack.set(ModComponents.BACKPACK_SUMMARY, summary);
        }
    }

    void forget(ItemStack stack) {
        all.remove(stack.get(ModComponents.BACKPACK));
        setDirty();
    }

    private static Backpacks load(CompoundTag tag, HolderLookup.Provider registries) {
        Backpacks saved = new Backpacks();
        tag.getAllKeys().forEach(key -> saved.all.put(UUID.fromString(key), Backpack.load(tag.getCompound(key), registries)));
        return saved;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        all.forEach((id, backpack) -> tag.put(id.toString(), backpack.save(registries)));
        return tag;
    }
}
