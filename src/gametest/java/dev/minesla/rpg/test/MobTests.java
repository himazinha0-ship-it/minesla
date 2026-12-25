package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.CombatTests.reset;
import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.StatTests.finish;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.mob.DungeonMob;
import dev.minesla.rpg.mob.MobAttack;
import dev.minesla.rpg.mob.MobAttacks;
import dev.minesla.rpg.mob.MobKind;
import dev.minesla.rpg.registry.ModEffects;
import dev.minesla.rpg.stats.StatService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class MobTests {
    private static final String PLATFORM = "platform";
    /** Golpes corpo a corpo que sempre alcançam quem está parado, então dá para apará-los. */
    private static final Set<String> MELEE = Set.of("slash", "flurry", "thrust", "bite");

    private record Turn(MobKind kind, MobAttack attack) {}

    @GameTest(template = PLATFORM, batch = "mobs1", timeoutTicks = 6000)
    public static void cryptMobsFight(GameTestHelper helper) {
        everyAttack(helper, DungeonTheme.FORGOTTEN_CRYPT);
    }

    @GameTest(template = PLATFORM, batch = "mobs2", timeoutTicks = 6000)
    public static void towerMobsFight(GameTestHelper helper) {
        everyAttack(helper, DungeonTheme.ARCANE_TOWER);
    }

    @GameTest(template = PLATFORM, batch = "mobs3", timeoutTicks = 6000)
    public static void forgeMobsFight(GameTestHelper helper) {
        everyAttack(helper, DungeonTheme.INFERNAL_FORGE);
    }

    @GameTest(template = PLATFORM, batch = "mobs4", timeoutTicks = 6000)
    public static void cathedralMobsFight(GameTestHelper helper) {
        everyAttack(helper, DungeonTheme.CATHEDRAL_OF_ASHES);
    }

    @GameTest(template = PLATFORM, batch = "mobs5", timeoutTicks = 6000)
    public static void sanctuaryMobsFight(GameTestHelper helper) {
        everyAttack(helper, DungeonTheme.VOID_SANCTUARY);
    }

    @GameTest(template = PLATFORM, batch = "mobs6", timeoutTicks = 6000)
    public static void observatoryMobsFight(GameTestHelper helper) {
        everyAttack(helper, DungeonTheme.BROKEN_OBSERVATORY);
    }

    private static void everyAttack(GameTestHelper helper, DungeonTheme theme) {
        List<Turn> turns = new ArrayList<>();
        MobKind.of(theme).forEach(kind -> MobAttacks.of(kind).forEach(attack -> turns.add(new Turn(kind, attack))));
        helper.assertTrue(MobKind.of(theme).size() >= 3 && MobKind.of(theme).size() <= 6, "mobs de " + theme);
        BossTests.floor(helper, 14);
        whenTicking(helper, () -> withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(player.getMaxHealth());
            player.getAbilities().instabuild = true;
            next(helper, player, turns, 0, false);
        }));
    }

    /** Cada golpe duas vezes: contra quem fica parado, que precisa se ferir, e contra quem dá parry, que não pode. */
    private static void next(GameTestHelper helper, ServerPlayer player, List<Turn> turns, int index, boolean parry) {
        if (index == turns.size()) {
            finish(helper, player);
            return;
        }
        MobKind kind = turns.get(index).kind();
        MobAttack attack = turns.get(index).attack();
        reset(helper, player);
        boolean blink = attack.max() == 3.5 && attack.animation().equals("cast");
        double distance = Math.min(attack.min() + 1, attack.max()) + kind.width() / 2;
        DungeonMob mob = ModEntities.MOBS.get(kind).get().create(helper.getLevel());
        Vec3 spot = helper.absoluteVec(new Vec3(2.5, kind.body() == MobKind.Body.FLOATER ? 1.6 : 1, 2 + distance));
        mob.moveTo(spot.x, spot.y, spot.z, 180, 0);
        helper.getLevel().addFreshEntity(mob);
        float[] hurt = {0};
        boolean[] stunned = {false};
        int begin = DungeonMob.SPAWN_TICKS + 2;
        int end = begin + attack.length() + 45;
        for (int tick = begin; tick < end; tick++) {
            boolean first = tick == begin;
            boolean over = tick > begin + attack.length() + 1;
            later(helper, tick, () -> {
                if (first) {
                    mob.teleportTo(spot.x, spot.y, spot.z);
                    mob.setTarget(player);
                    mob.begin(attack);
                }
                stunned[0] |= mob.hasEffect(ModEffects.STUNNED);
                hurt[0] += player.getMaxHealth() - player.getHealth();
                player.setHealth(player.getMaxHealth());
                player.invulnerableTime = 0;
                player.clearFire();
                reset(helper, player);
                if (parry && !over) {
                    Vec3 way = mob.position().subtract(player.position());
                    player.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
                    player.tickCount += 100;
                    CombatService.parry(player);
                }
            });
        }
        later(helper, end, () -> {
            String name = kind + " " + attack.animation();
            helper.assertTrue(mob.isAlive(), name + ": o mob sumiu");
            if (parry) {
                helper.assertTrue(stunned[0], name + ": o parry nao atordoou");
            } else if (blink) {
                helper.assertTrue(mob.position().distanceTo(spot) > 1, name + ": nao saiu do lugar");
            } else {
                helper.assertTrue(hurt[0] > 0, name + " nao feriu o jogador");
            }
            mob.discard();
            boolean again = !parry && MELEE.contains(attack.animation());
            later(helper, 30, () -> next(helper, player, turns, again ? index : index + 1, again));
        });
    }

    /** Solto em um lugar aberto, cada mob precisa achar o jogador e feri-lo sozinho. */
    @GameTest(template = PLATFORM, batch = "mobs7", timeoutTicks = 12000)
    public static void mobsHuntThePlayer(GameTestHelper helper) {
        BossTests.floor(helper, 14);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(player.getMaxHealth());
            hunt(helper, player, 0);
        }));
    }

    private static void hunt(GameTestHelper helper, ServerPlayer player, int index) {
        if (index == MobKind.values().length) {
            finish(helper, player);
            return;
        }
        MobKind kind = MobKind.values()[index];
        reset(helper, player);
        player.setHealth(player.getMaxHealth());
        DungeonMob mob = ModEntities.MOBS.get(kind).get().create(helper.getLevel());
        Vec3 spot = helper.absoluteVec(new Vec3(2.5, 1, 11));
        mob.moveTo(spot.x, spot.y, spot.z, 0, 0);
        helper.getLevel().addFreshEntity(mob);
        watch(helper, player, mob, 0, () -> {
            mob.discard();
            later(helper, 30, () -> hunt(helper, player, index + 1));
        });
    }

    private static void watch(GameTestHelper helper, ServerPlayer player, DungeonMob mob, int waited, Runnable done) {
        reset(helper, player);
        if (player.getHealth() < player.getMaxHealth()) {
            player.clearFire();
            done.run();
            return;
        }
        helper.assertTrue(waited < 400, mob.kind() + " nao feriu ninguem em 20 s, a " + mob.distanceTo(player));
        later(helper, 1, () -> watch(helper, player, mob, waited + 1, done));
    }

    @GameTest(template = PLATFORM, batch = "mobs8")
    public static void mobsScaleAndHaveLoot(GameTestHelper helper) {
        BossTests.floor(helper, 6);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            for (MobKind kind : MobKind.values()) {
                var table = ModEntities.MOBS.get(kind).get().getDefaultLootTable();
                helper.assertTrue(helper.getLevel().getServer().reloadableRegistries().getLootTable(table) != LootTable.EMPTY, "sem saque: " + kind);
            }
            DungeonMob mob = ModEntities.MOBS.get(MobKind.SLAG_GOLEM).get().create(helper.getLevel());
            Vec3 spot = helper.absoluteVec(new Vec3(2.5, 1, 6));
            mob.moveTo(spot);
            helper.getLevel().addFreshEntity(mob);
            later(helper, DungeonMob.SPAWN_TICKS + 2, () -> {
                float weak = damage(mob, player);
                StatService.set(player, StatService.get(player).withLevel(300));
                float strong = damage(mob, player);
                helper.assertTrue(weak > strong * 3.5F && weak < strong * 4.5F, "ajuste de nivel: " + weak + " e " + strong);
                mob.discard();
                finish(helper, player);
            });
        }));
    }

    private static float damage(DungeonMob mob, ServerPlayer player) {
        mob.setHealth(mob.getMaxHealth());
        mob.invulnerableTime = 0;
        mob.hurt(mob.damageSources().playerAttack(player), 20);
        return mob.getMaxHealth() - mob.getHealth();
    }
}
