package dev.minesla.rpg.backpack;

import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenCustomHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/** O que uma mochila guarda: itens, chips e o que há dentro de cada chip. Só o servidor tem isto. */
public final class Backpack {
    static final int MAX_CHIPS = 20;

    /** Um espaço de chip e tudo o que é daquele chip. */
    static final class Module {
        ItemStack chip = ItemStack.EMPTY;
        /** Entradas, comida, poções, grade da bancada ou itens do filtro. */
        NonNullList<ItemStack> items = NonNullList.create();
        /** Modo do filtro: 0 só pega estes, 1 deixa no chão, 2 destrói. */
        int mode;
        /** Ticks de fornalha comum que ainda queimam, e quantos o último combustível deu. */
        float fuel;
        float fuelTotal;
        final float[] progress = new float[ChipType.FURNACE_LANES];
        /** Experiência das saídas que ninguém pegou ainda. */
        float experience;
        /** Quando a próxima cura pode ser usada. Não é salvo. */
        long readyAt;
        final List<RecipeHolder<SmeltingRecipe>> lastRecipe = new ArrayList<>(java.util.Collections.nCopies(ChipType.FURNACE_LANES, null));

        ChipType type() {
            return chip.getItem() instanceof ChipItem item ? item.type() : null;
        }

        int level() {
            return chip.getItem() instanceof ChipItem item ? item.level() : 0;
        }

        /** Troca o chip. Do mesmo tipo, o que há dentro fica. */
        private void set(ItemStack stack) {
            ChipType before = type();
            chip = stack;
            if (type() != before) {
                items = NonNullList.withSize(type() == null ? 0 : type().slots(), ItemStack.EMPTY);
                mode = 0;
                fuel = fuelTotal = experience = 0;
                java.util.Arrays.fill(progress, 0);
            }
        }

        /** Se o que há dentro ainda cabe em outro chip, ou em nenhum. O filtro só guarda lembretes, que podem sumir. */
        private boolean fits(ItemStack other) {
            if (type() == ChipType.FILTER || items.stream().allMatch(ItemStack::isEmpty)) {
                return true;
            }
            if (!(other.getItem() instanceof ChipItem next) || next.type() != type()) {
                return false;
            }
            for (int i = 0; type() == ChipType.FURNACE && i < items.size(); i++) {
                if (i > 0 && (i - 1) % ChipType.FURNACE_LANES >= next.level() && !items.get(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }
    }

    final List<ItemStack> items = new ArrayList<>();
    final List<Module> modules = Stream.generate(Module::new).limit(MAX_CHIPS).toList();
    private int rows;
    private int chips;
    /** 0 não organiza, 1 por tipo e 2 por nome. */
    int sort;
    /** A aba aberta, ou -1. */
    int tab = -1;

    /** Ajusta ao item, que pode ter sido melhorado na bancada de ferraria. */
    void fit(BackpackItem item) {
        rows = item.rows();
        chips = item.chips();
        while (items.size() < size()) {
            items.add(ItemStack.EMPTY);
        }
    }

    public int size() {
        return size(-1, ItemStack.EMPTY);
    }

    public int multiplier() {
        return multiplier(-1, ItemStack.EMPTY);
    }

    int chips() {
        return chips;
    }

    /** O tamanho se o espaço de chip {@code index} tivesse {@code instead}. */
    private int size(int index, ItemStack instead) {
        return rows * 9 + sum(ChipType.SLOTS, index, instead, ChipType::extraSlots);
    }

    private int multiplier(int index, ItemStack instead) {
        return 1 + sum(ChipType.STACK, index, instead, level -> level);
    }

    int sum(ChipType type, java.util.function.IntUnaryOperator value) {
        return sum(type, -1, ItemStack.EMPTY, value);
    }

    private int sum(ChipType type, int index, ItemStack instead, java.util.function.IntUnaryOperator value) {
        int sum = 0;
        for (int i = 0; i < chips; i++) {
            ItemStack chip = i == index ? instead : modules.get(i).chip;
            if (ChipItem.is(chip, type)) {
                sum += value.applyAsInt(((ChipItem) chip.getItem()).level());
            }
        }
        return sum;
    }

    /** O nível do melhor chip deste tipo, ou 0. */
    int best(ChipType type) {
        return modules.stream().filter(module -> module.type() == type).mapToInt(Module::level).max().orElse(0);
    }

    public boolean has(ChipType type) {
        return best(type) > 0;
    }

    /** Se dá para tirar o chip deste espaço, ou trocá-lo por outro, sem que nada fique sem lugar. */
    boolean canReplace(int index, ItemStack other) {
        Module module = modules.get(index);
        if (!(other.getItem() instanceof ChipItem)) {
            other = ItemStack.EMPTY;
        }
        int size = size(index, other);
        int multiplier = multiplier(index, other);
        if (!module.fits(other) || packed(size, multiplier) == null) {
            return false;
        }
        for (Module each : modules) {
            // A pilha dentro dos outros chips também depende do limite.
            if (each.items.stream().anyMatch(stack -> stack.getCount() > limit(stack, multiplier))) {
                return false;
            }
        }
        return true;
    }

    void setChip(int index, ItemStack chip) {
        modules.get(index).set(chip);
        List<ItemStack> packed = packed(size(), multiplier());
        if (packed != null) {
            items.clear();
            items.addAll(packed);
        }
        // Se não coubesse, o que sobra continuaria guardado além do fim, em vez de sumir.
        while (items.size() < size()) {
            items.add(ItemStack.EMPTY);
        }
    }

    /** Os itens em outro tamanho e outro limite por espaço, mexendo só no que não cabe onde está; {@code null} se faltar lugar. */
    private List<ItemStack> packed(int size, int multiplier) {
        List<ItemStack> packed = new ArrayList<>(java.util.Collections.nCopies(size, ItemStack.EMPTY));
        List<ItemStack> homeless = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            stack = stack.copy();
            if (i < size) {
                packed.set(i, stack.split(limit(stack, multiplier)));
            }
            if (!stack.isEmpty()) {
                homeless.add(stack);
            }
        }
        for (ItemStack stack : homeless) {
            insert(packed, size, multiplier, stack);
            if (!stack.isEmpty()) {
                return null;
            }
        }
        return packed;
    }

    static int limit(ItemStack stack, int multiplier) {
        return stack.getMaxStackSize() * multiplier;
    }

    /** Guarda o que couber e deixa o resto em {@code stack}. */
    private static void insert(List<ItemStack> into, int size, int multiplier, ItemStack stack) {
        int limit = limit(stack, multiplier);
        for (int i = 0; i < size && !stack.isEmpty(); i++) {
            ItemStack there = into.get(i);
            if (there.getCount() < limit && ItemStack.isSameItemSameComponents(there, stack)) {
                int moved = Math.min(stack.getCount(), limit - there.getCount());
                there.grow(moved);
                stack.shrink(moved);
            }
        }
        for (int i = 0; i < size && !stack.isEmpty(); i++) {
            if (into.get(i).isEmpty()) {
                into.set(i, stack.split(limit));
            }
        }
    }

    /** Guarda o que couber e deixa o resto em {@code stack}. */
    void insert(ItemStack stack) {
        if (stack.canFitInsideContainerItems()) {
            insert(items, size(), multiplier(), stack);
        }
    }

    boolean hasRoom(ItemStack stack) {
        int limit = limit(stack, multiplier());
        return stack.canFitInsideContainerItems() && items.stream().anyMatch(there -> there.isEmpty()
                || there.getCount() < limit && ItemStack.isSameItemSameComponents(there, stack));
    }

    boolean contains(ItemStack stack) {
        return items.stream().anyMatch(there -> ItemStack.isSameItem(there, stack));
    }

    /** Tira até {@code count} do primeiro item que servir, começando pelo fim. */
    ItemStack take(Predicate<ItemStack> wanted, int count) {
        ItemStack taken = ItemStack.EMPTY;
        for (int i = items.size() - 1; i >= 0 && taken.getCount() < count; i--) {
            ItemStack there = items.get(i);
            if (there.isEmpty() || (taken.isEmpty() ? !wanted.test(there) : !ItemStack.isSameItemSameComponents(taken, there))) {
                continue;
            }
            if (taken.isEmpty()) {
                count = Math.min(count, there.getMaxStackSize());
                taken = there.split(count);
            } else {
                int moved = Math.min(count - taken.getCount(), there.getCount());
                there.shrink(moved);
                taken.grow(moved);
            }
            if (there.isEmpty()) {
                items.set(i, ItemStack.EMPTY);
            }
        }
        return taken;
    }

    /** Junta pilhas iguais e põe tudo na ordem pedida. */
    void sort(ToIntFunction<ItemStack> order) {
        var totals = new Object2IntLinkedOpenCustomHashMap<ItemStack>(ItemStackLinkedSet.TYPE_AND_TAG);
        items.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> totals.addTo(stack.copyWithCount(1), stack.getCount()));
        List<ItemStack> sorted = new ArrayList<>();
        int multiplier = multiplier();
        totals.object2IntEntrySet().stream().sorted(Comparator.comparingInt(entry -> order.applyAsInt(entry.getKey()))).forEach(entry -> {
            for (int left = entry.getIntValue(); left > 0; left -= limit(entry.getKey(), multiplier)) {
                sorted.add(entry.getKey().copyWithCount(Math.min(left, limit(entry.getKey(), multiplier))));
            }
        });
        for (int i = 0; i < items.size(); i++) {
            items.set(i, i < sorted.size() ? sorted.get(i) : ItemStack.EMPTY);
        }
    }

    /** Tudo o que cai se a mochila for destruída, em pilhas do tamanho normal. */
    List<ItemStack> spill() {
        List<ItemStack> all = new ArrayList<>(items);
        for (Module module : modules) {
            all.add(module.chip);
            if (module.type() != ChipType.FILTER) {
                all.addAll(module.items);
            }
            module.set(ItemStack.EMPTY);
        }
        items.replaceAll(stack -> ItemStack.EMPTY);
        List<ItemStack> spilled = new ArrayList<>();
        for (ItemStack stack : all) {
            while (!stack.isEmpty()) {
                spilled.add(stack.split(stack.getMaxStackSize()));
            }
        }
        return spilled;
    }

    /** O que está pronto para usar: os itens guardados e as saídas das fornalhas, mas não o que ainda vai assar, a comida e as curas. */
    List<ItemStack> ready() {
        List<ItemStack> ready = new ArrayList<>(items);
        for (Module module : modules) {
            if (module.type() == ChipType.FURNACE) {
                ready.addAll(module.items.subList(1 + ChipType.FURNACE_LANES, module.items.size()));
            }
        }
        ready.removeIf(ItemStack::isEmpty);
        return ready;
    }

    /** Troca as pilhas que acabaram por espaços vazios. */
    void tidy() {
        items.replaceAll(stack -> stack.isEmpty() ? ItemStack.EMPTY : stack);
        modules.forEach(module -> module.items.replaceAll(stack -> stack.isEmpty() ? ItemStack.EMPTY : stack));
    }

    /** Todas as pilhas de verdade, sem os lembretes do filtro. */
    public List<ItemStack> everything() {
        List<ItemStack> all = new ArrayList<>(items);
        for (Module module : modules) {
            all.add(module.chip);
            if (module.type() != ChipType.FILTER) {
                all.addAll(module.items);
            }
        }
        all.removeIf(ItemStack::isEmpty);
        return all;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("sort", sort);
        tag.putInt("tab", tab);
        tag.put("items", write(items, registries));
        ListTag saved = new ListTag();
        for (Module module : modules) {
            CompoundTag each = new CompoundTag();
            if (!module.chip.isEmpty()) {
                each.put("chip", module.chip.save(registries));
                each.put("items", write(module.items, registries));
                each.putInt("mode", module.mode);
                each.putFloat("fuel", module.fuel);
                each.putFloat("fuel_total", module.fuelTotal);
                each.putFloat("experience", module.experience);
                for (int i = 0; i < module.progress.length; i++) {
                    if (module.progress[i] > 0) {
                        each.putFloat("progress_" + i, module.progress[i]);
                    }
                }
            }
            saved.add(each);
        }
        tag.put("chips", saved);
        return tag;
    }

    public static Backpack load(CompoundTag tag, HolderLookup.Provider registries) {
        Backpack backpack = new Backpack();
        backpack.sort = tag.getInt("sort");
        backpack.tab = tag.getInt("tab");
        read(tag.getList("items", Tag.TAG_COMPOUND), backpack.items, registries);
        ListTag saved = tag.getList("chips", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(saved.size(), MAX_CHIPS); i++) {
            CompoundTag each = saved.getCompound(i);
            Module module = backpack.modules.get(i);
            module.set(ItemStack.parseOptional(registries, each.getCompound("chip")));
            if (module.type() != null) {
                List<ItemStack> inside = new ArrayList<>();
                read(each.getList("items", Tag.TAG_COMPOUND), inside, registries);
                for (int slot = 0; slot < Math.min(inside.size(), module.items.size()); slot++) {
                    module.items.set(slot, inside.get(slot));
                }
                module.mode = each.getInt("mode");
                module.fuel = each.getFloat("fuel");
                module.fuelTotal = each.getFloat("fuel_total");
                module.experience = each.getFloat("experience");
                for (int lane = 0; lane < module.progress.length; lane++) {
                    module.progress[lane] = each.getFloat("progress_" + lane);
                }
            }
        }
        return backpack;
    }

    /** O jogo só salva pilhas de até 99, então a quantidade vai à parte. */
    private static ListTag write(List<ItemStack> items, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty()) {
                CompoundTag tag = new CompoundTag();
                tag.putInt("slot", i);
                tag.putInt("count", items.get(i).getCount());
                tag.put("item", items.get(i).copyWithCount(1).save(registries));
                list.add(tag);
            }
        }
        return list;
    }

    private static void read(ListTag list, List<ItemStack> into, HolderLookup.Provider registries) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            int slot = tag.getInt("slot");
            while (into.size() <= slot) {
                into.add(ItemStack.EMPTY);
            }
            into.set(slot, ItemStack.parseOptional(registries, tag.getCompound("item")).copyWithCount(tag.getInt("count")));
        }
    }
}
