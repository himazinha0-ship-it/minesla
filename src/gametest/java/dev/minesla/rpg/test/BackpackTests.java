package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.backpack.Backpack;
import dev.minesla.rpg.backpack.BackpackItem;
import dev.minesla.rpg.backpack.BackpackMenu;
import dev.minesla.rpg.backpack.BackpackTicker;
import dev.minesla.rpg.backpack.Backpacks;
import dev.minesla.rpg.backpack.ChipType;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.guild.Challenge;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class BackpackTests {
    private static final String PLATFORM = "platform";

    private static ItemStack stack(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Minesla.id(name)).orElseThrow(() -> new IllegalStateException(name)));
    }

    /** Tudo o que a mochila guarda, inclusive os chips e o que há neles. */
    private static List<ItemStack> inside(ItemStack backpack) {
        return backpack.getItem() instanceof BackpackItem ? Backpacks.get(ServerLifecycleHooks.getCurrentServer(), backpack).everything() : List.of();
    }

    /** Põe chips na mochila aberta, um por espaço, e devolve a tela já refeita. */
    private static BackpackMenu chips(ServerPlayer player, String... names) {
        BackpackMenu menu = (BackpackMenu) player.containerMenu;
        for (int i = 0; i < names.length; i++) {
            menu.setCarried(stack(names[i]));
            menu.clicked(menu.chipsStart() + i, 0, ClickType.PICKUP, player);
        }
        BackpackTicker.tick(player);
        return (BackpackMenu) player.containerMenu;
    }

    private static void tick(ServerPlayer player, int ticks) {
        for (int i = 0; i < ticks; i++) {
            player.tickCount++;
            BackpackTicker.tick(player);
        }
    }

    private static BackpackMenu tab(ServerPlayer player, int chip) {
        player.containerMenu.clickMenuButton(player, BackpackMenu.OPEN_TAB + chip);
        return (BackpackMenu) player.containerMenu;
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
        int first = menu.inventoryStart();
        near(helper, menu.size(), 18, "espacos da mochila de couro");
        menu.clicked(first, 0, ClickType.QUICK_MOVE, player);
        near(helper, inside(backpack).getFirst().getCount(), 40, "diamantes gravados na hora");
        menu.clicked(first + 1, 0, ClickType.QUICK_MOVE, player);
        menu.clicked(first + 2, 0, ClickType.QUICK_MOVE, player);
        near(helper, inside(backpack).size(), 1, "mochila e caixa de shulker nao entram");
        // A mochila aberta não sai do lugar por clique, tecla de número nem Q.
        int own = menu.inventoryStart() + 27;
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
        near(helper, menu.size(), 36, "espacos da segunda mochila");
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
        Item[] items = {Items.DIAMOND, Items.ENDER_PEARL, Items.IRON_SWORD, Items.COBBLESTONE,
                stack("basic_stack_chip").getItem(), stack("basic_slots_chip").getItem(), stack("stone_furnace_chip").getItem(), stack("stone_slots_chip").getItem()};
        for (int slot = 0; slot < 36; slot++) {
            if (slot != 4 && slot != 6 && random.nextInt(3) > 0 && slot != 7) {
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
            // Um chip que mudou o tamanho refaz a tela.
            BackpackTicker.tick(player);
            menu = (BackpackMenu) player.containerMenu;
            if (i % 110 == 109) {
                menu = tab(player, random.nextInt(8));
            }
            if (i % 70 == 69) {
                switches += menu.clickMenuButton(player, random.nextInt(2)) ? 1 : 0;
                menu = (BackpackMenu) player.containerMenu;
            }
            ClickType type = types[random.nextInt(types.length)];
            int button = type == ClickType.SWAP ? random.nextInt(10) == 9 ? 40 : random.nextInt(9) : type == ClickType.PICKUP_ALL ? 0 : random.nextInt(2);
            menu.clicked(random.nextInt(3) == 0 ? menu.chipsStart() + random.nextInt(menu.slots.size() - menu.chipsStart()) : random.nextInt(menu.slots.size()), button, type, player);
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
        // Como era salva até a 0.16.0: os itens dentro do próprio item.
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

    /** Os chips mudam o tamanho e o limite, e não saem se algo ficar sem lugar. */
    @GameTest(template = PLATFORM)
    public static void chipsGrowTheBackpack(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        ItemStack backpack = stack("leather_backpack");
        inventory.setItem(0, backpack);
        open(helper, player, 0);
        BackpackMenu menu = chips(player, "basic_slots_chip", "iron_slots_chip", "stone_stack_chip");
        near(helper, menu.size(), 18 + 5 + 18, "espacos com os chips");
        near(helper, menu.opening().multiplier(), 3, "pilhas por espaco");
        for (int i = 0; i < 3; i++) {
            inventory.setItem(9, new ItemStack(Items.COBBLESTONE, 64));
            menu.clicked(menu.inventoryStart(), 0, ClickType.QUICK_MOVE, player);
        }
        near(helper, menu.getSlot(0).getItem().getCount(), 192, "tres pilhas em um espaco");
        // Sai uma pilha normal por vez, pelo clique, pelo Shift e pela tecla de número.
        menu.clicked(0, 0, ClickType.PICKUP, player);
        near(helper, menu.getCarried().getCount(), 64, "pilha no cursor");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        menu.clicked(0, 5, ClickType.SWAP, player);
        near(helper, inventory.getItem(5).getCount(), 64, "pilha pela tecla de numero");
        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        near(helper, menu.getSlot(0).getItem().getCount(), 64, "resto depois do shift");
        // Com 41 espadas, tirar qualquer chip de espaço não daria lugar para todas.
        for (int i = 0; i < menu.size(); i++) {
            menu.getSlot(i).set(new ItemStack(Items.IRON_SWORD, 3));
        }
        for (int chip = 0; chip < 3; chip++) {
            menu.clicked(menu.chipsStart() + chip, 0, ClickType.PICKUP, player);
            menu.clicked(menu.chipsStart() + chip, 0, ClickType.QUICK_MOVE, player);
            helper.assertTrue(menu.getCarried().isEmpty() && menu.getSlot(menu.chipsStart() + chip).hasItem(), "o chip " + chip + " saiu com a mochila cheia");
        }
        // Trocar por um melhor pode.
        menu.setCarried(stack("stone_slots_chip"));
        menu.clicked(menu.chipsStart(), 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(stack("basic_slots_chip").getItem()), "nao trocou por um chip melhor");
        menu.setCarried(ItemStack.EMPTY);
        BackpackTicker.tick(player);
        near(helper, ((BackpackMenu) player.containerMenu).size(), 18 + 9 + 18, "espacos depois da troca");
        // Salvar e carregar mantém pilhas acima do limite do jogo.
        Backpack data = Backpacks.get(player.server, backpack);
        Backpack loaded = Backpack.load(data.save(player.registryAccess()), player.registryAccess());
        near(helper, loaded.everything().stream().filter(stack -> stack.is(Items.IRON_SWORD)).mapToInt(ItemStack::getCount).sum(), 41 * 3, "espadas depois de salvar");
        near(helper, loaded.everything().size(), data.everything().size(), "pilhas depois de salvar");
        player.closeContainer();
        finish(helper, player);
    }

    /** A maior mochila possível: vinte chips do último nível. */
    @GameTest(template = PLATFORM)
    public static void biggestBackpackWorks(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack backpack = stack("voidite_backpack");
        player.getInventory().setItem(0, backpack);
        open(helper, player, 0);
        String[] names = new String[20];
        java.util.Arrays.fill(names, 0, 10, "voidite_slots_chip");
        java.util.Arrays.fill(names, 10, 20, "voidite_stack_chip");
        BackpackMenu menu = chips(player, names);
        near(helper, menu.size(), 54 + 990, "espacos");
        near(helper, menu.opening().multiplier(), 121, "pilhas por espaco");
        for (int i = 0; i < menu.size(); i++) {
            menu.getSlot(i).set(new ItemStack(Items.COBBLESTONE, 64 * 121));
        }
        long start = System.nanoTime();
        for (int i = 0; i < 100; i++) {
            tick(player, 1);
            player.containerMenu.broadcastChanges();
        }
        System.out.println("[mochila] tick com a maior mochila aberta e cheia: " + (System.nanoTime() - start) / 100000 + " us");
        start = System.nanoTime();
        Backpack.load(Backpacks.get(player.server, backpack).save(player.registryAccess()), player.registryAccess());
        System.out.println("[mochila] salvar e carregar: " + (System.nanoTime() - start) / 1000000 + " ms");
        player.closeContainer();
        // Com chips, nada a destrói no chão, senão cairiam mais de cem mil pilhas.
        ItemEntity dropped = helper.spawnItem(Items.STONE, 2, 2, 2);
        dropped.setItem(backpack);
        dropped.hurt(dropped.damageSources().lava(), 100);
        helper.assertTrue(dropped.isAlive(), "a mochila cheia foi destruida");
        dropped.discard();
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void furnaceChipSmelts(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        inventory.setItem(0, stack("leather_backpack"));
        open(helper, player, 0);
        chips(player, "iron_furnace_chip");
        BackpackMenu menu = tab(player, 0);
        helper.assertTrue(menu.tab() == ChipType.FURNACE, "a aba da fornalha nao abriu");
        near(helper, menu.slots.size() - menu.tabStart(), 1 + 3 + 3, "espacos da fornalha de ferro");
        inventory.setItem(9, new ItemStack(Items.RAW_IRON, 10));
        inventory.setItem(10, new ItemStack(Items.RAW_GOLD, 6));
        inventory.setItem(11, new ItemStack(Items.COAL, 5));
        for (int i = 0; i < 3; i++) {
            menu.clicked(menu.inventoryStart() + i, 0, ClickType.QUICK_MOVE, player);
        }
        near(helper, menu.getSlot(menu.tabStart()).getItem().getCount(), 5, "carvao no combustivel");
        player.closeContainer();
        // 200 ticks cada, 2,5 vezes mais rápido: 10 itens em 800 ticks, com a mochila fechada.
        tick(player, 400);
        near(helper, count(inventory.getItem(0), Items.IRON_INGOT), 5, "barras na metade do tempo");
        tick(player, 440);
        near(helper, count(inventory.getItem(0), Items.IRON_INGOT), 10, "barras de ferro");
        near(helper, count(inventory.getItem(0), Items.GOLD_INGOT), 6, "barras de ouro");
        near(helper, count(inventory.getItem(0), Items.COAL), 3, "carvao que sobrou de 16 itens");
        open(helper, player, 0);
        menu = (BackpackMenu) player.containerMenu;
        menu.clicked(menu.chipsStart(), 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().isEmpty(), "a fornalha saiu com barras dentro");
        int experience = player.totalExperience;
        for (int i = menu.tabStart() + 4; i < menu.slots.size(); i++) {
            menu.clicked(i, 0, ClickType.QUICK_MOVE, player);
        }
        near(helper, player.totalExperience - experience, 13, "experiencia de 10 ferros e 6 ouros");
        menu.clicked(menu.tabStart(), 0, ClickType.QUICK_MOVE, player);
        menu.clicked(menu.chipsStart(), 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(stack("iron_furnace_chip").getItem()), "a fornalha vazia nao saiu");
        player.closeContainer();
        finish(helper, player);
    }

    /** O caso do Ever: a areia assada na mochila precisa valer para a missão do vidro, esteja o vidro onde estiver. */
    @GameTest(template = PLATFORM)
    public static void questsCountTheBackpack(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        ItemStack backpack = stack("leather_backpack");
        inventory.setItem(0, backpack);
        open(helper, player, 0);
        chips(player, "iron_furnace_chip", "basic_grab_chip");
        BackpackMenu menu = tab(player, 0);
        inventory.setItem(9, new ItemStack(Items.SAND, 20));
        inventory.setItem(10, new ItemStack(Items.COAL, 5));
        menu.clicked(menu.inventoryStart(), 0, ClickType.QUICK_MOVE, player);
        menu.clicked(menu.inventoryStart() + 1, 0, ClickType.QUICK_MOVE, player);
        player.closeContainer();
        Resident clerk = Residents.of(new Site(Country.SOLARIA, 2, 3000, 70, -6000, 12)).stream()
                .filter(person -> person.job() == Job.CLERK).findFirst().orElseThrow();
        Quest glass = new Quest("solaria_glass", QuestType.DELIVER, 0, clerk.key(), false, 0, 0, "", 0, 24, 10, 60, 0);
        Journey.change(player, before -> before.with(glass));
        // 8 pegos do chão pela Coleta, 2 soltos no inventário e 20 na fornalha.
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 1, 2))));
        drop(player, Items.GLASS, 8);
        near(helper, count(backpack, Items.GLASS), 8, "vidro coletado para a mochila");
        inventory.setItem(12, new ItemStack(Items.GLASS, 2));
        helper.assertTrue(!Guild.isReady(player, glass), "a areia ainda nao assada contou");
        Guild.claim(player, clerk, glass.id());
        near(helper, Journey.get(player).coins(), 0, "pagou sem os itens");
        tick(player, 1700);
        near(helper, count(backpack, Items.GLASS), 28, "vidro na mochila");
        helper.assertTrue(Guild.isReady(player, glass), "o vidro da mochila nao contou");
        Guild.claim(player, clerk, glass.id());
        near(helper, Journey.get(player).coins(), 60, "pagamento");
        near(helper, inventory.countItem(Items.GLASS), 0, "o inventario vai primeiro");
        near(helper, count(backpack, Items.GLASS), 6, "vidro que sobra");
        // O que sai da fornalha conta como feito pelo jogador, como na fornalha comum.
        menu = open(helper, player, 0);
        int made = player.getStats().getValue(Stats.ITEM_CRAFTED.get(Items.GLASS));
        for (int i = menu.tabStart() + 4; i < menu.slots.size(); i++) {
            menu.clicked(i, 0, ClickType.QUICK_MOVE, player);
        }
        near(helper, player.getStats().getValue(Stats.ITEM_CRAFTED.get(Items.GLASS)) - made, 6, "estatistica do vidro");
        near(helper, count(backpack, Items.GLASS) + inventory.countItem(Items.GLASS), 6, "vidro depois de tirar");
        player.closeContainer();
        finish(helper, player);
    }

    private static int count(ItemStack backpack, Item item) {
        return inside(backpack).stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static ItemEntity drop(ServerPlayer player, Item item, int count) {
        ItemEntity entity = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), new ItemStack(item, count));
        player.level().addFreshEntity(entity);
        entity.setNoPickUpDelay();
        entity.playerTouch(player);
        return entity;
    }

    @GameTest(template = PLATFORM)
    public static void grabAndFilterChips(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        ItemStack first = stack("leather_backpack");
        ItemStack second = stack("leather_backpack");
        inventory.setItem(0, first);
        inventory.setItem(1, second);
        open(helper, player, 0);
        chips(player, "basic_grab_chip", "stone_filter_chip");
        player.closeContainer();
        helper.assertTrue(drop(player, Items.DIRT, 32).isRemoved(), "a terra ficou no chao");
        near(helper, count(first, Items.DIRT), 32, "terra na mochila do chip");
        // Filtro no modo "deixar": segue o caminho normal, para o inventário.
        open(helper, player, 0);
        BackpackMenu menu = tab(player, 1);
        near(helper, menu.slots.size() - menu.tabStart(), 4, "itens no filtro de pedra");
        menu.setCarried(new ItemStack(Items.COBBLESTONE, 5));
        menu.clicked(menu.tabStart(), 0, ClickType.PICKUP, player);
        near(helper, menu.getCarried().getCount(), 5, "o filtro nao gasta o item");
        menu.setCarried(ItemStack.EMPTY);
        drop(player, Items.SAND, 3);
        near(helper, count(first, Items.SAND), 0, "areia fora da lista de so estes");
        near(helper, inventory.countItem(Items.SAND), 3, "areia no inventario");
        drop(player, Items.COBBLESTONE, 3);
        near(helper, count(first, Items.COBBLESTONE), 3, "pedregulho da lista de so estes");
        menu.clickMenuButton(player, BackpackMenu.FILTER_MODE);
        drop(player, Items.COBBLESTONE, 4);
        near(helper, inventory.countItem(Items.COBBLESTONE), 4, "pedregulho ignorado");
        menu.clickMenuButton(player, BackpackMenu.FILTER_MODE);
        helper.assertTrue(drop(player, Items.COBBLESTONE, 7).isRemoved(), "o pedregulho nao foi destruido");
        near(helper, inventory.countItem(Items.COBBLESTONE) + count(first, Items.COBBLESTONE), 7, "pedregulho depois de destruir");
        player.closeContainer();
        // O de diamante, na primeira, manda para a segunda o que ela já tem.
        open(helper, player, 1);
        ((BackpackMenu) player.containerMenu).getSlot(0).set(new ItemStack(Items.EMERALD, 2));
        player.closeContainer();
        open(helper, player, 0);
        menu = (BackpackMenu) player.containerMenu;
        menu.setCarried(stack("diamond_grab_chip"));
        menu.clicked(menu.chipsStart(), 0, ClickType.PICKUP, player);
        menu.setCarried(ItemStack.EMPTY);
        player.closeContainer();
        for (int i = 0; i < 8; i++) {
            drop(player, Items.EMERALD, 5);
        }
        near(helper, count(second, Items.EMERALD), 42, "esmeraldas na mochila que ja tinha");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void mealAndHealingChips(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        ItemStack backpack = stack("mithril_backpack");
        inventory.setItem(3, backpack);
        open(helper, player, 3);
        chips(player, "eat_chip", "stone_potion_chip");
        BackpackMenu menu = tab(player, 0);
        inventory.setItem(9, new ItemStack(Items.MUSHROOM_STEW));
        inventory.setItem(10, new ItemStack(Items.DIAMOND, 3));
        inventory.setItem(11, PotionContents.createItemStack(Items.POTION, Potions.HEALING));
        menu.clicked(menu.inventoryStart(), 0, ClickType.QUICK_MOVE, player);
        menu.clicked(menu.inventoryStart() + 1, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(menu.getSlot(menu.tabStart()).getItem().is(Items.MUSHROOM_STEW) && !menu.getSlot(menu.tabStart() + 1).hasItem(), "so comida entra na aba de comida");
        menu = tab(player, 1);
        menu.clicked(menu.inventoryStart() + 2, 0, ClickType.QUICK_MOVE, player);
        player.closeContainer();
        player.getFoodData().setFoodLevel(20);
        tick(player, 40);
        near(helper, count(backpack, Items.MUSHROOM_STEW), 1, "nao come sem precisar");
        LivingEntity boss = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 3, 1, 3);
        helper.assertTrue(Challenge.NO_FOOD.isMet(player, boss, 0) && Challenge.NO_POTION.isMet(player, boss, 0), "contrato quebrado sem comer");
        player.getFoodData().setFoodLevel(19);
        tick(player, 1);
        near(helper, player.getFoodData().getFoodLevel(), 20, "come no mesmo instante em que a fome baixa");
        helper.assertTrue(!Challenge.NO_FOOD.isMet(player, boss, 0) && Challenge.NO_POTION.isMet(player, boss, 0), "a comida do chip nao contou no contrato");
        near(helper, inventory.countItem(Items.BOWL), 1, "tigela devolvida");
        // Com várias comidas, a que cabe melhor: 5 de fome pedem o pão (5), e 1 pede o biscoito (2), não o bife (8).
        inventory.setItem(12, new ItemStack(Items.COOKED_BEEF));
        inventory.setItem(13, new ItemStack(Items.BREAD));
        inventory.setItem(14, new ItemStack(Items.COOKIE));
        open(helper, player, 3);
        menu = tab(player, 0);
        for (int i = 3; i < 6; i++) {
            menu.clicked(menu.inventoryStart() + i, 0, ClickType.QUICK_MOVE, player);
        }
        player.closeContainer();
        player.getFoodData().setFoodLevel(15);
        tick(player, 1);
        near(helper, count(backpack, Items.BREAD), 0, "pao para 5 de fome");
        player.getFoodData().setFoodLevel(19);
        tick(player, 1);
        near(helper, count(backpack, Items.COOKIE), 0, "biscoito para 1 de fome");
        near(helper, count(backpack, Items.COOKED_BEEF), 1, "bife guardado");
        player.setHealth(player.getMaxHealth() * 0.6F);
        tick(player, 20);
        near(helper, count(backpack, Items.POTION), 1, "cura cedo demais");
        player.setHealth(player.getMaxHealth() * 0.3F);
        float hurt = player.getHealth();
        tick(player, 20);
        near(helper, count(backpack, Items.POTION), 0, "pocao usada");
        helper.assertTrue(player.getHealth() > hurt, "a pocao nao curou");
        helper.assertTrue(!Challenge.NO_POTION.isMet(player, boss, 0), "a pocao do chip nao contou no contrato");
        near(helper, inventory.countItem(Items.GLASS_BOTTLE), 1, "frasco devolvido");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void refillChip(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        ItemStack backpack = stack("leather_backpack");
        inventory.selected = 0;
        inventory.setItem(8, backpack);
        open(helper, player, 8);
        BackpackMenu menu = chips(player, "refill_chip", "basic_stack_chip");
        menu.getSlot(0).set(new ItemStack(Items.DIRT, 100));
        menu.getSlot(1).set(new ItemStack(Items.ARROW, 90));
        player.closeContainer();
        inventory.setItem(0, new ItemStack(Items.DIRT, 1));
        tick(player, 1);
        inventory.getItem(0).shrink(1);
        tick(player, 1);
        near(helper, inventory.getItem(0).getCount(), 64, "a mao foi completada");
        near(helper, count(backpack, Items.DIRT), 36, "terra que sobrou");
        // Mudar de lugar não é gastar.
        inventory.setItem(20, inventory.getItem(0));
        inventory.setItem(0, ItemStack.EMPTY);
        tick(player, 2);
        near(helper, count(backpack, Items.DIRT), 36, "terra depois de guardar a pilha");
        inventory.setItem(0, inventory.getItem(20));
        inventory.setItem(20, ItemStack.EMPTY);
        tick(player, 2);
        player.drop(true);
        tick(player, 2);
        helper.assertTrue(inventory.getItem(0).isEmpty(), "jogar fora completou a mao");
        inventory.setItem(0, new ItemStack(Items.BOW));
        tick(player, 40);
        near(helper, inventory.countItem(Items.ARROW), 64, "flechas com o arco na mao");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void soulChipSurvivesDeath(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        inventory.setItem(0, stack("leather_backpack"));
        inventory.setItem(1, stack("leather_backpack"));
        inventory.setItem(2, new ItemStack(Items.DIAMOND));
        open(helper, player, 0);
        chips(player, "soul_chip");
        player.closeContainer();
        player.kill();
        ServerPlayer again = player.server.getPlayerList().respawn(player, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        near(helper, BackpackItem.slots(again.getInventory()).size(), 1, "mochilas depois da morte");
        near(helper, again.getInventory().countItem(Items.DIAMOND), 0, "diamante depois da morte");
        near(helper, count(again.getInventory().getItem(BackpackItem.slots(again.getInventory()).getFirst()), stack("soul_chip").getItem()), 1, "o chip continua");
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(2, 1, 2))).inflate(8)).forEach(ItemEntity::discard);
        finish(helper, again);
    }

    @GameTest(template = PLATFORM)
    public static void craftingChipUsesNearbyChests(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Inventory inventory = player.getInventory();
        ItemStack backpack = stack("leather_backpack");
        inventory.setItem(0, backpack);
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.CHEST);
        helper.setBlock(new BlockPos(3, 1, 1), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1));
        chest.setItem(5, new ItemStack(Items.STICK, 6));
        // Um baú de saque que ninguém abriu não conta, nem é revelado.
        ChestBlockEntity sealed = helper.getBlockEntity(new BlockPos(3, 1, 1));
        sealed.setItem(0, new ItemStack(Items.NETHER_STAR));
        sealed.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
        open(helper, player, 0);
        BackpackMenu menu = chips(player, "craft_chip");
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND, 5));
        inventory.setItem(9, new ItemStack(Items.DIAMOND, 4));
        menu = tab(player, 0);
        helper.assertTrue(menu.tab() == ChipType.CRAFT, "a bancada nao abriu");
        ResourceLocation pickaxe = ResourceLocation.withDefaultNamespace("diamond_pickaxe");
        menu.placeRecipe(pickaxe, false);
        helper.assertTrue(menu.getSlot(menu.tabStart()).getItem().is(Items.DIAMOND_PICKAXE), "a picareta nao apareceu: " + menu.getSlot(menu.tabStart()).getItem());
        near(helper, chest.getItem(5).getCount(), 4, "gravetos no bau");
        // Pegar completa a grade de novo: 9 diamantes e 6 gravetos dão 3 picaretas.
        for (int i = 0; i < 3; i++) {
            menu.clicked(menu.tabStart(), 0, ClickType.QUICK_MOVE, player);
        }
        near(helper, inventory.countItem(Items.DIAMOND_PICKAXE), 3, "picaretas");
        near(helper, inventory.countItem(Items.DIAMOND) + count(backpack, Items.DIAMOND) + chest.countItem(Items.STICK), 0, "sobras");
        helper.assertTrue(sealed.getLootTable() != null, "o bau de saque foi aberto");
        // Com Shift, várias de uma vez, sem passar de uma pilha.
        chest.setItem(0, new ItemStack(Items.OAK_LOG, 40));
        menu.placeRecipe(ResourceLocation.withDefaultNamespace("oak_planks"), true);
        near(helper, chest.countItem(Items.OAK_LOG), 0, "troncos no bau");
        menu.clicked(menu.tabStart(), 0, ClickType.QUICK_MOVE, player);
        near(helper, inventory.countItem(Items.OAK_PLANKS), 64, "tabuas em um clique");
        player.closeContainer();
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void sortAndMagnetChips(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack backpack = stack("mithril_backpack");
        player.getInventory().setItem(0, backpack);
        open(helper, player, 0);
        BackpackMenu menu = chips(player, "sort_chip", "basic_magnet_chip");
        menu.getSlot(3).set(new ItemStack(Items.STONE, 40));
        menu.getSlot(9).set(new ItemStack(Items.APPLE, 7));
        menu.getSlot(20).set(new ItemStack(Items.STONE, 40));
        menu.sort(2, List.of(Items.APPLE, Items.STONE));
        helper.assertTrue(menu.getSlot(0).getItem().is(Items.APPLE) && menu.getSlot(1).getItem().getCount() == 64 && menu.getSlot(2).getItem().getCount() == 16,
                "a ordem saiu errada");
        player.closeContainer();
        Vec3 at = player.position();
        ItemEntity near = new ItemEntity(player.level(), at.x + 3, at.y, at.z, new ItemStack(Items.DIAMOND));
        ItemEntity far = new ItemEntity(player.level(), at.x + 7, at.y, at.z, new ItemStack(Items.DIAMOND));
        for (ItemEntity each : List.of(near, far)) {
            each.setNoPickUpDelay();
            each.setDeltaMovement(Vec3.ZERO);
            player.level().addFreshEntity(each);
        }
        tick(player, 2);
        helper.assertTrue(near.getDeltaMovement().x < -0.3, "o ima nao puxou: " + near.getDeltaMovement());
        helper.assertTrue(far.getDeltaMovement().x == 0, "o ima puxou de longe demais");
        near.discard();
        far.discard();
        finish(helper, player);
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
