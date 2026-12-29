package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.floor;
import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.mount.Mount;
import dev.minesla.rpg.mount.MountKind;
import dev.minesla.rpg.mount.MountSpawner;
import dev.minesla.rpg.mount.Stable;
import dev.minesla.rpg.mount.Stables;
import dev.minesla.rpg.mount.Steed;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.SpeedService;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class MountTests {
    private static final String PLATFORM = "platform";
    private static final double BLOCKS_PER_SECOND = 43.2;

    /** Um jogador montado, com a criatura já ativa no mundo. */
    private static void riding(GameTestHelper helper, MountKind kind, int level, BiConsumer<ServerPlayer, Mount> test) {
        whenTicking(helper, () -> {
            floor(helper, 6);
            ServerPlayer player = player(helper);
            Stables.grant(player, kind, level);
            helper.assertTrue(Stables.call(player), "a montaria veio: " + kind);
            later(helper, 5, () -> test.accept(player, (Mount) player.getVehicle()));
        });
    }

    private static List<Mount> around(GameTestHelper helper, ServerPlayer player) {
        return helper.getLevel().getEntitiesOfClass(Mount.class, AABB.ofSize(player.position(), 24, 24, 24), mount -> mount.isOwner(player));
    }

    @GameTest(template = PLATFORM)
    public static void steedGrowsAndIsSaved(GameTestHelper helper) {
        Steed steed = Steed.fresh(MountKind.SNOW_WOLF);
        near(helper, Steed.form(9), 1, "forma no nivel 9");
        near(helper, Steed.form(10), 2, "forma no nivel 10");
        near(helper, Steed.form(20), 3, "forma no nivel 20");
        near(helper, steed.withXp(Steed.xpToNext(1)).level(), 2, "nivel depois da primeira barra");
        near(helper, steed.withXp(1_000_000).level(), Steed.MAX_LEVEL, "nivel maximo");
        Stable stable = Stable.EMPTY.with(steed.withXp(500).withName("Floquinho").withHealth(0.5F).resting(900)).choosing(steed.id());
        Tag saved = Stable.CODEC.encodeStart(NbtOps.INSTANCE, stable).getOrThrow();
        helper.assertTrue(Stable.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(stable), "o estabulo volta igual do disco");
        for (MountKind kind : MountKind.values()) {
            helper.assertTrue(kind.speed(30) > kind.speed(1) && kind.speed(1) >= 11 && kind.speed(30) <= Mount.TOP_SPEED, "velocidade de " + kind);
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void foodTames(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mount wild = helper.spawn(ModEntities.MOUNTS.get(MountKind.SNOW_WOLF).get(), new BlockPos(2, 1, 3));
        player.interactOn(wild, InteractionHand.MAIN_HAND);
        helper.assertFalse(player.isPassenger(), "a selvagem nao deixa montar");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 64));
        player.interactOn(wild, InteractionHand.MAIN_HAND);
        near(helper, player.getMainHandItem().getCount(), 64, "comida errada");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF, 64));
        int meals = 0;
        while (!wild.isOwned() && meals < 20) {
            wild.tickCount += 20;
            player.interactOn(wild, InteractionHand.MAIN_HAND);
            meals++;
        }
        helper.assertTrue(wild.isOwner(player) && meals >= 4 && meals <= 6, "domada em " + meals + " refeicoes");
        near(helper, player.getMainHandItem().getCount(), 64 - meals, "carne gasta");
        near(helper, Stables.get(player).steeds().size(), 1, "no estabulo");
        helper.assertFalse(wild.shouldBeSaved(), "a domada nao fica salva no mundo");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.interactOn(wild, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getVehicle() == wild, "a domada deixa montar");
        player.stopRiding();
        Stables.store(player);
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void everyFoodExists(GameTestHelper helper) {
        for (MountKind kind : MountKind.values()) {
            List<Item> foods = BuiltInRegistries.ITEM.stream().filter(item -> new ItemStack(item).is(kind.food)).toList();
            helper.assertTrue(foods.size() >= 2, "comidas de " + kind + ": " + foods);
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public static void callingNeverMakesTwo(GameTestHelper helper) {
        riding(helper, MountKind.DUNE_RAPTOR, 1, (player, mount) -> {
            near(helper, around(helper, player).size(), 1, "criaturas depois do chamado");
            helper.assertTrue(CombatService.canAct(player), "luta montado");
            helper.assertFalse(CombatService.canRoll(player), "nao rola montado");
            player.stopRiding();
            helper.assertTrue(Stables.call(player) && player.getVehicle() == mount, "chamar de perto monta na mesma");
            Steed second = Stables.grant(player, MountKind.MOON_STAG, 5);
            Stables.choose(player, second.id());
            helper.assertTrue(mount.isRemoved(), "trocar guarda a anterior");
            player.stopRiding();
            helper.assertTrue(Stables.call(player) && ((Mount) player.getVehicle()).kind() == MountKind.MOON_STAG, "veio a escolhida");
            near(helper, around(helper, player).size(), 1, "criaturas depois da troca");
            Stables.release(player, second.id());
            near(helper, Stables.get(player).steeds().size(), 1, "depois de soltar");
            near(helper, around(helper, player).size(), 0, "a solta sai do mundo");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public static void leavingTheGameStoresIt(GameTestHelper helper) {
        riding(helper, MountKind.STORM_GRIFFIN, 12, (player, mount) -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(mount.isRemoved(), "sai junto com o dono");
            near(helper, Stables.get(player).active().level(), 12, "nivel guardado");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public static void faintsInsteadOfDying(GameTestHelper helper) {
        riding(helper, MountKind.MAGMA_SALAMANDER, 8, (player, mount) -> {
            float full = mount.getHealth();
            mount.hurt(player.damageSources().playerAttack(player), 5);
            near(helper, mount.getHealth(), full, "o dono nao fere a propria");
            mount.hurt(player.damageSources().generic(), 100_000);
            helper.assertTrue(mount.isRemoved() && !player.isPassenger(), "caiu e sumiu");
            Steed steed = Stables.get(player).active();
            near(helper, steed.level(), 8, "nao perde nivel");
            helper.assertTrue(steed.rest() > helper.getLevel().getGameTime(), "descansando");
            helper.assertFalse(Stables.call(player), "descansando nao vem");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public static void fasterThanAnyFeet(GameTestHelper helper) {
        riding(helper, MountKind.SNOW_WOLF, 1, (player, mount) -> {
            // O simulado não confirma terreno, então a comparação usa a mesma parte pronta para os dois.
            double ready = 0.4 + 0.6 * SpeedService.landReady(player);
            near(helper, mount.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * BLOCKS_PER_SECOND / ready / 14, 1, "nivel 1, em partes de 14 blocos por segundo");
            StatService.set(player, PlayerStats.NEW.withLevel(300).spend(Map.of(Stat.DEXTERITY, 150)));
            later(helper, 60, () -> {
                double feet = SpeedService.running(player);
                double speed = mount.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * BLOCKS_PER_SECOND / (0.4 + 0.6 * SpeedService.landReady(player));
                helper.assertTrue(speed > 14 && speed <= Mount.TOP_SPEED + 0.5 && speed >= Math.min(Mount.TOP_SPEED, feet * 1.25) - 0.5,
                        "montado " + speed + ", a pe " + feet);
                finish(helper, player);
            });
        });
    }

    private static void strikes(GameTestHelper helper, MountKind kind) {
        riding(helper, kind, 10, (player, mount) -> {
            player.setYRot(0);
            Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 1, 5));
            husk.setPos(mount.position().add(0, 0, 3));
            husk.setNoAi(true);
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            husk.setHealth(400);
            Wolf pet = helper.spawn(EntityType.WOLF, new BlockPos(3, 1, 5));
            pet.setPos(mount.position().add(1, 0, 3));
            pet.tame(player);
            pet.setNoAi(true);
            float before = pet.getHealth();
            mount.attack(player);
            helper.assertTrue(mount.cooldown() > 0, "recarga de " + kind);
            later(helper, 45, () -> {
                helper.assertTrue(husk.getHealth() < 400, "o golpe acerta: " + kind);
                near(helper, pet.getHealth(), before, "nao fere o bicho do dono");
                near(helper, player.getHealth(), player.getMaxHealth(), "nao fere o dono");
                husk.discard();
                pet.discard();
                finish(helper, player);
            });
        });
    }

    @GameTest(template = PLATFORM, batch = "montaria_wolf", timeoutTicks = 300)
    public static void wolfStrikes(GameTestHelper helper) {
        strikes(helper, MountKind.SNOW_WOLF);
    }

    @GameTest(template = PLATFORM, batch = "montaria_griffin", timeoutTicks = 300)
    public static void griffinStrikes(GameTestHelper helper) {
        strikes(helper, MountKind.STORM_GRIFFIN);
    }

    @GameTest(template = PLATFORM, batch = "montaria_raptor", timeoutTicks = 300)
    public static void raptorStrikes(GameTestHelper helper) {
        strikes(helper, MountKind.DUNE_RAPTOR);
    }

    @GameTest(template = PLATFORM, batch = "montaria_stag", timeoutTicks = 300)
    public static void stagStrikes(GameTestHelper helper) {
        strikes(helper, MountKind.MOON_STAG);
    }

    @GameTest(template = PLATFORM, batch = "montaria_salamander", timeoutTicks = 300)
    public static void salamanderStrikes(GameTestHelper helper) {
        strikes(helper, MountKind.MAGMA_SALAMANDER);
    }

    @GameTest(template = PLATFORM, batch = "montaria_ray", timeoutTicks = 300)
    public static void rayStrikes(GameTestHelper helper) {
        strikes(helper, MountKind.VOID_RAY);
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public static void killsMakeItGrow(GameTestHelper helper) {
        riding(helper, MountKind.MOON_STAG, 9, (player, mount) -> {
            for (int i = 0; i < 80 && mount.steedLevel() == 9; i++) {
                Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 1, 4));
                husk.hurt(player.damageSources().playerAttack(player), 1000);
                husk.discard();
            }
            near(helper, mount.steedLevel(), 10, "subiu de nivel");
            near(helper, mount.form(), 2, "evoluiu");
            near(helper, Stables.get(player).active().level(), 10, "guardado na hora");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM)
    public static void eachDimensionHasItsOwn(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        helper.assertTrue(MountSpawner.kindAt(server.getLevel(Level.NETHER), new BlockPos(5000, 60, 0)) == MountKind.MAGMA_SALAMANDER, "Nether");
        helper.assertTrue(MountSpawner.kindAt(server.getLevel(Level.END), new BlockPos(5000, 60, 0)) == MountKind.VOID_RAY, "ilhas do End");
        helper.assertTrue(MountSpawner.kindAt(server.getLevel(Level.END), new BlockPos(500, 60, 500)) == null, "ilha central do End");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void textsInBothLanguages(GameTestHelper helper) throws IOException {
        for (String language : List.of("pt_br", "en_us")) {
            JsonObject texts;
            try (var in = new InputStreamReader(Mount.class.getResourceAsStream("/assets/minesla/lang/" + language + ".json"), StandardCharsets.UTF_8)) {
                texts = JsonParser.parseReader(in).getAsJsonObject();
            }
            for (MountKind kind : MountKind.values()) {
                for (String key : List.of("skill", "skill.desc", "talent", "food", "near")) {
                    helper.assertTrue(texts.has("mount.minesla." + kind.id() + "." + key), language + ": " + kind + " " + key);
                }
                helper.assertTrue(texts.has("entity.minesla." + kind.id()) && texts.has("item.minesla." + kind.id() + "_spawn_egg"), language + ": nomes de " + kind);
            }
            for (String key : List.of("full", "tamed", "none", "not_here", "resting", "no_room", "fainted", "evolved", "level", "trust", "wary")) {
                helper.assertTrue(texts.has("message.minesla.mount." + key), language + ": " + key);
            }
            helper.assertTrue(texts.has("key.minesla.mount") && texts.has("key.minesla.mount_skill"), language + ": teclas");
        }
        helper.succeed();
    }
}
