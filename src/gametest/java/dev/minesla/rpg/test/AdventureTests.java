package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.AdventureData;
import dev.minesla.rpg.kingdom.adventure.Adventurer;
import dev.minesla.rpg.kingdom.adventure.Adventures;
import dev.minesla.rpg.kingdom.adventure.Contracts;
import dev.minesla.rpg.kingdom.adventure.Goods;
import dev.minesla.rpg.kingdom.adventure.Hero;
import dev.minesla.rpg.kingdom.adventure.HeroTalk;
import dev.minesla.rpg.kingdom.adventure.Journeyer;
import dev.minesla.rpg.kingdom.adventure.Journeyer.Task;
import dev.minesla.rpg.kingdom.adventure.Life;
import dev.minesla.rpg.kingdom.adventure.News;
import dev.minesla.rpg.kingdom.adventure.Outlaw;
import dev.minesla.rpg.kingdom.adventure.Realm;
import dev.minesla.rpg.kingdom.adventure.Villain;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.trade.ShopStock;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Aventureiros, procurados e contratos: a vida em números e as criaturas de perto. */
@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class AdventureTests {
    private static net.minecraft.world.item.Item voidPlate() {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(dev.minesla.rpg.Minesla.id("voidite_war_chestplate"));
    }

    private static final String PLATFORM = "platform";

    /** Um mundo de mentira: uma guilda no centro de cada país, um mar redondo entre elas e uma dungeon. */
    private static final class Toy implements Realm {
        private final Place[] guilds = {new Place(0, -5000, "g.nevaria"), new Place(5000, 0, "g.trovalia"), new Place(0, 5000, "g.solaria"), new Place(-5000, 0, "g.umbralia")};

        @Override
        public boolean isSea(double x, double z) {
            return Math.hypot(x, z - 3000) < 700;
        }

        @Override
        public Place guild(double x, double z) {
            return Arrays.stream(guilds).min(java.util.Comparator.comparingDouble(each -> Math.hypot(each.x() - x, each.z() - z))).orElseThrow();
        }

        @Override
        public Place inn(double x, double z) {
            Place guild = guild(x, z);
            return new Place(guild.x() + 40, guild.z(), guild.name());
        }

        @Override
        public Place dungeon(double x, double z, RandomSource random) {
            return new Place((int) x + 900, (int) z, "dungeon.minesla.forgotten_crypt");
        }

        @Override
        public Place wild(Country country, RandomSource random) {
            Place guild = guilds[country.ordinal()];
            return new Place(guild.x() + random.nextInt(1600) - 800, guild.z() + random.nextInt(1600) - 800, "wild.minesla." + country.id());
        }
    }

    /** Uma disputa que nunca acaba sozinha. */
    private static final class Race implements Life.Chase {
        private final List<Hero> winners = new ArrayList<>();
        private boolean open = true;

        @Override
        public Realm.Place where(String quarry) {
            return open ? new Realm.Place(300, -5200, "alvo") : null;
        }

        @Override
        public void won(Hero hero, String quarry) {
            winners.add(hero);
            open = false;
        }
    }

    private static Life life(AdventureData data, Life.Chase chase) {
        long[] day = {3};
        return new Life(new Toy(), RandomSource.create(7), data, chase, () -> day[0]);
    }

    /** Vinte dias sem ninguém por perto: todos trabalham, passeiam e voltam, e ninguém para, se perde ou entra no mar. */
    @GameTest(template = PLATFORM)
    public static void adventurersLiveWithoutPlayers(GameTestHelper helper) {
        AdventureData data = new AdventureData();
        Life life = life(data, new Race());
        life.settle();
        Toy world = new Toy();
        Map<Hero, Set<Task>> seen = new EnumMap<>(Hero.class);
        int wet = 0;
        int steps = 0;
        for (int step = 0; step < 20 * Life.DAY / 200; step++) {
            for (Hero hero : Hero.values()) {
                Journeyer state = data.hero(hero);
                double x = state.x();
                double z = state.z();
                boolean injured = state.task() == Task.INJURED;
                life.pass(hero, 200);
                seen.computeIfAbsent(hero, any -> EnumSet.noneOf(Task.class)).add(state.task());
                double moved = Math.hypot(state.x() - x, state.z() - z);
                helper.assertTrue(moved <= 200 * 0.2 + 1 || state.task() == Task.INJURED && !injured, hero + " saltou " + moved + " blocos");
                steps++;
                wet += world.isSea(state.x(), state.z()) ? 1 : 0;
            }
            for (Outlaw outlaw : Outlaw.values()) {
                life.pass(outlaw, 200);
            }
        }
        seen.forEach((hero, tasks) -> helper.assertTrue(tasks.containsAll(Set.of(Task.HEADING, Task.WORKING, Task.RETURNING, Task.RESTING)),
                hero + " so fez " + tasks));
        helper.assertTrue(seen.values().stream().anyMatch(tasks -> tasks.contains(Task.EXPLORING)) && seen.values().stream().anyMatch(tasks -> tasks.contains(Task.OBSTACLE)),
                "ninguem passeou ou teve problemas");
        helper.assertTrue(wet < steps / 100, "andou no mar " + wet + " vezes em " + steps);
        helper.assertTrue(!data.news().isEmpty(), "vinte dias sem uma noticia");
        for (News news : data.news()) {
            String key = "news.minesla." + news.key();
            helper.assertTrue(Language.getInstance().has(key), "falta o texto " + key);
        }
        CompoundTag saved = data.save(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(AdventureData.load(saved, helper.getLevel().registryAccess()).save(new CompoundTag(), helper.getLevel().registryAccess()).equals(saved),
                "salvar e carregar muda os aventureiros");
        helper.succeed();
    }

    /** Uma noite dormida, de uma vez só, dá no mesmo que passar aos poucos: ninguém fica para trás. */
    @GameTest(template = PLATFORM)
    public static void sleepingCounts(GameTestHelper helper) {
        AdventureData data = new AdventureData();
        Life life = life(data, new Race());
        life.settle();
        life.fall(Hero.NILO, "fell_road");
        life.jail(Outlaw.DEDOLEVE, "teste");
        for (int day = 0; day < 3; day++) {
            helper.assertTrue(data.hero(Hero.NILO).task() == Task.INJURED, "sarou no dia " + day);
            life.pass(Hero.NILO, Life.DAY);
        }
        helper.assertTrue(data.hero(Hero.NILO).task() != Task.INJURED, "continua ferido depois de tres dias");
        for (int day = 0; day < 5; day++) {
            helper.assertTrue(data.outlaw(Outlaw.DEDOLEVE).task() == Task.JAILED, "saiu da prisao no dia " + day);
            life.pass(Outlaw.DEDOLEVE, Life.DAY);
        }
        life.pass(Outlaw.DEDOLEVE, 200);
        helper.assertTrue(data.outlaw(Outlaw.DEDOLEVE).task() != Task.JAILED, "nunca saiu da prisao");
        helper.succeed();
    }

    /** O rival vai até o alvo e disputa; se o jogador cumprir antes, volta para casa. */
    @GameTest(template = PLATFORM)
    public static void rivalsRace(GameTestHelper helper) {
        AdventureData data = new AdventureData();
        Race race = new Race();
        Life life = life(data, race);
        life.settle();
        for (int attempt = 0; race.winners.isEmpty() && attempt < 20; attempt++) {
            data.hero(Hero.VESPER).chase("x/y", race.where(""));
            for (int i = 0; i < 1200 && data.hero(Hero.VESPER).task() != Task.INJURED && race.winners.isEmpty(); i++) {
                life.pass(Hero.VESPER, 200);
            }
        }
        helper.assertTrue(race.winners.equals(List.of(Hero.VESPER)), "vinte disputas e nenhuma vitoria");
        race.open = true;
        data.hero(Hero.OTTO).chase("x/y", race.where(""));
        race.open = false;
        life.pass(Hero.OTTO, 200);
        helper.assertTrue(data.hero(Hero.OTTO).task() != Task.HUNTING, "continua atras de um contrato encerrado");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void everyContractIsComplete(GameTestHelper helper) {
        Map<QuestType, Integer> kinds = new EnumMap<>(QuestType.class);
        QuestDef.all().forEach((id, def) -> {
            if (def.contract()) {
                kinds.merge(def.type(), 1, Integer::sum);
                helper.assertTrue(Language.getInstance().has("quest.minesla." + id) && Language.getInstance().has("quest.minesla." + id + ".desc"), "falta o texto de " + id);
                helper.assertTrue(def.type() != QuestType.BOUNTY || Outlaw.byId(def.target()).rank == def.rank(), "rank errado em " + id);
            }
        });
        helper.assertTrue(kinds.equals(Map.of(QuestType.BOUNTY, 12, QuestType.CAMP, 4, QuestType.HUNT, 6)), "contratos: " + kinds);
        List<String> missing = new ArrayList<>();
        for (Hero hero : Hero.values()) {
            missing.add("hero.minesla.bio." + hero.id());
            missing.add("style.minesla." + hero.style.name().toLowerCase(java.util.Locale.ROOT));
            for (String line : new String[] {"greet.0", "greet.1", "injured", "hired", "rival", "finds", "sold", "order", "farewell", "dungeon", "no_dungeon", "favor",
                    "no_favor", "refuse_rival", "refuse_wanted", "refuse_busy", "refuse_poor", "join", "victory", "duel", "won", "lost", "warn", "fight", "flee", "yield", "betrayed", "spared", "robbed", "angry", "forgiven", "truce"}) {
                missing.add("hero.minesla." + hero.manner.id() + "." + line);
            }
            helper.assertTrue(!hero.weapon().isEmpty(), hero + " sem arma");
        }
        for (Task task : Task.values()) {
            missing.add("task.minesla." + task.id());
            missing.add("doing.minesla." + task.id());
        }
        missing.removeIf(Language.getInstance()::has);
        helper.assertTrue(missing.isEmpty(), "faltam textos: " + missing);
        helper.succeed();
    }

    /** Os achados vêm de uma tabela com nomes escritos à mão: todos precisam existir. */
    @GameTest(template = PLATFORM)
    public static void findsExist(GameTestHelper helper) {
        helper.assertTrue(Goods.missing().isEmpty(), "achados que nao existem: " + Goods.missing());
        helper.succeed();
    }

    private static void meet(GameTestHelper helper, Consumer<ServerPlayer> test) {
        CombatTests.withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            Adventures.use(life(AdventureData.of(helper.getLevel()), new Race()));
            test.accept(player);
        });
    }

    private static void leave(GameTestHelper helper, ServerPlayer player, net.minecraft.world.entity.Entity... others) {
        for (var other : others) {
            other.discard();
        }
        Adventures.use(null);
        finish(helper, player);
    }

    /** Duelo não mata ninguém, para nenhum dos lados. */
    @GameTest(template = PLATFORM, batch = "adventures1")
    public static void duelsNeverKill(GameTestHelper helper) {
        meet(helper, player -> {
            Adventurer hero = Adventures.call(player, Hero.NILO);
            int before = Reputation.of(player).in(Hero.NILO.home);
            HeroTalk.act(player, hero, "duel", "");
            helper.assertTrue(hero.getTarget() == player && hero.isFoe(player), "nao aceitou o duelo");
            hero.hurt(helper.getLevel().damageSources().playerAttack(player), 100000);
            helper.assertTrue(hero.isAlive() && !hero.isFoe(player), "morreu ou continuou lutando");
            helper.assertTrue(Reputation.of(player).in(Hero.NILO.home) == before + 5, "vencer um duelo da respeito: " + before + " -> " + Reputation.of(player).in(Hero.NILO.home));
            HeroTalk.act(player, hero, "duel", "");
            player.invulnerableTime = 0;
            player.hurt(helper.getLevel().damageSources().mobAttack(hero), 100000);
            helper.assertTrue(player.isAlive() && !hero.isFoe(player), "o jogador morreu em um duelo");
            leave(helper, player, hero);
        });
    }

    /** Contratar custa Coroas, vale para um de cada vez, e quem cai fica três dias fora. */
    @GameTest(template = PLATFORM, batch = "adventures2")
    public static void hiringOneAtATime(GameTestHelper helper) {
        meet(helper, player -> {
            AdventureData data = AdventureData.of(helper.getLevel());
            AdventureData.of(helper.getLevel()).renewPack(Hero.BRUNA);
            Adventurer hero = Adventures.call(player, Hero.BRUNA);
            Adventurer other = Adventures.call(player, Hero.KASIM);
            HeroTalk.act(player, hero, "hire", "");
            helper.assertTrue(data.hiredBy(player.getUUID()) == null, "contratou sem dinheiro");
            Journey.change(player, journey -> journey.withCoins(1000));
            HeroTalk.act(player, hero, "hire", "");
            helper.assertTrue(data.hiredBy(player.getUUID()) == Hero.BRUNA && Journey.get(player).coins() == 1000 - Hero.BRUNA.price(), "nao contratou");
            HeroTalk.act(player, other, "hire", "");
            helper.assertTrue(data.hiredBy(player.getUUID()) == Hero.BRUNA && Journey.get(player).coins() == 1000 - Hero.BRUNA.price(), "contratou dois");
            HeroTalk.act(player, hero, "order", "wait");
            helper.assertTrue(hero.order() == Adventurer.Order.WAIT, "nao obedeceu");
            near(helper, hero.hurt(helper.getLevel().damageSources().playerAttack(player), 5) ? 1 : 0, 0, "feriu quem contratou");
            hero.hurt(helper.getLevel().damageSources().lava(), 100000);
            hero.hurt(helper.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
            helper.assertTrue(data.hiredBy(player.getUUID()) == null && data.hero(Hero.BRUNA).task() == Task.INJURED, "caiu e continua contratado");
            leave(helper, player, hero, other);
        });
    }

    /** Vencer o procurado cumpre o contrato e o prende. */
    @GameTest(template = PLATFORM, batch = "adventures3")
    public static void outlawsFulfillContracts(GameTestHelper helper) {
        meet(helper, player -> {
            AdventureData data = AdventureData.of(helper.getLevel());
            Outlaw outlaw = Outlaw.DEDOLEVE;
            QuestDef def = QuestDef.get(outlaw.contract());
            Journey.change(player, journey -> journey.with(new Quest(outlaw.contract(), def.type(), 2, "nevaria:0:1", false, 0, 0, "", 0, 1, 60, 350, 0)));
            Villain villain = Adventures.call(player, outlaw);
            helper.assertTrue(Contracts.isOpen(helper.getLevel(), def), "o contrato devia estar aberto");
            villain.hurt(helper.getLevel().damageSources().playerAttack(player), 1000000);
            helper.assertTrue(!villain.isAlive(), "sobreviveu");
            helper.assertTrue(data.outlaw(outlaw).task() == Task.JAILED && !Contracts.isOpen(helper.getLevel(), def), "devia estar preso");
            helper.assertTrue(Journey.get(player).quests().stream().allMatch(Quest::isDone), "o contrato nao foi cumprido");
            leave(helper, player, villain);
        });
    }

    /** De perto, um aventureiro caça de verdade o que ameaça a estrada. */
    @GameTest(template = PLATFORM, batch = "adventures4", timeoutTicks = 4000)
    public static void adventurersFight(GameTestHelper helper) {
        BossTests.whenTicking(helper, () -> meet(helper, player -> {
            BossTests.floor(helper, 6);
            AdventureData.of(helper.getLevel()).renewPack(Hero.OTTO);
            Adventurer hero = Adventures.call(player, Hero.OTTO);
            hero.moveTo(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
            var zombie = ModEntities.BANDIT.get().create(helper.getLevel());
            zombie.moveTo(helper.absolutePos(new BlockPos(4, 1, 4)), 0, 0);
            helper.getLevel().addFreshEntity(zombie);
            BossTests.later(helper, 160, () -> {
                helper.assertTrue(!zombie.isAlive(), "o bandido ainda tem " + zombie.getHealth() + "; " + hero.getTarget() + " " + hero.move() + " " + hero.position() + " " + hero.tickCount + " " + zombie.position());
                helper.assertTrue(hero.isAlive() && player.isAlive(), "alguem errado caiu");
                leave(helper, player, hero, zombie);
            });
        }));
    }

    /** Longe de todos, a bolsa enche com o trabalho, a cidade compra o que sobra e a armadura melhora. Tudo é salvo. */
    @GameTest(template = PLATFORM)
    public static void bagsLiveWithoutPlayers(GameTestHelper helper) {
        AdventureData data = new AdventureData();
        Life life = life(data, new Race());
        life.settle();
        Map<Hero, Integer> before = new EnumMap<>(Hero.class);
        for (Hero hero : Hero.values()) {
            before.put(hero, defense(data, hero));
            for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                helper.assertTrue(!data.pack(hero).armor(slot).isEmpty(), hero + " sem armadura em " + slot);
            }
        }
        for (int day = 0; day < 30; day++) {
            for (Hero hero : Hero.values()) {
                life.pass(hero, Life.DAY);
            }
        }
        int better = 0;
        for (Hero hero : Hero.values()) {
            helper.assertTrue(data.pack(hero).coins() >= 0 && data.pack(hero).coins() <= 5000, hero + " com " + data.pack(hero).coins());
            better += defense(data, hero) > before.get(hero) ? 1 : 0;
        }
        helper.assertTrue(better >= 5, "so " + better + " melhoraram a armadura em 30 dias");
        CompoundTag saved = data.save(new CompoundTag(), helper.getLevel().registryAccess());
        CompoundTag again = AdventureData.load(saved, helper.getLevel().registryAccess()).save(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(saved.equals(again), "salvar e carregar muda a bolsa de alguem");
        helper.succeed();
    }

    private static int defense(AdventureData data, Hero hero) {
        int total = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            total += slot.isArmor() && data.pack(hero).armor(slot).getItem() instanceof ArmorItem piece ? piece.getDefense() * 10 + (int) (piece.getToughness() * 4) : 0;
        }
        return total;
    }

    /** Comprar em uma loja, no menor preço possível, e vender a um aventureiro nunca dá lucro. */
    @GameTest(template = PLATFORM)
    public static void heroesNeverOverpay(GameTestHelper helper) {
        for (Goods goods : Goods.all()) {
            helper.assertTrue(goods.offer() < goods.price() * 0.5, goods + " paga demais");
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(goods.stack().getItem());
            for (ShopKind kind : ShopKind.values()) {
                for (ShopStock.Line line : ShopStock.of(kind).sells()) {
                    if (line.item().equals(id)) {
                        double cheapest = line.price() * 0.7 * 0.9 / line.count();
                        helper.assertTrue(goods.offer() / (double) goods.count() < cheapest || goods.offer() == 1, goods + " rende lucro com a loja " + kind);
                    }
                }
            }
        }
        helper.succeed();
    }

    /** Comprar, vender e vestir um aventureiro, com o que ele tem na bolsa. */
    @GameTest(template = PLATFORM, batch = "adventures5")
    public static void heroesTrade(GameTestHelper helper) {
        meet(helper, player -> {
            AdventureData data = AdventureData.of(helper.getLevel());
            AdventureData.of(helper.getLevel()).renewPack(Hero.BRUNA);
            Adventurer hero = Adventures.call(player, Hero.BRUNA);
            Journey.change(player, journey -> journey.withCoins(5000));
            int purse = data.pack(Hero.BRUNA).coins();
            for (int i = 0; i < Goods.all().size(); i++) {
                Goods goods = Goods.all().get(i);
                int had = player.getInventory().countItem(goods.stack().getItem());
                int coins = Journey.get(player).coins();
                HeroTalk.act(player, hero, "buy", String.valueOf(i));
                int got = player.getInventory().countItem(goods.stack().getItem()) - had;
                int paid = coins - Journey.get(player).coins();
                helper.assertTrue(got == 0 && paid == 0 || got == goods.count() && paid == goods.price(), goods + ": " + got + " por " + paid);
            }
            helper.assertTrue(data.pack(Hero.BRUNA).coins() > purse, "as Coroas nao chegaram a ele");
            player.getInventory().clearContent();
            for (int code = 1000; code < 1080; code++) {
                HeroTalk.act(player, hero, "sell", String.valueOf(code));
            }
            helper.assertTrue(!hero.getItemBySlot(EquipmentSlot.CHEST).is(voidPlate()), "vestiu o que ninguem vendeu");
            player.getInventory().add(new ItemStack(voidPlate()));
            int before = Journey.get(player).coins();
            for (int code = 1000; code < 1080; code++) {
                HeroTalk.act(player, hero, "sell", String.valueOf(code));
            }
            helper.assertTrue(hero.getItemBySlot(EquipmentSlot.CHEST).is(voidPlate()), "nao vestiu a peca");
            helper.assertTrue(Journey.get(player).coins() > before && data.pack(Hero.BRUNA).coins() >= 0, "o pagamento da peca");
            helper.assertTrue(player.getInventory().isEmpty(), "a peca ficou com os dois");
            leave(helper, player, hero);
        });
    }

    /** O primeiro golpe só rende um aviso; quem perde se rende, e a decisão muda a reputação. */
    @GameTest(template = PLATFORM, batch = "adventures6", timeoutTicks = 300)
    public static void heroesWarnFightAndYield(GameTestHelper helper) {
        BossTests.whenTicking(helper, () -> meet(helper, player -> {
            BossTests.floor(helper, 6);
            player.setInvulnerable(true);
            AdventureData.of(helper.getLevel()).renewPack(Hero.MAGNUS);
            Adventurer hero = Adventures.call(player, Hero.MAGNUS);
            var blow = helper.getLevel().damageSources().playerAttack(player);
            hero.hurt(blow, 5);
            helper.assertTrue(!hero.isFoe(player), "revidou sem avisar");
            hero.invulnerableTime = 0;
            hero.hurt(blow, 5);
            helper.assertTrue(hero.isFoe(player), "apanhou duas vezes e nao reagiu");
            BossTests.later(helper, 25, () -> {
                helper.assertTrue(hero.getTarget() == player, "nao foi lutar");
                hero.setHealth(hero.getMaxHealth() * 0.1F);
                AdventureData.of(helper.getLevel()).pack(Hero.MAGNUS).dropPotions();
                BossTests.later(helper, 60, () -> {
                    helper.assertTrue(!hero.isFoe(player) && hero.getTarget() == null, "devia ter se rendido com " + hero.getHealth());
                    int fame = Reputation.of(player).in(Hero.MAGNUS.home);
                    HeroTalk.act(player, hero, "rob", "coins");
                    helper.assertTrue(Reputation.of(player).in(Hero.MAGNUS.home) == fame - 15 && Journey.get(player).coins() > 0, "roubar custa caro");
                    int coins = Journey.get(player).coins();
                    HeroTalk.act(player, hero, "rob", "coins");
                    helper.assertTrue(Journey.get(player).coins() == coins, "roubou duas vezes");
                    leave(helper, player, hero);
                });
            });
        }));
    }

    /** Ferido e com uma poção, ele recua e bebe. */
    @GameTest(template = PLATFORM, batch = "adventures7", timeoutTicks = 4000)
    public static void heroesDrinkWhenHurt(GameTestHelper helper) {
        BossTests.whenTicking(helper, () -> meet(helper, player -> {
            BossTests.floor(helper, 6);
            player.setInvulnerable(true);
            AdventureData.of(helper.getLevel()).renewPack(Hero.OTTO);
            Adventurer hero = Adventures.call(player, Hero.OTTO);
            var blow = helper.getLevel().damageSources().playerAttack(player);
            hero.hurt(blow, 1);
            hero.invulnerableTime = 0;
            hero.hurt(blow, 1);
            hero.setHealth(hero.getMaxHealth() * 0.4F);
            int potions = AdventureData.of(helper.getLevel()).pack(Hero.OTTO).potions();
            BossTests.later(helper, 260, () -> {
                helper.assertTrue(AdventureData.of(helper.getLevel()).pack(Hero.OTTO).potions() < potions, "nao bebeu; vida " + hero.getHealth() + " alvo " + hero.getTarget());
                helper.assertTrue(!hero.getOffhandItem().is(Items.POTION) || hero.move() != null, "o frasco ficou na mao");
                leave(helper, player, hero);
            });
        }));
    }
}
