package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.crime.CrimeData;
import dev.minesla.rpg.kingdom.crime.HouseKey;
import dev.minesla.rpg.kingdom.crime.Locks;
import dev.minesla.rpg.kingdom.crime.Pockets;
import dev.minesla.rpg.kingdom.crime.Theft;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.guild.GuildTrade;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.trade.Market;
import dev.minesla.rpg.kingdom.trade.Shop;
import dev.minesla.rpg.kingdom.trade.ShopStock;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.network.GuildPayload;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModComponents;
import dev.minesla.rpg.registry.ModItems;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import dev.minesla.rpg.utility.Gadget;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Bolsos, trancas, roubos, itens utilitários e a venda nas guildas. */
@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class CrimeTests {
    private static final String PLATFORM = "platform";
    private static final Site CAPITAL = new Site(Country.NEVARIA, 0, 0, 70, -5000, 11);
    private static final Site TOWN = new Site(Country.TROVALIA, 2, 3000, 70, -6000, 12);
    private static final int NIGHT = 18000;

    private static ServerPlayer thief(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    private static void points(ServerPlayer player, Map<Stat, Integer> points) {
        StatService.set(player, new PlayerStats(300, 0, 0, points));
    }

    private static Citizen citizen(GameTestHelper helper, Resident resident, BlockPos at, float yaw) {
        Citizen citizen = ModEntities.CITIZEN.get().create(helper.getLevel());
        citizen.become(resident);
        Vec3 spot = helper.absolutePos(at).getBottomCenter();
        citizen.moveTo(spot.x, spot.y, spot.z, yaw, 0);
        citizen.setYHeadRot(yaw);
        helper.getLevel().addFreshEntity(citizen);
        return citizen;
    }

    private static List<Resident> people(Job job) {
        return Residents.of(CAPITAL).stream().filter(person -> person.job() == job).toList();
    }

    /** Todo mundo leva algo, e quem mora em casa trancada leva a chave dela. */
    @GameTest(template = PLATFORM)
    public static void pocketsHoldTheRightKey(GameTestHelper helper) {
        int keys = 0;
        int gadgets = 0;
        Set<Gadget> kinds = new HashSet<>();
        CityPlan plan = CityPlan.of(CAPITAL);
        for (Resident person : Residents.of(CAPITAL)) {
            List<ItemStack> pocket = Pockets.filled(person, 5);
            helper.assertTrue(!pocket.isEmpty() && pocket.size() <= 9, "bolso de " + person.name() + ": " + pocket.size());
            helper.assertTrue(ItemStack.listMatches(pocket, Pockets.filled(person, 5)), "o bolso muda sozinho");
            Lot home = Pockets.home(person);
            HouseKey key = pocket.stream().map(stack -> stack.get(ModComponents.HOUSE_KEY)).filter(java.util.Objects::nonNull).findFirst().orElse(null);
            boolean locked = home != null && Locks.kind(CAPITAL, home, NIGHT) != Locks.Kind.NONE;
            helper.assertTrue(locked == (key != null), "chave errada com " + person.name());
            if (key != null) {
                helper.assertTrue(key.lot() == home.id() && plan.lotAt(key.x(), key.z()).id() == home.id(), "a chave aponta para outra casa");
                keys++;
            }
            for (Gadget gadget : Gadget.values()) {
                if (pocket.stream().anyMatch(gadget::is)) {
                    gadgets++;
                    kinds.add(gadget);
                }
            }
        }
        helper.assertTrue(keys > 120, "poucas chaves: " + keys);
        helper.assertTrue(gadgets > 40 && kinds.size() == Gadget.values().length, "itens utilitarios nos bolsos: " + gadgets + " " + kinds);
        helper.succeed();
    }

    /** Lojas trancam à noite; entre as casas há de tudo, e nenhuma das pobres é selada com magia. */
    @GameTest(template = PLATFORM)
    public static void locksFollowTheDistrict(GameTestHelper helper) {
        int[] counts = new int[Locks.Kind.values().length];
        for (Lot lot : CityPlan.of(CAPITAL).lots()) {
            Locks.Kind night = Locks.kind(CAPITAL, lot, NIGHT);
            if (lot.landmark() != null) {
                helper.assertTrue(night == Locks.Kind.NONE, "um predio publico trancado");
            } else if (lot.shop() != null) {
                helper.assertTrue(Locks.kind(CAPITAL, lot, 5000) == Locks.Kind.NONE && night != Locks.Kind.NONE, "horario da loja");
                helper.assertTrue(night == (lot.shop() == ShopKind.JEWELS || lot.shop() == ShopKind.MAGIC ? Locks.Kind.MAGIC : Locks.Kind.PLAIN), "tranca da loja");
            } else {
                counts[night.ordinal()]++;
                helper.assertTrue(night == Locks.kind(CAPITAL, lot, 5000), "a tranca de uma casa nao muda com a hora");
                helper.assertTrue(lot.district().style() != dev.minesla.rpg.kingdom.city.District.Style.POOR || night != Locks.Kind.MAGIC, "magia em casa pobre");
            }
        }
        helper.assertTrue(java.util.Arrays.stream(counts).allMatch(count -> count > 30), "casas: " + java.util.Arrays.toString(counts));
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void locksOpenOnlyAsPromised(GameTestHelper helper) {
        ServerPlayer player = thief(helper);
        points(player, Map.of(Stat.STRENGTH, 99));
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.PLAIN, false) == Locks.Result.REFUSED, "abriu sem nada");
        player.setShiftKeyDown(true);
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.PLAIN, false) == Locks.Result.REFUSED, "99 de Forca arrombou");
        points(player, Map.of(Stat.STRENGTH, 100));
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.PLAIN, false) == Locks.Result.FORCED, "100 de Forca nao arrombou a porta");
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.PLAIN, true) == Locks.Result.REFUSED, "100 de Forca arrombou um bau");
        points(player, Map.of(Stat.STRENGTH, 150));
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.PLAIN, true) == Locks.Result.FORCED, "Forca maxima nao arrombou o bau");
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.MAGIC, false) == Locks.Result.REFUSED, "a forca abriu magia");
        player.setItemInHand(InteractionHand.MAIN_HAND, Gadget.LOCKPICK.stack().copyWithCount(16));
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.MAGIC, false) == Locks.Result.REFUSED, "a gazua abriu magia");
        near(helper, player.getMainHandItem().getCount(), 16, "a gazua se gastou a toa");
        points(player, Map.of());
        int broke = 0;
        for (int i = 0; i < 16; i++) {
            Locks.Result result = Locks.attempt(player, "x/1", Locks.Kind.PLAIN, false);
            broke += result == Locks.Result.PICK_BROKE ? 1 : 0;
            if (player.getMainHandItem().isEmpty()) {
                player.setItemInHand(InteractionHand.MAIN_HAND, Gadget.LOCKPICK.stack());
            }
        }
        helper.assertTrue(broke > 0 && broke < 16, "gazuas quebradas em 16: " + broke);
        player.setItemInHand(InteractionHand.MAIN_HAND, Gadget.ARCANE_KEY.stack());
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.MAGIC, true) == Locks.Result.SPELL && player.getMainHandItem().isEmpty(), "a chave arcana");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(dev.minesla.rpg.Minesla.id("apprentice_ice_staff"))));
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.MAGIC, false) == Locks.Result.REFUSED, "um cajado sem Magia abriu");
        points(player, Map.of(Stat.MAGIC, 50));
        player.setData(ModAttachments.MANA, ManaStatus.FULL);
        float mana = ManaStatus.current(player);
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.MAGIC, false) == Locks.Result.SPELL && ManaStatus.current(player) < mana, "o cajado nao abriu");
        player.getInventory().clearContent();
        ItemStack key = ModItems.HOUSE_KEY.toStack();
        key.set(ModComponents.HOUSE_KEY, new HouseKey("x", 1, "Ana", 0, 0));
        player.getInventory().add(key);
        helper.assertTrue(Locks.attempt(player, "x/1", Locks.Kind.MAGIC, true) == Locks.Result.KEY, "a chave nao abriu");
        helper.assertTrue(Locks.attempt(player, "x/2", Locks.Kind.PLAIN, false) != Locks.Result.KEY, "a chave abriu outra casa");
        finish(helper, player);
    }

    /** Pelas costas e sem ninguém ver, o furto não custa nada; de frente, nem começa; ameaçar custa menos que ser pego. */
    @GameTest(template = PLATFORM, batch = "crimes")
    public static void robbingPeople(GameTestHelper helper) {
        ServerPlayer player = thief(helper);
        points(player, Map.of(Stat.DEXTERITY, 150));
        player.moveTo(helper.absolutePos(new BlockPos(2, 2, 1)).getBottomCenter());
        player.setShiftKeyDown(true);
        List<Resident> miners = people(Job.MINER);
        // Com yaw 180 a pessoa olha para o norte, onde está o jogador.
        Citizen facing = citizen(helper, miners.get(0), new BlockPos(2, 2, 3), 180);
        helper.assertTrue(facing.sees(player), "nao viu quem esta na frente");
        Theft.start(player, facing);
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "abriu o bolso de quem estava olhando");
        near(helper, Reputation.of(player).in(Country.NEVARIA), 0, "olhar nao custa nada");
        facing.discard();
        int taken = 0;
        int caught = 0;
        for (int i = 1; i < 30; i++) {
            Citizen victim = citizen(helper, miners.get(i), new BlockPos(2, 2, 3), 0);
            int before = Reputation.of(player).in(Country.NEVARIA);
            helper.assertTrue(!victim.sees(player) && Theft.start(player, victim), "nao comecou o furto");
            helper.assertTrue(player.containerMenu != player.inventoryMenu, "o bolso nao abriu");
            int had = player.getInventory().getContainerSize() - (int) player.getInventory().items.stream().filter(ItemStack::isEmpty).count();
            player.containerMenu.clicked(0, 0, ClickType.PICKUP, player);
            int now = Reputation.of(player).in(Country.NEVARIA);
            if (now == before) {
                taken++;
                helper.assertTrue(Pockets.of(helper.getLevel(), miners.get(i)).getFirst().isEmpty(), "o que foi levado continua no bolso");
            } else {
                caught++;
                near(helper, now - before, Theft.CAUGHT, "ser pego");
                helper.assertTrue(player.containerMenu == player.inventoryMenu, "a tela ficou aberta depois do flagrante");
            }
            helper.assertTrue(had >= 0, "inventario");
            player.closeContainer();
            player.getInventory().clearContent();
            victim.discard();
        }
        helper.assertTrue(taken >= 15 && caught <= 12, "com Destreza maxima: " + taken + " levados, " + caught + " flagrantes");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Citizen scared = citizen(helper, miners.get(31), new BlockPos(2, 2, 3), 180);
        int before = Reputation.of(player).in(Country.NEVARIA);
        long things = Pockets.of(helper.getLevel(), miners.get(31)).stream().filter(stack -> !stack.isEmpty()).count();
        helper.assertTrue(things > 0 && Theft.start(player, scared), "a ameaca nao comecou");
        near(helper, Reputation.of(player).in(Country.NEVARIA) - before, Theft.THREATENED, "ameacar");
        helper.assertTrue(Pockets.of(helper.getLevel(), miners.get(31)).stream().allMatch(ItemStack::isEmpty), "sobrou algo no bolso");
        helper.assertTrue(player.getInventory().items.stream().filter(stack -> !stack.isEmpty()).count() > 1, "o jogador nao recebeu nada");
        helper.assertTrue(Theft.THREATENED > Theft.CAUGHT, "ser pego deve custar mais");
        scared.discard();
        finish(helper, player);
    }

    /** Um guarda é avisado quando alguém é pego, e perde o rastro na fumaça. */
    @GameTest(template = PLATFORM, batch = "crimes2")
    public static void smokeHidesFromGuards(GameTestHelper helper) {
        ServerPlayer player = thief(helper);
        player.moveTo(helper.absolutePos(new BlockPos(2, 2, 2)).getBottomCenter());
        Citizen victim = citizen(helper, people(Job.SMITH).getFirst(), new BlockPos(4, 2, 2), 0);
        Citizen guard = citizen(helper, people(Job.GUARD).getFirst(), new BlockPos(6, 2, 6), 0);
        victim.denounce(player, Theft.CAUGHT);
        helper.assertTrue(guard.getTarget() == player, "o guarda nao reagiu");
        Mob zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(5, 2, 5));
        zombie.setTarget(player);
        ItemStack bomb = Gadget.SMOKE_BOMB.stack().copyWithCount(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, bomb);
        bomb.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        near(helper, bomb.getCount(), 1, "bombas");
        helper.assertTrue(player.hasEffect(MobEffects.INVISIBILITY) && guard.getTarget() == null && zombie.getTarget() == null, "a fumaca nao escondeu");
        helper.assertTrue(!guard.sees(player), "o guarda viu atraves da fumaca");
        ItemStack bandage = Gadget.BANDAGE.stack();
        player.setHealth(2);
        bandage.getItem().finishUsingItem(bandage, helper.getLevel(), player);
        near(helper, player.getHealth(), 2 + player.getMaxHealth() * 0.2, "bandagem");
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.setDamageValue(200);
        player.setItemInHand(InteractionHand.OFF_HAND, pick);
        ItemStack kit = Gadget.REPAIR_KIT.stack();
        player.setItemInHand(InteractionHand.MAIN_HAND, kit);
        kit.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        near(helper, pick.getDamageValue(), 125, "conserto");
        victim.discard();
        guard.discard();
        zombie.discard();
        finish(helper, player);
    }

    /** O cadeado do jogador: outros não abrem, e o dono o tira e o recebe de volta. */
    @GameTest(template = PLATFORM)
    public static void padlocksGuardChests(GameTestHelper helper) {
        ServerPlayer owner = thief(helper);
        ServerPlayer other = thief(helper);
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.CHEST);
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        var state = helper.getLevel().getBlockState(at);
        owner.setItemInHand(InteractionHand.MAIN_HAND, Gadget.PADLOCK.stack());
        helper.assertTrue(Locks.handle(owner, at, state) && owner.getMainHandItem().isEmpty(), "nao trancou");
        helper.assertTrue(!Locks.handle(owner, at, state), "o dono nao abre");
        helper.assertTrue(Locks.handle(other, at, state), "outro abriu");
        points(other, Map.of(Stat.STRENGTH, 149));
        other.setShiftKeyDown(true);
        Locks.handle(other, at, state);
        helper.assertTrue(Locks.handle(other, at, state), "149 de Forca arrombou o cadeado");
        CrimeData copy = CrimeData.load(CrimeData.of(helper.getLevel()).save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertTrue(owner.getUUID().equals(copy.padlock(helper.getLevel().dimension().location() + "@" + at.toShortString())), "o cadeado nao foi salvo");
        owner.setShiftKeyDown(true);
        Locks.handle(owner, at, state);
        helper.assertTrue(Gadget.PADLOCK.is(owner.getMainHandItem()) || owner.getInventory().contains(Gadget.PADLOCK.stack()), "o cadeado nao voltou");
        helper.assertTrue(!Locks.handle(other, at, state), "continua trancado");
        finish(helper, owner);
        finish(helper, other);
    }

    private static Resident clerk(Site site) {
        return Residents.of(site).stream().filter(person -> person.job() == Job.CLERK).findFirst().orElseThrow();
    }

    private static GuildPayload.Sale sale(ServerPlayer player, Resident clerk, String id) {
        return GuildTrade.sales(player, clerk).stream().filter(sale -> sale.id().equals(id)).findFirst().orElse(null);
    }

    private static void fill(ServerPlayer player, Item item, int stacks) {
        for (int i = 0; i < stacks; i++) {
            player.getInventory().add(new ItemStack(item, item.getDefaultMaxStackSize()));
        }
    }

    @GameTest(template = PLATFORM)
    public static void capitalGuildsBuyLots(GameTestHelper helper) {
        ServerPlayer player = thief(helper);
        Resident clerk = clerk(CAPITAL);
        String iron = "minecraft:iron_ingot";
        fill(player, Items.IRON_INGOT, 2);
        GuildTrade.sell(player, clerk, iron, 128);
        GuildTrade.sell(player, clerk, iron, 1);
        GuildTrade.sell(player, clerk, iron, 192);
        near(helper, Journey.get(player).coins(), 0, "comprou menos que um lote");
        fill(player, Items.IRON_INGOT, 14);
        GuildTrade.sell(player, clerk, iron, 256);
        near(helper, Journey.get(player).coins(), 360, "quatro packs de ferro");
        for (int i = 0; i < 4; i++) {
            GuildTrade.sell(player, clerk, iron, 192);
        }
        near(helper, Journey.get(player).coins(), 360 + 2 * 270, "so tres lotes por semana");
        near(helper, sale(player, clerk, iron).left(), 0, "lotes que restam");
        // Outra guilda da mesma capital tem o próprio limite.
        Resident second = Residents.of(CAPITAL).stream().filter(person -> person.job() == Job.CLERK).skip(1).findFirst().orElseThrow();
        near(helper, sale(player, second, iron).left(), GuildTrade.LOTS, "a outra guilda");
        player.getInventory().clearContent();
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(9 + i, new ItemStack(Items.DIAMOND_SWORD));
        }
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
        int before = Journey.get(player).coins();
        GuildTrade.sell(player, clerk, "weapons", 10);
        near(helper, Journey.get(player).coins(), before, "a arma da barra de atalhos entrou no lote");
        player.getInventory().setItem(20, new ItemStack(Items.IRON_SWORD));
        GuildTrade.sell(player, clerk, "weapons", 10);
        near(helper, Journey.get(player).coins() - before, 9 * 60 + 5, "dez armas");
        helper.assertTrue(player.getInventory().getItem(0).is(Items.DIAMOND_SWORD) && player.getInventory().getItem(9).isEmpty(), "armas vendidas");
        int boss = 0;
        for (int i = 0; i < 4; i++) {
            player.getInventory().setItem(9 + i, new ItemStack(BuiltInRegistries.ITEM.get(dev.minesla.rpg.Minesla.id("kings_ruin"))));
            int coins = Journey.get(player).coins();
            GuildTrade.sell(player, clerk, "slot:" + (9 + i), 1);
            boss += Journey.get(player).coins() > coins ? 1 : 0;
        }
        near(helper, boss, 3, "armas de boss por semana");
        Journey copy = Journey.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, Journey.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,
                Journey.get(player)).getOrThrow()).getOrThrow();
        helper.assertTrue(copy.equals(Journey.get(player)), "os limites da semana nao foram salvos");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void townGuildsBuyLittle(GameTestHelper helper) {
        ServerPlayer player = thief(helper);
        Resident clerk = clerk(TOWN);
        fill(player, Items.DIAMOND, 2);
        GuildTrade.sell(player, clerk, "minecraft:diamond", 1);
        near(helper, Journey.get(player).coins(), 37, "um diamante");
        int rest = sale(player, clerk, "minecraft:diamond").amounts().getLast();
        near(helper, rest, 63, "o resto da semana");
        GuildTrade.sell(player, clerk, "minecraft:diamond", rest);
        near(helper, player.getInventory().countItem(Items.DIAMOND), 64, "passou do limite da semana");
        int coins = Journey.get(player).coins();
        GuildTrade.sell(player, clerk, "minecraft:diamond", 1);
        near(helper, Journey.get(player).coins(), coins, "comprou alem do limite");
        player.getInventory().setItem(12, new ItemStack(BuiltInRegistries.ITEM.get(dev.minesla.rpg.Minesla.id("kings_ruin"))));
        player.getInventory().setItem(13, new ItemStack(Items.DIAMOND_SWORD));
        helper.assertTrue(sale(player, clerk, "slot:12") == null, "a cidade pequena ofereceu por uma arma de boss");
        GuildTrade.sell(player, clerk, "slot:13", 1);
        near(helper, Journey.get(player).coins(), coins + 60, "uma arma");
        for (int i = 0; i < 12; i++) {
            player.getInventory().setItem(14 + i, new ItemStack(Items.DIAMOND_SWORD));
        }
        near(helper, sale(player, clerk, "slot:14").held(), 12, "armas iguais em uma linha so");
        GuildTrade.sell(player, clerk, "slot:14", 9);
        near(helper, Journey.get(player).coins(), coins + 600, "o resto das armas da semana");
        near(helper, player.getInventory().countItem(Items.DIAMOND_SWORD), 3, "armas que sobraram");
        finish(helper, player);
    }

    /** Comprar em uma loja ou de um aventureiro, no menor preço possível, e vender na guilda nunca dá lucro. */
    @GameTest(template = PLATFORM)
    public static void guildsNeverOverpay(GameTestHelper helper) {
        for (ShopKind kind : ShopKind.values()) {
            for (ShopStock.Line line : ShopStock.of(kind).sells()) {
                Item item = BuiltInRegistries.ITEM.get(line.item());
                double pays = Math.max(GuildTrade.orePrice(item), GuildTrade.weaponPrice(new ItemStack(item)));
                float swing = Market.isStable(line.item()) ? 0 : Market.SWING;
                double cheapest = (double) Shop.discounted(Market.at(line, 1 - swing)) / line.count();
                helper.assertTrue(pays < cheapest, line.item() + ": a guilda paga " + pays + " e a loja cobra " + cheapest);
            }
        }
        for (dev.minesla.rpg.kingdom.adventure.Goods goods : dev.minesla.rpg.kingdom.adventure.Goods.all()) {
            helper.assertTrue(GuildTrade.orePrice(goods.stack().getItem()) < (double) goods.price() / goods.count(), "lucro com " + goods);
        }
        helper.succeed();
    }
}
