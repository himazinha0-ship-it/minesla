package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.CombatTests.reset;
import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.SpeedService;
import dev.minesla.rpg.stats.SpeedSetting;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class SpeedTests {
    private static final String PLATFORM = "platform";

    /** Jogador com Destreza máxima. O teste faz o papel do cliente e confirma cada lote de terreno recebido. */
    private static void withRunner(GameTestHelper helper, Consumer<ServerPlayer> test) {
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            StatService.set(player, PlayerStats.NEW.withLevel(300).spend(Map.of(Stat.DEXTERITY, 150)));
            for (int tick = 1; tick < 200; tick++) {
                later(helper, tick, () -> player.connection.chunkSender.onChunkBatchReceivedByClient(64));
            }
            later(helper, 120, () -> test.accept(player));
        }));
    }

    private static void ticks(GameTestHelper helper, ServerPlayer player) {
        for (int i = 0; i < 100; i++) {
            reset(helper, player);
            player.tickCount++;
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        }
    }

    /** Vezes a velocidade normal de andar. */
    private static double times(ServerPlayer player) {
        return player.getAttributeValue(Attributes.MOVEMENT_SPEED) / player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
    }

    @GameTest(template = PLATFORM, batch = "velocidade", timeoutTicks = 400)
    public static void speedStopsAtFourTimes(GameTestHelper helper) {
        withRunner(helper, player -> {
            ticks(helper, player);
            near(helper, times(player), 4, "Destreza maxima");
            near(helper, player.getAttributeValue(Attributes.STEP_HEIGHT), 1.1, "degrau correndo");
            player.getAttribute(Attributes.MOVEMENT_SPEED).addTransientModifier(
                    new AttributeModifier(Minesla.id("teste"), 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
            ticks(helper, player);
            near(helper, times(player), 4, "com armadura e pocao");
            player.setSprinting(true);
            ticks(helper, player);
            near(helper, times(player), 5.2, "correndo");
            player.setSprinting(false);
            player.removeEffect(MobEffects.MOVEMENT_SPEED);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
            player.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(Minesla.id("teste"));
            ticks(helper, player);
            near(helper, times(player), 4 * 0.7, "lentidao continua valendo");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM, batch = "velocidade", timeoutTicks = 400)
    public static void keyTurnsOffAndAdjusts(GameTestHelper helper) {
        withRunner(helper, player -> {
            ticks(helper, player);
            SpeedService.change(player, 0);
            near(helper, times(player), 1, "desligada");
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
            ticks(helper, player);
            near(helper, times(player), 1.4, "pocao com a tecla desligada");
            near(helper, player.getAttributeValue(Attributes.STEP_HEIGHT), 0.6, "degrau normal");
            player.removeEffect(MobEffects.MOVEMENT_SPEED);
            SpeedService.change(player, -6);
            near(helper, times(player), 2.5, "ajustada");
            SpeedService.change(player, Integer.MIN_VALUE);
            near(helper, times(player), 1, "minimo");
            SpeedService.change(player, Integer.MAX_VALUE);
            near(helper, times(player), 4, "maximo");
            // A escolha sobrevive à morte.
            SpeedService.change(player, -4);
            player.setHealth(0);
            ServerPlayer reborn = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
            helper.assertValueEqual(reborn.getData(ModAttachments.SPEED_SETTING), new SpeedSetting(true, 3), "escolha apos a morte");
            finish(helper, reborn);
        });
    }

    @GameTest(template = PLATFORM, batch = "velocidade2", timeoutTicks = 400)
    public static void bossesHalveTheSpeed(GameTestHelper helper) {
        withRunner(helper, player -> {
            BossEntity boss = ModEntities.BOSSES.get(BossKind.TOMB_KING).get().create(helper.getLevel());
            boss.setNoAi(true);
            boss.moveTo(helper.absoluteVec(new Vec3(2.5, 1, 12)));
            helper.getLevel().addFreshEntity(boss);
            ticks(helper, player);
            near(helper, times(player), 2, "perto de um boss");
            boss.discard();
            ticks(helper, player);
            near(helper, times(player), 4, "depois do boss");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM, batch = "velocidade2", timeoutTicks = 400)
    public static void missingTerrainSlowsDown(GameTestHelper helper) {
        near(helper, SpeedService.terrainLimit(8, 48), 1, "borda");
        near(helper, SpeedService.terrainLimit(32, 48), 2.5, "meio caminho");
        near(helper, SpeedService.terrainLimit(48, 48), 4, "terreno pronto");
        withRunner(helper, player -> {
            ticks(helper, player);
            near(helper, times(player), 4, "terreno pronto");
            // Longe de tudo o que está carregado, a velocidade cai aos poucos até a normal e volta depois.
            double before = 4;
            for (int i = 0; i < 20; i++) {
                player.setPosRaw(player.getX(), player.getY(), 2_000_000 + i);
                player.tickCount++;
                NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
                helper.assertTrue(before - times(player) < 0.26, "freou de uma vez: " + before + " para " + times(player));
                before = times(player);
            }
            near(helper, before, 1, "sem terreno");
            ticks(helper, player);
            near(helper, times(player), 4, "terreno de volta");
            finish(helper, player);
        });
    }
}
