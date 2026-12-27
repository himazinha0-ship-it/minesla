package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.CombatTests.reset;
import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.NevariaTests.item;
import static dev.minesla.rpg.test.NevariaTests.spawn;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.wild.Wild;
import dev.minesla.rpg.kingdom.wild.WildAttack;
import dev.minesla.rpg.kingdom.wild.WildAttacks;
import dev.minesla.rpg.kingdom.wild.WildKind;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModEffects;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class CindariaTests {
    private static final String PLATFORM = "platform";
    private static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.BASALT_ARMADILLO, WildKind.LAVA_SERPENT));
    private static final String[] GUARD = {"helmet", "chestplate", "leggings", "boots"};

    @GameTest(template = PLATFORM, batch = "cindaria1", timeoutTicks = 4000)
    public static void cindariaAttacksHurtAndCanBeParried(GameTestHelper helper) {
        NevariaTests.attacksHurtAndCanBeParried(helper, KINDS);
    }

    @GameTest(template = PLATFORM, batch = "cindaria2", timeoutTicks = 1500)
    public static void cindariaTempersAreRespected(GameTestHelper helper) {
        NevariaTests.temperDecides(helper, KINDS);
    }

    @GameTest(template = PLATFORM, batch = "cindaria3", timeoutTicks = 1200)
    public static void cindariaAnimalsBreedAndEverythingHasLoot(GameTestHelper helper) {
        NevariaTests.breedAndLoot(helper, KINDS, Items.CRIMSON_FUNGUS);
    }

    /** A cinza cega por pouco tempo e o resto do bando espera; a mordida da serpente queima quem apanha, nunca o chão. */
    @GameTest(template = PLATFORM, batch = "cindaria4", timeoutTicks = 1200)
    public static void cindariaAttacksLeaveTheirMark(GameTestHelper helper) {
        BossTests.floor(helper, 10);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(500);
            mark(helper, player, WildKind.ASH_BAT, "ash", () -> {
                MobEffectInstance blind = player.getEffect(MobEffects.BLINDNESS);
                helper.assertTrue(blind != null && blind.getDuration() <= 40, "a cinza nao cegou por pouco tempo: " + blind);
                mark(helper, player, WildKind.LAVA_SERPENT, "bite", () -> {
                    helper.assertTrue(player.isOnFire(), "a mordida nao queimou");
                    for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-7, -1, -7), player.blockPosition().offset(7, 3, 7))) {
                        helper.assertFalse(helper.getLevel().getBlockState(pos).is(Blocks.FIRE), "a serpente pos fogo no chao");
                    }
                    finish(helper, player);
                });
            });
        }));
    }

    private static void mark(GameTestHelper helper, ServerPlayer player, WildKind kind, String name, Runnable then) {
        reset(helper, player);
        player.removeAllEffects();
        player.clearFire();
        WildAttack attack = attack(kind, name);
        Mob mob = spawn(helper, kind, 3 + kind.width() / 2);
        later(helper, 3, () -> {
            mob.setTarget(player);
            ((Wild) mob).fight().begin(attack);
        });
        later(helper, attack.length(), () -> {
            mob.discard();
            then.run();
        });
    }

    private static WildAttack attack(WildKind kind, String name) {
        return WildAttacks.of(kind).stream().filter(each -> each.animation().equals(name)).findFirst().orElseThrow();
    }

    /** Enrolado, o tatu quase não se fere, e depois volta a andar. */
    @GameTest(template = PLATFORM, batch = "cindaria5", timeoutTicks = 400)
    public static void armadilloRollsUpWhenHit(GameTestHelper helper) {
        BossTests.floor(helper, 4);
        whenTicking(helper, () -> withFighter(helper, Items.AIR, Items.AIR, player -> {
            Mob mob = spawn(helper, WildKind.BASALT_ARMADILLO, 3);
            float[] life = {0};
            later(helper, 5, () -> {
                mob.hurt(mob.damageSources().playerAttack(player), 4);
                helper.assertTrue(((Wild) mob).isHidden(), "o tatu nao se enrolou");
                life[0] = mob.getHealth();
                mob.invulnerableTime = 0;
                mob.hurt(mob.damageSources().playerAttack(player), 10);
                near(helper, life[0] - mob.getHealth(), 1, "dano enrolado");
            });
            later(helper, 200, () -> {
                helper.assertFalse(((Wild) mob).isHidden(), "o tatu ficou enrolado");
                mob.discard();
                finish(helper, player);
            });
        }));
    }

    /**
     * Uma luta da margem, sem entrar na lava: a serpente fica à tona, salta para terra ao alcance de uma espada, volta para a lava sem
     * alvo, e o que ela solta ao morrer lá dentro chega a quem a venceu.
     */
    @GameTest(template = PLATFORM, batch = "cindaria6", timeoutTicks = 1500)
    public static void serpentCanBeFoughtFromTheShore(GameTestHelper helper) {
        BossTests.floor(helper, 14);
        BlockPos.betweenClosed(-4, -3, 5, 9, -1, 15).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        BlockPos.betweenClosed(-3, -2, 6, 8, 0, 14).forEach(pos -> helper.setBlock(pos, Blocks.LAVA));
        whenTicking(helper, () -> withFighter(helper, Items.IRON_SWORD, Items.AIR, player -> {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            player.setHealth(500);
            // Fora da vista dela, para medir primeiro só como ela boia.
            player.setGameMode(GameType.CREATIVE);
            Mob serpent = spawn(helper, WildKind.LAVA_SERPENT, 10);
            serpent.setPos(serpent.getX(), serpent.getY() - 2, serpent.getZ());
            later(helper, 40, () -> {
                double top = serpent.getY() - helper.absolutePos(BlockPos.ZERO).getY();
                helper.assertTrue(serpent.isInLava() && top > 0 && top < 0.7, "nao boiou: " + top);
                helper.assertTrue(serpent.getHealth() == serpent.getMaxHealth() && !serpent.isOnFire(), "a lava feriu a serpente");
                player.setGameMode(GameType.SURVIVAL);
                fight(helper, player, serpent, 0, 0, 0);
            });
        }));
    }

    private static void fight(GameTestHelper helper, ServerPlayer player, Mob serpent, int tick, int ashore, int close) {
        reset(helper, player);
        player.invulnerableTime = 0;
        serpent.setTarget(player);
        boolean land = !serpent.isInLava() && serpent.onGround();
        boolean near = player.canInteractWithEntity(serpent, 0);
        if (tick < 500) {
            later(helper, 1, () -> fight(helper, player, serpent, tick + 1, ashore + (land ? 1 : 0), close + (near ? 1 : 0)));
            return;
        }
        helper.assertTrue(player.getHealth() < 500, "a serpente nao feriu quem estava na margem");
        helper.assertTrue(ashore > 40, "a serpente quase nao saiu da lava: " + ashore);
        helper.assertTrue(ashore < 450, "a serpente nao voltou para a lava: " + ashore);
        helper.assertTrue(close > 120, "a serpente quase nunca ficou ao alcance: " + close);
        // Longe da vista dela, volta para casa.
        player.setGameMode(GameType.CREATIVE);
        serpent.setTarget(null);
        later(helper, 240, () -> {
            helper.assertTrue(serpent.isInLava(), "a serpente nao voltou para a lava sem alvo");
            serpent.hurt(serpent.damageSources().playerAttack(player), 100000);
            helper.assertFalse(serpent.isAlive(), "a serpente nao morreu");
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(1.5));
            helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Items.MAGMA_CREAM)), "o saque caiu na lava");
            drops.forEach(ItemEntity::discard);
            BlockPos.betweenClosed(-3, -2, 6, 8, 0, 14).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
            finish(helper, player);
        });
    }

    /** Os bichos aceitam o chão do Nether e só ele, a serpente só nasce em lava funda e larga, e nenhum se queima. */
    @GameTest(template = PLATFORM, batch = "cindaria7", timeoutTicks = 200)
    public static void cindariaSpawnsOnNetherGroundAndLava(GameTestHelper helper) {
        BossTests.floor(helper, 6);
        BlockPos ground = helper.absolutePos(new BlockPos(2, 0, 2));
        Block[] grounds = {Blocks.BASALT, Blocks.BLACKSTONE, Blocks.NETHERRACK};
        helper.runAfterDelay(5, () -> {
            for (Block block : grounds) {
                helper.getLevel().setBlockAndUpdate(ground, block.defaultBlockState());
                helper.assertTrue(NevariaTests.allowed(helper, WildKind.BASALT_ARMADILLO, ground.above()), "o tatu nao aceita " + block);
            }
            helper.getLevel().setBlockAndUpdate(ground, Blocks.GRASS_BLOCK.defaultBlockState());
            helper.assertFalse(NevariaTests.allowed(helper, WildKind.BASALT_ARMADILLO, ground.above()), "o tatu aceitou grama");
            helper.assertFalse(NevariaTests.allowed(helper, WildKind.ASH_BAT, ground.above()), "o morcego aceitou grama");

            helper.getLevel().setBlockAndUpdate(ground, Blocks.LAVA.defaultBlockState());
            helper.assertFalse(sometimes(helper, ground), "a serpente aceitou uma poca");
            BlockPos.betweenClosed(-1, 0, -1, 5, 0, 5).forEach(pos -> helper.setBlock(pos, Blocks.LAVA));
            helper.assertTrue(sometimes(helper, ground), "a serpente recusou um lago");
            helper.assertTrue(SpawnPlacements.isSpawnPositionOk(ModEntities.wild(WildKind.LAVA_SERPENT), helper.getLevel(), ground), "lava nao serve de lugar");
            BlockPos.betweenClosed(-1, 0, -1, 5, 0, 5).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
            for (WildKind kind : KINDS) {
                helper.assertTrue(ModEntities.wild(kind).fireImmune(), kind + " se queima");
            }
            helper.succeed();
        });
    }

    /** Ela recusa a maioria das vezes, então uma tentativa só não diz nada. */
    private static boolean sometimes(GameTestHelper helper, BlockPos pos) {
        for (int i = 0; i < 100; i++) {
            if (SpawnPlacements.checkSpawnRules(ModEntities.wild(WildKind.LAVA_SERPENT), helper.getLevel(), MobSpawnType.NATURAL, pos, helper.getLevel().random)) {
                return true;
            }
        }
        return false;
    }

    @GameTest(template = PLATFORM, batch = "cindaria8")
    public static void cindariaFoodsHoldBackFire(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            float bare = burn(player, false);
            float lava = burn(player, true);
            String[] foods = {"charcoal_bread", "ember_steak", "stuffed_pepper"};
            for (int i = 0; i < foods.length; i++) {
                // Sem limpar entre elas: vale a mais forte, sem somar.
                new ItemStack(item(foods[i])).finishUsingItem(helper.getLevel(), player);
                near(helper, burn(player, false) / bare, 1 - 0.15 * (i + 1), foods[i]);
                near(helper, burn(player, true) / lava, 1 - 0.15 * (i + 1), foods[i] + " na lava");
            }
            player.removeAllEffects();
            player.addEffect(new MobEffectInstance(ModEffects.ASHEN_SKIN, 200, 9));
            near(helper, burn(player, false) / bare, 0.55, "limite");
            for (EquipmentSlot slot : armor()) {
                player.setItemSlot(slot, new ItemStack(item("solaria_guard_" + piece(slot))));
            }
            player.doTick();
            helper.assertTrue(burn(player, false) > 0, "com a guarda de Solaria, o fogo nao fere mais");
            finish(helper, player);
        });
    }

    @GameTest(template = PLATFORM, batch = "cindaria9")
    public static void cindariaWeaponsUseTheFire(GameTestHelper helper) {
        withFighter(helper, item("cinder_blade"), Items.AIR, player -> {
            Zombie zombie = CombatTests.zombie(helper, 3.5);
            float cold = strike(player, zombie);
            helper.assertTrue(zombie.isOnFire(), "a lamina nao queimou");
            near(helper, strike(player, zombie) / cold, 1.2, "alvo em chamas");
            zombie.clearFire();

            CombatTests.equip(player, InteractionHand.MAIN_HAND, item("forge_hammer"));
            Zombie near = CombatTests.zombie(helper, 4.5);
            var villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new Vec3(1.5, 1, 3.5));
            strike(player, zombie);
            helper.assertTrue(zombie.isOnFire() && !near.isOnFire(), "o malho espalhou fogo de um alvo apagado");
            strike(player, zombie);
            helper.assertTrue(near.isOnFire(), "o malho nao espalhou as brasas");
            helper.assertFalse(villager.isOnFire(), "o malho queimou um aldeao");
            for (var each : List.of(zombie, near, villager)) {
                each.discard();
            }
            for (String weapon : new String[] {"cinder_blade", "forge_hammer"}) {
                helper.assertTrue(new ItemStack(item(weapon)).has(DataComponents.FIRE_RESISTANT), weapon + " queima na lava");
            }
            finish(helper, player);
        });
    }

    /** Dano de um golpe com a arma recarregada. */
    private static float strike(ServerPlayer player, Zombie zombie) {
        zombie.setHealth(zombie.getMaxHealth());
        zombie.invulnerableTime = 0;
        for (int i = 0; i < 30; i++) {
            player.tick();
        }
        player.attack(zombie);
        return zombie.getMaxHealth() - zombie.getHealth();
    }

    @GameTest(template = PLATFORM, batch = "cindaria10")
    public static void cindariaGuardIsMadeToEndure(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            for (EquipmentSlot slot : armor()) {
                ItemStack stack = new ItemStack(item("cindaria_guard_" + piece(slot)));
                helper.assertTrue(stack.has(DataComponents.FIRE_RESISTANT), stack + " queima na lava");
                helper.assertTrue(stack.getItem().isValidRepairItem(stack, new ItemStack(item("infernite_ingot"))), stack + " nao aceita Infernita");
                player.setItemSlot(slot, stack);
            }
            player.doTick();
            near(helper, player.getAttributeValue(Attributes.ARMOR), 24, "armadura");
            double cut = player.getAttributeValue(ModAttributes.DAMAGE_CUT);
            helper.assertTrue(cut > 0.15 && cut < 0.5, "corte de dano: " + cut);
            finish(helper, player);
        });
    }

    private static List<EquipmentSlot> armor() {
        return List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    }

    private static String piece(EquipmentSlot slot) {
        return GUARD[armor().indexOf(slot)];
    }

    /** Dano de fogo, que ignora a armadura, ou de lava. */
    private static float burn(ServerPlayer player, boolean lava) {
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        player.hurt(lava ? player.damageSources().lava() : player.damageSources().onFire(), 5);
        return player.getMaxHealth() - player.getHealth();
    }
}
