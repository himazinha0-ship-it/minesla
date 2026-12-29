package dev.minesla.rpg.backpack;

import dev.minesla.rpg.network.BackpackRecipesPayload;
import dev.minesla.rpg.registry.ModMenus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela da mochila. Os espaços mexem direto no conteúdo guardado, e a mochila aberta não sai do lugar: assim o conteúdo nunca existe
 * em dois lugares nem se perde se o jogo cair. A ordem dos espaços é: mochila, chips, inventário e aba aberta. Quando um chip muda o
 * tamanho ou outra aba é escolhida, a tela é aberta de novo com a forma nova.
 */
public final class BackpackMenu extends AbstractContainerMenu {
    /** Botões da tela, enviados pelo pacote de botão do próprio jogo. */
    public static final int PREVIOUS = 0;
    public static final int NEXT = 1;
    public static final int CLOSE_TAB = 2;
    /** Troca o modo do filtro aberto. */
    public static final int FILTER_MODE = 3;
    /** Mais o número do espaço de chip. */
    public static final int OPEN_TAB = 10;

    private static final int INVENTORY = 36;
    /** Em porcentagem: combustível e o progresso de cada entrada. */
    private static final int DATA = 1 + ChipType.FURNACE_LANES;

    /**
     * A forma da tela, que o cliente precisa saber antes de criar os espaços.
     *
     * @param tab   o espaço de chip da aba aberta, ou -1
     * @param fresh se acabou de ser aberta pelo jogador, e não refeita
     */
    public record Opening(int slot, int size, int multiplier, int chips, int tab, int tabType, int tabLevel, int sort, boolean fresh) {
        static final StreamCodec<FriendlyByteBuf, Opening> STREAM_CODEC = StreamCodec.of((buffer, opening) -> {
            buffer.writeVarInt(opening.slot).writeVarInt(opening.size).writeVarInt(opening.multiplier).writeVarInt(opening.chips);
            buffer.writeVarInt(opening.tab).writeVarInt(opening.tabType).writeVarInt(opening.tabLevel).writeVarInt(opening.sort);
            buffer.writeBoolean(opening.fresh);
        }, buffer -> new Opening(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean()));

        static Opening of(Backpack backpack, int slot, boolean fresh) {
            ChipType type = backpack.tab < 0 || backpack.tab >= backpack.chips() ? null : backpack.modules.get(backpack.tab).type();
            boolean open = type != null && type.hasTab();
            return new Opening(slot, backpack.size(), backpack.multiplier(), backpack.chips(), open ? backpack.tab : -1, open ? type.ordinal() : 0,
                    open ? backpack.modules.get(backpack.tab).level() : 0, backpack.has(ChipType.SORT) ? backpack.sort : 0, fresh);
        }

        ChipType type() {
            return tab < 0 ? null : ChipType.values()[tabType];
        }
    }

    private final Inventory inventory;
    private final Opening opening;
    private final ItemStack stack;
    /** Só no servidor. */
    private final Backpack backpack;
    private final Backpack.Module module;
    private final int chipsStart;
    private final int inventoryStart;
    private final int tabStart;
    private final ContainerData data;
    private TransientCraftingContainer grid;
    private final ResultContainer result = new ResultContainer();
    private Crafting crafting;
    /** O item que entraria no lugar de um chip neste clique. */
    private ItemStack incoming = ItemStack.EMPTY;

    public BackpackMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, Opening.STREAM_CODEC.decode(buffer), null);
    }

    BackpackMenu(int id, Inventory inventory, Opening opening, Backpack backpack) {
        super(ModMenus.BACKPACK.get(), id);
        this.inventory = inventory;
        this.opening = opening;
        this.backpack = backpack;
        stack = inventory.getItem(opening.slot);
        module = backpack == null || opening.tab < 0 ? null : backpack.modules.get(opening.tab);
        Shelf store = new Shelf(backpack == null ? blank(opening.size) : backpack.items, this::changed);
        for (int i = 0; i < opening.size; i++) {
            addSlot(new BackpackSlots.Deep(store, i, opening.multiplier));
        }
        chipsStart = opening.size;
        List<ItemStack> chips = blank(opening.chips);
        if (backpack != null) {
            for (int i = 0; i < opening.chips; i++) {
                chips.set(i, backpack.modules.get(i).chip);
            }
        }
        Shelf rack = new Shelf(chips, () -> {});
        for (int i = 0; i < opening.chips; i++) {
            addSlot(new ChipSlot(rack, i));
        }
        inventoryStart = slots.size();
        for (int i = 0; i < INVENTORY; i++) {
            addSlot(inventorySlot(i < 27 ? 9 + i : i - 27));
        }
        tabStart = slots.size();
        if (opening.tab >= 0) {
            addTab();
        }
        data = backpack == null || opening.type() != ChipType.FURNACE ? new SimpleContainerData(DATA) : new FurnaceData();
        addDataSlots(data);
    }

    private static NonNullList<ItemStack> blank(int size) {
        return NonNullList.withSize(size, ItemStack.EMPTY);
    }

    private void addTab() {
        ChipType type = opening.type();
        Player player = inventory.player;
        NonNullList<ItemStack> inside = module == null ? blank(type.slots()) : module.items;
        Shelf shelf = new Shelf(inside, this::changed);
        int open = ChipType.open(type, opening.tabLevel);
        switch (type) {
            case FURNACE -> {
                addSlot(new BackpackSlots.Fuel(shelf, opening.multiplier));
                for (int i = 0; i < open; i++) {
                    addSlot(new BackpackSlots.Input(shelf, 1 + i, opening.multiplier, type, player.level()));
                }
                for (int i = 0; i < open; i++) {
                    addSlot(new BackpackSlots.Output(shelf, 1 + ChipType.FURNACE_LANES + i, opening.multiplier, this::payExperience));
                }
            }
            case CRAFT -> {
                grid = new TransientCraftingContainer(this, 3, 3, inside);
                addSlot(new Result(player));
                for (int i = 0; i < 9; i++) {
                    addSlot(new Slot(grid, i, 0, 0));
                }
                if (player instanceof ServerPlayer server) {
                    crafting = new Crafting(server, backpack, grid);
                    updateResult();
                }
            }
            case FILTER -> {
                for (int i = 0; i < open; i++) {
                    addSlot(new BackpackSlots.Ghost(shelf, i));
                }
            }
            default -> {
                for (int i = 0; i < open; i++) {
                    addSlot(new BackpackSlots.Input(shelf, i, opening.multiplier, type, player.level()));
                }
            }
        }
    }

    private Slot inventorySlot(int slot) {
        boolean free = slot != opening.slot;
        return new Slot(inventory, slot, 0, 0) {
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

    /** Um espaço de chip. O servidor recusa tirar o que deixaria itens sem lugar. */
    private final class ChipSlot extends Slot {
        ChipSlot(Container container, int index) {
            super(container, index, 0, 0);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof ChipItem;
        }

        @Override
        public boolean mayPickup(Player player) {
            return backpack == null || getItem().isEmpty() || backpack.canReplace(getContainerSlot(), incoming);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            if (backpack != null && getItem() != backpack.modules.get(getContainerSlot()).chip) {
                backpack.setChip(getContainerSlot(), getItem());
                changed();
            }
        }
    }

    /** O resultado da bancada. Depois de pegar, a grade se completa com o que houver por perto. */
    private final class Result extends ResultSlot {
        Result(Player player) {
            super(player, grid, result, 0, 0, 0);
        }

        @Override
        public void onTake(Player player, ItemStack taken) {
            List<ItemStack> before = grid.getItems().stream().map(ItemStack::copy).toList();
            super.onTake(player, taken);
            if (crafting != null) {
                crafting.refill(before);
            }
        }
    }

    private final class FurnaceData implements ContainerData {
        @Override
        public int get(int index) {
            if (index == 0) {
                return module.fuelTotal <= 0 || module.fuel <= 0 ? 0 : Math.max(1, Math.round(100 * module.fuel / module.fuelTotal));
            }
            var recipe = module.lastRecipe.get(index - 1);
            return recipe == null ? 0 : Math.min(100, Math.round(100 * module.progress[index - 1] / Math.max(1, recipe.value().getCookingTime())));
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA;
        }
    }

    public Opening opening() {
        return opening;
    }

    /** O espaço da mochila aberta. */
    public int backpackSlot() {
        return opening.slot;
    }

    public int size() {
        return opening.size;
    }

    public int chipsStart() {
        return chipsStart;
    }

    public int inventoryStart() {
        return inventoryStart;
    }

    public int tabStart() {
        return tabStart;
    }

    /** O tipo da aba aberta, ou {@code null}. */
    public ChipType tab() {
        return opening.type();
    }

    /** Porcentagem do combustível (0) ou de uma entrada da fornalha (1 em diante). */
    public int progress(int index) {
        return data.get(index);
    }

    /** O espaço da mochila para onde a seta leva, dando a volta no fim. É a própria se não houver outra. */
    public int neighbor(int button) {
        List<Integer> slots = BackpackItem.slots(inventory);
        int index = slots.indexOf(opening.slot);
        return index < 0 ? opening.slot : slots.get(Math.floorMod(index + (button == NEXT ? 1 : -1), slots.size()));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer server) || !stillValid(player)) {
            return false;
        }
        if (button == PREVIOUS || button == NEXT) {
            int slot = neighbor(button);
            if (slot == opening.slot) {
                return false;
            }
            BackpackItem.switchTo(server, slot);
            return true;
        }
        if (button == FILTER_MODE && tab() == ChipType.FILTER && module.type() == ChipType.FILTER) {
            module.mode = (module.mode + 1) % 3;
            changed();
            return true;
        }
        int tab = button - OPEN_TAB;
        if (button == CLOSE_TAB || tab >= 0 && tab < opening.chips && backpack.modules.get(tab).type() != null && backpack.modules.get(tab).type().hasTab()) {
            backpack.tab = button == CLOSE_TAB ? -1 : tab;
            changed();
            BackpackItem.reopen(server, opening.slot);
            return true;
        }
        return false;
    }

    /** O modo do filtro viaja no lugar do progresso, que ele não usa. */
    @Override
    public void broadcastChanges() {
        if (module != null && tab() == ChipType.FILTER) {
            data.set(0, module.mode);
        }
        super.broadcastChanges();
    }

    private void changed() {
        if (inventory.player instanceof ServerPlayer player) {
            Backpacks.of(player.server).setDirty();
        }
    }

    /** Chamado a cada tick no servidor. Refaz a tela se ela não servir mais, e atualiza a lista de receitas. */
    void tick(ServerPlayer player) {
        if (!stillValid(player)) {
            return;
        }
        if (!Opening.of(backpack, opening.slot, opening.fresh).equals(opening)) {
            BackpackItem.reopen(player, opening.slot);
        } else if (crafting != null && player.tickCount % 10 == 0) {
            List<ResourceLocation> possible = crafting.possible();
            if (possible != null) {
                PacketDistributor.sendToPlayer(player, new BackpackRecipesPayload(containerId, possible));
            }
        }
    }

    /** Põe os ingredientes de uma receita na grade. */
    public void placeRecipe(ResourceLocation recipe, boolean all) {
        if (crafting != null && stillValid(inventory.player)) {
            crafting.place(recipe, all);
            changed();
            broadcastChanges();
        }
    }

    /** Organiza na ordem que o cliente mandou, porque só ele sabe os nomes no idioma do jogador. */
    public void sort(int mode, List<Item> order) {
        if (backpack == null || !stillValid(inventory.player) || !backpack.has(ChipType.SORT) || mode < 1 || mode > 2) {
            return;
        }
        backpack.sort = mode;
        var places = new java.util.HashMap<Item, Integer>();
        order.forEach(item -> places.putIfAbsent(item, places.size()));
        backpack.sort(stack -> places.getOrDefault(stack.getItem(), Integer.MAX_VALUE));
        changed();
        broadcastChanges();
    }

    private void payExperience() {
        if (module != null && inventory.player instanceof ServerPlayer player) {
            // A folga cobre as somas de 0,7 e 0,35, que nunca dão um número exato.
            int whole = (int) (module.experience + 0.01F);
            if (whole > 0) {
                module.experience = Math.max(0, module.experience - whole);
                player.giveExperiencePoints(whole);
            }
        }
    }

    @Override
    public void slotsChanged(Container container) {
        if (container == grid) {
            changed();
            updateResult();
        }
    }

    private void updateResult() {
        if (!(inventory.player instanceof ServerPlayer player)) {
            return;
        }
        CraftingInput input = grid.asCraftInput();
        ItemStack made = player.level().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, player.level())
                .filter(recipe -> result.setRecipeUsed(player.level(), player, recipe))
                .map(recipe -> recipe.value().assemble(input, player.registryAccess())).orElse(ItemStack.EMPTY);
        result.setItem(0, made.isItemEnabled(player.level().enabledFeatures()) ? made : ItemStack.EMPTY);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot slot) {
        return !(slot instanceof ChipSlot) && !(slot instanceof ResultSlot) && !(slot instanceof BackpackSlots.Ghost);
    }

    @Override
    public void clicked(int index, int button, ClickType type, Player player) {
        // As teclas 1 a 9 e F trocariam a mochila aberta de lugar.
        if (type == ClickType.SWAP && button == opening.slot || !stillValid(player)) {
            return;
        }
        Slot slot = index >= 0 && index < slots.size() ? slots.get(index) : null;
        if (slot instanceof BackpackSlots.Ghost) {
            if (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE) {
                slot.set(getCarried().copyWithCount(1));
            }
            return;
        }
        if (type == ClickType.SWAP && slot instanceof BackpackSlots.Deep && slot.getItem().getCount() > slot.getItem().getMaxStackSize()) {
            // A tecla de número tira uma pilha normal, e só para um espaço vazio.
            if (inventory.getItem(button).isEmpty()) {
                ItemStack taken = slot.safeTake(Integer.MAX_VALUE, Integer.MAX_VALUE, player);
                inventory.setItem(button, taken);
            }
            return;
        }
        incoming = switch (type) {
            case PICKUP -> getCarried();
            case SWAP -> inventory.getItem(button);
            default -> ItemStack.EMPTY;
        };
        super.clicked(index, button, type, player);
        incoming = ItemStack.EMPTY;
        // Alguns cliques mudam a pilha sem avisar o recipiente.
        changed();
    }

    /** Um clique com Shift leva uma pilha só, porque um espaço pode ter centenas. Sempre devolve vazio, para o jogo não repetir. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        if (slot instanceof ResultSlot) {
            if (player instanceof ServerPlayer) {
                craftStack(player, slot);
            }
            return ItemStack.EMPTY;
        }
        ItemStack there = slot.getItem();
        ItemStack moving = there.copyWithCount(Math.min(there.getCount(), there.getMaxStackSize()));
        int count = moving.getCount();
        if (index >= inventoryStart && index < tabStart) {
            if (moving.getItem() instanceof ChipItem) {
                fill(moving, chipsStart, inventoryStart, false);
            }
            if (tab() != null && tab() != ChipType.CRAFT && tab() != ChipType.FILTER) {
                fill(moving, tabStart, slots.size(), false);
            }
            fill(moving, 0, opening.size, false);
        } else {
            if (index >= tabStart) {
                fill(moving, 0, opening.size, false);
            }
            fill(moving, inventoryStart, tabStart, true);
        }
        int moved = count - moving.getCount();
        if (moved > 0) {
            ItemStack taken = there.copyWithCount(moved);
            if (moved == there.getCount()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                there.shrink(moved);
                slot.setChanged();
            }
            slot.onTake(player, taken);
        }
        return ItemStack.EMPTY;
    }

    /** Repete a receita até encher uma pilha ou acabarem os ingredientes. */
    private void craftStack(Player player, Slot slot) {
        ItemStack first = slot.getItem().copy();
        for (int made = 0; made + first.getCount() <= first.getMaxStackSize() && ItemStack.isSameItemSameComponents(first, slot.getItem()); made += first.getCount()) {
            ItemStack one = slot.getItem().copy();
            slot.remove(one.getCount());
            slot.onTake(player, one);
            fill(one, inventoryStart, tabStart, true);
            fill(one, 0, opening.size, false);
            if (!one.isEmpty()) {
                player.drop(one, false);
                return;
            }
        }
    }

    /** Como o {@code moveItemStackTo} do jogo, mas respeita os espaços de várias pilhas. */
    private void fill(ItemStack stack, int from, int to, boolean backwards) {
        List<Slot> targets = new ArrayList<>(slots.subList(from, to));
        if (backwards) {
            Collections.reverse(targets);
        }
        for (Slot slot : targets) {
            ItemStack there = slot.getItem();
            if (stack.isEmpty()) {
                return;
            }
            int room = slot.getMaxStackSize(stack) - there.getCount();
            if (room > 0 && !there.isEmpty() && ItemStack.isSameItemSameComponents(there, stack) && slot.mayPlace(stack)) {
                int moved = Math.min(room, stack.getCount());
                there.grow(moved);
                stack.shrink(moved);
                slot.setChanged();
            }
        }
        for (Slot slot : targets) {
            if (stack.isEmpty()) {
                return;
            }
            if (!slot.hasItem() && slot.mayPlace(stack)) {
                slot.setByPlayer(stack.split(slot.getMaxStackSize(stack)));
            }
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (backpack != null && stack.getItem() instanceof BackpackItem) {
            Backpacks.summarize(stack, backpack);
        }
    }

    /** Fecha se a mochila sumiu ou foi trocada por outra. */
    @Override
    public boolean stillValid(Player player) {
        return player.level().isClientSide || player.isAlive() && !stack.isEmpty() && inventory.getItem(opening.slot) == stack;
    }
}
