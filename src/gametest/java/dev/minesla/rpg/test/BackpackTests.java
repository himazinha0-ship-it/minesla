package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.backpack.BackpackItem;
import dev.minesla.rpg.backpack.BackpackMenu;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class BackpackTests {
    private static final String PLATFORM = "platform";

    private static ItemStack stack(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Minesla.id(name)).orElseThrow(() -> new IllegalStateException(name)));
    }

    private static List<ItemStack> inside(ItemStack backpack) {
        return backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().toList();
    }

    private static BackpackMenu open(GameTestHelper helper, ServerPlayer player, int slot) {
        BackpackItem.open(player, slot);
        if (player.containerMenu instanceof BackpackMenu menu) {
            return menu;
        }
        // O jogador de teste não tem conexão de verdade, então a tela pode não ficar aberta sozinha.
        throw new IllegalStateException("a mochila nao abriu");
    }

    @GameTest(template = PLATFORM)
    public static void backpackKeepsItsItems(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        ItemStack backpack = stack("leather_backpack");
        inventory.selected = 0;
        inventory.setItem(0, backpack);
        inventory.setItem(9, new ItemStack(Items.DIAMOND, 40));
        inventory.setItem(10, stack("mithril_backpack"));
        inventory.setItem(11, new ItemStack(Items.SHULKER_BOX));
        BackpackMenu menu = open(helper, player, 0);
        int first = menu.rows() * 9;
        near(helper, first, 18, "espacos da mochila de couro");
        menu.clicked(first, 0, ClickType.QUICK_MOVE, player);
        near(helper, inside(backpack).getFirst().getCount(), 40, "diamantes gravados na hora");
        menu.clicked(first + 1, 0, ClickType.QUICK_MOVE, player);
        menu.clicked(first + 2, 0, ClickType.QUICK_MOVE, player);
        near(helper, inside(backpack).size(), 1, "mochila e caixa de shulker nao entram");
        // A mochila aberta não sai do lugar por clique, tecla de número nem Q.
        int own = first + 27;
        menu.clicked(own, 0, ClickType.PICKUP, player);
        menu.clicked(own, 0, ClickType.QUICK_MOVE, player);
        menu.clicked(own, 1, ClickType.THROW, player);
        menu.clicked(own, 3, ClickType.SWAP, player);
        menu.clicked(3, 0, ClickType.SWAP, player);
        menu.clicked(first + 5, 0, ClickType.SWAP, player);
        helper.assertTrue(inventory.getItem(0) == backpack && menu.getCarried().isEmpty(), "a mochila aberta saiu do lugar: " + inventory.getItem(0) + ", cursor " + menu.getCarried());
        // Se ela for trocada por fora, a tela deixa de valer e nenhum clique mexe em nada.
        inventory.setItem(0, ItemStack.EMPTY);
        helper.assertTrue(!menu.stillValid(player), "a tela vale sem a mochila");
        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        near(helper, inside(backpack).getFirst().getCount(), 40, "itens depois de perder a mochila");
        near(helper, inventory.countItem(Items.DIAMOND), 0, "diamantes duplicados");
        player.closeContainer();
        finish(helper, player);
    }

    /** As setas passam por todas as mochilas, dão a volta e levam junto o item do cursor. */
    @GameTest(template = PLATFORM)
    public static void arrowsSwitchBackpacks(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        ItemStack leather = stack("leather_backpack");
        leather.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 12))));
        ItemStack mithril = stack("mithril_backpack");
        ItemStack offhand = stack("leather_backpack");
        inventory.setItem(2, leather);
        BackpackMenu menu = open(helper, player, 2);
        helper.assertTrue(!menu.clickMenuButton(player, BackpackMenu.NEXT) && player.containerMenu == menu, "trocou sem outra mochila");
        inventory.setItem(20, mithril);
        inventory.setItem(Inventory.SLOT_OFFHAND, offhand);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        menu.clickMenuButton(player, BackpackMenu.NEXT);
        menu = (BackpackMenu) player.containerMenu;
        near(helper, menu.backpackSlot(), 20, "segunda mochila");
        near(helper, menu.rows(), 4, "fileiras da segunda mochila");
        near(helper, menu.getCarried().getCount(), 12, "diamantes no cursor depois da troca");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        near(helper, inside(mithril).getFirst().getCount(), 12, "diamantes na segunda mochila");
        near(helper, inside(leather).size(), 0, "itens que sobraram na primeira");
        near(helper, inventory.countItem(Items.DIAMOND), 0, "diamantes no inventario");
        menu.clickMenuButton(player, BackpackMenu.NEXT);
        near(helper, ((BackpackMenu) player.containerMenu).backpackSlot(), Inventory.SLOT_OFFHAND, "terceira mochila");
        player.containerMenu.clickMenuButton(player, BackpackMenu.NEXT);
        near(helper, ((BackpackMenu) player.containerMenu).backpackSlot(), 2, "volta para a primeira");
        player.containerMenu.clickMenuButton(player, BackpackMenu.PREVIOUS);
        near(helper, ((BackpackMenu) player.containerMenu).backpackSlot(), Inventory.SLOT_OFFHAND, "volta para a ultima");
        player.closeContainer();
        finish(helper, player);
    }

    /** Milhares de cliques ao acaso: a soma de cada item nunca muda. */
    @GameTest(template = PLATFORM)
    public static void randomClicksNeverChangeTheTotal(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        RandomSource random = RandomSource.create(42);
        inventory.setItem(4, stack("voidite_backpack"));
        inventory.setItem(6, stack("mithril_backpack"));
        Item[] items = {Items.DIAMOND, Items.ENDER_PEARL, Items.IRON_SWORD, Items.COBBLESTONE};
        for (int slot = 0; slot < 36; slot++) {
            if (slot != 4 && slot != 6 && random.nextInt(3) > 0) {
                Item item = items[random.nextInt(items.length)];
                inventory.setItem(slot, new ItemStack(item, 1 + random.nextInt(item.getDefaultMaxStackSize())));
            }
        }
        Map<Item, Integer> before = total(player, ItemStack.EMPTY);
        BackpackMenu menu = open(helper, player, 4);
        ClickType[] types = {ClickType.PICKUP, ClickType.PICKUP, ClickType.QUICK_MOVE, ClickType.SWAP, ClickType.PICKUP_ALL};
        int switches = 0;
        for (int i = 0; i < 6000; i++) {
            if (i % 500 == 499) {
                // Fechar e abrir devolve o que estava no cursor.
                player.closeContainer();
                menu = open(helper, player, BackpackItem.slots(inventory).getFirst());
            }
            if (i % 70 == 69) {
                switches += menu.clickMenuButton(player, random.nextInt(2)) ? 1 : 0;
                menu = (BackpackMenu) player.containerMenu;
            }
            ClickType type = types[random.nextInt(types.length)];
            int button = type == ClickType.SWAP ? random.nextInt(10) == 9 ? 40 : random.nextInt(9) : type == ClickType.PICKUP_ALL ? 0 : random.nextInt(2);
            menu.clicked(random.nextInt(menu.slots.size()), button, type, player);
            helper.assertTrue(menu.stillValid(player), "a mochila aberta saiu do lugar no clique " + i);
            Map<Item, Integer> now = total(player, menu.getCarried());
            helper.assertTrue(now.equals(before), "clique " + i + " " + type + ": " + before + " virou " + now);
        }
        helper.assertTrue(switches > 40, "poucas trocas de mochila: " + switches);
        player.closeContainer();
        helper.assertTrue(total(player, ItemStack.EMPTY).equals(before), "a conta mudou ao fechar");
        finish(helper, player);
    }

    private static Map<Item, Integer> total(ServerPlayer player, ItemStack carried) {
        Map<Item, Integer> total = new HashMap<>();
        List<ItemStack> all = new ArrayList<>(List.of(carried));
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            all.add(player.getInventory().getItem(i));
        }
        player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6)).forEach(item -> all.add(item.getItem()));
        // O que está dentro das mochilas também conta, onde quer que elas estejam.
        List.copyOf(all).forEach(item -> all.addAll(inside(item)));
        all.stream().filter(item -> !item.isEmpty()).forEach(item -> total.merge(item.getItem(), item.getCount(), Integer::sum));
        return total;
    }

    @GameTest(template = PLATFORM)
    public static void upgradesKeepTheContents(GameTestHelper helper) {
        ItemStack backpack = stack("leather_backpack");
        backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, new ItemStack(Items.EMERALD, 7))));
        for (String[] step : new String[][] {{"mithril_backpack", "mana_crystal", "mithril_ingot"}, {"voidite_backpack", "star_crystal", "voidite_ingot"}}) {
            SmithingRecipeInput input = new SmithingRecipeInput(stack(step[1]), backpack, stack(step[2]));
            backpack = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, helper.getLevel()).orElseThrow()
                    .value().assemble(input, helper.getLevel().registryAccess());
            helper.assertTrue(backpack.is(stack(step[0]).getItem()), "melhoria errada: " + backpack);
            near(helper, inside(backpack).getFirst().getCount(), 7, "itens depois de virar " + step[0]);
        }
        // Destruída no chão, solta tudo uma vez só.
        ItemEntity dropped = helper.spawnItem(backpack.getItem(), 2, 2, 2);
        dropped.setItem(backpack);
        dropped.hurt(dropped.damageSources().cactus(), 100);
        dropped.hurt(dropped.damageSources().cactus(), 100);
        List<ItemEntity> spilled = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(dropped.blockPosition()).inflate(4),
                item -> item.getItem().is(Items.EMERALD));
        near(helper, spilled.size(), 1, "pilhas soltas pela mochila destruida");
        near(helper, spilled.getFirst().getItem().getCount(), 7, "esmeraldas soltas");
        spilled.forEach(ItemEntity::discard);
        dropped.discard();
        helper.succeed();
    }

    /** Todo item do mod aparece em exatamente uma aba, e nenhuma aba fica vazia. */
    @GameTest(template = PLATFORM)
    public static void everyItemHasOneTab(GameTestHelper helper) {
        var level = helper.getLevel();
        var parameters = new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess());
        Map<Item, Integer> count = new HashMap<>();
        int tabs = 0;
        for (var entry : BuiltInRegistries.CREATIVE_MODE_TAB.entrySet()) {
            if (entry.getKey().location().getNamespace().equals(Minesla.MOD_ID)) {
                tabs++;
                entry.getValue().buildContents(parameters);
                helper.assertTrue(entry.getValue().getDisplayItems().size() >= 5, "aba quase vazia: " + entry.getKey().location());
                helper.assertTrue(!entry.getValue().getIconItem().isEmpty(), "aba sem icone: " + entry.getKey().location());
                entry.getValue().getDisplayItems().forEach(item -> count.merge(item.getItem(), 1, Integer::sum));
            }
        }
        near(helper, tabs, 9, "abas");
        BuiltInRegistries.ITEM.entrySet().stream().filter(entry -> entry.getKey().location().getNamespace().equals(Minesla.MOD_ID))
                .forEach(entry -> near(helper, count.getOrDefault(entry.getValue(), 0), 1, "abas com " + entry.getKey().location()));
        helper.succeed();
    }
}
