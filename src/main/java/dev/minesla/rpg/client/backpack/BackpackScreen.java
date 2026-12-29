package dev.minesla.rpg.client.backpack;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.minesla.rpg.backpack.BackpackItem;
import dev.minesla.rpg.backpack.BackpackMenu;
import dev.minesla.rpg.backpack.BackpackSlots;
import dev.minesla.rpg.backpack.ChipItem;
import dev.minesla.rpg.backpack.ChipType;
import dev.minesla.rpg.mixin.SlotAccess;
import dev.minesla.rpg.network.BackpackCraftPayload;
import dev.minesla.rpg.network.BackpackRecipesPayload;
import dev.minesla.rpg.network.BackpackSortPayload;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * A mochila usa o desenho dos baús do jogo, que packs de textura já sabem trocar. Em cima fica a faixa das setas e da busca; à esquerda,
 * os chips; à direita, as abas e o painel da aba aberta. A faixa fica sempre na mesma altura, para o mouse não perder a seta ao trocar.
 */
public final class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int STRIP = 20;
    private static final int HEADER = STRIP + 17;
    private static final int CELL = 18;
    private static final int PAD = 7;
    private static final int MAX_ROWS = 6;
    private static final int TABS_PER_COLUMN = 9;
    private static final int RECIPE_ROWS = 5;

    /** Sobrevive quando o servidor refaz a tela da mesma mochila. */
    private static String searched = "";
    private static boolean searching;
    private static int scroll;
    private static int recipeScroll;
    private static List<RecipeHolder<?>> recipes = List.of();
    /** O menu a que a lista de receitas pertence. */
    private static int recipesFrom = -1;

    private record Area(int x, int y, int width, int height) {
        boolean has(double mouseX, double mouseY) {
            return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        }
    }

    private final Inventory inventory;
    private final List<TabButton> tabs = new ArrayList<>();
    private final Map<Item, String> names = new HashMap<>();
    private EditBox search;
    private Button previous;
    private Button next;
    private Button filterMode;
    private Button sortByType;
    private Button sortByName;
    private List<Integer> bags = List.of();
    private List<Slot> matching = List.of();
    private int rows;
    private Area chips = new Area(0, 0, 0, 0);
    private Area panel = new Area(0, 0, 0, 0);
    /** Onde começa a lista de receitas. */
    private int recipesTop;
    private boolean draggingBar;
    private boolean sorted;

    public BackpackScreen(BackpackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.inventory = inventory;
        if (menu.opening().fresh()) {
            searched = "";
            searching = false;
            scroll = recipeScroll = 0;
        }
    }

    public static void onRecipes(BackpackRecipesPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            recipesFrom = payload.menu();
            recipes = new ArrayList<>(payload.recipes().stream().map(id -> minecraft.level.getRecipeManager().byKey(id).orElse(null)).filter(Objects::nonNull).toList());
        }
    }

    /** O que aparece fora da janela, para outras listas (como a do JEI) não ficarem por cima. */
    public List<Rect2i> sideAreas() {
        List<Rect2i> areas = new ArrayList<>();
        areas.add(new Rect2i(chips.x, chips.y, chips.width, chips.height));
        if (menu.tab() != null) {
            areas.add(new Rect2i(panel.x, panel.y, panel.width, panel.height));
        }
        tabs.stream().filter(tab -> tab.visible).forEach(tab -> areas.add(new Rect2i(tab.getX(), tab.getY(), tab.getWidth(), tab.getHeight())));
        return areas;
    }

    /** Se a bancada desta mochila tem tudo para a receita, pela última lista que o servidor mandou. */
    public static boolean canMake(BackpackMenu menu, ResourceLocation recipe) {
        return recipesFrom == menu.containerId && recipes.stream().anyMatch(known -> known.id().equals(recipe));
    }

    @Override
    protected void init() {
        int fits = Mth.clamp((height - STRIP - 114 - 4) / CELL, 3, MAX_ROWS);
        rows = Math.min(fits, totalRows(menu.size()));
        imageHeight = STRIP + 114 + rows * CELL;
        super.init();
        topPos = Math.max(0, (height - STRIP - 114 - fits * CELL) / 2);
        titleLabelY = STRIP + 6;
        inventoryLabelY = imageHeight - 94;

        boolean sorts = false;
        for (int i = 0; i < menu.opening().chips(); i++) {
            sorts |= menu.getSlot(menu.chipsStart() + i).getItem().getItem() instanceof ChipItem chip && chip.type() == ChipType.SORT;
        }
        previous = addRenderableWidget(Button.builder(Component.literal("<"), pressed -> press(BackpackMenu.PREVIOUS)).bounds(leftPos + 4, topPos + 3, 14, 14).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), pressed -> press(BackpackMenu.NEXT)).bounds(leftPos + 46, topPos + 3, 14, 14).build());
        search = addRenderableWidget(new EditBox(font, leftPos + 64, topPos + 4, 108, 12, Component.translatable("gui.minesla.backpack.search")));
        search.setHint(Component.translatable("gui.minesla.backpack.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setMaxLength(40);
        search.setValue(searched);
        search.setResponder(text -> {
            searched = text;
            scroll = recipeScroll = 0;
            arrange();
        });
        if (searching) {
            setFocused(search);
        }
        sortByType = addRenderableWidget(Button.builder(Component.literal("≡"), pressed -> sort(1)).bounds(leftPos + 134, topPos + 3, 18, 14)
                .tooltip(Tooltip.create(Component.translatable("gui.minesla.backpack.sort_type"))).build());
        sortByName = addRenderableWidget(Button.builder(Component.literal("Az"), pressed -> sort(2)).bounds(leftPos + 154, topPos + 3, 18, 14)
                .tooltip(Tooltip.create(Component.translatable("gui.minesla.backpack.sort_name"))).build());
        showSort(sorts);

        int columns = chipColumns();
        chips = new Area(leftPos - columns * CELL - PAD * 2 - 1, topPos + STRIP, columns * CELL + PAD * 2, chipRows() * CELL + PAD * 2);
        for (int i = 0; i < menu.opening().chips(); i++) {
            place(menu.getSlot(menu.chipsStart() + i), chips.x + PAD + i % columns * CELL, chips.y + PAD + i / columns * CELL);
        }
        for (int i = 0; i < 36; i++) {
            place(menu.getSlot(menu.inventoryStart() + i), leftPos + 7 + i % 9 * CELL,
                    topPos + HEADER + rows * CELL + 13 + i / 9 * CELL + (i >= 27 ? 4 : 0));
        }
        tabs.clear();
        for (int i = 0; i < menu.opening().chips(); i++) {
            tabs.add(addRenderableWidget(new TabButton(i)));
        }
        filterMode = addRenderableWidget(Button.builder(Component.empty(), pressed -> press(BackpackMenu.FILTER_MODE)).bounds(0, 0, 3 * CELL, 16).build());
        filterMode.visible = false;
        bags = List.of();
        refresh();
    }

    private void showSort(boolean shown) {
        sortByType.visible = sortByName.visible = shown;
        search.setWidth(shown ? 68 : 108);
    }

    private static int totalRows(int slots) {
        return Mth.positiveCeilDiv(slots, 9);
    }

    private int chipColumns() {
        return menu.opening().chips() > 10 ? 2 : 1;
    }

    private int chipRows() {
        return Mth.positiveCeilDiv(menu.opening().chips(), chipColumns());
    }

    /** Põe o canto da moldura do espaço neste ponto da tela. */
    private void place(Slot slot, int x, int y) {
        ((SlotAccess) slot).minesla$setX(x - leftPos + 1);
        ((SlotAccess) slot).minesla$setY(y - topPos + 1);
    }

    private void press(int button) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        setFocused(null);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        searching = search.isFocused();
        refresh();
        if (!sorted) {
            sorted = true;
            if (menu.opening().fresh() && menu.opening().sort() > 0) {
                sort(menu.opening().sort());
            }
        }
    }

    /** Acompanha o que mudou desde o último tick: mochilas, chips, aba e itens. */
    private void refresh() {
        List<Integer> now = BackpackItem.slots(inventory);
        if (!now.equals(bags)) {
            bags = now;
            previous.visible = next.visible = bags.size() > 1;
            previous.setTooltip(Tooltip.create(inventory.getItem(menu.neighbor(BackpackMenu.PREVIOUS)).getHoverName()));
            next.setTooltip(Tooltip.create(inventory.getItem(menu.neighbor(BackpackMenu.NEXT)).getHoverName()));
        }
        boolean sorts = false;
        int shown = 0;
        for (TabButton tab : tabs) {
            ItemStack chip = tab.chip();
            sorts |= chip.getItem() instanceof ChipItem item && item.type() == ChipType.SORT;
            tab.visible = chip.getItem() instanceof ChipItem item && item.type().hasTab();
            if (tab.visible) {
                tab.setX(leftPos + imageWidth + 2 + shown / TABS_PER_COLUMN * 21);
                tab.setY(topPos + STRIP + shown % TABS_PER_COLUMN * 21);
                tab.setTooltip(Tooltip.create(chip.getHoverName()));
                shown++;
            }
        }
        showSort(sorts);
        layPanel(leftPos + imageWidth + 3 + Mth.positiveCeilDiv(shown, TABS_PER_COLUMN) * 21);
        arrange();
    }

    private void layPanel(int x) {
        ChipType type = menu.tab();
        filterMode.visible = type == ChipType.FILTER;
        if (type == null) {
            panel = new Area(0, 0, 0, 0);
            return;
        }
        int y = topPos + STRIP;
        int left = x + PAD;
        int top = y + PAD;
        int count = menu.slots.size() - menu.tabStart();
        int bottom;
        switch (type) {
            case FURNACE -> {
                int lanes = (count - 1) / 2;
                int half = Mth.positiveCeilDiv(lanes, 3) * CELL;
                grid(1, lanes, left, top);
                place(menu.getSlot(menu.tabStart()), left, top + half + 3);
                grid(1 + lanes, lanes, left, top + half + CELL + 6);
                bottom = top + half * 2 + CELL + 6;
            }
            case CRAFT -> {
                grid(1, 9, left, top);
                place(menu.getSlot(menu.tabStart()), left + CELL, top + 3 * CELL + 5);
                recipesTop = top + 4 * CELL + 11;
                bottom = recipesTop + RECIPE_ROWS * CELL;
            }
            case FILTER -> {
                filterMode.setPosition(left, top);
                int mode = Mth.clamp(menu.progress(0), 0, 2);
                filterMode.setMessage(Component.translatable("gui.minesla.backpack.filter." + mode));
                filterMode.setTooltip(Tooltip.create(Component.translatable("gui.minesla.backpack.filter." + mode + ".desc")));
                grid(0, count, left, top + 20);
                bottom = top + 20 + Mth.positiveCeilDiv(count, 3) * CELL;
            }
            default -> {
                grid(0, count, left, top);
                bottom = top + Mth.positiveCeilDiv(count, 3) * CELL;
            }
        }
        panel = new Area(x, y, 3 * CELL + PAD * 2, bottom + PAD - y);
    }

    private void grid(int from, int count, int x, int y) {
        for (int i = 0; i < count; i++) {
            place(menu.getSlot(menu.tabStart() + from + i), x + i % 3 * CELL, y + i / 3 * CELL);
        }
    }

    /** Escolhe os espaços da mochila que aparecem, conforme a busca e a rolagem. */
    private void arrange() {
        List<Slot> all = menu.slots.subList(0, menu.size());
        String wanted = plain(searched.strip());
        matching = wanted.isEmpty() ? all : all.stream().filter(slot -> slot.hasItem() && matches(slot.getItem(), wanted)).toList();
        scroll = Mth.clamp(scroll, 0, Math.max(0, totalRows(matching.size()) - rows));
        all.forEach(slot -> ((BackpackSlots.Deep) slot).shown = false);
        for (int i = scroll * 9; i < Math.min(matching.size(), (scroll + rows) * 9); i++) {
            Slot slot = matching.get(i);
            ((BackpackSlots.Deep) slot).shown = true;
            place(slot, leftPos + 7 + i % 9 * CELL, topPos + HEADER + (i / 9 - scroll) * CELL);
        }
    }

    /** Pelo nome do tipo do item, guardado, e pelo nome dado na bigorna. */
    private boolean matches(ItemStack stack, String wanted) {
        return names.computeIfAbsent(stack.getItem(), item -> plain(item.getDescription().getString())).contains(wanted)
                || plain(stack.getHoverName().getString()).contains(wanted);
    }

    /** Sem acentos nem maiúsculas. */
    private static String plain(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private void sort(int mode) {
        List<Item> items = new ArrayList<>(menu.slots.subList(0, menu.size()).stream().map(slot -> slot.getItem().getItem()).distinct().toList());
        Comparator<Item> byName = Comparator.comparing(item -> item.getDescription().getString(), Collator.getInstance());
        if (mode == 1) {
            Map<Item, Integer> places = categories();
            items.sort(Comparator.<Item>comparingInt(item -> places.getOrDefault(item, Integer.MAX_VALUE)).thenComparing(byName));
        } else {
            items.sort(byName);
        }
        PacketDistributor.sendToServer(new BackpackSortPayload(menu.containerId, mode, items));
        setFocused(null);
    }

    /** A ordem das abas do criativo, que já separa blocos, ferramentas, comidas e o resto. */
    private Map<Item, Integer> categories() {
        CreativeModeTabs.tryRebuildTabContents(minecraft.level.enabledFeatures(), false, minecraft.level.registryAccess());
        Map<Item, Integer> places = new HashMap<>();
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            if (tab.getType() == CreativeModeTab.Type.CATEGORY) {
                tab.getDisplayItems().forEach(stack -> places.putIfAbsent(stack.getItem(), places.size()));
            }
        }
        return places;
    }

    private List<RecipeHolder<?>> shownRecipes() {
        if (recipesFrom != menu.containerId) {
            return List.of();
        }
        String wanted = plain(searched.strip());
        return wanted.isEmpty() ? recipes : recipes.stream().filter(recipe -> matches(made(recipe), wanted)).toList();
    }

    private ItemStack made(RecipeHolder<?> recipe) {
        return recipe.value().getResultItem(minecraft.level.registryAccess());
    }

    /** A receita sob o mouse, ou {@code null}. */
    private RecipeHolder<?> recipeAt(double mouseX, double mouseY) {
        if (menu.tab() != ChipType.CRAFT) {
            return null;
        }
        int column = Mth.floor((mouseX - panel.x - PAD) / CELL);
        int row = Mth.floor((mouseY - recipesTop) / CELL);
        int index = (recipeScroll + row) * 3 + column;
        List<RecipeHolder<?>> shown = shownRecipes();
        return column >= 0 && column < 3 && row >= 0 && row < RECIPE_ROWS && index < shown.size() ? shown.get(index) : null;
    }

    private boolean hasBar() {
        return totalRows(matching.size()) > rows;
    }

    private Area bar() {
        return new Area(leftPos + 169, topPos + HEADER, 6, rows * CELL);
    }

    private void dragBar(double mouseY) {
        int hidden = totalRows(matching.size()) - rows;
        scroll = Mth.clamp((int) Math.round((mouseY - bar().y - 7) / (bar().height - 14) * hidden), 0, Math.max(0, hidden));
        arrange();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (menu.tab() == ChipType.CRAFT && panel.has(mouseX, mouseY)) {
            recipeScroll = Mth.clamp(recipeScroll - (int) Math.signum(scrollY), 0, Math.max(0, Mth.positiveCeilDiv(shownRecipes().size(), 3) - RECIPE_ROWS));
            return true;
        }
        if (hasBar()) {
            scroll -= (int) Math.signum(scrollY);
            arrange();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!search.isMouseOver(mouseX, mouseY)) {
            setFocused(null);
        } else if (button == 1) {
            search.setValue("");
        }
        if (button == 0 && hasBar() && bar().has(mouseX, mouseY)) {
            draggingBar = true;
            dragBar(mouseY);
            return true;
        }
        RecipeHolder<?> recipe = recipeAt(mouseX, mouseY);
        if (recipe != null && menu.getCarried().isEmpty()) {
            PacketDistributor.sendToServer(new BackpackCraftPayload(menu.containerId, recipe.id(), hasShiftDown()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingBar) {
            dragBar(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingBar) {
            draggingBar = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (search.isFocused()) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
                setFocused(null);
            } else {
                // Sem isto, a letra do inventário fecharia a tela no meio da busca.
                search.keyPressed(key, scan, modifiers);
            }
            return true;
        }
        if (bags.size() > 1 && (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT)) {
            press(key == GLFW.GLFW_KEY_LEFT ? BackpackMenu.PREVIOUS : BackpackMenu.NEXT);
            return true;
        }
        if (key == GLFW.GLFW_KEY_F && hasControlDown()) {
            setFocused(search);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Os painéis ficam fora da janela, e soltar um item em cima deles não pode jogá-lo no chão. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, button) && !chips.has(mouseX, mouseY) && !panel.has(mouseX, mouseY)
                && tabs.stream().noneMatch(tab -> tab.isMouseOver(mouseX, mouseY));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        window(graphics, leftPos, topPos, imageWidth, STRIP + 3);
        int slots = rows * CELL + 17;
        graphics.blit(TEXTURE, leftPos, topPos + STRIP, 0, 0, imageWidth, slots);
        graphics.blit(TEXTURE, leftPos, topPos + STRIP + slots, 0, 126, imageWidth, 96);
        for (int i = matching.size(); i < rows * 9; i++) {
            // Fora do tamanho da mochila, ou sem resultado na busca.
            graphics.fill(leftPos + 7 + i % 9 * CELL, topPos + HEADER + i / 9 * CELL, leftPos + 25 + i % 9 * CELL, topPos + HEADER + (i / 9 + 1) * CELL, 0xFFC6C6C6);
        }
        int last = matching.size() - scroll * 9;
        for (int i = last; scroll > 0 && i < rows * 9; i++) {
            graphics.fill(leftPos + 7 + i % 9 * CELL, topPos + HEADER + i / 9 * CELL, leftPos + 25 + i % 9 * CELL, topPos + HEADER + (i / 9 + 1) * CELL, 0xFFC6C6C6);
        }
        if (hasBar()) {
            Area bar = bar();
            graphics.fill(bar.x + 1, bar.y, bar.x + 5, bar.y + bar.height, 0xFF8B8B8B);
            int at = bar.y + Math.round((bar.height - 14F) * scroll / (totalRows(matching.size()) - rows));
            graphics.fill(bar.x + 1, at, bar.x + 5, at + 14, 0xFFF0F0F0);
            graphics.fill(bar.x + 2, at + 1, bar.x + 5, at + 14, 0xFF555555);
            graphics.fill(bar.x + 2, at + 1, bar.x + 4, at + 13, 0xFFC6C6C6);
        }
        window(graphics, chips.x, chips.y, chips.width, chips.height);
        for (int i = 0; i < menu.opening().chips(); i++) {
            well(graphics, menu.getSlot(menu.chipsStart() + i));
        }
        if (menu.tab() != null) {
            window(graphics, panel.x, panel.y, panel.width, panel.height);
            for (int i = menu.tabStart(); i < menu.slots.size(); i++) {
                well(graphics, menu.getSlot(i));
            }
            if (menu.tab() == ChipType.CRAFT) {
                renderRecipes(graphics, mouseX, mouseY);
            }
        }
    }

    private void renderRecipes(GuiGraphics graphics, int mouseX, int mouseY) {
        List<RecipeHolder<?>> shown = shownRecipes();
        recipeScroll = Mth.clamp(recipeScroll, 0, Math.max(0, Mth.positiveCeilDiv(shown.size(), 3) - RECIPE_ROWS));
        int left = panel.x + PAD;
        graphics.fill(left, recipesTop, left + 3 * CELL, recipesTop + RECIPE_ROWS * CELL, 0xFF8B8B8B);
        for (int i = 0; i < 3 * RECIPE_ROWS && recipeScroll * 3 + i < shown.size(); i++) {
            int x = left + i % 3 * CELL + 1;
            int y = recipesTop + i / 3 * CELL + 1;
            if (new Area(x - 1, y - 1, CELL, CELL).has(mouseX, mouseY)) {
                graphics.fill(x - 1, y - 1, x + 17, y + 17, 0x80FFFFFF);
            }
            ItemStack made = made(shown.get(recipeScroll * 3 + i));
            graphics.renderItem(made, x, y);
            graphics.renderItemDecorations(font, made, x, y);
        }
    }

    /** Uma janela cinza com o relevo do jogo. */
    private static void window(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x + 1, y, x + width - 1, y + height, 0xFF000000);
        graphics.fill(x, y + 1, x + width, y + height - 1, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF555555);
        graphics.fill(x + 1, y + 1, x + width - 3, y + height - 3, 0xFFFFFFFF);
        graphics.fill(x + 3, y + 3, x + width - 3, y + height - 3, 0xFFC6C6C6);
    }

    private void well(GuiGraphics graphics, Slot slot) {
        int x = leftPos + slot.x - 1;
        int y = topPos + slot.y - 1;
        graphics.fill(x, y, x + CELL, y + CELL, 0xFFFFFFFF);
        graphics.fill(x, y, x + CELL - 1, y + CELL - 1, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0xFF8B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        if (bags.size() > 1) {
            String page = bags.indexOf(menu.backpackSlot()) + 1 + "/" + bags.size();
            graphics.drawString(font, page, 32 - font.width(page) / 2, 6, 0x404040, false);
        }
        if (menu.opening().multiplier() > 1) {
            String multiplier = "x" + menu.opening().multiplier();
            graphics.drawString(font, multiplier, 168 - font.width(multiplier), titleLabelY, 0x2E6E9E, false);
        }
        if (menu.tab() == ChipType.FURNACE) {
            renderFurnace(graphics);
        }
    }

    private void renderFurnace(GuiGraphics graphics) {
        RenderSystem.disableDepthTest();
        Slot fuel = menu.getSlot(menu.tabStart());
        int x = fuel.x + CELL + 2;
        graphics.fill(x, fuel.y + 5, x + 32, fuel.y + 11, 0xFF373737);
        graphics.fill(x + 1, fuel.y + 6, x + 1 + 30 * menu.progress(0) / 100, fuel.y + 10, 0xFFF08A24);
        int lanes = (menu.slots.size() - menu.tabStart() - 1) / 2;
        for (int i = 1; i <= lanes; i++) {
            int done = menu.progress(i);
            if (done > 0) {
                Slot slot = menu.getSlot(menu.tabStart() + i);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 300);
                graphics.fill(slot.x, slot.y + 14, slot.x + 16, slot.y + 16, 0xFF373737);
                graphics.fill(slot.x, slot.y + 14, slot.x + 16 * done / 100, slot.y + 16, 0xFF5CD65C);
                graphics.pose().popPose();
            }
        }
    }

    /** De mil em diante o número não cabe no espaço, então encurta. */
    @Override
    protected void renderSlotContents(GuiGraphics graphics, ItemStack stack, Slot slot, String count) {
        super.renderSlotContents(graphics, stack, slot, count == null && stack.getCount() >= 1000 ? stack.getCount() / 1000 + "k" : count);
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        if (stack.getCount() > stack.getMaxStackSize()) {
            lines.add(Component.translatable("gui.minesla.backpack.count", String.format("%,d", stack.getCount())).withStyle(ChatFormatting.DARK_AQUA));
        }
        return lines;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        RecipeHolder<?> recipe = menu.getCarried().isEmpty() ? recipeAt(mouseX, mouseY) : null;
        if (recipe != null) {
            List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, made(recipe)));
            lines.add(Component.translatable("gui.minesla.backpack.recipe").withStyle(ChatFormatting.DARK_GRAY));
            graphics.renderTooltip(font, lines, made(recipe).getTooltipImage(), mouseX, mouseY);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }

    /** A aba de um chip que tem painel. Clicar na aberta fecha. */
    private final class TabButton extends AbstractButton {
        private final int index;

        TabButton(int index) {
            super(0, 0, 20, 20, Component.empty());
            this.index = index;
        }

        ItemStack chip() {
            return menu.getSlot(menu.chipsStart() + index).getItem();
        }

        @Override
        public void onPress() {
            press(menu.opening().tab() == index ? BackpackMenu.CLOSE_TAB : BackpackMenu.OPEN_TAB + index);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            window(graphics, getX(), getY(), width, height);
            if (menu.opening().tab() == index) {
                graphics.fill(getX() + 2, getY() + 2, getX() + 18, getY() + 18, 0xFF6EA8D8);
            } else if (isHovered()) {
                graphics.fill(getX() + 2, getY() + 2, getX() + 18, getY() + 18, 0xFFE6E6E6);
            }
            graphics.renderItem(chip(), getX() + 2, getY() + 2);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
