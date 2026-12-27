package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.finale.Alliance;
import dev.minesla.rpg.finale.Arena;
import dev.minesla.rpg.finale.LastBattle;
import dev.minesla.rpg.finale.Monarch;
import dev.minesla.rpg.finale.VoidDragon;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.border.BorderData;
import dev.minesla.rpg.kingdom.border.Wars;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.festival.Festival;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Os festivais, a união dos seis reis e a batalha contra o Dragão do Vazio. */
@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class FinaleTests {
    private static final String PLATFORM = "platform";

    private FinaleTests() {}

    /** Uma festa a cada dez dias, e em sessenta dias cada reino faz a sua. */
    @GameTest(template = PLATFORM)
    public static void festivalsTakeTurns(GameTestHelper helper) {
        Set<Country> seen = EnumSet.noneOf(Country.class);
        helper.assertTrue(Festival.scheduled(0) == null && Festival.scheduled(9) == null, "festa fora do dia");
        for (long day = 1; day <= 60; day++) {
            Country country = Festival.scheduled(day);
            helper.assertTrue(country != null == (day % Festival.EVERY == 0), "festa no dia " + day);
            if (country != null) {
                helper.assertTrue(seen.add(country), "repetiu antes da volta completa: " + country);
            }
            Festival.Next next = Festival.next(day);
            helper.assertTrue(next.day() >= day && next.day() - day < Festival.EVERY && next.country() == Festival.scheduled(next.day()), "a proxima, vista do dia " + day);
        }
        near(helper, seen.size(), Country.values().length, "reinos que festejam");
        near(helper, Festival.next(1).day(), Festival.EVERY, "a primeira festa");
        helper.succeed();
    }

    private static Citizen ruler(GameTestHelper helper, Country country) {
        Citizen citizen = ModEntities.CITIZEN.get().create(helper.getLevel());
        citizen.become(Residents.of(new Site(country, 0, 0, 70, 5000, 11)).stream().filter(person -> person.job() == Job.RULER).findFirst().orElseThrow());
        citizen.moveTo(helper.absolutePos(new BlockPos(3, 1, 2)), 0, 0);
        return citizen;
    }

    private static void promise(GameTestHelper helper, ServerPlayer player, Country country, boolean works, String what) {
        Alliance.act(player, ruler(helper, country), country, "unite_yes");
        helper.assertTrue(Alliance.accepted(player, country) == works, what + ": " + country);
    }

    /** Orin primeiro, Rubra depois, os quatro em qualquer ordem. Estranho e reino em guerra não vêm, e a promessa não se desfaz. */
    @GameTest(template = PLATFORM, batch = "finale1")
    public static void kingsJoinInOrder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper);
        BorderData data = BorderData.of(level);
        Wars.stop(level);
        data.setTruce(false);
        for (Country country : Country.values()) {
            Reputation.add(player, country, 99);
        }
        promise(helper, player, Country.ESTELARIA, false, "faltava um ponto");
        for (Country country : Country.values()) {
            Reputation.add(player, country, 1);
        }
        promise(helper, player, Country.CINDARIA, false, "Orin vem antes");
        promise(helper, player, Country.ESTELARIA, true, "o primeiro");
        promise(helper, player, Country.SOLARIA, false, "Rubra vem antes");
        promise(helper, player, Country.CINDARIA, true, "a segunda");

        helper.assertTrue(Wars.declare(level, 0), "a guerra nao comecou");
        Country first = data.war().first();
        Country second = data.war().second();
        promise(helper, player, first, false, "em guerra");
        promise(helper, player, second, false, "em guerra");
        for (Country country : Country.LANDS) {
            if (country != first && country != second) {
                promise(helper, player, country, true, "fora da guerra");
            }
        }
        Wars.stop(level);
        promise(helper, player, first, true, "depois da paz");
        helper.assertTrue(!Alliance.isUnited(player) && !data.hasTruce(), "falta um");
        promise(helper, player, second, true, "o ultimo");
        helper.assertTrue(Alliance.isUnited(player), "os seis aceitaram");
        helper.assertTrue(data.hasTruce(), "com os seis unidos, ninguem comeca uma guerra");
        Reputation.add(player, Country.SOLARIA, -300);
        helper.assertTrue(Alliance.isUnited(player), "quem aceitou nao volta atras");
        data.setTruce(false);
        finish(helper, player);
    }

    private static void when(GameTestHelper helper, BooleanSupplier ready, Runnable then) {
        if (ready.getAsBoolean()) {
            then.run();
        } else {
            BossTests.later(helper, 1, () -> when(helper, ready, then));
        }
    }

    /** Abre a arena, pula a chegada do dragão e segue quando a luta começa. */
    static void battle(GameTestHelper helper, List<ServerPlayer> party, Runnable then) {
        helper.assertTrue(LastBattle.start(party, null), "a batalha nao comecou");
        helper.assertTrue(!LastBattle.start(party, null), "so uma batalha por vez");
        when(helper, () -> LastBattle.current().dragon() != null, () -> {
            LastBattle.current().skipAll();
            when(helper, () -> LastBattle.current().isFighting(), () -> {
                // O jogador simulado nunca confirma a troca de dimensão, e o jogo o deixa invulnerável até lá.
                party.forEach(ServerPlayer::hasChangedDimension);
                then.run();
            });
        });
    }

    /** Soldados caem de verdade, reis só se ajoelham, o dragão muda de etapa e a vitória paga uma vez o prêmio grande. */
    @GameTest(template = PLATFORM, batch = "finale2", timeoutTicks = 4000)
    public static void sixKingsAgainstTheDragon(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        battle(helper, List.of(player), () -> {
            LastBattle battle = LastBattle.current();
            VoidDragon dragon = battle.dragon();
            helper.assertTrue(player.level().dimension() == Arena.DIMENSION, "o jogador esta na arena");
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100_000, 4));
            near(helper, battle.soldiersLeft(), 60, "soldados no comeco");
            Monarch king = battle.king(Country.NEVARIA);
            king.hurt(dragon.damageSources().mobAttack(dragon), 100_000);
            helper.assertTrue(king.isAlive() && king.isKneeling(), "o rei se ajoelha");
            king.kill();
            helper.assertTrue(king.isAlive(), "nem um comando mata um rei");
            helper.assertTrue(!king.hurt(player.damageSources().playerAttack(player), 50), "o jogador nao fere aliados");
            float before = dragon.getHealth();
            helper.assertTrue(dragon.hurt(player.damageSources().playerAttack(player), 100) && dragon.getHealth() < before, "o dragao sente o golpe");
            near(helper, dragon.stage(), 1, "primeira etapa");
            LastBattle.advance(4);
            when(helper, () -> dragon.stage() == 4 && battle.soldiersLeft() < 60, () -> {
                int coins = Journey.get(player).coins();
                LastBattle.advance(5);
                when(helper, () -> !battle.isFighting(), () -> {
                    battle.skipAll();
                    when(helper, () -> LastBattle.current() == null, () -> {
                        near(helper, Journey.get(player).coins() - coins, Alliance.FIRST_COINS, "coroas da primeira vez");
                        helper.assertTrue(Reputation.of(player).titles().contains(Title.HERO_OF_SIX), "o titulo");
                        near(helper, player.getInventory().countItem(BuiltInRegistries.ITEM.get(Minesla.id("dragons_dusk"))), 1, "a arma");
                        helper.assertTrue(player.level().dimension() != Arena.DIMENSION, "de volta para casa");
                        finish(helper, player);
                    });
                });
            });
        });
    }

    /** Quem cai acorda fora da arena com tudo o que tinha; com todos caídos, a batalha acaba. */
    @GameTest(template = PLATFORM, batch = "finale3", timeoutTicks = 2000)
    public static void theFallenKeepEverything(GameTestHelper helper) {
        ServerPlayer one = player(helper);
        ServerPlayer two = player(helper);
        one.getInventory().add(new ItemStack(Items.DIAMOND, 7));
        battle(helper, List.of(one, two), () -> {
            one.die(one.damageSources().generic());
            helper.assertTrue(one.isAlive() && one.level().dimension() != Arena.DIMENSION, "o primeiro acorda fora");
            near(helper, one.getInventory().countItem(Items.DIAMOND), 7, "nada se perde");
            near(helper, one.getHealth(), one.getMaxHealth(), "com a vida cheia");
            BossTests.later(helper, 5, () -> {
                helper.assertTrue(LastBattle.current() != null && LastBattle.current().party().equals(List.of(two)), "o segundo continua");
                two.die(two.damageSources().generic());
                BossTests.later(helper, 5, () -> {
                    helper.assertTrue(LastBattle.current() == null, "acabou");
                    helper.assertTrue(!Reputation.of(one).titles().contains(Title.HERO_OF_SIX), "sem premio");
                    helper.getLevel().getServer().getPlayerList().remove(one);
                    finish(helper, two);
                });
            });
        });
    }
}
