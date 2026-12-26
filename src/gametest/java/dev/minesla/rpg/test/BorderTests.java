package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.border.BorderData;
import dev.minesla.rpg.kingdom.border.Caravan;
import dev.minesla.rpg.kingdom.border.CaravanLife;
import dev.minesla.rpg.kingdom.border.Soldier;
import dev.minesla.rpg.kingdom.border.Soldier.Duty;
import dev.minesla.rpg.kingdom.border.War;
import dev.minesla.rpg.kingdom.border.Wars;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.trade.Market;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Road;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec2;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Caravanas, soldados e guerras entre vizinhos. */
@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class BorderTests {
    private static final String PLATFORM = "platform";
    private static final int DAY = 24000;

    private BorderTests() {}

    /** Estradas de mentira, que só contam o que aconteceu. */
    private static final class Toy implements CaravanLife.World {
        private final boolean war;
        private int arrivals;
        private int robberies;
        private int defenses;

        private Toy(boolean war) {
            this.war = war;
        }

        @Override
        public double length(int post) {
            return 8000;
        }

        @Override
        public boolean isAtWar(int post) {
            return war;
        }

        @Override
        public List<Caravan.Goods> load(Caravan caravan) {
            return List.of(new Caravan.Goods(ResourceLocation.parse("bread"), 8, 10));
        }

        @Override
        public void arrived(Caravan caravan) {
            arrivals++;
        }

        @Override
        public void robbed(Caravan caravan) {
            robberies++;
        }

        @Override
        public void held(Caravan caravan) {
            defenses++;
        }
    }

    private static Toy live(BorderData data, boolean war, int days) {
        Toy world = new Toy(war);
        CaravanLife life = new CaravanLife(world, RandomSource.create(11));
        life.settle(data.caravans());
        for (int step = 0; step < days * DAY / 200; step++) {
            data.caravans().forEach(caravan -> life.pass(caravan, 200));
        }
        return world;
    }

    /** Sem ninguém por perto, elas viajam, chegam, às vezes são assaltadas e sempre voltam para a estrada. */
    @GameTest(template = PLATFORM)
    public static void caravansTravelWithoutPlayers(GameTestHelper helper) {
        BorderData data = new BorderData();
        Toy peace = live(data, false, 100);
        Toy war = live(new BorderData(), true, 100);
        System.out.println("[caravanas] 100 dias: paz " + peace.arrivals + " chegadas, " + peace.robberies + " assaltos, " + peace.defenses + " defesas; guerra "
                + war.arrivals + ", " + war.robberies + ", " + war.defenses);
        helper.assertTrue(peace.arrivals > 100, "poucas chegadas: " + peace.arrivals);
        helper.assertTrue(peace.robberies > 5 && peace.robberies < peace.arrivals / 2, "assaltos na paz: " + peace.robberies);
        helper.assertTrue(war.robberies > peace.robberies, "a guerra devia ser mais perigosa");
        for (Caravan caravan : data.caravans()) {
            helper.assertTrue(caravan.along() >= 0 && caravan.along() <= 8000, "caravana fora da estrada");
            helper.assertTrue(caravan.home() != caravan.bound() || caravan.home() != caravan.from(), "caravana sem destino");
        }
        // O que foi salvo volta igual.
        BorderData loaded = BorderData.load(data.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        for (int i = 0; i < Caravan.COUNT; i++) {
            Caravan before = data.caravans().get(i);
            Caravan after = loaded.caravans().get(i);
            helper.assertTrue(before.state() == after.state() && before.along() == after.along() && before.bound() == after.bound()
                    && before.cargo().equals(after.cargo()), "caravana " + i + " mudou ao salvar");
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void roadsHaveNoGaps(GameTestHelper helper) {
        for (int seed = 0; seed < 20; seed++) {
            Road road = new Road(seed * 991L, 0, 0, 3000 - seed * 90, 2200, null);
            Vec2 before = road.at(0);
            for (double along = 1; along <= road.length(); along++) {
                Vec2 at = road.at(along);
                helper.assertTrue(Math.hypot(at.x - before.x, at.y - before.y) < 2, "salto na estrada");
                before = at;
            }
            helper.assertTrue(Math.hypot(before.x - road.x1(), before.y - road.z1()) < 3, "a estrada nao chega ao fim");
        }
        helper.succeed();
    }

    /** Humor e cargas mudam o preço, mas nunca além do limite, que é o que impede lucro sem fim. */
    @GameTest(template = PLATFORM)
    public static void moodsStayWithinLimits(GameTestHelper helper) {
        // Um mercado só deste teste: o do mundo é usado por outros ao mesmo tempo.
        Market market = new Market();
        ResourceLocation item = ResourceLocation.parse("bone");
        market.settle(100);
        int normal = market.trend(Country.UMBRALIA, item);
        market.setMood(Country.UMBRALIA, 0.1F, 10);
        near(helper, market.trend(Country.UMBRALIA, item), Math.min(30, normal + 10), "humor");
        for (int i = 0; i < 20; i++) {
            market.shift(Country.UMBRALIA, item, 0.1F);
        }
        near(helper, market.trend(Country.UMBRALIA, item), 30, "limite de cima");
        for (int i = 0; i < 40; i++) {
            market.shift(Country.UMBRALIA, item, -0.06F);
        }
        near(helper, market.trend(Country.UMBRALIA, item), -30, "limite de baixo");
        market.settle(140);
        near(helper, market.trend(Country.UMBRALIA, item), normal, "voltou ao normal");
        helper.succeed();
    }

    private static Soldier soldier(GameTestHelper helper, Country country, Duty duty, int x, int number) {
        Soldier soldier = helper.spawn(ModEntities.SOLDIER.get(), new BlockPos(x, 2, 4));
        soldier.become(country, duty, 0, 40, number);
        return soldier;
    }

    /** Do começo ao fim: escolher um lado, ajudar, vencer, ficar com o posto, e a paz. */
    @GameTest(template = PLATFORM)
    public static void warsAreFoughtAndSettled(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().overworld();
        ServerPlayer player = player(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        BorderData data = BorderData.of(level);
        Wars.stop(level);
        helper.assertTrue(Wars.declare(level, 1), "a guerra nao comecou");
        helper.assertTrue(!Wars.declare(level, 2), "duas guerras ao mesmo tempo");
        War war = data.war();
        Country first = war.first();
        Country second = war.second();
        helper.assertTrue(first == Country.LANDS.get(1) && second == Country.LANDS.get(2), "paises errados");
        near(helper, war.odds(), 0.5F, "chances iguais");
        Soldier friend = soldier(helper, first, Duty.WARRIOR, 2, 0);
        Soldier enemy = soldier(helper, second, Duty.WARRIOR, 6, 0);
        helper.assertTrue(friend.isFoe(enemy) && enemy.isFoe(friend), "soldados de lados opostos nao lutam");
        helper.assertTrue(!friend.isFoe(player) && !enemy.isFoe(player), "quem e neutro virou alvo");
        Wars.choose(player, first);
        helper.assertTrue(war.side(player.getUUID()) == first, "o lado nao foi escolhido");
        near(helper, Reputation.of(player).in(second), -15, "escolher um lado desagrada o outro");
        helper.assertTrue(!friend.isFoe(player) && enemy.isFoe(player), "alvos errados depois de escolher");
        Wars.helped(player, first);
        Wars.helped(player, first);
        near(helper, war.odds(), 0.6F, "missoes ajudam");

        BorderData loaded = BorderData.load(data.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
        helper.assertTrue(loaded.war() != null && loaded.war().side(player.getUUID()) == first && loaded.war().odds() == war.odds(), "a guerra mudou ao salvar");

        int coins = Journey.get(player).coins();
        Wars.won(level, data, first);
        helper.assertTrue(data.war() == war && war.battle() == 2, "uma vitoria nao decide");
        Wars.won(level, data, second);
        helper.assertTrue(data.war() == war && war.battle() == 3, "uma de cada nao decide");
        Wars.won(level, data, first);
        helper.assertTrue(data.war() == null, "a guerra devia ter acabado");
        helper.assertTrue(data.holder(1) == first, "o vencedor nao ficou com o posto");
        helper.assertTrue(data.isRebuilding(second) && !data.isRebuilding(first), "quem perdeu devia pedir ajuda");
        near(helper, Journey.get(player).coins() - coins, 600, "premio da vitoria");
        near(helper, Reputation.of(player).in(first), 40, "reputacao da vitoria");

        helper.assertTrue(Wars.declare(level, 3), "outra guerra");
        coins = Journey.get(player).coins();
        Wars.agree(player);
        helper.assertTrue(data.war() == null, "a carta de paz nao acabou com a guerra");
        near(helper, Journey.get(player).coins() - coins, 500, "premio da paz");
        // Os outros testes usam o mesmo mercado.
        Market.of(level).setMood(first, 0, 0);
        Market.of(level).setMood(second, 0, 0);
        friend.discard();
        enemy.discard();
        finish(helper, player);
    }

    /** Ferir um guarda põe os companheiros contra o jogador; mercadores não podem ser feridos. */
    @GameTest(template = PLATFORM)
    public static void guardsProtectEachOther(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        Soldier guard = soldier(helper, Country.SOLARIA, Duty.GARRISON, 2, 0);
        Soldier friend = soldier(helper, Country.SOLARIA, Duty.GARRISON, 6, 1);
        Soldier vendor = soldier(helper, Country.SOLARIA, Duty.VENDOR, 4, 0);
        helper.assertTrue(!friend.isFoe(player), "guarda contra quem nao fez nada");
        float health = vendor.getHealth();
        vendor.hurt(player.damageSources().playerAttack(player), 5);
        near(helper, vendor.getHealth(), health, "feirante ferido");
        guard.hurt(player.damageSources().playerAttack(player), 5);
        helper.assertTrue(guard.getHealth() < guard.getMaxHealth(), "o guarda nao se feriu");
        helper.assertTrue(guard.isFoe(player) && friend.isFoe(player), "os companheiros nao reagiram");
        helper.assertTrue(Reputation.of(player).in(Country.SOLARIA) < 0, "sem perda de reputacao");
        for (Soldier each : List.of(guard, friend, vendor)) {
            each.discard();
        }
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void borderTextsExist(GameTestHelper helper) {
        Language language = Language.getInstance();
        List<QuestDef> quests = QuestDef.all().values().stream().filter(def -> !def.war().isEmpty()).toList();
        near(helper, quests.size(), 8, "missoes de guerra");
        for (int i = 0; i < 4; i++) {
            helper.assertTrue(language.has("outpost.minesla." + i), "posto sem nome " + i);
        }
        for (Duty duty : Duty.values()) {
            String key = "border.minesla.duty." + duty.name().toLowerCase(java.util.Locale.ROOT);
            helper.assertTrue(language.has(key), "falta " + key);
        }
        for (String key : List.of("war_declared", "battle_won", "war_won", "war_truce", "caravan_robbed", "caravan_held", "caravan_player")) {
            helper.assertTrue(language.has("news.minesla." + key), "falta a noticia " + key);
        }
        helper.succeed();
    }
}
