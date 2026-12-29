package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import com.mojang.serialization.JsonOps;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Lost;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.trade.Bank;
import dev.minesla.rpg.kingdom.trade.CrownItem;
import dev.minesla.rpg.kingdom.trade.Market;
import dev.minesla.rpg.kingdom.trade.Shop;
import dev.minesla.rpg.kingdom.trade.ShopStock;
import dev.minesla.rpg.kingdom.city.Signposts;
import dev.minesla.rpg.kingdom.city.Landmark;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.world.Brush;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec2;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class KingdomTests {
    private static final String PLATFORM = "platform";
    private static final Site CAPITAL = new Site(Country.NEVARIA, 0, 0, 70, -5000, 11);
    private static final Site TOWN = new Site(Country.NEVARIA, 2, 3000, 70, -6000, 12);
    /** A corte e o emissário, além dos moradores de cada cidade. O emissário existe em todas; o banqueiro, só na capital. */
    private static final java.util.Set<Job> COURT = java.util.Set.of(Job.RULER, Job.SENTINEL, Job.EMISSARY);
    private static final int NOON = 6000;
    private static final int MIDNIGHT = 18000;

    private static Resident first(Site site, Job job) {
        return Residents.of(site).stream().filter(person -> person.job() == job).findFirst().orElseThrow();
    }

    private static Resident keeper(ShopKind kind) {
        return Residents.of(CAPITAL).stream().filter(person -> person.shop() == kind).findFirst().orElseThrow();
    }

    private static Citizen citizen(GameTestHelper helper, Resident resident) {
        Citizen citizen = ModEntities.CITIZEN.get().create(helper.getLevel());
        citizen.become(resident);
        return citizen;
    }

    /** Uma missão com o objetivo bem no lugar do teste. */
    private static Quest here(GameTestHelper helper, String id) {
        QuestDef def = QuestDef.get(id);
        BlockPos at = helper.absolutePos(new BlockPos(2, 1, 2));
        int needed = switch (def.type()) {
            case CAMP, TRIAL -> def.foes().stream().mapToInt(QuestDef.Foe::count).sum();
            default -> 1;
        };
        return new Quest(id, def.type(), def.rank().ordinal(), first(CAPITAL, Job.CLERK).key(), true, at.getX(), at.getZ(), CAPITAL.key(), 0,
                needed, 10, 100, 0);
    }

    private static int amount(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }

    @GameTest(template = PLATFORM)
    public static void citiesHaveEverythingPromised(GameTestHelper helper) {
        for (Site site : List.of(CAPITAL, TOWN)) {
            List<Resident> people = Residents.of(site);
            Map<Job, Long> jobs = people.stream().collect(Collectors.groupingBy(Resident::job, Collectors.counting()));
            boolean capital = site.isCapital();
            near(helper, people.stream().filter(person -> !COURT.contains(person.job()) && person.job() != Job.PATRON && person.job() != Job.REALTOR).count(), capital ? 500 : 75, "pessoas em " + site.key());
            near(helper, jobs.get(Job.REALTOR), 1, "corretor em " + site.key());
            near(helper, jobs.get(Job.GUARD), capital ? 100 : 15, "guardas em " + site.key());
            near(helper, jobs.get(Job.SHOPKEEPER), capital ? 61 : 10, "lojas em " + site.key());
            near(helper, jobs.get(Job.CLERK), capital ? 5 : 1, "guildas em " + site.key());
            near(helper, jobs.getOrDefault(Job.BANKER, 0L), capital ? 1 : 0, "banco em " + site.key());
            helper.assertTrue(jobs.size() == Job.values().length - (capital ? 0 : COURT.size()), "todas as profissoes em " + site.key() + ": " + jobs);
            near(helper, people.stream().map(Resident::key).distinct().count(), people.size(), "ninguem repetido");
        }
        helper.assertTrue(Arrays.stream(ShopKind.values()).allMatch(kind -> Residents.of(CAPITAL).stream().anyMatch(person -> person.shop() == kind)),
                "a capital tem todos os tipos de loja");
        helper.succeed();
    }

    /** A rotina é uma conta: mesma resposta sempre, sem saltos, com gente na praça de dia e quase ninguém à noite. */
    @GameTest(template = PLATFORM)
    public static void routineMakesSense(GameTestHelper helper) {
        List<Resident> people = Residents.of(CAPITAL);
        int jumps = 0;
        for (Resident person : people) {
            BlockPos before = null;
            for (long time = 24000; time < 48000; time += 100) {
                BlockPos at = person.where(time);
                helper.assertTrue(java.util.Objects.equals(at, person.where(time)), "mesma hora, mesmo lugar");
                if (at != null && before != null && Math.sqrt(at.distSqr(before)) > 60) {
                    jumps++;
                }
                before = at;
            }
        }
        helper.assertTrue(jumps < people.size() / 20, "saltos demais na rotina: " + jumps);
        BlockPos center = CAPITAL.center();
        long square = people.stream().map(person -> person.where(NOON)).filter(at -> at != null && Math.sqrt(at.distSqr(center)) < 56).count();
        helper.assertTrue(square >= 25, "pouca gente na praca: " + square);
        long night = people.stream().filter(person -> person.job() != Job.GUARD && person.job() != Job.SENTINEL && !person.job().isFixed() && person.where(MIDNIGHT) != null).count();
        near(helper, night, 0, "moradores na rua de madrugada");
        long guards = people.stream().filter(person -> person.job() == Job.GUARD && person.where(MIDNIGHT) != null).count();
        near(helper, guards, 50, "guardas de madrugada");
        helper.assertTrue(keeper(ShopKind.FOOD).where(MIDNIGHT) == null && keeper(ShopKind.FOOD).where(NOON) != null, "loja so abre de dia");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void journeyRoundTrip(GameTestHelper helper) {
        Journey journey = Journey.NEW.withCoins(500).withPoints(40).withRank(GuildRank.D).with(here(helper, "camp")).counted("x", 3, 7);
        Journey copy = Journey.CODEC.parse(JsonOps.INSTANCE, Journey.CODEC.encodeStart(JsonOps.INSTANCE, journey).getOrThrow()).getOrThrow();
        helper.assertTrue(copy.equals(journey), "salvar e carregar muda a jornada");
        near(helper, journey.count("x", 7), 3, "contagem do dia");
        near(helper, journey.count("x", 8), 0, "contagem do dia seguinte");
        near(helper, journey.withCoins(-9999).coins(), 0, "Coroas nunca ficam negativas");
        near(helper, journey.withCoins(Integer.MAX_VALUE).coins(), Journey.MAX_COINS, "teto de Coroas");
        helper.succeed();
    }

    /** Nenhum preço aponta para um item que não existe, e nada pode ser comprado e revendido com lucro. */
    @GameTest(template = PLATFORM)
    public static void shopDataIsSound(GameTestHelper helper) {
        Language language = Language.getInstance();
        for (ShopKind kind : ShopKind.values()) {
            ShopStock stock = ShopStock.of(kind);
            helper.assertTrue(!stock.sells().isEmpty(), "loja vazia: " + kind);
            for (ShopStock.Line line : java.util.stream.Stream.concat(stock.sells().stream(), stock.buys().stream()).toList()) {
                helper.assertTrue(BuiltInRegistries.ITEM.containsKey(line.item()), kind + " usa um item que nao existe: " + line.item());
            }
            for (ShopStock.Line sold : stock.sells()) {
                for (ShopKind other : ShopKind.values()) {
                    for (ShopStock.Line bought : ShopStock.of(other).buys()) {
                        // Nem comprando onde sobra e revendendo onde falta.
                        float swing = Market.isStable(sold.item()) ? 0 : Market.SWING;
                        helper.assertTrue(!sold.item().equals(bought.item()) || (double) Market.at(bought, 1 + swing) / bought.count()
                                < (double) Shop.discounted(Market.at(sold, 1 - swing)) / sold.count(), "lucro sem fim com " + sold.item());
                    }
                }
            }
        }
        near(helper, QuestDef.all().values().stream().filter(def -> def.type() != QuestType.TRIAL && def.story() == 0 && !def.contract() && def.war().isEmpty()
                        && def.type() != QuestType.DUNGEON).count(), 120,
                "missoes");
        QuestDef.all().forEach((id, def) -> {
            helper.assertTrue(language.has("quest.minesla." + id) && language.has("quest.minesla." + id + ".desc"), "missao sem texto: " + id);
            for (QuestDef.Foe foe : def.foes()) {
                helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(foe.entity()), "criatura que nao existe: " + foe.entity());
            }
            boolean tag = def.target().startsWith("#");
            if (def.type() == QuestType.HUNT && !tag) {
                helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(net.minecraft.resources.ResourceLocation.parse(def.target())), "alvo: " + id);
            }
            if (def.type() == QuestType.DELIVER && !tag) {
                helper.assertTrue(BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(def.target())), "entrega: " + id);
            }
        });
        helper.succeed();
    }

    /** Vender muito derruba o preço, comprar muito o levanta, e em alguns dias ele volta. */
    @GameTest(template = PLATFORM)
    public static void pricesReact(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen hunter = citizen(helper, keeper(ShopKind.HUNTER));
        ShopStock stock = ShopStock.of(ShopKind.HUNTER);
        int index = 0;
        while (!stock.buys().get(index).item().getPath().equals("bone")) {
            index++;
        }
        ShopStock.Line line = stock.buys().get(index);
        Market market = Market.of(helper.getLevel());
        near(helper, market.trend(Country.NEVARIA, line.item()), 0, "preco comeca normal");
        long day = helper.getLevel().getDayTime() / 24000;
        for (int today = 0; today < 3; today++) {
            Journey.change(player, before -> new Journey(before.coins(), 0, 0, List.of(), 0, Map.of(), Bank.Account.NONE, before.fame(), 0, Map.of()));
            player.getInventory().clearContent();
            for (int i = 0; i < 6; i++) {
                player.getInventory().add(new ItemStack(Items.BONE, 64));
            }
            Shop.trade(player, hunter, "sell", Integer.toString(index), 64);
        }
        near(helper, market.trend(Country.NEVARIA, line.item()), -30, "vender muito derruba o preco");
        near(helper, market.trend(Country.SOLARIA, line.item()), 0, "so naquele pais");
        helper.assertTrue(market.price(Country.NEVARIA, line) < line.price(), "o preco nao caiu");
        market.settle(day + 2);
        helper.assertTrue(market.trend(Country.NEVARIA, line.item()) > -45, "nao comecou a voltar");
        market.settle(day + 20);
        near(helper, market.trend(Country.NEVARIA, line.item()), 0, "o preco nao voltou ao normal");
        market.settle(day);
        helper.assertTrue(market.trend(Country.SOLARIA, net.minecraft.resources.ResourceLocation.parse("spruce_log")) > 0, "madeira devia ser cara no deserto");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void bankPaysInterestAndMakesCoins(GameTestHelper helper) {
        near(helper, new Bank.Account(1000, 3).on(4).balance(), 1010, "1% por dia");
        near(helper, new Bank.Account(1000, 3).on(5).balance(), 1020, "juros sobre juros, arredondados para baixo");
        near(helper, new Bank.Account(50_000, 0).on(10).balance(), 51_000, "no maximo 100 por dia");
        near(helper, new Bank.Account(1000, 9).on(4).balance(), 1000, "o tempo voltar nao da nem tira");
        ServerPlayer player = player(helper);
        Citizen banker = citizen(helper, first(CAPITAL, Job.BANKER));
        Journey.change(player, before -> before.withCoins(500));
        Bank.act(player, banker, "deposit", 300);
        near(helper, Journey.get(player).coins(), 200, "carteira depois de guardar");
        near(helper, Journey.get(player).bank().balance(), 300, "conta depois de guardar");
        Bank.act(player, banker, "withdraw", Integer.MAX_VALUE);
        near(helper, Journey.get(player).coins(), 500, "retirar tudo");
        Bank.act(player, banker, "coins", 250);
        near(helper, Journey.get(player).coins(), 250, "carteira depois das moedas");
        Item crown = dev.minesla.rpg.registry.ModItems.CROWN.get();
        Item bag = dev.minesla.rpg.registry.ModItems.CROWN_BAG.get();
        near(helper, amount(player, crown) + 100 * amount(player, bag), 250, "moedas");
        for (int slot = 0; slot < 9; slot++) {
            player.getInventory().selected = slot;
            if (player.getMainHandItem().getItem() instanceof CrownItem coin) {
                coin.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
        }
        near(helper, Journey.get(player).coins(), 500, "moedas de volta na carteira");
        near(helper, amount(player, crown) + amount(player, bag), 0, "moedas gastas");
        Bank.act(player, banker, "deposit", -50);
        Bank.act(player, banker, "roubar", 50);
        near(helper, Journey.get(player).coins(), 500, "pedidos invalidos");
        finish(helper, player);
    }

    /** Um boss vencido com poção não conta para a missão que pede para não beber. */
    @GameTest(template = PLATFORM, batch = "reinos_regra")
    public static void challengesAreChecked(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Quest quest = here(helper, "sober_boss");
        Journey.change(player, before -> before.with(quest));
        var king = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.get(dev.minesla.rpg.Minesla.id("tomb_king")).create(helper.getLevel());
        king.tickCount = 200;
        new ItemStack(Items.POTION).finishUsingItem(helper.getLevel(), player);
        net.neoforged.neoforge.event.EventHooks.onItemUseFinish(player, new ItemStack(Items.POTION), 0, ItemStack.EMPTY);
        var event = new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(king, player.damageSources().playerAttack(player));
        dev.minesla.rpg.kingdom.guild.QuestScenes.onDeath(event);
        near(helper, Journey.get(player).quests().getFirst().progress(), 0, "contou mesmo com pocao");
        helper.runAfterDelay(10, () -> {
            king.tickCount = 5;
            dev.minesla.rpg.kingdom.guild.QuestScenes.onDeath(event);
            near(helper, Journey.get(player).quests().getFirst().progress(), 1, "nao contou a luta limpa");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void shopsRespectMoneyAndLimits(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen keeper = citizen(helper, keeper(ShopKind.JEWELS));
        ShopStock stock = ShopStock.of(ShopKind.JEWELS);
        ShopStock.Line line = stock.sells().getFirst();
        Item item = BuiltInRegistries.ITEM.get(line.item());
        Shop.trade(player, keeper, "buy", "0", 1);
        near(helper, amount(player, item), 0, "sem dinheiro nao compra");
        Journey.change(player, before -> before.withCoins(line.price() * 2L));
        Shop.trade(player, keeper, "buy", "0", 64);
        near(helper, amount(player, item), Math.min(2, line.limit()) * line.count(), "compra so o que o dinheiro paga");
        near(helper, Journey.get(player).coins(), line.price() * (2 - Math.min(2, line.limit())), "Coroas depois da compra");
        Journey.change(player, before -> before.withCoins(1_000_000));
        for (int i = 0; i < 5; i++) {
            Shop.trade(player, keeper, "buy", "0", 64);
        }
        near(helper, 1_000_000 - Journey.get(player).coins(), (line.limit() - 2) * line.price(), "limite do dia");
        player.getInventory().clearContent();
        ShopStock.Line sale = stock.buys().getFirst();
        Item sold = BuiltInRegistries.ITEM.get(sale.item());
        int had = Journey.get(player).coins();
        player.getInventory().add(new ItemStack(sold, Math.min(sold.getDefaultMaxStackSize(), sale.count())));
        Shop.trade(player, keeper, "sell", "0", 64);
        near(helper, Journey.get(player).coins() - had, sale.price(), "venda");
        near(helper, amount(player, sold), 0, "item entregue");
        for (String bad : List.of("-1", "999", "x", "")) {
            Shop.trade(player, keeper, "buy", bad, 1);
            Shop.trade(player, keeper, "roubar", "0", 1);
        }
        near(helper, Journey.get(player).coins() - had, sale.price(), "pedidos invalidos nao mudam nada");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void guildPaysForDeliveries(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Resident clerk = first(CAPITAL, Job.CLERK);
        List<Quest> offers = Guild.offers(player, clerk);
        near(helper, offers.size(), Guild.OFFERS, "missoes por dia");
        helper.assertTrue(offers.equals(Guild.offers(player, clerk)), "reabrir o balcao nao troca as missoes");
        helper.assertTrue(offers.stream().allMatch(quest -> quest.rank() == 0), "rank F so recebe missoes F");
        Guild.accept(player, clerk, offers.getFirst().id());
        near(helper, Journey.get(player).quests().size(), 1, "missao aceita");
        near(helper, Guild.offers(player, clerk).size(), Guild.OFFERS - 1, "sai do mural");
        Guild.abandon(player, offers.getFirst().id());
        near(helper, Guild.offers(player, clerk).size(), Guild.OFFERS - 1, "desistir nao devolve ao mural no mesmo dia");

        Quest wood = new Quest("firewood", QuestType.DELIVER, 0, clerk.key(), false, 0, 0, "", 0, 24, 10, 60, 0);
        for (int i = 0; i < Guild.REWARDS_PER_DAY + 1; i++) {
            Journey.change(player, before -> before.with(wood));
            Guild.claim(player, clerk, wood.id());
            near(helper, Journey.get(player).coins(), i * 60, "sem os itens nao paga");
            player.getInventory().add(new ItemStack(Items.SPRUCE_LOG, 30));
            Guild.claim(player, clerk, wood.id());
            if (i < Guild.REWARDS_PER_DAY) {
                near(helper, amount(player, Items.SPRUCE_LOG), 6, "toras que sobram");
                near(helper, Journey.get(player).points(), (i + 1) * 10, "pontos");
                player.getInventory().clearContent();
            }
        }
        near(helper, Journey.get(player).coins(), Guild.REWARDS_PER_DAY * 60, "limite de premios por dia");
        PlayerStats expected = PlayerStats.NEW;
        for (int i = 0; i < Guild.REWARDS_PER_DAY; i++) {
            expected = expected.withXp(StatService.scaled(GuildRank.F.questXp));
        }
        helper.assertTrue(StatService.get(player).equals(expected), "XP das entregas: " + StatService.get(player));
        near(helper, amount(player, Items.SPRUCE_LOG), 30, "o limite nao come os itens");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void huntsCountKills(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Quest hunt = new Quest("undead", QuestType.HUNT, 0, first(CAPITAL, Job.CLERK).key(), false, 0, 0, "", 0, 2, 10, 60, 0);
        Journey.change(player, before -> before.with(hunt));
        for (int i = 1; i <= 3; i++) {
            LivingEntity zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, 3, 1, 3);
            zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 1000);
            near(helper, Journey.get(player).quests().getFirst().progress(), Math.min(i, 2), "mortos-vivos vencidos");
        }
        Guild.claim(player, first(TOWN, Job.CLERK), "undead");
        near(helper, Journey.get(player).coins(), 60, "entrega em outra guilda do reino");
        finish(helper, player);
    }

    /** Vence quem apareceu na cena, um por vez. */
    private static void beat(GameTestHelper helper, ServerPlayer player, int left, Runnable then) {
        List<LivingEntity> foes = helper.getLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(40),
                entity -> entity.getTags().contains("minesla_quest") && !(entity instanceof Lost) && entity.isAlive());
        if (foes.isEmpty() || left == 0) {
            then.run();
            return;
        }
        foes.getFirst().hurt(helper.getLevel().damageSources().playerAttack(player), 100_000);
        if (foes.getFirst().isAlive()) {
            foes.getFirst().kill();
        }
        later(helper, 1, () -> beat(helper, player, left - 1, then));
    }

    private static void staged(GameTestHelper helper, String id, java.util.function.Consumer<ServerPlayer> after) {
        whenTicking(helper, () -> {
            ServerPlayer player = player(helper);
            player.setInvulnerable(true);
            Journey.change(player, before -> before.withPoints(5000).with(here(helper, id)));
            later(helper, 45, () -> beat(helper, player, 40, () -> after.accept(player)));
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 400, batch = "cena_acampamento")
    public static void campQuestCanBeWon(GameTestHelper helper) {
        staged(helper, "camp", player -> {
            helper.assertTrue(Journey.get(player).quests().getFirst().isDone(), "acampamento vencido");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 400, batch = "cena_teste")
    public static void trialRaisesRank(GameTestHelper helper) {
        staged(helper, "trial_e", player -> {
            helper.assertTrue(Journey.get(player).quests().getFirst().isDone(), "teste vencido");
            double before = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            Guild.claim(player, first(CAPITAL, Job.CLERK), "trial_e");
            helper.assertTrue(Journey.get(player).guildRank() == GuildRank.E, "sobe para E");
            near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / before, 1.1, "bonus do rank na Forca");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 400, batch = "cena_perdido")
    public static void lostPersonThanksOnlyWhenSafe(GameTestHelper helper) {
        whenTicking(helper, () -> {
            ServerPlayer player = player(helper);
            player.setInvulnerable(true);
            Journey.change(player, before -> before.with(here(helper, "rescue")));
            later(helper, 45, () -> {
                Lost lost = helper.getLevel().getEntitiesOfClass(Lost.class, player.getBoundingBox().inflate(30)).getFirst();
                dev.minesla.rpg.kingdom.guild.QuestScenes.askLost(player, lost);
                helper.assertTrue(!Journey.get(player).quests().getFirst().isDone(), "ainda ha perigo");
                beat(helper, player, 40, () -> {
                    dev.minesla.rpg.kingdom.guild.QuestScenes.askLost(player, lost);
                    helper.assertTrue(Journey.get(player).quests().getFirst().isDone(), "resgate feito");
                    finish(helper, player);
                });
            });
        });
    }

    /** O rank multiplica o resultado dos pontos e passa do teto de +500%. */
    @GameTest(template = PLATFORM)
    public static void rankMultipliesTheResult(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        StatService.set(player, PlayerStats.NEW.withLevel(300).spend(Map.of(Stat.STRENGTH, 150)));
        double best = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        Journey.change(player, before -> before.withRank(GuildRank.S));
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), best * 2, "rank S dobra a Forca");
        near(helper, player.getMaxHealth(), 20, "e a vida");
        double speed = player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        near(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed, 2, "e a velocidade, que tem o proprio limite");
        finish(helper, player);
    }

    /** As paradas e o portão da estação ficam em lugares diferentes, dentro da cidade. */
    @GameTest(template = PLATFORM)
    public static void carriageStopsAreInsideTheCity(GameTestHelper helper) {
        for (Site site : List.of(CAPITAL, TOWN)) {
            List<CityPlan.Stop> stops = CityPlan.of(site).stops();
            near(helper, stops.size(), site.isCapital() ? 6 : 1, "paradas em " + site.key());
            for (CityPlan.Stop stop : stops) {
                helper.assertTrue(site.distance(stop.pos().getX(), stop.pos().getZ()) == 0, "parada fora da cidade: " + stop);
            }
        }
        helper.succeed();
    }

    /** O Atlas calcula a guilda e o castelo sem a planta, então a conta dele precisa bater com ela em todas as cidades. */
    @GameTest(template = PLATFORM)
    public static void atlasKnowsWhereGuildAndCastleAre(GameTestHelper helper) {
        for (Country country : Country.values()) {
            for (int index = 0; index < (country.isLand() ? 6 : 1); index++) {
                Site site = new Site(country, index, 300, 70, -4000, 31 + index);
                CityPlan plan = CityPlan.of(site);
                at(helper, plan, site.isCapital() ? Landmark.GUILD_HQ : Landmark.GUILD, CityPlan.guildDoor(site));
                if (site.isCapital()) {
                    at(helper, plan, Landmark.CASTLE, CityPlan.castleGate(site));
                }
            }
        }
        helper.succeed();
    }

    private static void at(GameTestHelper helper, CityPlan plan, Landmark landmark, Vec2 where) {
        Lot lot = plan.lots().stream().filter(each -> each.landmark() == landmark).findFirst().orElseThrow();
        BlockPos door = lot.at(plan, lot.width() / 2, 1, 0);
        helper.assertTrue(Math.abs(door.getX() - where.x) <= 3 && Math.abs(door.getZ() - where.y) <= 3,
                landmark + " de " + plan.site().key() + " em " + door.toShortString() + ", Atlas em " + where.x + ", " + where.y);
    }

    /** Todo poste fica na rua, mostra todos os destinos, com a seta certa para quem lê. */
    @GameTest(template = PLATFORM)
    public static void signpostsPointTheWay(GameTestHelper helper) {
        for (Country country : Country.values()) {
            for (int index = 0; index < (country.isLand() ? 6 : 1); index++) {
                Site site = new Site(country, index, 300, 70, -4000, 31 + index);
                CityPlan plan = CityPlan.of(site);
                Signposts signs = Signposts.of(plan);
                helper.assertTrue(signs.goals().size() == (site.isCapital() ? 4 : 3), "destinos de " + site.key() + ": " + signs.goals());
                helper.assertTrue(signs.posts().size() >= (site.isCapital() ? 18 : 4), "poucas placas em " + site.key() + ": " + signs.posts().size());
                for (Signposts.Post post : signs.posts()) {
                    CityPlan.Ground kind = plan.ground(post.u(), post.v());
                    helper.assertTrue(kind == CityPlan.Ground.STREET || kind == CityPlan.Ground.PLAZA, "placa fora da rua em " + site.key() + ": " + post);
                    helper.assertTrue(post.ways().size() == signs.goals().size(), "placa sem caminho em " + site.key() + ": " + post);
                }
                if (site.isCapital()) {
                    Signposts.Goal castle = signs.goals().getFirst();
                    helper.assertTrue(castle.key().equals("castle"), "o castelo vem primeiro");
                    helper.assertTrue(signs.posts().stream().anyMatch(post -> Math.abs(post.u() - castle.u()) + Math.abs(post.v() - castle.v()) < 130),
                            "nenhuma placa perto do castelo de " + site.key());
                }
            }
        }
        // Quem lê o lado sul está olhando para o norte.
        helper.assertTrue(Signposts.arrow(Direction.SOUTH, Direction.NORTH).equals("↑") && Signposts.arrow(Direction.SOUTH, Direction.EAST).equals("→")
                && Signposts.arrow(Direction.SOUTH, Direction.WEST).equals("←") && Signposts.arrow(Direction.EAST, Direction.EAST).equals("↓"), "setas");
        helper.succeed();
    }

    /** Um enfeite por cima de um baú não pode deixar para trás o pedido da entidade do baú, que encheria os registros de erros. */
    @GameTest(template = PLATFORM)
    public static void decorLeavesNoGhostEntities(GameTestHelper helper) {
        var level = helper.getLevel();
        var chunk = new net.minecraft.world.level.chunk.ProtoChunk(net.minecraft.world.level.ChunkPos.ZERO, net.minecraft.world.level.chunk.UpgradeData.EMPTY, level,
                level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME), null);
        BlockPos pos = new BlockPos(3, 70, 3);
        Brush.put(chunk, pos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
        helper.assertTrue(chunk.getBlockEntityNbt(pos) != null, "o bau pede a entidade");
        Brush.put(chunk, pos, dev.minesla.rpg.decor.DecorBlocks.get("nevaria_armor_display").defaultBlockState());
        helper.assertTrue(chunk.getBlockEntityNbt(pos) == null, "a armadura de enfeite nao pede");
        helper.succeed();
    }
}
